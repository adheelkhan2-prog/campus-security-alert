package com.safecampus.dut.analytics

import com.safecampus.dut.data.db.IncidentEntity
import com.safecampus.dut.data.db.PanicEventEntity
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import java.util.Calendar
import java.util.TimeZone

data class AnalyticsSummary(
    val total: Int,
    val open: Int,
    val critical: Int,
    val resolvedRate: Float,
    val avgResponseHours: Float?,
    val byCategory: List<Pair<IncidentCategory, Int>>,
    val byCampus: List<Pair<String, Int>>,
    /** Incidents per hour of the day, 0..23. */
    val byHour: IntArray,
    /** Incidents per day for the last 7 days, oldest first. */
    val last7Days: IntArray,
    val sosTotal: Int,
    val sosActive: Int,
    val peakHour: Int?,
    val hotspot: String?,
    val trendPercent: Int?,
)

/** Data analytics over the incident database: what is reported, where, when, and how fast Security responds. */
object IncidentAnalytics {
    private const val DAY = 86_400_000L

    fun summarize(
        incidents: List<IncidentEntity>,
        panics: List<PanicEventEntity>,
        now: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault(),
    ): AnalyticsSummary {
        val cal = Calendar.getInstance(zone)
        val byHour = IntArray(24)
        incidents.forEach { cal.timeInMillis = it.createdAt; byHour[cal.get(Calendar.HOUR_OF_DAY)]++ }

        cal.timeInMillis = now
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val startToday = cal.timeInMillis
        val last7 = IntArray(7)
        incidents.forEach {
            val daysAgo = if (it.createdAt >= startToday) 0 else ((startToday - it.createdAt - 1) / DAY + 1).toInt()
            val idx = 6 - daysAgo
            if (idx in 0..6 && it.createdAt <= now) last7[idx]++
        }
        val thisWeek = incidents.count { now - it.createdAt in 0 until 7 * DAY }
        val lastWeek = incidents.count { now - it.createdAt in 7 * DAY until 14 * DAY }

        // Response time: from report to the first status change away from "submitted".
        val responded = incidents.filter { it.status != IncidentStatus.SUBMITTED && it.updatedAt > it.createdAt }
        val avg = if (responded.isEmpty()) null else responded.map { (it.updatedAt - it.createdAt) / 3_600_000f }.average().toFloat()
        val closed = incidents.count { !it.status.isOpen }
        val byCampus = incidents.groupingBy { it.campus }.eachCount().toList().sortedByDescending { it.second }

        return AnalyticsSummary(
            total = incidents.size,
            open = incidents.count { it.status.isOpen },
            critical = incidents.count { it.severity == Severity.CRITICAL && it.status.isOpen },
            resolvedRate = if (incidents.isEmpty()) 0f else closed.toFloat() / incidents.size,
            avgResponseHours = avg,
            byCategory = incidents.groupingBy { it.category }.eachCount().toList().sortedByDescending { it.second },
            byCampus = byCampus,
            byHour = byHour,
            last7Days = last7,
            sosTotal = panics.size,
            sosActive = panics.count { it.status == com.safecampus.dut.data.model.PanicStatus.ACTIVE },
            peakHour = byHour.indices.maxByOrNull { byHour[it] }?.takeIf { byHour[it] > 0 },
            hotspot = byCampus.firstOrNull()?.first,
            trendPercent = if (lastWeek == 0) null else ((thisWeek - lastWeek) * 100) / lastWeek,
        )
    }
}
