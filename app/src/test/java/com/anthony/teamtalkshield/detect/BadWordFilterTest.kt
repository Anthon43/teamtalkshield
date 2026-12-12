package com.anthony.teamtalkshield.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BadWordFilterTest {

    @Test
    fun findsWordInsideSentence() {
        val filter = BadWordFilter(listOf("idiot"))
        assertEquals(listOf("idiot"), filter.matches("You are an idiot, really"))
    }

    @Test
    fun ignoresCase() {
        val filter = BadWordFilter(listOf("Stupid"))
        assertEquals(1, filter.matches("STUPID move").size)
    }

    @Test
    fun doesNotMatchInsideAnotherWord() {
        val filter = BadWordFilter(listOf("idiot"))
        assertTrue(filter.matches("That is idiotic").isEmpty())
    }

    @Test
    fun findsSeveralWords() {
        val filter = BadWordFilter(listOf("idiot", "jerk"))
        assertEquals(2, filter.matches("idiot and jerk").size)
    }

    @Test
    fun handlesPhrases() {
        val filter = BadWordFilter(listOf("shut up"))
        assertEquals(1, filter.matches("Please shut up now").size)
    }

    @Test
    fun parsesListAndSkipsComments() {
        val words = BadWordFilter.parseList("# comment\nidiot\n\n  jerk  \n# another\nidiot\n")
        assertEquals(listOf("idiot", "jerk"), words)
    }

    @Test
    fun emptyListMatchesNothing() {
        val filter = BadWordFilter(emptyList())
        assertTrue(filter.matches("anything at all").isEmpty())
    }
}
