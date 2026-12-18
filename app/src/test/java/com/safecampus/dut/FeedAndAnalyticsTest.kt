package com.safecampus.dut

import com.safecampus.dut.analytics.IncidentAnalytics
import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.AlertSource
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.AlertFeedParser
import com.safecampus.dut.data.repo.AlertRelevance
import com.safecampus.dut.util.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.TimeZone

class AlertFeedParserTest {
    @Test fun `parses alerts and fills in campus coordinates`() {
        val json = """{"alerts":[
            {"id":"a1","title":"Lockdown","message":"Stay inside","category":"lockdown","severity":"CRITICAL","campus":"Ritson Campus","issuedAt":1000},
            {"id":"a2","title":"Rain","message":"Floods","category":"NOT_A_CATEGORY","severity":"warning","issuedAt":2000,"unknownField":true},
            {"id":"","title":"bad","message":"","issuedAt":1}
        ]}"""
        val alerts = AlertFeedParser.parse(json)
        assertEquals(2, alerts.size)
        val a = alerts[0]
        assertEquals("feed-a1", a.id)
        assertEquals(AlertCategory.LOCKDOWN, a.category)
        assertEquals(Severity.CRITICAL, a.severity)
        assertEquals(Campuses.byName("Ritson Campus")!!.center.latitude, a.latitude!!, 1e-9)
        assertEquals(AlertCategory.GENERAL, alerts[1].category)
        assertEquals(Severity.WARNING, alerts[1].severity)
        assertNull(alerts[1].campus)
    }

    @Test fun `bad json gives no alerts instead of crashing`() {
        assertTrue(AlertFeedParser.parse("<html>oops</html>").isEmpty())
    }

    @Test fun `the published feed file is valid`() {
        val file = listOf(File("../feed/alerts.json"), File("feed/alerts.json")).first { it.exists() }
        assertTrue(AlertFeedParser.parse(file.readText()).isNotEmpty())
    }
}

class AlertRelevanceTest {
    private val biko = Campuses.byName("Steve Biko Campus")!!
    private fun alert(campus: String?, lat: Double?, lng: Double?, radius: Int = 300, severity: Severity = Severity.WARNING, expires: Long? = null) =
        AlertEntity("x", "t", "m", AlertCategory.CRIME, severity, campus, lat, lng, radius, 0, expires, AlertSource.FEED, null)

    @Test fun `campus-wide alerts concern everyone`() {
        assertTrue(AlertRelevance.isRelevant(alert(null, null, null), null, "City Campus", 1))
    }

    @Test fun `home campus alerts always concern the user`() {
        assertTrue(AlertRelevance.isRelevant(alert(biko.name, biko.center.latitude, biko.center.longitude), LatLng(-26.2, 28.0), biko.name, 1))
    }

    @Test fun `distant alerts are filtered by radius`() {
        val pmb = Campuses.byName("Indumiso Campus")!!
        val a = alert(pmb.name, pmb.center.latitude, pmb.center.longitude)
        assertFalse(AlertRelevance.isRelevant(a, biko.center, biko.name, 5))
        assertTrue(AlertRelevance.isRelevant(a, biko.center, biko.name, 100))
        assertTrue("0 km means everything", AlertRelevance.isRelevant(a, biko.center, biko.name, 0))
    }

    @Test fun `distance is to the edge of the alert area`() {
        val a = alert(null, biko.center.latitude, biko.center.longitude, radius = 500)
        assertEquals(0.0, AlertRelevance.distanceTo(a, biko.center)!!, 0.01)
        assertNull(AlertRelevance.distanceTo(a, null))
    }

    @Test fun expiry() {
        assertTrue(AlertRelevance.isActive(alert(null, null, null, expires = null), 100))
        assertFalse(AlertRelevance.isActive(alert(null, null, null, expires = 50), 100))
    }
}

class IncidentAnalyticsTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L
    private val now = 20 * day + 12 * 3_600_000L // day 20, 12:00 UTC

    private fun incident(createdAt: Long, campus: String, cat: IncidentCategory, status: IncidentStatus, updatedAt: Long = createdAt, sev: Severity = Severity.WARNING) =
        IncidentEntity(reporterId = 1, anonymous = false, category = cat, severity = sev, title = "t", description = "d", campus = campus, locationDetail = "", latitude = null, longitude = null, photoPath = null, status = status, aiCategory = null, aiConfidence = null, createdAt = createdAt, updatedAt = updatedAt)

    @Test fun summary() {
        val list = listOf(
            incident(now - 1 * 3_600_000L, "A", IncidentCategory.THEFT, IncidentStatus.SUBMITTED, sev = Severity.CRITICAL),
            incident(now - 2 * day, "A", IncidentCategory.THEFT, IncidentStatus.RESOLVED, updatedAt = now - 2 * day + 2 * 3_600_000L),
            incident(now - 3 * day, "B", IncidentCategory.ASSAULT, IncidentStatus.INVESTIGATING, updatedAt = now - 3 * day + 3_600_000L),
            incident(now - 10 * day, "A", IncidentCategory.FIRE, IncidentStatus.RESOLVED, updatedAt = now - 10 * day + 3 * 3_600_000L),
        )
        val s = IncidentAnalytics.summarize(list, emptyList(), now, utc)
        assertEquals(4, s.total)
        assertEquals(2, s.open)
        assertEquals(1, s.critical)
        assertEquals(0.5f, s.resolvedRate, 0.001f)
        assertEquals(2.0f, s.avgResponseHours!!, 0.001f)
        assertEquals("A", s.hotspot)
        assertEquals(IncidentCategory.THEFT, s.byCategory.first().first)
        assertEquals(3, s.last7Days.sum())
        assertEquals(1, s.last7Days[6]) // today
        assertEquals(1, s.last7Days[4]) // two days ago
        assertEquals(12, s.peakHour)
        assertEquals(200, s.trendPercent) // 3 this week vs 1 last week
    }

    @Test fun `empty data`() {
        val s = IncidentAnalytics.summarize(emptyList(), emptyList(), now, utc)
        assertEquals(0, s.total)
        assertNull(s.avgResponseHours)
        assertNull(s.peakHour)
    }
}
