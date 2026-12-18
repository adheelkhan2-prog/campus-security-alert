package com.safecampus.dut.ml

import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.Severity

/** Suggests a category and severity for an alert an officer is writing, from its words. */
object AlertCategorizer {
    private val words = mapOf(
        AlertCategory.LOCKDOWN to listOf("lockdown", "shooter", "gun", "armed", "hostage", "shelter", "lock"),
        AlertCategory.FIRE to listOf("fire", "smoke", "evacuat", "gas", "leak", "chemical", "burn", "alarm"),
        AlertCategory.MEDICAL to listOf("medical", "ambulance", "injur", "outbreak", "virus", "covid", "health"),
        AlertCategory.CRIME to listOf("robbery", "rob", "theft", "steal", "mug", "snatch", "suspect", "attack", "crime", "hijack"),
        AlertCategory.PROTEST to listOf("protest", "march", "strike", "shutdown", "unrest", "teargas", "crowd"),
        AlertCategory.WEATHER to listOf("flood", "rain", "storm", "wind", "weather", "lightning", "hail"),
        AlertCategory.POWER to listOf("power", "loadshedding", "load-shedding", "outage", "electric", "water"),
    )
    private val critical = listOf("lockdown", "shooter", "gun", "armed", "evacuate", "evacuation", "fire", "hostage", "immediately", "now")
    private val warning = listOf("avoid", "warning", "suspect", "robbery", "protest", "flood", "caution", "attack")

    fun categorize(text: String): AlertCategory? {
        val t = text.lowercase()
        return words.mapValues { (_, ws) -> ws.count { t.contains(it) } }.filterValues { it > 0 }.maxByOrNull { it.value }?.key
    }

    fun severity(text: String): Severity {
        val t = text.lowercase()
        return when {
            critical.any { t.contains(it) } -> Severity.CRITICAL
            warning.any { t.contains(it) } -> Severity.WARNING
            t.contains("drill") || t.contains("reminder") || t.contains("resolved") || t.contains("all clear") -> Severity.INFO
            else -> Severity.ADVISORY
        }
    }
}
