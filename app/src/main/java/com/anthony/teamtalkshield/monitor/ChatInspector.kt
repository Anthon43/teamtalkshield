package com.anthony.teamtalkshield.monitor

import com.anthony.teamtalkshield.detect.SpamDetector
import com.anthony.teamtalkshield.protocol.TeamTalkPacket

/**
 * Looks at one incoming chat/broadcast/private-message packet: records it,
 * runs spam and bad-word detection, and raises a keyword alert if one
 * matches. Pure inspection — it never sends anything back to the server.
 */
class ChatInspector(
    private val events: EventLogger
) {
    suspend fun inspect(session: ConnectionSession, packet: TeamTalkPacket, isPrivate: Boolean) {
        val text = packet.str("content")
        if (text.isEmpty()) return

        val senderId = packet.int("srcuserid", packet.int("userid", 0))
        val senderName = session.users[senderId]?.nickname
            ?: packet.str("nickname", if (senderId == 0) "Server" else "User $senderId")
        val channelId = if (isPrivate) 0 else packet.int("chanid", 0)
        val channelName = if (isPrivate) "Private message" else session.channelName(channelId)
        val current = session.currentSettings

        val verdict = if (current.spamEnabled) {
            session.spamDetector.check(senderId, text, System.currentTimeMillis())
        } else {
            SpamDetector.Verdict(false)
        }
        val badWords = if (current.badWordsEnabled) {
            session.badWordFilter.matches(text)
        } else {
            emptyList()
        }
        val flags = buildList {
            if (verdict.isSpam) add("SPAM")
            if (badWords.isNotEmpty()) add("BAD_WORD")
        }

        events.chat(session, isPrivate, senderId, senderName, channelId, channelName, text, flags)

        if (verdict.newIncident) {
            events.spam(session, senderId, senderName, verdict.reason)
        }

        if (badWords.isNotEmpty()) {
            events.badWord(session, senderId, senderName, channelId, channelName, badWords, text)
        }

        if (session.server.alertKeyword && senderId != session.selfId) {
            val keyword = session.server.keywordList.firstOrNull { text.contains(it, ignoreCase = true) }
            if (keyword != null) {
                events.keywordAlert(session, keyword, senderName, channelName, text)
            }
        }
    }
}
