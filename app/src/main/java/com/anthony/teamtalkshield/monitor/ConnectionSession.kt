package com.anthony.teamtalkshield.monitor

import com.anthony.teamtalkshield.data.AppSettings
import com.anthony.teamtalkshield.data.ServerEntity
import com.anthony.teamtalkshield.detect.BadWordFilter
import com.anthony.teamtalkshield.detect.SpamDetector
import com.anthony.teamtalkshield.model.ChannelWatch
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.model.LiveUser
import com.anthony.teamtalkshield.model.ServerLiveState
import com.anthony.teamtalkshield.protocol.TeamTalkConnection
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * All the live, in-memory state for one monitored server: connected users,
 * channel names, the open connection, and the detectors tuned to the
 * current settings. MonitorEngine owns one of these per server and hands
 * it to EventLogger / ChatInspector / KickEnforcer / AutoMessenger instead
 * of each of them keeping their own copies.
 *
 * This class holds state only. It does not talk to the network, the
 * database, or notifications — that stays in the classes that use it.
 */
class ConnectionSession(
    var server: ServerEntity,
    initialSettings: AppSettings
) {
    val users = LinkedHashMap<Int, LiveUser>()
    val channels = LinkedHashMap<Int, String>()
    val rawNicknames = ConcurrentHashMap<Int, String>()
    val rawUsernames = ConcurrentHashMap<Int, String>()
    val messagedNames: MutableSet<String> = ConcurrentHashMap.newKeySet()
    val kickedNames: MutableSet<String> = ConcurrentHashMap.newKeySet()
    val pendingKicks = ConcurrentHashMap<Int, PendingKick>()
    val nextKickId = AtomicInteger(100)

    @Volatile
    var connection: TeamTalkConnection? = null
    var selfId: Int = 0
    var joinedChannelId: Int = 0
    var wasOnline: Boolean = false
    var loginPhase: Boolean = true
    var connectedSince: Long? = null
    var status: LinkState = LinkState.DISCONNECTED
    var detail: String = "Not connected"

    @Volatile
    var currentSettings: AppSettings = initialSettings

    @Volatile
    var spamDetector: SpamDetector = SpamDetector(
        currentSettings.messagesPerMinute,
        currentSettings.repeatCount
    )

    @Volatile
    var badWordFilter: BadWordFilter = BadWordFilter(currentSettings.badWords)

    /** Called by MonitorEngine whenever a new state snapshot should be published. */
    var onPublish: ((ServerLiveState) -> Unit)? = null

    init {
        channels[1] = "Root"
    }

    data class PendingKick(
        val commandId: Int,
        val userId: Int,
        val nickname: String,
        val rule: String
    )

    fun applySettings(next: AppSettings) {
        if (next == currentSettings) return
        currentSettings = next
        spamDetector = SpamDetector(next.messagesPerMinute, next.repeatCount)
        badWordFilter = BadWordFilter(next.badWords)
    }

    fun channelName(channelId: Int): String = when {
        channelId == 0 -> "No channel"
        channelId == 1 -> channels[1] ?: "Root"
        else -> channels[channelId] ?: "Channel $channelId"
    }

    fun setStatus(state: LinkState, text: String) {
        if (status == state && detail == text) return
        status = state
        detail = text
        if (state == LinkState.DISCONNECTED) {
            connectedSince = null
            wasOnline = false
            loginPhase = true
        }
        publish()
    }

    fun publish() {
        val selfChannel = users[selfId]?.channelId ?: 0
        val watch = ChannelWatch.state(
            enabled = server.watchChannel,
            connected = status == LinkState.CONNECTED,
            selfChannelId = selfChannel,
            watchedChannelId = server.watchedChannelId
        )
        val state = ServerLiveState(
            serverId = server.id,
            status = status,
            detail = detail,
            users = users.values.sortedBy { it.nickname.lowercase() },
            channelNames = channels.toMap(),
            selfUserId = selfId,
            connectedSince = connectedSince,
            watchedChannelId = if (server.watchChannel) server.watchedChannelId else 0,
            watchState = watch.label
        )
        onPublish?.invoke(state)
    }
}
