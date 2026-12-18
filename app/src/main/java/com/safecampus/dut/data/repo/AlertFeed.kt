package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.AlertSource
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FeedAlert(
    val id: String,
    val title: String,
    val message: String,
    val category: String = "GENERAL",
    val severity: String = "INFO",
    val campus: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 0,
    /** Epoch milliseconds. */
    val issuedAt: Long,
    val expiresAt: Long? = null,
)

@Serializable
data class Feed(val alerts: List<FeedAlert> = emptyList())

/** Parses the public campus alert feed (feed/alerts.json in the repository). Bad entries are skipped. */
object AlertFeedParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(text: String): List<AlertEntity> {
        val feed = runCatching { json.decodeFromString(Feed.serializer(), text) }.getOrElse { return emptyList() }
        return feed.alerts.mapNotNull { a ->
            if (a.id.isBlank() || a.title.isBlank()) return@mapNotNull null
            val campus = Campuses.byName(a.campus)
            AlertEntity(
                id = "feed-${a.id}",
                title = a.title.trim(),
                message = a.message.trim(),
                category = enumOr(a.category, AlertCategory.GENERAL),
                severity = enumOr(a.severity, Severity.INFO),
                campus = campus?.name,
                latitude = a.latitude ?: campus?.center?.latitude,
                longitude = a.longitude ?: campus?.center?.longitude,
                radiusMeters = if (a.radiusMeters > 0) a.radiusMeters else campus?.radiusMeters ?: 0,
                createdAt = a.issuedAt,
                expiresAt = a.expiresAt,
                source = AlertSource.FEED,
                createdByUserId = null,
            )
        }
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E =
        runCatching { enumValueOf<E>(name.trim().uppercase()) }.getOrDefault(fallback)
}

/** Works out whether an alert concerns the user, from where they are and their home campus. */
object AlertRelevance {
    fun isActive(alert: AlertEntity, now: Long): Boolean = alert.expiresAt == null || alert.expiresAt > now

    /** Distance from the user to the alert's area edge in metres (0 when inside), or null if unknown. */
    fun distanceTo(alert: AlertEntity, user: LatLng?): Double? {
        if (user == null || alert.latitude == null || alert.longitude == null) return null
        val d = Geo.distanceMeters(user, LatLng(alert.latitude, alert.longitude))
        return (d - alert.radiusMeters).coerceAtLeast(0.0)
    }

    /**
     * An alert is relevant when it covers every campus, is for the user's home campus, or its area is within
     * [radiusKm] of where the user is. A radius of 0 means every alert is relevant.
     */
    fun isRelevant(alert: AlertEntity, user: LatLng?, homeCampus: String?, radiusKm: Int): Boolean {
        if (radiusKm <= 0) return true
        if (alert.campus == null && alert.latitude == null) return true
        if (homeCampus != null && alert.campus == homeCampus) return true
        val d = distanceTo(alert, user) ?: return alert.severity == Severity.CRITICAL
        return d <= radiusKm * 1000.0
    }
}
