package com.safecampus.dut.ml

import com.safecampus.dut.data.model.IncidentCategory
import kotlin.math.exp
import kotlin.math.ln

data class Prediction(val category: IncidentCategory, val confidence: Float, val ranked: List<Pair<IncidentCategory, Float>>)

/**
 * A multinomial naive Bayes text classifier, trained on the device from [TrainingData]. It reads what the
 * user types in a report and suggests the category, so reports reach the right responders faster. It
 * runs offline, and nothing the user types leaves the phone.
 */
class IncidentClassifier(
    examples: List<Pair<String, IncidentCategory>> = TrainingData.examples,
    lexicon: Map<IncidentCategory, String> = TrainingData.lexicon,
    /** How many example words one lexicon word is worth. 3 scored best in leave-one-out testing. */
    lexiconWeight: Int = 3,
) {
    private val classes: List<IncidentCategory>
    private val logPrior: Map<IncidentCategory, Double>
    private val wordCounts: Map<IncidentCategory, Map<String, Int>>
    private val totalWords: Map<IncidentCategory, Int>
    private val vocabulary: Set<String>

    init {
        require(examples.isNotEmpty())
        val byClass = examples.groupBy({ it.second }, { TextProcessing.tokens(it.first) })
        classes = byClass.keys.toList()
        logPrior = byClass.mapValues { ln(it.value.size.toDouble() / examples.size) }
        wordCounts = byClass.mapValues { (c, docs) ->
            val counts = docs.flatten().groupingBy { it }.eachCount().toMutableMap()
            TextProcessing.tokens(lexicon[c].orEmpty()).forEach { counts[it] = (counts[it] ?: 0) + lexiconWeight }
            counts
        }
        totalWords = wordCounts.mapValues { it.value.values.sum() }
        vocabulary = wordCounts.values.flatMap { it.keys }.toSet()
    }

    fun predict(text: String): Prediction? {
        val tokens = TextProcessing.tokens(text).filter { it in vocabulary }
        if (tokens.isEmpty()) return null
        val v = vocabulary.size.toDouble()
        val scores = classes.associateWith { c ->
            val counts = wordCounts.getValue(c)
            val total = totalWords.getValue(c)
            logPrior.getValue(c) + tokens.sumOf { t -> ln(((counts[t] ?: 0) + 1.0) / (total + v)) }
        }
        // Softmax over log scores gives probabilities that sum to 1.
        val max = scores.values.max()
        val exps = scores.mapValues { exp(it.value - max) }
        val sum = exps.values.sum()
        val ranked = exps.map { it.key to (it.value / sum).toFloat() }.sortedByDescending { it.second }
        return Prediction(ranked.first().first, ranked.first().second, ranked)
    }
}
