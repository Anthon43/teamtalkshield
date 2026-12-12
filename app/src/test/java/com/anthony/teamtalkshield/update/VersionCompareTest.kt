package com.anthony.teamtalkshield.update

import com.anthony.teamtalkshield.model.ChannelWatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCompareTest {

    @Test
    fun newerVersionIsFound() {
        assertTrue(VersionCompare.isNewer("1.0.5", "1.0.4"))
        assertTrue(VersionCompare.isNewer("v1.1.0", "1.0.9"))
        assertTrue(VersionCompare.isNewer("2.0.0", "1.9.9"))
    }

    @Test
    fun sameVersionIsNotNewer() {
        assertFalse(VersionCompare.isNewer("1.0.4", "1.0.4"))
        assertFalse(VersionCompare.isNewer("v1.0.4", "1.0.4"))
    }

    @Test
    fun olderVersionIsNotNewer() {
        assertFalse(VersionCompare.isNewer("1.0.3", "1.0.4"))
    }

    @Test
    fun extraPartsAreComparedAsZero() {
        assertTrue(VersionCompare.isNewer("1.0.4.1", "1.0.4"))
        assertFalse(VersionCompare.isNewer("1.0", "1.0.0"))
    }

    @Test
    fun tagBecomesVersionName() {
        assertEquals("1.0.5", VersionCompare.versionFromTag("v1.0.5"))
        assertEquals("1.0.5", VersionCompare.versionFromTag("v1.0.5-debug"))
        assertEquals("1.0.5", VersionCompare.versionFromTag("1.0.5"))
    }

    @Test
    fun badVersionsAreIgnored() {
        assertNull(VersionCompare.parts("latest"))
        assertFalse(VersionCompare.isNewer("latest", "1.0.4"))
        assertFalse(VersionCompare.isNewer("1.0.5", ""))
    }

    @Test
    fun watchStateOffWhenDisabled() {
        assertEquals(
            ChannelWatch.State.OFF,
            ChannelWatch.state(enabled = false, connected = true, selfChannelId = 5, watchedChannelId = 5)
        )
        assertEquals(
            ChannelWatch.State.OFF,
            ChannelWatch.state(enabled = true, connected = true, selfChannelId = 5, watchedChannelId = 0)
        )
    }

    @Test
    fun watchStateFollowsTheConnection() {
        assertEquals(
            ChannelWatch.State.NOT_CONNECTED,
            ChannelWatch.state(enabled = true, connected = false, selfChannelId = 0, watchedChannelId = 5)
        )
        assertEquals(
            ChannelWatch.State.WATCHING,
            ChannelWatch.state(enabled = true, connected = true, selfChannelId = 5, watchedChannelId = 5)
        )
        assertEquals(
            ChannelWatch.State.NOT_IN_CHANNEL,
            ChannelWatch.state(enabled = true, connected = true, selfChannelId = 1, watchedChannelId = 5)
        )
    }
}
