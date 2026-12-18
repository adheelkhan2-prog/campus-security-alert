package com.safecampus.dut

import android.content.Context
import com.safecampus.dut.data.db.SafeCampusDatabase
import com.safecampus.dut.data.repo.AlertRepository
import com.safecampus.dut.data.repo.AuthRepository
import com.safecampus.dut.data.repo.ChatRepository
import com.safecampus.dut.data.repo.ContactRepository
import com.safecampus.dut.data.repo.IncidentRepository
import com.safecampus.dut.data.repo.PanicRepository
import com.safecampus.dut.data.repo.SettingsStore
import com.safecampus.dut.location.LocationProvider
import com.safecampus.dut.ml.IncidentClassifier
import com.safecampus.dut.ml.SafetyAssistant
import com.safecampus.dut.notify.AppNotifier
import com.safecampus.dut.panic.PhoneSmsSender
import com.safecampus.dut.panic.SessionManager

/** Creates the app's single instances of the database, repositories and services (manual dependency injection). */
class AppContainer(context: Context, val db: SafeCampusDatabase = SafeCampusDatabase.build(context)) {
    val app: Context = context.applicationContext
    val settings = SettingsStore(app)
    val notifier = AppNotifier(app)
    val location = LocationProvider(app)
    val classifier by lazy { IncidentClassifier() }
    val assistant by lazy { SafetyAssistant() }
    val sms = PhoneSmsSender(app)

    val auth = AuthRepository(db.users(), BuildConfig.OFFICER_ACCESS_CODE)
    val alerts = AlertRepository(db.alerts(), notifier, BuildConfig.ALERT_FEED_URL)
    val incidents by lazy { IncidentRepository(db.incidents(), notifier, classifier) }
    val chat = ChatRepository(db.messages(), notifier)
    val contacts = ContactRepository(db.contacts())
    val panic = PanicRepository(db.panic(), db.incidents(), db.contacts(), notifier)
    val session = SessionManager(db.users(), settings)
}
