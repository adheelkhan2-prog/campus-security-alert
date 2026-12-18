package com.safecampus.dut.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.safecampus.dut.MainActivity
import com.safecampus.dut.R
import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.work.SafeWalkActionReceiver

class AppNotifier(private val context: Context) : Notifier {
    companion object {
        const val CH_CRITICAL = "critical_alerts"
        const val CH_ALERTS = "campus_alerts"
        const val CH_SOS = "sos"
        const val CH_UPDATES = "updates"
        const val CH_WALK = "safe_walk"
        const val EXTRA_ROUTE = "route"
        const val ID_SAFE_WALK = 4001
    }

    fun createChannels() {
        val nm = context.getSystemService(NotificationManager::class.java)
        val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_CRITICAL, "Critical campus alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Lockdowns, evacuations and other emergencies"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 600, 200, 600, 200, 600)
                    setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm)
                },
                NotificationChannel(CH_ALERTS, "Campus alerts", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Warnings and advisories" },
                NotificationChannel(CH_SOS, "SOS requests (officers)", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Panic button alerts sent to security officers"
                    enableVibration(true)
                    setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm)
                },
                NotificationChannel(CH_UPDATES, "Reports and messages", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Updates to your reports and replies from Security" },
                NotificationChannel(CH_WALK, "Safe Walk", NotificationManager.IMPORTANCE_HIGH).apply { description = "Check-ins during a Safe Walk" },
            ),
        )
    }

    private fun canPost(): Boolean =
        android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun open(route: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE, route)
        }
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun post(id: Int, channel: String, title: String, text: String, route: String, priority: Int = NotificationCompat.PRIORITY_DEFAULT, build: NotificationCompat.Builder.() -> Unit = {}) {
        if (!canPost()) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFE5383B.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(open(route, id))
            .apply(build)
            .build()
        @Suppress("MissingPermission")
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }

    override fun alert(alert: AlertEntity) {
        val critical = alert.severity == Severity.CRITICAL
        post(
            alert.id.hashCode(), if (critical) CH_CRITICAL else CH_ALERTS,
            "${alert.severity.label.uppercase()}: ${alert.title}", alert.message, "alert/${alert.id}",
            if (critical) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT,
        ) { setCategory(NotificationCompat.CATEGORY_ALARM) }
    }

    override fun newIncidentForOfficers(incident: IncidentEntity, reporter: String) =
        post(5000 + incident.id.toInt(), CH_UPDATES, "New report: ${incident.title}", "${incident.severity.label} · ${incident.campus} · from $reporter", "incident/${incident.id}")

    override fun incidentUpdated(incidentId: Long, title: String, status: IncidentStatus, note: String) =
        post(6000 + incidentId.toInt(), CH_UPDATES, "Report #$incidentId is ${status.label.lowercase()}", "$title — $note", "incident/$incidentId")

    override fun panicForOfficers(name: String, campus: String?, panicId: Long) =
        post(7000 + panicId.toInt(), CH_SOS, "SOS from $name", "Panic button pressed${campus?.let { " at $it" } ?: ""}. Open to respond.", "console", NotificationCompat.PRIORITY_MAX) {
            setCategory(NotificationCompat.CATEGORY_ALARM)
        }

    override fun panicAcknowledged(officer: String) =
        post(7999, CH_SOS, "Help is on the way", "$officer is responding to your SOS.", "panic", NotificationCompat.PRIORITY_HIGH)

    override fun securityReplied(threadUserId: Long, body: String) =
        post(8000 + threadUserId.toInt(), CH_UPDATES, "Campus Security replied", body, "chat")

    override fun newMessageForOfficers(from: String, body: String, threadUserId: Long) =
        post(9000 + threadUserId.toInt(), CH_UPDATES, "Message from $from", body, "chat/$threadUserId")

    override fun safeWalkDue(destination: String) {
        fun action(action: String, code: Int) = PendingIntent.getBroadcast(
            context, code, Intent(context, SafeWalkActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        post(ID_SAFE_WALK, CH_WALK, "Did you get to $destination safely?", "Tap \"I'm safe\" or your emergency contacts will be alerted in 2 minutes.", "safewalk", NotificationCompat.PRIORITY_MAX) {
            setOngoing(true)
            addAction(0, "I'm safe", action(SafeWalkActionReceiver.ACTION_SAFE, 1))
            addAction(0, "Send SOS", action(SafeWalkActionReceiver.ACTION_SOS, 2))
        }
    }

    override fun safeWalkEscalated(contacts: Int) =
        post(ID_SAFE_WALK, CH_WALK, "Safe Walk: no check-in", "We alerted Campus Security${if (contacts > 0) " and texted $contacts contact(s)" else ""}.", "panic", NotificationCompat.PRIORITY_MAX)
}
