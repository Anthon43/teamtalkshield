package com.anthony.teamtalkshield.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperKeyTest {

    private val storedHash = DeveloperKey.hash("sample-key")

    @Test
    fun hashesAreSha256Hex() {
        assertEquals(64, DeveloperKey.hash("abc").length)
        assertTrue(DeveloperKey.hash("abc").all { it in "0123456789abcdef" })
        // The same key always gives the same hash.
        assertEquals(DeveloperKey.hash("abc"), DeveloperKey.hash(" abc "))
    }

    @Test
    fun unlocksWithTheRightKey() {
        assertTrue(DeveloperKey.isCorrect("sample-key", storedHash))
    }

    @Test
    fun rejectsAWrongKey() {
        assertFalse(DeveloperKey.isCorrect("wrong-key", storedHash))
        assertFalse(DeveloperKey.isCorrect("", storedHash))
    }

    @Test
    fun changesTheKey() {
        val result = DeveloperKey.change("sample-key", "second-key", "second-key", storedHash)
        val newHash = (result as DeveloperKey.ChangeResult.Ok).newHash
        assertTrue(DeveloperKey.isCorrect("second-key", newHash))
        assertFalse(DeveloperKey.isCorrect("sample-key", newHash))
    }

    @Test
    fun changeNeedsTheCurrentKey() {
        val result = DeveloperKey.change("bad-key", "second-key", "second-key", storedHash)
        assertEquals(DeveloperKey.ChangeResult.WrongCurrentKey, result)
    }

    @Test
    fun changeNeedsTheSameNewKeyTwice() {
        val result = DeveloperKey.change("sample-key", "second-key", "other-key", storedHash)
        assertEquals(DeveloperKey.ChangeResult.NewKeysDiffer, result)
    }

    @Test
    fun changeNeedsALongEnoughKey() {
        val result = DeveloperKey.change("sample-key", "abc", "abc", storedHash)
        assertEquals(DeveloperKey.ChangeResult.NewKeyTooShort, result)
    }

    @Test
    fun messageTemplateFillsEveryPlaceholder() {
        val text = MessageTemplate.fill(
            "Hi {nickname} ({username}) on {server} at {time}.",
            "Anna",
            "anna",
            "Home server",
            0L
        )
        assertFalse(text.contains("{"))
        assertTrue(text.contains("Hi Anna (anna) on Home server"))
    }

    @Test
    fun messageTemplateKeepsUnknownText() {
        val text = MessageTemplate.fill("Hello {nickname}", "Bo", "", "S", 0L)
        assertEquals("Hello Bo", text)
    }

    @Test
    fun privateMessageTargetSelection() {
        assertEquals("welcome", MessageTemplate.textFor(MessageKind.LOGIN_PM, "b", "welcome", "join"))
        assertEquals("join", MessageTemplate.textFor(MessageKind.JOIN_PM, "b", "welcome", "join"))
        assertEquals("b", MessageTemplate.textFor(MessageKind.LOGIN_BROADCAST, "b", "welcome", "join"))
        assertNull(MessageTemplate.textFor(MessageKind.JOIN_PM, "b", "welcome", "  "))
    }

    @Test
    fun doNotMessageListWins() {
        assertFalse(MessageTemplate.shouldSendTo("Anthony", listOf("anthony")))
        assertTrue(MessageTemplate.shouldSendTo("Anna", listOf("anthony")))
    }

    @Test
    fun oncePerUserRule() {
        assertFalse(MessageTemplate.onceAllowed(oncePerUser = true, alreadyMessaged = true))
        assertTrue(MessageTemplate.onceAllowed(oncePerUser = true, alreadyMessaged = false))
        assertTrue(MessageTemplate.onceAllowed(oncePerUser = false, alreadyMessaged = true))
    }
}
