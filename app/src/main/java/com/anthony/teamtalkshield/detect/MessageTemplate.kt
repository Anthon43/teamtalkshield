package com.anthony.teamtalkshield.detect

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Where a broadcast goes. */
enum class BroadcastTarget(val label: String) {
    SERVER("Whole server"),
    CHANNEL("User's channel");

    companion object {
        fun from(value: String): BroadcastTarget =
            entries.firstOrNull { it.name == value } ?: SERVER
    }
}

/** The three messages the shield can send by itself. */
enum class MessageKind {
    LOGIN_BROADCAST,
    LOGIN_PM,
    JOIN_PM
}

object MessageTemplate {

    /** Replaces {nickname}, {username}, {server} and {time}. */
    fun fill(
        template: String,
        nickname: String,
        username: String,
        server: String,
        time: Long = System.currentTimeMillis()
    ): String = template
        .replace("{nickname}", nickname)
        .replace("{username}", username)
        .replace("{server}", server)
        .replace("{time}", formatTime(time))

    fun formatTime(time: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(time))

    /** The saved text for one message kind, or null when it is blank. */
    fun textFor(
        kind: MessageKind,
        broadcastText: String,
        loginPmText: String,
        joinPmText: String
    ): String? {
        val raw = when (kind) {
            MessageKind.LOGIN_BROADCAST -> broadcastText
            MessageKind.LOGIN_PM -> loginPmText
            MessageKind.JOIN_PM -> joinPmText
        }
        return raw.takeIf { it.isNotBlank() }
    }

    /** False when the nickname is on the Do not message list. */
    fun shouldSendTo(nickname: String, doNotMessage: List<String>): Boolean =
        doNotMessage.none { it.isNotBlank() && it.trim().equals(nickname.trim(), ignoreCase = true) }

    /** Honours "send only once per user per session". */
    fun onceAllowed(oncePerUser: Boolean, alreadyMessaged: Boolean): Boolean =
        !oncePerUser || !alreadyMessaged
}
