package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.IncidentDao
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.ml.IncidentClassifier
import com.safecampus.dut.ml.Prediction
import com.safecampus.dut.ml.SeverityScorer
import com.safecampus.dut.notify.Notifier

data class NewReport(
    val category: IncidentCategory,
    val severity: Severity,
    val title: String,
    val description: String,
    val campus: String,
    val locationDetail: String,
    val latitude: Double?,
    val longitude: Double?,
    val photoPath: String?,
    val anonymous: Boolean,
)

class IncidentRepository(
    private val dao: IncidentDao,
    private val notifier: Notifier,
    private val classifier: IncidentClassifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun forUser(userId: Long) = dao.observeForUser(userId)
    fun allWithReporter() = dao.observeAllWithReporter()
    fun all() = dao.observeAll()
    fun withReporter(id: Long) = dao.observeWithReporter(id)
    fun updates(id: Long) = dao.observeUpdates(id)

    fun suggest(text: String): Prediction? = classifier.predict(text)
    fun suggestSeverity(text: String, category: IncidentCategory?): Severity = SeverityScorer.score(text, category)

    fun validate(r: NewReport): String? = when {
        r.title.trim().length < 4 -> "Give the report a short title"
        r.description.trim().length < 10 -> "Describe what happened (at least 10 characters)"
        r.campus.isBlank() -> "Choose the campus"
        else -> null
    }

    suspend fun submit(reporter: UserEntity, r: NewReport): Long {
        validate(r)?.let { throw IllegalArgumentException(it) }
        val prediction = classifier.predict(r.title + ". " + r.description)
        val now = clock()
        val incident = IncidentEntity(
            reporterId = reporter.id,
            anonymous = r.anonymous,
            category = r.category,
            severity = r.severity,
            title = r.title.trim(),
            description = r.description.trim(),
            campus = r.campus,
            locationDetail = r.locationDetail.trim(),
            latitude = r.latitude,
            longitude = r.longitude,
            photoPath = r.photoPath,
            status = IncidentStatus.SUBMITTED,
            aiCategory = prediction?.category,
            aiConfidence = prediction?.confidence,
            createdAt = now,
            updatedAt = now,
        )
        val id = dao.create(incident)
        notifier.newIncidentForOfficers(incident.copy(id = id), if (r.anonymous) "Anonymous" else reporter.fullName)
        return id
    }

    suspend fun changeStatus(officer: UserEntity, incident: IncidentEntity, status: IncidentStatus, note: String) {
        val text = note.trim().ifEmpty { "Status changed to ${status.label}" }
        dao.changeStatus(incident.id, status, text, officer.id, clock(), officer.id)
        notifier.incidentUpdated(incident.id, incident.title, status, text)
    }

    suspend fun addNote(author: UserEntity, incident: IncidentEntity, note: String) {
        if (note.isBlank()) return
        dao.changeStatus(incident.id, incident.status, note.trim(), author.id, clock(), null)
    }
}
