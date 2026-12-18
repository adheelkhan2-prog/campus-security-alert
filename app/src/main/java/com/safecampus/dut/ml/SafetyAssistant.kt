package com.safecampus.dut.ml

import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.SafetyGuide
import com.safecampus.dut.data.model.SafetyTips
import kotlin.math.ln
import kotlin.math.sqrt

/** Something the assistant can offer the user to tap, alongside its answer. */
enum class AssistantAction(val label: String) {
    PANIC("Open panic button"),
    CALL_SECURITY("Call Security"),
    REPORT("Report an incident"),
    SAFE_WALK("Start Safe Walk"),
    CHAT("Message Security"),
    CONTACTS("Emergency contacts"),
    MAP("Open map"),
}

data class AssistantReply(
    val text: String,
    val guide: SafetyGuide? = null,
    val actions: List<AssistantAction> = emptyList(),
    val urgent: Boolean = false,
)

/**
 * The offline safety assistant. It detects emergencies first (so a user in danger is sent straight to the
 * panic button), then answers known intents, and otherwise retrieves the best-matching safety guide with
 * TF-IDF cosine similarity.
 */
class SafetyAssistant(private val guides: List<SafetyGuide> = SafetyTips.guides) {
    private val docTokens: List<List<String>> = guides.map { g ->
        TextProcessing.tokens(g.title + " " + g.summary + " " + g.keywords.joinToString(" ") { "$it $it" } + " " + g.steps.joinToString(" "))
    }
    private val idf: Map<String, Double> = run {
        val df = HashMap<String, Int>()
        docTokens.forEach { doc -> doc.toSet().forEach { df[it] = (df[it] ?: 0) + 1 } }
        df.mapValues { ln((1.0 + guides.size) / (1.0 + it.value)) + 1.0 }
    }
    private val docVectors = docTokens.map(::vector)

    private val emergencyPhrases = listOf(
        "help me", "being attacked", "attacking me", "following me", "has a gun", "has a knife", "i am in danger",
        "im in danger", "i'm in danger", "someone is chasing", "chasing me", "kidnap", "raped", "bleeding", "not breathing",
        "on fire", "shooting", "stabbed", "trapped", "emergency", "sos",
    )

    fun reply(input: String): AssistantReply {
        val text = input.trim()
        val lower = text.lowercase()
        if (text.isEmpty()) return greeting()

        if (emergencyPhrases.any { lower.contains(it) }) {
            val guide = bestGuide(text)
            return AssistantReply(
                text = "This sounds like an emergency. If you are in danger, use the panic button now: it alerts Campus Security with your location and texts your emergency contacts. You can also call Security on ${format(EmergencyNumbers.campusSecurity.number)} or SAPS on 10111.",
                guide = guide,
                actions = listOf(AssistantAction.PANIC, AssistantAction.CALL_SECURITY),
                urgent = true,
            )
        }

        when {
            Regex("\\b(hi|hello|hey|howzit|sawubona|good (morning|afternoon|evening))\\b").containsMatchIn(lower) && text.length < 25 -> return greeting()
            Regex("\\b(thank|thanks|cool|ok|okay)\\b").containsMatchIn(lower) && text.length < 20 ->
                return AssistantReply("You're welcome. Stay safe! Ask me anything else about safety on campus.")
            lower.contains("number") || lower.contains("call") || lower.contains("contact security") || lower.contains("phone security") ->
                return AssistantReply(
                    "Campus Security (24h): ${format(EmergencyNumbers.campusSecurity.number)}\nPietermaritzburg campuses: ${format(EmergencyNumbers.midlandsSecurity.number)}\nSAPS: 10111\nAmbulance & fire: 10177\nFrom any cell phone: 112\nGBV Command Centre: 0800 428 428",
                    actions = listOf(AssistantAction.CALL_SECURITY, AssistantAction.CHAT),
                )
            lower.contains("report") ->
                return AssistantReply(
                    "Tap Report to send Security a report. Describe what happened and I will suggest the category for you. You can add a photo, your location, and report anonymously.",
                    actions = listOf(AssistantAction.REPORT),
                )
            lower.contains("escort") || lower.contains("walk") && (lower.contains("alone") || lower.contains("night") || lower.contains("home")) ->
                return AssistantReply(
                    "Start a Safe Walk: tell the app where you are going and how long it should take. If you don't check in on time, it asks if you're OK and then alerts your emergency contacts. You can also ask Security for an escort in the chat.",
                    guide = SafetyTips.byId("night"),
                    actions = listOf(AssistantAction.SAFE_WALK, AssistantAction.CHAT),
                )
            lower.contains("panic") || lower.contains("sos") ->
                return AssistantReply(
                    "Hold the red SOS button on the Home screen for a moment. After a 3-second countdown (you can cancel) it alerts Security with your GPS location, texts your emergency contacts, and can sound a siren and flash your torch.",
                    actions = listOf(AssistantAction.PANIC, AssistantAction.CONTACTS),
                )
        }

        val guide = bestGuide(text)
        return if (guide != null) {
            AssistantReply(
                text = "Here's what to do — ${guide.title.lowercase()}:\n" + guide.steps.take(4).joinToString("\n") { "• $it" },
                guide = guide,
                actions = actionsFor(guide),
            )
        } else {
            AssistantReply(
                "I'm not sure about that one. I can help with lockdowns, fire, medical emergencies, theft, harassment, protests, floods, power outages and walking safely at night. For anything urgent, message or call Security.",
                actions = listOf(AssistantAction.CHAT, AssistantAction.CALL_SECURITY),
            )
        }
    }

    fun bestGuide(text: String): SafetyGuide? {
        val q = vector(TextProcessing.tokens(text))
        if (q.isEmpty()) return null
        val scored = docVectors.mapIndexed { i, d -> i to cosine(q, d) }.maxBy { it.second }
        return if (scored.second >= 0.08) guides[scored.first] else null
    }

    private fun actionsFor(guide: SafetyGuide): List<AssistantAction> = when (guide.id) {
        "lockdown", "medical", "fire" -> listOf(AssistantAction.CALL_SECURITY, AssistantAction.PANIC)
        "night" -> listOf(AssistantAction.SAFE_WALK, AssistantAction.CHAT)
        "theft", "gbv" -> listOf(AssistantAction.REPORT, AssistantAction.CHAT)
        else -> listOf(AssistantAction.CHAT)
    }

    private fun greeting() = AssistantReply(
        "Hi! I'm the SafeCampus assistant. Ask me what to do in an emergency, e.g. \"what do I do in a lockdown?\", \"someone stole my laptop\" or \"I'm walking home late\".",
    )

    private fun vector(tokens: List<String>): Map<String, Double> {
        if (tokens.isEmpty()) return emptyMap()
        val tf = tokens.groupingBy { it }.eachCount()
        val v = tf.mapValues { (t, c) -> c.toDouble() * (idf[t] ?: 0.0) }.filterValues { it > 0 }
        val norm = sqrt(v.values.sumOf { it * it })
        return if (norm == 0.0) emptyMap() else v.mapValues { it.value / norm }
    }

    private fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double =
        a.entries.sumOf { (k, x) -> x * (b[k] ?: 0.0) }

    private fun format(n: String) = if (n.length == 10) "${n.take(3)} ${n.substring(3, 6)} ${n.drop(6)}" else n
}
