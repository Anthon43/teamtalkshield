package com.anthony.teamtalkshield.model

/** What the app is doing with the watched channel of one server. */
object ChannelWatch {

    enum class State(val label: String) {
        OFF("Watch off"),
        NOT_CONNECTED("Not connected"),
        WATCHING("Watching"),
        NOT_IN_CHANNEL("Not in the watched channel")
    }

    fun state(
        enabled: Boolean,
        connected: Boolean,
        selfChannelId: Int,
        watchedChannelId: Int
    ): State = when {
        !enabled || watchedChannelId <= 0 -> State.OFF
        !connected -> State.NOT_CONNECTED
        selfChannelId > 0 && selfChannelId == watchedChannelId -> State.WATCHING
        else -> State.NOT_IN_CHANNEL
    }
}
