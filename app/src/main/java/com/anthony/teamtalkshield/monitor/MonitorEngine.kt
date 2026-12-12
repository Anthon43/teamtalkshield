package com.anthony.teamtalkshield.monitor

import android.content.Context
import com.anthony.teamtalkshield.data.AppDatabase
import com.anthony.teamtalkshield.data.DeveloperStore
import com.anthony.teamtalkshield.data.SecretStore
import com.anthony.teamtalkshield.data.SettingsStore
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.model.LiveUser
import com.anthony.teamtalkshield.model.ServerLiveState
import com.anthony.teamtalkshield.notify.NotificationHelper
import com.anthony.teamtalkshield.protocol.ServerConfig
import com.anthony.teamtalkshield.protocol.TeamTalkConnection
import com.anthony.teamtalkshield.protocol.TeamTalkPacket
import com.anthony.teamtalkshield.protocol.TeamTalkProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns one connection per server and keeps live state in memory. The actual
 * work of logging, detecting spam/bad words, auto-kicking and auto-messaging
 * lives in EventLogger, ChatInspector, KickEnforcer and AutoMessenger — this
 * class only runs the connection loop and routes each packet to the right
 * one of those.
 */
class MonitorEngine(
    private val context: Context,
    private val db: AppDatabase,
    private val secrets: SecretStore,
    private val settings: SettingsStore,
    private val developers: DeveloperStore,
    private val notifications: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val events = EventLogger(db, notifications)
    private val chatInspector = ChatInspector(events)
    private val kicks = KickEnforcer(settings, secrets, events, scope)
    private val messenger = AutoMessenger(developers, events, scope)

    private val _states = MutableStateFlow<Map<Long, ServerLiveState>>(emptyMap())
    val states: StateFlow<Map<Long, ServerLiveState>> = _states.asStateFlow()

    private val sessions = LinkedHashMap<Long, ConnectionSession>()
    private val jobs = HashMap<Long, Job>()
    private val lock = Mutex()
    private val pruning = AtomicBoolean(false)

    private companion object {
        const val JOIN_COMMAND_ID = 2
    }

    init {
        scope.launch {
            settings.state.collect { next ->
                sessions.values.forEach { it.applySettings(next) }
            }
        }
        scope.launch { pruneOldEvents() }
    }

    fun start(serverId: Long) {
        scope.launch { startInternal(serverId) }
    }

    private suspend fun startInternal(serverId: Long) {
        lock.withLock {
            if (jobs[serverId]?.isActive == true) return@withLock
            val server = db.serverDao().get(serverId) ?: return@withLock
            val session = ConnectionSession(server, settings.state.value)
            session.onPublish = { state -> _states.update { it + (server.id to state) } }
            sessions[serverId] = session
            session.publish()
            jobs[serverId] = monitorScope.launch { runSession(session) }
        }
    }

    fun stop(serverId: Long) {
        scope.launch { stopInternal(serverId) }
    }

    private suspend fun stopInternal(serverId: Long) {
        lock.withLock {
            jobs.remove(serverId)?.cancel()
            val session = sessions.remove(serverId)
            session?.let {
                it.users.clear()
                it.setStatus(LinkState.DISCONNECTED, "Not connected")
            }
        }
    }

    fun stopAll() {
        scope.launch {
            lock.withLock {
                jobs.values.forEach { it.cancel() }
                jobs.clear()
                sessions.values.forEach { it.setStatus(LinkState.DISCONNECTED, "Not connected") }
                sessions.clear()
            }
        }
    }

    fun startAll() {
        scope.launch {
            val servers = db.serverDao().getAll().filter { it.autoConnect }
            servers.forEach { start(it.id) }
        }
    }

    fun restart(serverId: Long) {
        scope.launch {
            stopInternal(serverId)
            delay(250)
            startInternal(serverId)
        }
    }

    fun isRunning(serverId: Long): Boolean = jobs[serverId]?.isActive == true

    private suspend fun runSession(session: ConnectionSession) {
        var backoff = 5_000L
        while (currentCoroutineContext().isActive) {
            val server = db.serverDao().get(session.server.id) ?: break
            session.server = server
            val adminLogin = server.useAdminLogin &&
                server.adminUsername.isNotBlank() &&
                secrets.adminPassword(server.id).isNotBlank()
            val config = ServerConfig(
                host = server.host,
                tcpPort = server.tcpPort,
                encrypted = server.encrypted,
                nickname = server.nickname,
                username = if (adminLogin) server.adminUsername else server.username,
                password = if (adminLogin) secrets.adminPassword(server.id) else secrets.password(server.id)
            )

            session.setStatus(LinkState.CONNECTING, "Connecting to ${server.host}:${server.tcpPort}")
            try {
                val connection = TeamTalkConnection(config)
                session.connection = connection
                connection.messages().collect { message ->
                    when (message) {
                        is TeamTalkConnection.Message.Status -> onStatus(session, message)
                        is TeamTalkConnection.Message.Packet -> onPacket(session, message.packet)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onStatus(
                    session,
                    TeamTalkConnection.Message.Status(LinkState.ERROR, error.message ?: "Connection error")
                )
            }

            if (session.wasOnline) {
                events.serverDown(session)
                session.wasOnline = false
            }
            session.setStatus(LinkState.ERROR, session.detail)
            delay(backoff)
            backoff = (backoff * 2).coerceAtMost(60_000L)
            if (currentCoroutineContext().isActive) {
                session.setStatus(LinkState.CONNECTING, "Reconnecting to ${server.host}")
            }
        }
    }

    private suspend fun onStatus(session: ConnectionSession, status: TeamTalkConnection.Message.Status) {
        when (status.state) {
            LinkState.CONNECTED -> {
                if (!session.wasOnline) {
                    session.wasOnline = true
                    session.connectedSince = System.currentTimeMillis()
                    events.serverUp(session)
                }
                session.setStatus(LinkState.CONNECTED, status.detail)
            }

            LinkState.ERROR -> {
                session.setStatus(LinkState.ERROR, status.detail)
                if (!session.wasOnline) {
                    events.connectError(session, status.detail)
                }
            }

            else -> session.setStatus(status.state, status.detail)
        }
    }

    private suspend fun onPacket(session: ConnectionSession, packet: TeamTalkPacket) {
        when (packet.event) {
            "accepted" -> {
                session.selfId = packet.int("userid", session.selfId)
                session.publish()
            }

            "loggedin" -> {
                val userId = packet.int("userid")
                if (userId == 0 || userId == session.selfId) return
                val rawNickname = packet.str("nickname", "")
                session.rawNicknames[userId] = rawNickname
                session.rawUsernames[userId] = packet.str("username", "")
                val nickname = rawNickname.ifEmpty { "User $userId" }
                val channelId = packet.int("chanid")
                val isAdmin = packet.int("usertype") == 2
                val isNew = session.users[userId] == null
                session.users[userId] = LiveUser(userId, nickname, channelId, isAdmin, packet.int("statusmode"))
                if (isNew && !session.loginPhase) {
                    events.userLogin(session, userId, nickname, channelId)
                    kicks.scheduleCheck(session, userId)
                    messenger.scheduleMessages(session, userId, joinedChannel = false)
                }
                session.publish()
            }

            "loggedout" -> {
                val userId = packet.int("userid")
                val user = session.users.remove(userId)
                if (user != null && !session.loginPhase) {
                    events.userLogout(session, userId, user.nickname, user.channelId)
                }
                session.publish()
            }

            "adduser" -> {
                val userId = packet.int("userid")
                val channelId = packet.int("chanid")
                val existing = session.users[userId]
                if (existing == null) {
                    val nickname = packet.str("nickname", "User $userId")
                    session.users[userId] = LiveUser(userId, nickname, channelId, false)
                } else {
                    val oldChannel = existing.channelId
                    session.users[userId] = existing.copy(channelId = channelId)
                    if (!session.loginPhase && oldChannel != channelId) {
                        if (oldChannel == 0) messenger.scheduleMessages(session, userId, joinedChannel = true)
                        if (oldChannel != 0) {
                            events.userMovedChannel(session, userId, existing.nickname, channelId)
                        } else {
                            events.userJoinedChannel(session, userId, existing.nickname, channelId)
                        }
                    }
                }
                session.publish()
            }

            "removeuser" -> {
                val userId = packet.int("userid")
                val existing = session.users[userId]
                if (existing != null) {
                    session.users[userId] = existing.copy(channelId = 0)
                    if (!session.loginPhase && existing.channelId != 0) {
                        events.userLeftChannel(session, userId, existing.nickname, existing.channelId)
                    }
                }
                session.publish()
            }

            "updateuser" -> {
                val userId = packet.int("userid")
                val existing = session.users[userId] ?: return
                val nickname = packet.str("nickname", existing.nickname)
                val channelId = packet.int("chanid", existing.channelId)
                val isAdmin = if (packet.has("usertype")) packet.int("usertype") == 2 else existing.isAdmin
                session.users[userId] = existing.copy(
                    nickname = nickname,
                    channelId = channelId,
                    isAdmin = isAdmin,
                    statusMode = packet.int("statusmode", existing.statusMode)
                )
                if (!session.loginPhase && channelId != existing.channelId) {
                    messenger.scheduleMessages(session, userId, joinedChannel = true)
                    events.userMovedChannel(session, userId, nickname, channelId)
                }
                if (!session.loginPhase && nickname != existing.nickname) {
                    if (settings.state.value.kickOnRename) kicks.scheduleCheck(session, userId)
                }
                session.publish()
            }

            "addchannel" -> {
                session.channels[packet.int("chanid")] = packet.str("name", "")
                session.publish()
            }

            "updatechannel" -> {
                val id = packet.int("chanid")
                val name = packet.str("name", session.channels[id] ?: "")
                if (id != 0) session.channels[id] = name
                session.publish()
            }

            "removechannel" -> {
                session.channels.remove(packet.int("chanid"))
                session.publish()
            }

            "end" -> {
                if (packet.int("id") == 1) {
                    session.loginPhase = false
                    session.publish()
                    joinChannel(session)
                }
                if (packet.int("id") == JOIN_COMMAND_ID) {
                    val channelId = session.joinedChannelId
                    if (channelId > 0) events.appInChannel(session, channelId)
                }
                kicks.onKickConfirmed(session, packet.int("id"))
            }

            "channelmsg" -> chatInspector.inspect(session, packet, isPrivate = false)

            "usermsg" -> {
                val destination = packet.int("destuserid", 0)
                if (destination == 0 || destination == session.selfId) {
                    chatInspector.inspect(session, packet, isPrivate = true)
                }
            }

            "broadcastmsg" -> chatInspector.inspect(session, packet, isPrivate = false)

            "error" -> {
                // A refused command does not end the session. Record it and stay online.
                val message = packet.str("message", "Server error")
                if (session.pendingKicks.isNotEmpty()) {
                    kicks.onKickRefused(session, message)
                } else {
                    events.serverError(session, message)
                }
            }
        }
    }

    /** Joins the watched channel, or the root channel when watching is off. */
    private fun joinChannel(session: ConnectionSession) {
        val server = session.server
        val connection = session.connection ?: return
        val watching = server.watchChannel && server.watchedChannelId > 0
        val target = if (watching) server.watchedChannelId else 1
        session.joinedChannelId = target
        connection.sendCommand(
            TeamTalkProtocol.build(
                "join",
                listOf("chanid" to target, "password" to "", "id" to JOIN_COMMAND_ID)
            )
        )
        if (watching) {
            scope.launch { events.joinedWatchedChannel(session, target) }
        }
        session.publish()
    }

    private suspend fun pruneOldEvents() {
        if (!pruning.compareAndSet(false, true)) return
        runCatching {
            val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            events.pruneOlderThan(cutoff)
        }
        pruning.set(false)
    }
}
