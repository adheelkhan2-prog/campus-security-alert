package com.safecampus.dut.data.repo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import com.safecampus.dut.data.db.AlertDao
import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.AlertSource
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.notify.Notifier
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class AlertRepository(
    private val dao: AlertDao,
    private val notifier: Notifier,
    private val feedUrl: String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val alerts = dao.observeAll()
    fun alert(id: String) = dao.observe(id)
    suspend fun markRead(id: String) = dao.markRead(id)
    suspend fun markAllRead() = dao.markAllRead()

    /** An officer broadcasts an alert: stored, and every signed-in phone that syncs gets a notification. */
    suspend fun broadcast(
        officer: UserEntity,
        title: String,
        message: String,
        category: AlertCategory,
        severity: Severity,
        campus: String?,
        hoursValid: Int,
    ): AlertEntity {
        val c = Campuses.byName(campus)
        val now = clock()
        val alert = AlertEntity(
            id = "local-" + UUID.randomUUID(),
            title = title.trim(),
            message = message.trim(),
            category = category,
            severity = severity,
            campus = c?.name,
            latitude = c?.center?.latitude,
            longitude = c?.center?.longitude,
            radiusMeters = c?.radiusMeters ?: 0,
            createdAt = now,
            expiresAt = if (hoursValid > 0) now + hoursValid * 3_600_000L else null,
            source = AlertSource.LOCAL,
            createdByUserId = officer.id,
        )
        dao.upsert(alert)
        notifier.alert(alert)
        return alert
    }

    suspend fun resolve(id: String) = dao.expire(id, clock())

    /**
     * Downloads the public alert feed and stores alerts it has not seen. Returns the new alerts so the caller
     * can notify the user about the relevant ones.
     */
    suspend fun syncFeed(fetch: suspend (String) -> String = ::download): Result<List<AlertEntity>> = runCatching {
        // The refresh button calls this from the main thread; network access must happen on the IO dispatcher.
        val parsed = AlertFeedParser.parse(withContext(Dispatchers.IO) { fetch(feedUrl) })
        val known = dao.allIds().toSet()
        parsed.filter { it.id !in known }.onEach { dao.insertIfNew(it) }
    }

    companion object {
        fun download(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Cache-Control", "no-cache")
            return try {
                check(conn.responseCode == 200) { "Feed returned HTTP ${conn.responseCode}" }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
