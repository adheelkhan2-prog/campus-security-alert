package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.ContactDao
import com.safecampus.dut.data.db.IncidentDao
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.db.PanicDao
import com.safecampus.dut.data.db.PanicEventEntity
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.PanicStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.location.LocationFix
import com.safecampus.dut.notify.Notifier
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng

/** Sends text messages; the app's implementation uses SmsManager when the SMS permission is granted. */
fun interface SmsSender {
    /** Returns true if the message was handed to the phone's SMS service. */
    fun send(phone: String, text: String): Boolean
}

class PanicRepository(
    private val panic: PanicDao,
    private val incidents: IncidentDao,
    private val contacts: ContactDao,
    private val notifier: Notifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observe(id: Long) = panic.observe(id)
    fun activeFor(userId: Long) = panic.observeActiveForUser(userId)
    fun allWithUser() = panic.observeAllWithUser()
    fun all() = panic.observeAll()

    /**
     * Raises an SOS: records the panic event and a critical incident for officers, notifies officers, and
     * texts the user's emergency contacts with a map link when [textContacts] is on.
     */
    suspend fun trigger(user: UserEntity, fix: LocationFix?, textContacts: Boolean, sms: SmsSender): PanicEventEntity {
        val now = clock()
        val point = fix?.let { LatLng(it.latitude, it.longitude) }
        val campus = point?.let { Campuses.containing(it)?.name } ?: user.campus
        val where = point?.let { "GPS ${"%.5f".format(java.util.Locale.ROOT, it.latitude)}, ${"%.5f".format(java.util.Locale.ROOT, it.longitude)}" } ?: "Location unavailable"
        val incidentId = incidents.create(
            IncidentEntity(
                reporterId = user.id,
                anonymous = false,
                category = IncidentCategory.OTHER,
                severity = Severity.CRITICAL,
                title = "SOS: panic button pressed",
                description = "${user.fullName} pressed the panic button and needs immediate help. Phone: ${user.phone}.",
                campus = campus,
                locationDetail = where,
                latitude = point?.latitude,
                longitude = point?.longitude,
                photoPath = null,
                status = IncidentStatus.SUBMITTED,
                aiCategory = null,
                aiConfidence = null,
                fromPanic = true,
                createdAt = now,
                updatedAt = now,
            ),
        )
        var sent = 0
        if (textContacts) {
            val text = buildString {
                append("SOS from ${user.fullName} (SafeCampus DUT): I need help")
                if (campus.isNotBlank()) append(" at $campus")
                append(".")
                if (point != null) append(" My location: ${Geo.mapsLink(point)}")
                append(" Campus Security has been alerted.")
            }
            contacts.panicContacts(user.id).forEach { if (runCatching { sms.send(it.phone, text) }.getOrDefault(false)) sent++ }
        }
        val event = PanicEventEntity(
            userId = user.id,
            latitude = point?.latitude,
            longitude = point?.longitude,
            accuracyMeters = fix?.accuracyMeters,
            campus = campus,
            status = PanicStatus.ACTIVE,
            contactsNotified = sent,
            incidentId = incidentId,
            createdAt = now,
            updatedAt = now,
        )
        val id = panic.insert(event)
        notifier.panicForOfficers(user.fullName, campus, id)
        return event.copy(id = id)
    }

    suspend fun cancel(id: Long, user: UserEntity) {
        val event = panic.find(id) ?: return
        panic.setStatus(id, PanicStatus.CANCELLED, clock(), null)
        event.incidentId?.let { incidents.changeStatus(it, IncidentStatus.DISMISSED, "User marked themselves safe", user.id, clock(), null) }
    }

    suspend fun acknowledge(id: Long, officer: UserEntity) {
        val event = panic.find(id) ?: return
        panic.setStatus(id, PanicStatus.ACKNOWLEDGED, clock(), officer.id)
        event.incidentId?.let { incidents.changeStatus(it, IncidentStatus.ACKNOWLEDGED, "${officer.fullName} is responding", officer.id, clock(), officer.id) }
        notifier.panicAcknowledged(officer.fullName)
    }

    suspend fun resolve(id: Long, officer: UserEntity) {
        val event = panic.find(id) ?: return
        panic.setStatus(id, PanicStatus.RESOLVED, clock(), officer.id)
        event.incidentId?.let { incidents.changeStatus(it, IncidentStatus.RESOLVED, "SOS resolved by ${officer.fullName}", officer.id, clock(), officer.id) }
    }
}
