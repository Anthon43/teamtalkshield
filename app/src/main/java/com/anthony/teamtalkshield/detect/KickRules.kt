package com.anthony.teamtalkshield.detect

/**
 * The auto-kick rules of one server. Pure data, so it can be tested without Android.
 */
data class KickRuleSet(
    val enabled: Boolean = false,
    val kickEmptyName: Boolean = false,
    val nameWords: List<String> = emptyList(),
    val exactNames: List<String> = emptyList(),
    val doNotTouch: List<String> = emptyList(),
    val oncePerUser: Boolean = true
) {
    val hasAnyRule: Boolean
        get() = kickEmptyName || nameWords.any { it.isNotBlank() } || exactNames.any { it.isNotBlank() }
}

/** One reason to kick, with the words shown in the log. */
data class KickMatch(val rule: String)

object KickRules {

    /**
     * Decides if a nickname must be kicked.
     *
     * Order: kicking off, then "Do not touch", then "kick only once", then the rules.
     * Returns null when the user is kept.
     */
    fun match(
        nickname: String,
        rules: KickRuleSet,
        alreadyKicked: Boolean = false
    ): KickMatch? {
        if (!rules.enabled) return null
        if (!rules.hasAnyRule) return null

        val name = nickname.trim()

        val protected = rules.doNotTouch.any { it.isNotBlank() && it.equals(name, ignoreCase = true) }
        if (protected) return null

        if (alreadyKicked && rules.oncePerUser) return null

        if (rules.kickEmptyName && name.isEmpty()) {
            return KickMatch("No name or nickname")
        }

        val word = rules.nameWords.firstOrNull { it.isNotBlank() && name.contains(it.trim(), ignoreCase = true) }
        if (word != null) {
            return KickMatch("Name contains a word: ${word.trim()}")
        }

        val exact = rules.exactNames.firstOrNull { it.isNotBlank() && it.trim().equals(name, ignoreCase = true) }
        if (exact != null) {
            return KickMatch("Name is exactly: ${exact.trim()}")
        }

        return null
    }

    /** Splits a comma or newline separated list typed into a text field. */
    fun parseList(raw: String): List<String> =
        raw.split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
