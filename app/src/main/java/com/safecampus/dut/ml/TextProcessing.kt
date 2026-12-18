package com.safecampus.dut.ml

/** Tokeniser shared by the classifier and the assistant: lower-case, strip punctuation, drop stop words, light stemming. */
object TextProcessing {
    private val STOP = setOf(
        "a", "an", "the", "and", "or", "but", "is", "are", "was", "were", "be", "been", "am", "i", "me", "my", "we",
        "our", "you", "your", "he", "she", "it", "they", "them", "his", "her", "their", "this", "that", "these",
        "those", "to", "of", "in", "on", "at", "by", "for", "with", "from", "as", "into", "about", "there", "here",
        "has", "have", "had", "do", "does", "did", "so", "just", "very", "can", "could", "would", "should", "will",
        "near", "next", "some", "someone", "somebody", "what", "when", "where", "who", "how", "which", "please",
        "also", "then", "than", "too", "up", "out", "its", "im", "ive", "dont", "get", "got",
    )

    fun tokens(text: String): List<String> =
        text.lowercase()
            .replace("'", "")
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length > 1 && it !in STOP }
            .map(::stem)

    /** A small suffix stripper; enough to make "stealing", "stole" and "steals" closer together. */
    fun stem(word: String): String {
        var w = word
        for (suffix in listOf("ings", "ing", "edly", "ed", "ies", "es", "s", "ly")) {
            if (w.length > suffix.length + 2 && w.endsWith(suffix)) {
                w = w.dropLast(suffix.length)
                if (suffix == "ies") w += "y"
                break
            }
        }
        return w
    }
}
