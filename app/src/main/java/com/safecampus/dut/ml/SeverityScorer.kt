package com.safecampus.dut.ml

import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.Severity

/** Rates how urgent a report sounds, from its words and category. Used to sort the officers' queue. */
object SeverityScorer {
    private val critical = setOf(
        "gun", "knife", "stab", "shoot", "shot", "weapon", "bleed", "blood", "unconscious", "breath", "fire",
        "burn", "smoke", "rape", "kill", "dead", "die", "dying", "overdose", "seizure", "kidnap", "hostage",
        "explos", "bomb", "gas", "collaps",
    ).map(TextProcessing::stem).toSet()
    private val warning = setOf(
        "assault", "attack", "punch", "hit", "beat", "fight", "threat", "follow", "stalk", "rob", "mug",
        "injur", "hurt", "harass", "touch", "drunk", "drug", "spark", "chemical", "spike", "break", "snatch", "grab", "steal", "stole",
    ).map(TextProcessing::stem).toSet()
    private val now = setOf("now", "currently", "happening", "urgent", "help", "emergency", "still", "right")

    fun score(text: String, category: IncidentCategory?): Severity {
        val tokens = TextProcessing.tokens(text)
        val raw = text.lowercase().split(Regex("[^a-z]+")).toSet()
        val hasCritical = tokens.any { t -> critical.any { t.startsWith(it) } }
        val hasWarning = tokens.any { t -> warning.any { t.startsWith(it) } }
        val ongoing = raw.any { it in now }
        var level = when {
            hasCritical -> Severity.CRITICAL
            hasWarning -> Severity.WARNING
            category in setOf(IncidentCategory.MEDICAL, IncidentCategory.FIRE, IncidentCategory.ASSAULT) -> Severity.WARNING
            category in setOf(IncidentCategory.VANDALISM, IncidentCategory.OTHER) -> Severity.INFO
            else -> Severity.ADVISORY
        }
        if (ongoing && level < Severity.CRITICAL) level = Severity.entries[level.ordinal + 1]
        return level
    }
}
