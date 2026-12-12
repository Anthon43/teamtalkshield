package com.anthony.teamtalkshield.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One TeamTalk server that Anthony wants to watch.
 * The password is NOT stored here. It lives in [SecretStore].
 */
@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val host: String,
    val tcpPort: Int = 10333,
    val udpPort: Int = 10333,
    val nickname: String,
    val username: String = "",
    val encrypted: Boolean = false,
    val autoConnect: Boolean = true,
    val alertServerDown: Boolean = false,
    val alertUserLogin: Boolean = false,
    val alertKeyword: Boolean = false,
    val alertSpam: Boolean = false,
    val alertBadWord: Boolean = false,
    val watchedUsers: String = "",
    val keywords: String = "",
    val adminUsername: String = "",
    val useAdminLogin: Boolean = false,
    val kickEmptyName: Boolean = false,
    val kickNameWords: String = "",
    val kickExactNames: String = "",
    val kickDoNotTouch: String = "",
    val kickWaitSeconds: Int = 5,
    val kickOncePerUser: Boolean = true,
    val watchChannel: Boolean = false,
    val watchedChannelId: Int = 0,
    // Login broadcast and private-message features. One server's settings never
    // affect any other server — each server has its own switch and message text.
    val broadcastOnLogin: Boolean = false,
    val broadcastMessage: String = "",
    val broadcastTarget: String = "SERVER",
    val pmOnLogin: Boolean = false,
    val pmLoginText: String = "",
    val pmOnJoin: Boolean = false,
    val pmJoinText: String = "",
    val pmDoNotMessage: String = "",
    val pmOncePerUser: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val watchedUserList: List<String>
        get() = splitList(watchedUsers)

    val keywordList: List<String>
        get() = splitList(keywords)

    val kickNameWordList: List<String>
        get() = splitList(kickNameWords)

    val kickExactNameList: List<String>
        get() = splitList(kickExactNames)

    val kickDoNotTouchList: List<String>
        get() = splitList(kickDoNotTouch)

    val pmDoNotMessageList: List<String>
        get() = splitList(pmDoNotMessage)

    /** True when the admin login is complete and the app may try to kick. */
    val hasAdminLogin: Boolean
        get() = useAdminLogin && adminUsername.isNotBlank()

    companion object {
        fun splitList(raw: String): List<String> =
            raw.split(",", "\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
    }
}
