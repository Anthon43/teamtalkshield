package com.anthony.teamtalkshield.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamDetectorTest {

    @Test
    fun flagsWhenRateLimitIsReached() {
        val detector = SpamDetector(messagesPerMinute = 3, repeatCount = 100)
        val start = 1_000_000L
        assertFalse(detector.check(1, "one", start).isSpam)
        assertFalse(detector.check(1, "two", start + 1_000).isSpam)
        val verdict = detector.check(1, "three", start + 2_000)
        assertTrue(verdict.isSpam)
        assertTrue(verdict.newIncident)
        assertTrue(verdict.reason.contains("messages in 1 minute"))
    }

    @Test
    fun flagsRepeatedText() {
        val detector = SpamDetector(messagesPerMinute = 100, repeatCount = 3)
        val start = 2_000_000L
        assertFalse(detector.check(5, "buy now", start).isSpam)
        assertFalse(detector.check(5, "buy now", start + 500).isSpam)
        val verdict = detector.check(5, "BUY NOW", start + 900)
        assertTrue(verdict.isSpam)
        assertTrue(verdict.reason.contains("same text"))
    }

    @Test
    fun normalChatIsNotSpam() {
        val detector = SpamDetector(messagesPerMinute = 8, repeatCount = 3)
        val start = 3_000_000L
        for (index in 0 until 5) {
            val verdict = detector.check(9, "message $index", start + index * 600L)
            assertFalse(verdict.isSpam)
        }
    }

    @Test
    fun noSecondIncidentInsideTheSameMinute() {
        val detector = SpamDetector(messagesPerMinute = 3, repeatCount = 100)
        val start = 4_000_000L
        detector.check(2, "a", start)
        detector.check(2, "b", start + 100)
        assertTrue(detector.check(2, "c", start + 200).newIncident)
        val second = detector.check(2, "d", start + 300)
        assertTrue(second.isSpam)
        assertFalse(second.newIncident)
    }

    @Test
    fun countsAreSeparatePerUser() {
        val detector = SpamDetector(messagesPerMinute = 3, repeatCount = 100)
        val start = 5_000_000L
        detector.check(1, "a", start)
        detector.check(2, "b", start + 10)
        detector.check(3, "c", start + 20)
        assertFalse(detector.check(4, "d", start + 30).isSpam)
    }

    @Test
    fun normalizesWhitespaceAndCase() {
        assertEquals("hello world", SpamDetector.normalize("  Hello   World  "))
    }

    @Test
    fun oldMessagesLeaveTheWindow() {
        val detector = SpamDetector(messagesPerMinute = 3, repeatCount = 100)
        val start = 6_000_000L
        detector.check(1, "a", start)
        detector.check(1, "b", start + 1_000)
        detector.check(1, "c", start + 2_000)
        assertTrue(detector.check(1, "d", start + 3_000).isSpam)
        // Two minutes later the earlier messages are outside the window.
        val later = start + 130_000
        assertFalse(detector.check(1, "e", later).isSpam)
    }
}
