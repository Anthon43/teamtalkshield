package com.anthony.teamtalkshield.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamTalkProtocolTest {

    @Test
    fun parsesQuotedTextValues() {
        val packet = TeamTalkProtocol.parse(
            "channelmsg chanid=1 srcuserid=7 content=\"Hello there, Anthony\""
        )
        requireNotNull(packet)
        assertEquals("channelmsg", packet.event)
        assertEquals(1, packet.int("chanid"))
        assertEquals(7, packet.int("srcuserid"))
        assertEquals("Hello there, Anthony", packet.str("content"))
    }

    @Test
    fun parsesLoginUserLine() {
        val packet = TeamTalkProtocol.parse(
            "loggedin userid=42 nickname=\"Anthony\" chanid=1 usertype=2 statusmode=0"
        )
        requireNotNull(packet)
        assertEquals("loggedin", packet.event)
        assertEquals(42, packet.int("userid"))
        assertEquals("Anthony", packet.str("nickname"))
        assertTrue(packet.int("usertype") == 2)
    }

    @Test
    fun parsesPrivateMessageWithEmptyContent() {
        val packet = TeamTalkProtocol.parse("usermsg srcuserid=5 destuserid=42 content=\"\"")
        requireNotNull(packet)
        assertEquals("", packet.str("content"))
        assertEquals(5, packet.int("srcuserid"))
    }

    @Test
    fun parsesWelcomeAndUserTimeout() {
        val packet = TeamTalkProtocol.parse("teamtalk version=\"5.11\" usertimeout=300")
        requireNotNull(packet)
        assertEquals("teamtalk", packet.event)
        assertEquals(300, packet.int("usertimeout", 0))
    }

    @Test
    fun parsesErrorLine() {
        val packet = TeamTalkProtocol.parse("error number=2002 message=\"Invalid account\"")
        requireNotNull(packet)
        assertEquals(2002, packet.int("number"))
        assertEquals("Invalid account", packet.str("message"))
    }

    @Test
    fun ignoresBlankLine() {
        assertNull(TeamTalkProtocol.parse("   "))
    }

    @Test
    fun buildsLoginCommandWithQuotes() {
        val line = TeamTalkProtocol.build(
            "login",
            listOf(
                "nickname" to "Anthony",
                "username" to "anthony",
                "password" to "secret word",
                "clientname" to "TeamTalk Shield 1.0",
                "protocol" to "5.9",
                "version" to "1.0",
                "id" to 1
            )
        )
        assertEquals(
            "login nickname=\"Anthony\" username=\"anthony\" password=\"secret word\" " +
                "clientname=\"TeamTalk Shield 1.0\" protocol=\"5.9\" version=\"1.0\" id=1",
            line
        )
    }

    @Test
    fun buildAndParseRoundTrip() {
        val line = TeamTalkProtocol.build(
            "join",
            listOf("chanid" to 1, "password" to "", "id" to 2)
        )
        val packet = TeamTalkProtocol.parse(line)
        requireNotNull(packet)
        assertEquals("join", packet.event)
        assertEquals(1, packet.int("chanid"))
        assertEquals(2, packet.int("id"))
    }
}
