package com.anthony.teamtalkshield.monitor

import com.anthony.teamtalkshield.data.AppDatabase
import com.anthony.teamtalkshield.data.EventEntity
import com.anthony.teamtalkshield.data.EventType
import com.anthony.teamtalkshield.notify.NotificationHelper

/**
 * Writes every monitor event to Room, and pairs the ones that need it with
 * a notification. MonitorEngine, ChatInspector, KickEnforcer and
 * AutoMessenger all call this instead of touching db.eventDao() or
 * NotificationHelper directly, so every "what gets logged, what gets
 * alerted" decision lives in one file.
 */
class EventLogger(
    private val db: AppDatabase,
    private val notifications: NotificationHelper
) {
    /** Low-level write. Prefer one of the named methods below when one fits. */
    suspend fun log(
        session: ConnectionSession,
        type: EventType,
        userId: Int = 0,
        nickname: String = "",
        channelId: Int = 0,
        channelName: String = "",
        text: String = "",
        flags: String = ""
    ) {
        db.eventDao().insert(
            EventEntity(
                serverId = session.server.id,
                type = type.name,
                userId = userId,
                nickname = nickname,
                channelId = channelId,
                channelName = channelName,
                text = text,
                flags = flags
            )
        )
    }

    suspend fun serverUp(session: ConnectionSession) {
        val server = session.server
        log(session, EventType.SERVER_UP, text = "${server.label} is online")
        if (server.alertServerDown) {
            notifications.alert(server, "Server online", "${server.label} is back", statusAlert = true)
        }
    }

    suspend fun serverDown(session: ConnectionSession) {
        val server = session.server
        log(session, EventType.SERVER_DOWN, text = "Lost the connection to ${server.label}")
        if (server.alertServerDown) {
            notifications.alert(server, "Server down", "${server.label} is offline", statusAlert = true)
        }
    }

    suspend fun connectError(session: ConnectionSession, detail: String) {
        log(session, EventType.CONNECT_ERROR, text = "Cannot connect to ${session.server.label}: $detail")
    }

    suspend fun serverError(session: ConnectionSession, message: String) {
        log(session, EventType.CONNECT_ERROR, text = message)
    }

    suspend fun userLogin(session: ConnectionSession, userId: Int, nickname: String, channelId: Int) {
        log(
            session, EventType.USER_LOGIN, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "$nickname logged in"
        )
        maybeUserAlert(session, nickname, loggedIn = true)
    }

    suspend fun userLogout(session: ConnectionSession, userId: Int, nickname: String, channelId: Int) {
        log(
            session, EventType.USER_LOGOUT, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "$nickname logged out"
        )
        maybeUserAlert(session, nickname, loggedIn = false)
    }

    suspend fun userJoinedChannel(session: ConnectionSession, userId: Int, nickname: String, channelId: Int) {
        log(
            session, EventType.USER_JOINED_CHANNEL, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "$nickname joined ${session.channelName(channelId)}"
        )
    }

    suspend fun userMovedChannel(session: ConnectionSession, userId: Int, nickname: String, channelId: Int) {
        log(
            session, EventType.CHANNEL_MOVED, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "$nickname moved to ${session.channelName(channelId)}"
        )
    }

    suspend fun userLeftChannel(session: ConnectionSession, userId: Int, nickname: String, channelId: Int) {
        log(
            session, EventType.USER_LEFT_CHANNEL, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "$nickname left ${session.channelName(channelId)}"
        )
    }

    suspend fun joinedWatchedChannel(session: ConnectionSession, channelId: Int) {
        log(
            session, EventType.SYSTEM, channelId = channelId, channelName = session.channelName(channelId),
            text = "Joining the watched channel ${session.channelName(channelId)} on " +
                "${session.server.label}. The microphone stays off."
        )
    }

    suspend fun appInChannel(session: ConnectionSession, channelId: Int) {
        log(
            session, EventType.SYSTEM, channelId = channelId, channelName = session.channelName(channelId),
            text = "The app is in ${session.channelName(channelId)} on ${session.server.label}"
        )
    }

    suspend fun kicked(session: ConnectionSession, userId: Int, nickname: String, rule: String) {
        log(
            session, EventType.KICK, userId = userId, nickname = nickname,
            text = "Kicked $nickname on ${session.server.label}. Rule: $rule"
        )
    }

    suspend fun kickFailed(session: ConnectionSession, userId: Int, nickname: String, reason: String) {
        log(
            session, EventType.KICK_FAILED, userId = userId, nickname = nickname,
            text = "Kick failed for $nickname on ${session.server.label}: $reason"
        )
    }

    suspend fun chat(
        session: ConnectionSession,
        isPrivate: Boolean,
        senderId: Int,
        senderName: String,
        channelId: Int,
        channelName: String,
        text: String,
        flags: List<String>
    ) {
        log(
            session,
            if (isPrivate) EventType.PRIVATE_CHAT else EventType.CHAT,
            userId = senderId, nickname = senderName, channelId = channelId, channelName = channelName,
            text = text, flags = flags.joinToString(",")
        )
    }

    suspend fun spam(session: ConnectionSession, senderId: Int, senderName: String, reasonDetail: String) {
        val reason = "Spam from $senderName: $reasonDetail"
        log(session, EventType.SPAM, userId = senderId, nickname = senderName, text = reason)
        if (session.server.alertSpam) {
            notifications.alert(session.server, "Possible spam", reason, statusAlert = false)
        }
    }

    suspend fun badWord(
        session: ConnectionSession,
        senderId: Int,
        senderName: String,
        channelId: Int,
        channelName: String,
        matches: List<String>,
        text: String
    ) {
        val reason = "Bad word (${matches.joinToString(", ")}) from $senderName"
        log(
            session, EventType.BAD_WORD, userId = senderId, nickname = senderName,
            channelId = channelId, channelName = channelName, text = "$reason: $text"
        )
        if (session.server.alertBadWord) {
            notifications.alert(session.server, "Bad word", reason, statusAlert = false)
        }
    }

    fun keywordAlert(
        session: ConnectionSession,
        keyword: String,
        senderName: String,
        channelName: String,
        text: String
    ) {
        notifications.alert(
            session.server,
            "Keyword: $keyword",
            "$senderName in $channelName: $text",
            statusAlert = false
        )
    }

    suspend fun broadcastSent(
        session: ConnectionSession,
        userId: Int,
        nickname: String,
        targetLabel: String,
        text: String
    ) {
        log(
            session, EventType.BROADCAST, userId = userId, nickname = nickname,
            text = "Broadcast to $targetLabel on ${session.server.label}: $text"
        )
    }

    suspend fun pmSent(session: ConnectionSession, userId: Int, nickname: String, channelId: Int, text: String) {
        log(
            session, EventType.PM_SENT, userId = userId, nickname = nickname,
            channelId = channelId, channelName = session.channelName(channelId),
            text = "Private message to $nickname on ${session.server.label}: $text"
        )
    }

    private fun maybeUserAlert(session: ConnectionSession, nickname: String, loggedIn: Boolean) {
        if (!session.server.alertUserLogin) return
        val watched = session.server.watchedUserList
        if (watched.isEmpty()) return
        if (watched.none { it.equals(nickname, ignoreCase = true) }) return
        notifications.alert(
            session.server,
            if (loggedIn) "User online" else "User offline",
            "$nickname ${if (loggedIn) "logged in to" else "logged out of"} ${session.server.label}",
            statusAlert = false
        )
    }

    suspend fun pruneOlderThan(cutoffMillis: Long) {
        db.eventDao().deleteOlderThan(cutoffMillis)
    }
}
