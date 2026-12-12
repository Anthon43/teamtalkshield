package com.anthony.teamtalkshield.data

/**
 * Every kind of line we store in the local event log.
 * The enum name is the value written to the database.
 */
enum class EventType(val label: String, val filterLabel: String) {
    SERVER_UP("Server came online", "Server up"),
    SERVER_DOWN("Server went down", "Server down"),
    CONNECT_ERROR("Connection error", "Errors"),
    USER_LOGIN("User logged in", "Login"),
    USER_LOGOUT("User logged out", "Logout"),
    USER_JOINED_CHANNEL("User joined channel", "Channel join"),
    USER_LEFT_CHANNEL("User left channel", "Channel leave"),
    CHANNEL_MOVED("User moved channel", "Channel move"),
    CHAT("Channel chat", "Chat"),
    PRIVATE_CHAT("Private message", "Private"),
    SPAM("Spam", "Spam"),
    BAD_WORD("Bad word", "Bad word"),
    KICK("Kicked", "Kick"),
    KICK_FAILED("Kick failed", "Kick failed"),
    BROADCAST("Broadcast sent", "Broadcast"),
    PM_SENT("Private message sent", "PM sent"),
    RECORDING("Recording", "Recording"),
    DIAGNOSTIC("Diagnostic log", "Diagnostic"),
    SYSTEM("System", "System");

    companion object {
        fun from(value: String): EventType =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
