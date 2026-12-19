package com.safecampus.dut.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.safecampus.dut.SafeCampusApp
import com.safecampus.dut.data.repo.SafeWalk
import com.safecampus.dut.notify.AppNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Safe Walk: the user says where they're going and how long it should take. When time is up, they are asked
 * whether they're safe; if they don't answer within 2 minutes, an SOS is raised for them.
 */
object SafeWalkScheduler {
    private const val DUE = "safe-walk-due"
    private const val ESCALATE = "safe-walk-escalate"
    const val GRACE_MINUTES = 2L

    suspend fun start(context: Context, destination: String, minutes: Int) {
        val c = (context.applicationContext as SafeCampusApp).container
        val now = System.currentTimeMillis()
        c.settings.startWalk(SafeWalk(destination.trim().ifEmpty { "your destination" }, now, now + minutes * 60_000L))
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(ESCALATE)
        wm.enqueueUniqueWork(DUE, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<SafeWalkDueWorker>().setInitialDelay(minutes.toLong(), TimeUnit.MINUTES).build())
    }

    suspend fun extend(context: Context, minutes: Int) {
        val c = (context.applicationContext as SafeCampusApp).container
        val walk = c.settings.safeWalk.first() ?: return
        val base = maxOf(walk.dueAt, System.currentTimeMillis())
        c.settings.startWalk(walk.copy(dueAt = base + minutes * 60_000L))
        val delay = base + minutes * 60_000L - System.currentTimeMillis()
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(ESCALATE)
        NotificationManagerCompat.from(context).cancel(AppNotifier.ID_SAFE_WALK)
        wm.enqueueUniqueWork(DUE, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<SafeWalkDueWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build())
    }

    suspend fun finish(context: Context) {
        val c = (context.applicationContext as SafeCampusApp).container
        c.settings.endWalk()
        WorkManager.getInstance(context).apply { cancelUniqueWork(DUE); cancelUniqueWork(ESCALATE) }
        NotificationManagerCompat.from(context).cancel(AppNotifier.ID_SAFE_WALK)
    }

    internal fun scheduleEscalation(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            ESCALATE, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SafeWalkEscalateWorker>().setInitialDelay(GRACE_MINUTES, TimeUnit.MINUTES).build(),
        )
    }

    /** Raises the SOS for an unanswered Safe Walk (or when the user taps "Send SOS" on the notification). */
    internal suspend fun escalate(context: Context) {
        val c = (context.applicationContext as SafeCampusApp).container
        val user = c.session.current() ?: return
        if (c.settings.safeWalk.first() == null) return
        if (c.panic.activeFor(user.id).first() != null) { c.settings.endWalk(); return } // an SOS is already open
        val fix = c.location.current(5_000)
        val event = c.panic.trigger(user, fix, c.settings.current().textContactsOnPanic, c.sms)
        c.settings.endWalk()
        c.notifier.safeWalkEscalated(event.contactsNotified)
    }
}

class SafeWalkDueWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as SafeCampusApp).container
        val walk = c.settings.safeWalk.first() ?: return Result.success()
        c.notifier.safeWalkDue(walk.destination)
        SafeWalkScheduler.scheduleEscalation(applicationContext)
        return Result.success()
    }
}

class SafeWalkEscalateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        SafeWalkScheduler.escalate(applicationContext)
        return Result.success()
    }
}

/** Handles the "I'm safe" and "Send SOS" buttons on the Safe Walk notification. */
class SafeWalkActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_SAFE -> SafeWalkScheduler.finish(context)
                    ACTION_SOS -> SafeWalkScheduler.escalate(context)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SAFE = "com.safecampus.dut.SAFE_WALK_SAFE"
        const val ACTION_SOS = "com.safecampus.dut.SAFE_WALK_SOS"
    }
}

/** WorkManager keeps its own schedule across reboots; this just makes sure the feed check is registered. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) AlertFeedWorker.schedule(context)
    }
}
