package com.anthony.teamtalkshield.model

/** Status of one server connection. */
enum class LinkState(val label: String) {
    DISCONNECTED("Not connected"),
    CONNECTING("Connecting"),
    CONNECTED("Online"),
    ERROR("Error")
}

data class LiveUser(
    val userId: Int,
    val nickname: String,
    val channelId: Int,
    val isAdmin: Boolean = false,
    val statusMode: Int = 0
)

/** Everything we know about one server right now. Not saved to disk. */
data class ServerLiveState(
    val serverId: Long,
    val status: LinkState = LinkState.DISCONNECTED,
    val detail: String = "Not connected",
    val users: List<LiveUser> = emptyList(),
    val channelNames: Map<Int, String> = emptyMap(),
    val selfUserId: Int = 0,
    val connectedSince: Long? = null,
    val watchedChannelId: Int = 0,
    val watchState: String = "Watch off"
) {
    fun channelNameOf(channelId: Int): String =
        when (channelId) {
            0 -> "No channel"
            1 -> "Root"
            else -> channelNames[channelId] ?: "Channel $channelId"
        }

    val onlineCount: Int get() = users.size

    val adminCount: Int get() = users.count { it.isAdmin }
}
