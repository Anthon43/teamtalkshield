package com.anthony.teamtalkshield.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KickRulesTest {

    private fun rules(
        enabled: Boolean = true,
        kickEmptyName: Boolean = true,
        nameWords: List<String> = listOf("guest", "bot"),
        exactNames: List<String> = listOf("Spam Bot"),
        doNotTouch: List<String> = listOf("Anthony"),
        oncePerUser: Boolean = true
    ) = KickRuleSet(
        enabled = enabled,
        kickEmptyName = kickEmptyName,
        nameWords = nameWords,
        exactNames = exactNames,
        doNotTouch = doNotTouch,
        oncePerUser = oncePerUser
    )

    @Test
    fun kicksEmptyNickname() {
        val match = KickRules.match("", rules())
        assertEquals("No name or nickname", match?.rule)
    }

    @Test
    fun kicksWhitespaceOnlyNickname() {
        val match = KickRules.match("   ", rules())
        assertEquals("No name or nickname", match?.rule)
    }

    @Test
    fun kicksNicknameThatContainsWord() {
        val match = KickRules.match("someGUESThere", rules())
        assertEquals("Name contains a word: guest", match?.rule)
    }

    @Test
    fun kicksExactNickname() {
        val match = KickRules.match("spam bot", rules(nameWords = emptyList()))
        assertEquals("Name is exactly: Spam Bot", match?.rule)
    }

    @Test
    fun keepsNicknameThatIsNotListed() {
        assertNull(KickRules.match("Anthony", rules()))
        assertNull(KickRules.match("Michael", rules()))
    }

    @Test
    fun doNotTouchWinsOverEveryRule() {
        val match = KickRules.match(
            "Anthony",
            rules(nameWords = listOf("anthony"), exactNames = listOf("ANTHONY"))
        )
        assertNull(match)
    }

    @Test
    fun noKickWhenKickingIsOff() {
        assertNull(KickRules.match("", rules(enabled = false)))
        assertNull(KickRules.match("guest", rules(enabled = false)))
    }

    @Test
    fun sameNicknameIsKickedOnlyOnce() {
        assertNull(KickRules.match("guest", rules(), alreadyKicked = true))
        assertEquals(
            "Name contains a word: guest",
            KickRules.match("guest", rules(oncePerUser = false), alreadyKicked = true)?.rule
        )
    }

    @Test
    fun emptyRuleListMatchesNothing() {
        val match = KickRules.match(
            "guest",
            KickRuleSet(enabled = true, kickEmptyName = false)
        )
        assertNull(match)
    }
}
