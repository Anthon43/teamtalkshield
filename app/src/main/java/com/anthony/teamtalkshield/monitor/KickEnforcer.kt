package com.anthony.teamtalkshield.monitor

import com.anthony.teamtalkshield.data.SecretStore
import com.anthony.teamtalkshield.data.ServerEntity
import com.anthony.teamtalkshield.data.SettingsStore
import com.anthony.teamtalkshield.detect.KickRuleSet
import com.anthony.teamtalkshield.detect.KickRules
import com.anthony.teamtalkshield.protocol.TeamTalkProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The whole auto-kick flow for one server: deciding whether a user's name
 * matches a kick rule, sending the "kick" command, and recording the
 * outcome once the server replies (or doesn't). MonitorEngine calls
 * [scheduleCheck] when a user logs in or renames, and routes the server's
 * "end" / "error" packets back here through [onKickConfirmed] and
 * [onKickRefused].
 */
class KickEnforcer(
    private val settings: SettingsStore,
    private val secrets: SecretStore,
    private val events: EventLogger,
    private val scope: CoroutineScope
) {
    private companion object {
        const val KICK_REPLY_TIMEOUT_MS = 8_000L
    }

    /** Rules of one server, with the global auto-kick switch applied. */
    private fun rulesOf(server: ServerEntity): KickRuleSet = KickRuleSet(
        enabled = settings.state.value.autoKickEnabled && server.hasAdminLogin,
        kickEmptyName = server.kickEmptyName,
        nameWords = server.kickNameWordList,
        exactNames = server.kickExactNameList,
        doNotTouch = server.kickDoNotTouchList,
        oncePerUser = server.kickOncePerUser
    )

    private fun adminLoginReady(server: ServerEntity): Boolean =
        server.hasAdminLogin && secrets.adminPassword(server.id).isNotBlank()

    /** Waits the server's configured delay, tests the nickname, then sends the admin kick. */
    fun scheduleCheck(session: ConnectionSession, userId: Int) {
        val server = session.server
        if (!settings.state.value.autoKickEnabled) return
        if (!adminLoginReady(server)) return
        if (!rulesOf(server).hasAnyRule) return

        scope.launch {
            val wait = server.kickWaitSeconds.coerceIn(0, 300)
            if (wait > 0) delay(wait * 1_000L)

            if (session.users[userId] == null) return@launch
            val raw = session.rawNicknames[userId].orEmpty()
            val name = raw.trim()
            val display = if (name.isEmpty()) "(no name)" else name
            val rules = rulesOf(server)
            val already = name.isNotEmpty() && session.kickedNames.contains(name.lowercase())
            val match = KickRules.match(name, rules, alreadyKicked = already) ?: return@launch
            if (session.users[userId]?.isAdmin == true && !settings.state.value.kickAdmins) return@launch

            val connection = session.connection ?: return@launch
            val commandId = session.nextKickId.getAndIncrement()
            session.pendingKicks[commandId] = ConnectionSession.PendingKick(commandId, userId, display, match.rule)
            if (name.isNotEmpty()) session.kickedNames.add(name.lowercase())

            connection.sendCommand(
                TeamTalkProtocol.build("kick", listOf("userid" to userId, "id" to commandId))
            )

            scope.launch {
                delay(KICK_REPLY_TIMEOUT_MS)
                val pending = session.pendingKicks.remove(commandId) ?: return@launch
                events.kickFailed(session, pending.userId, pending.nickname, "no reply from the server")
            }
        }
    }

    /** Call when an "end" packet with this command id arrives: the server carried out the kick. */
    suspend fun onKickConfirmed(session: ConnectionSession, commandId: Int) {
        val pending = session.pendingKicks.remove(commandId) ?: return
        events.kicked(session, pending.userId, pending.nickname, pending.rule)
    }

    /** Call when an "error" packet arrives while kicks are pending: the server refused them. */
    suspend fun onKickRefused(session: ConnectionSession, message: String) {
        session.pendingKicks.keys.toList().forEach { commandId ->
            val pending = session.pendingKicks.remove(commandId) ?: return@forEach
            events.kickFailed(session, pending.userId, pending.nickname, message)
        }
    }
}
