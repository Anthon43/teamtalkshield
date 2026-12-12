package com.anthony.teamtalkshield.detect

/**
 * Finds bad words in chat text. A word only matches on word boundaries, so
 * "idiot" does not match inside "idiotic".
 */
class BadWordFilter(words: List<String>) {

    private val patterns: List<Pair<String, Regex>> = words
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .map { word ->
            word to Regex("(?iu)(?<!\\p{L})" + Regex.escape(word) + "(?!\\p{L})")
        }

    val words: List<String> get() = patterns.map { it.first }

    fun matches(text: String): List<String> {
        if (text.isBlank() || patterns.isEmpty()) return emptyList()
        return patterns.filter { (_, regex) -> regex.containsMatchIn(text) }
            .map { it.first }
    }

    companion object {
        /** Splits a text list into words, ignoring blank lines and # comments. */
        fun parseList(text: String): List<String> =
            text.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .distinct()
                .toList()
    }
}
