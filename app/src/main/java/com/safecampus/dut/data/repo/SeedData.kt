package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.db.EmergencyContactEntity
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.db.IncidentUpdateEntity
import com.safecampus.dut.data.db.MessageEntity
import com.safecampus.dut.data.db.SafeCampusDatabase
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.AlertSource
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.util.PasswordHasher

/**
 * Demo accounts and example data, added on first launch so the app can be tried straight away.
 * student@safecampus.demo / Student@123 and officer@safecampus.demo / Officer@123.
 */
object SeedData {
    const val STUDENT_EMAIL = "student@safecampus.demo"
    const val STUDENT_PASSWORD = "Student@123"
    const val OFFICER_EMAIL = "officer@safecampus.demo"
    const val OFFICER_PASSWORD = "Officer@123"

    suspend fun seedIfEmpty(db: SafeCampusDatabase, now: Long = System.currentTimeMillis()) {
        if (db.users().count() > 0) return
        val h = 3_600_000L
        val d = 24 * h

        fun user(name: String, email: String, number: String, phone: String, role: Role, campus: String, pw: String): UserEntity {
            val salt = PasswordHasher.newSalt()
            return UserEntity(fullName = name, email = email, studentNumber = number, phone = phone, role = role, campus = campus, passwordHash = PasswordHasher.hash(pw, salt), salt = salt, createdAt = now - 30 * d)
        }

        val studentId = db.users().insert(user("Thandi Mkhize", STUDENT_EMAIL, "22012345", "0821234567", Role.STUDENT, "Steve Biko Campus", STUDENT_PASSWORD))
        val student2 = db.users().insert(user("Sipho Ndlovu", "sipho@safecampus.demo", "21098765", "0837654321", Role.STUDENT, "ML Sultan Campus", STUDENT_PASSWORD))
        val officerId = db.users().insert(user("Officer N. Pillay", OFFICER_EMAIL, "40123", "0313732181", Role.SECURITY, "Steve Biko Campus", OFFICER_PASSWORD))

        val biko = Campuses.byName("Steve Biko Campus")!!
        val sultan = Campuses.byName("ML Sultan Campus")!!
        val city = Campuses.byName("City Campus")!!

        listOf(
            AlertEntity("seed-welcome", "Welcome to SafeCampus", "You'll get campus security alerts here. Add your emergency contacts and turn on notifications so the panic button can reach people fast.", AlertCategory.GENERAL, Severity.INFO, null, null, null, 0, now - 2 * h, null, AlertSource.LOCAL, officerId),
            AlertEntity("seed-drill", "Drill: evacuation practice on Thursday", "Fire evacuation drill at Steve Biko Campus, S-Block, Thursday 10:00. Follow the marshals to the assembly point.", AlertCategory.FIRE, Severity.ADVISORY, biko.name, biko.center.latitude, biko.center.longitude, biko.radiusMeters, now - 20 * h, now + 3 * d, AlertSource.LOCAL, officerId),
            AlertEntity("seed-power", "Load-shedding tonight 18:00–20:30", "Walkways near the library will be dark. Walk in groups, use Safe Walk and keep a torch with you.", AlertCategory.POWER, Severity.ADVISORY, null, null, null, 0, now - 5 * h, now + d, AlertSource.LOCAL, officerId),
            AlertEntity("seed-theft", "Phone snatching reported near the gate", "Two phone snatchings were reported at the ML Sultan Campus main gate this week. Keep phones out of sight when walking to the taxi rank.", AlertCategory.CRIME, Severity.WARNING, sultan.name, sultan.center.latitude, sultan.center.longitude, 600, now - 2 * d, now + 5 * d, AlertSource.LOCAL, officerId),
            AlertEntity("seed-flood", "Heavy rain warning (resolved)", "Flooding on Mansfield Road has cleared. Normal access to City Campus has resumed.", AlertCategory.WEATHER, Severity.WARNING, city.name, city.center.latitude, city.center.longitude, city.radiusMeters, now - 6 * d, now - 5 * d, AlertSource.LOCAL, officerId),
        ).forEach { db.alerts().upsert(it.copy(isRead = it.id != "seed-welcome" && it.id != "seed-power")) }

        data class Ex(val reporter: Long, val cat: IncidentCategory, val sev: Severity, val title: String, val desc: String, val campus: String, val where: String, val status: IncidentStatus, val ago: Long, val anon: Boolean = false)
        val examples = listOf(
            Ex(studentId, IncidentCategory.THEFT, Severity.WARNING, "Laptop stolen in library", "My laptop was stolen from the second floor of the library while I went to the bathroom.", biko.name, "Library, 2nd floor", IncidentStatus.INVESTIGATING, 3 * d),
            Ex(studentId, IncidentCategory.SUSPICIOUS, Severity.ADVISORY, "Man checking car doors", "A man is walking around the parking lot trying car doors.", biko.name, "Parking lot B", IncidentStatus.RESOLVED, 9 * d),
            Ex(student2, IncidentCategory.HARASSMENT, Severity.WARNING, "Followed from res", "A man followed me from the residence and made comments.", sultan.name, "Path to residence", IncidentStatus.ACKNOWLEDGED, 20 * h, anon = true),
            Ex(student2, IncidentCategory.VANDALISM, Severity.INFO, "Broken street lights", "Street lights on the walkway are broken and it's dark at night.", sultan.name, "Walkway behind B-block", IncidentStatus.SUBMITTED, 5 * h),
            Ex(student2, IncidentCategory.MEDICAL, Severity.CRITICAL, "Student collapsed", "A student collapsed in class and is not breathing properly.", city.name, "Room 3.12", IncidentStatus.RESOLVED, 12 * d),
            Ex(studentId, IncidentCategory.SUBSTANCE, Severity.ADVISORY, "Drinking in the lecture hall", "People drinking alcohol in the lecture hall after hours.", biko.name, "Lecture hall 2", IncidentStatus.RESOLVED, 16 * d),
        )
        examples.forEach { e ->
            val c = Campuses.byName(e.campus)!!
            val created = now - e.ago
            val id = db.incidents().insert(
                IncidentEntity(
                    reporterId = e.reporter, anonymous = e.anon, category = e.cat, severity = e.sev, title = e.title,
                    description = e.desc, campus = e.campus, locationDetail = e.where, latitude = c.center.latitude,
                    longitude = c.center.longitude, photoPath = null, status = e.status, aiCategory = e.cat, aiConfidence = 0.82f,
                    assignedOfficerId = if (e.status != IncidentStatus.SUBMITTED) officerId else null,
                    createdAt = created, updatedAt = created + h,
                ),
            )
            db.incidents().insertUpdate(IncidentUpdateEntity(incidentId = id, authorId = e.reporter, status = IncidentStatus.SUBMITTED, note = "Report submitted", createdAt = created))
            if (e.status != IncidentStatus.SUBMITTED) {
                db.incidents().insertUpdate(IncidentUpdateEntity(incidentId = id, authorId = officerId, status = e.status, note = when (e.status) {
                    IncidentStatus.ACKNOWLEDGED -> "We've received your report. An officer will patrol the route tonight."
                    IncidentStatus.INVESTIGATING -> "CCTV footage is being reviewed. We'll update you."
                    else -> "Resolved. Thank you for reporting."
                }, createdAt = created + h))
            }
        }

        db.messages().insert(MessageEntity(threadUserId = studentId, senderId = studentId, body = "Hi, is it safe to walk to the taxi rank after 8pm?", createdAt = now - 26 * h, isRead = true))
        db.messages().insert(MessageEntity(threadUserId = studentId, senderId = officerId, body = "Hi Thandi, rather walk in a group or ask us for an escort from the main gate. Message us here when you're ready.", createdAt = now - 25 * h, isRead = false))
        db.messages().insert(MessageEntity(threadUserId = student2, senderId = student2, body = "Please send an escort to Res B, there are people outside I don't know.", createdAt = now - 40 * 60_000, isRead = false))

        db.contacts().insert(EmergencyContactEntity(userId = studentId, name = "Mom", phone = "0829876543", relationship = "Mother"))
    }
}
