package com.safecampus.dut.notify

import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.model.IncidentStatus

/** Everything the app tells the user through system notifications. */
interface Notifier {
    fun alert(alert: AlertEntity)
    fun newIncidentForOfficers(incident: IncidentEntity, reporter: String)
    fun incidentUpdated(incidentId: Long, title: String, status: IncidentStatus, note: String)
    fun panicForOfficers(name: String, campus: String?, panicId: Long)
    fun panicAcknowledged(officer: String)
    fun securityReplied(threadUserId: Long, body: String)
    fun newMessageForOfficers(from: String, body: String, threadUserId: Long)
    fun safeWalkDue(destination: String)
    fun safeWalkEscalated(contacts: Int)

    object None : Notifier {
        override fun alert(alert: AlertEntity) = Unit
        override fun newIncidentForOfficers(incident: IncidentEntity, reporter: String) = Unit
        override fun incidentUpdated(incidentId: Long, title: String, status: IncidentStatus, note: String) = Unit
        override fun panicForOfficers(name: String, campus: String?, panicId: Long) = Unit
        override fun panicAcknowledged(officer: String) = Unit
        override fun securityReplied(threadUserId: Long, body: String) = Unit
        override fun newMessageForOfficers(from: String, body: String, threadUserId: Long) = Unit
        override fun safeWalkDue(destination: String) = Unit
        override fun safeWalkEscalated(contacts: Int) = Unit
    }
}
