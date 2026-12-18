package com.safecampus.dut.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.safecampus.dut.SafeCampusApp
import com.safecampus.dut.data.repo.AlertRelevance
import com.safecampus.dut.util.LatLng
import java.util.concurrent.TimeUnit

/**
 * Checks the public campus alert feed every 15 minutes (the shortest interval Android allows) and notifies
 * the user about new alerts that concern them. Runs even when the app is closed.
 */
class AlertFeedWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as SafeCampusApp).container
        val settings = c.settings.current()
        if (!settings.feedSync) return Result.success()
        return syncAndNotify(c).fold({ Result.success() }, { if (runAttemptCount < 3) Result.retry() else Result.failure() })
    }

    companion object {
        private const val NAME = "alert-feed"

        suspend fun syncAndNotify(c: com.safecampus.dut.AppContainer): kotlin.Result<Int> {
            val settings = c.settings.current()
            val user = c.session.current()
            return c.alerts.syncFeed().map { fresh ->
                c.settings.setLastSync(System.currentTimeMillis())
                val here = c.location.lastKnown()?.let { LatLng(it.latitude, it.longitude) }
                    ?: c.settings.lastLocation()?.let { LatLng(it.first, it.second) }
                val now = System.currentTimeMillis()
                fresh.filter { AlertRelevance.isActive(it, now) && AlertRelevance.isRelevant(it, here, user?.campus, settings.alertRadiusKm) }
                    .forEach { c.notifier.alert(it) }
                fresh.size
            }
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AlertFeedWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
