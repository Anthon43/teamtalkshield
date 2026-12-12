package com.anthony.teamtalkshield.monitor

import com.anthony.teamtalkshield.data.DeveloperStore
import com.anthony.teamtalkshield.detect.BroadcastTarget
import com.anthony.teamtalkshield.detect.MessageTemplate
import com.anthony.teamtalkshield.protocol.TeamTalkProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sends the login broadcast and the private messages. Developer key only.
 *
 * Every value this reads comes from [ConnectionSession.server] — the one
 * server this session is connected to — never from a shared, app-wide
 * store. That keeps a server's broadcast/PM settings from leaking onto
 * every other monitored server.
 */
class AutoMessenger(
    private val developers: DeveloperStore,
    private val events: EventLogger,
    private val scope: CoroutineScope
) {
    fun scheduleMessages(session: ConnectionSession, userId: Int, joinedChannel: Boolean) {
        if (!developers.state.value.unlocked) return
        val server = session.server
        val broadcastWanted = !joinedChannel && server.broadcastOnLogin && server.broadcastMessage.isNotBlank()
        val pmWanted = if (joinedChannel) server.pmOnJoin else server.pmOnLogin
        if (!broadcastWanted && !pmWanted) return

        scope.launch {
            delay(500L)
            val user = session.users[userId] ?: return@launch
            val connection = session.connection ?: return@launch
            val nickname = session.rawNicknames[userId].orEmpty().ifEmpty { user.nickname }
            val username = session.rawUsernames[userId].orEmpty()
            val now = System.currentTimeMillis()

            if (broadcastWanted) {
                val text = MessageTemplate.fill(
                    server.broadcastMessage,
                    nickname,
                    username,
                    server.label,
                    now
                ).trim()
                if (text.isNotEmpty()) {
                    val wantsChannel = BroadcastTarget.from(server.broadcastTarget) == BroadcastTarget.CHANNEL
                    // This fires right after login (joinedChannel is false), while the
                    // user is still at the server root with no channel yet - user.channelId
                    // is 0 at that point. Sending "chanmsg chanid=0" would either be
                    // rejected by the server or land in the wrong place, so fall back to
                    // a whole-server broadcast until the user has actually joined one.
                    val target = if (wantsChannel && user.channelId > 0) {
                        BroadcastTarget.CHANNEL
                    } else {
                        BroadcastTarget.SERVER
                    }
                    val command = if (target == BroadcastTarget.CHANNEL) {
                        TeamTalkProtocol.build(
                            "chanmsg",
                            listOf("chanid" to user.channelId, "content" to text)
                        )
                    } else {
                        TeamTalkProtocol.build("broadcastmsg", listOf("content" to text))
                    }
                    connection.sendCommand(command)
                    events.broadcastSent(session, userId, nickname, target.label, text)
                }
            }

            if (!pmWanted) return@launch
            val template = if (joinedChannel) server.pmJoinText else server.pmLoginText
            if (template.isBlank()) return@launch
            val key = nickname.trim().lowercase()
            if (!MessageTemplate.shouldSendTo(nickname, server.pmDoNotMessageList)) return@launch
            if (!MessageTemplate.onceAllowed(server.pmOncePerUser, session.messagedNames.contains(key))) {
                return@launch
            }

            val text = MessageTemplate.fill(template, nickname, username, server.label, now).trim()
            if (text.isEmpty()) return@launch
            connection.sendCommand(
                TeamTalkProtocol.build(
                    "usermsg",
                    listOf("userid" to userId, "content" to text)
                )
            )
            session.messagedNames.add(key)
            events.pmSent(session, userId, nickname, user.channelId, text)
        }
    }
}
