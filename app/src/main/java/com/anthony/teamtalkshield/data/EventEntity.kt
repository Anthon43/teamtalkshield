package com.anthony.teamtalkshield.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One line in a server's event log. Kept on disk so it survives restarts.
 */
@Entity(
    tableName = "events",
    indices = [Index("serverId", "timestamp"), Index("type")]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverId: Long,
    val type: String,
    val userId: Int = 0,
    val nickname: String = "",
    val channelId: Int = 0,
    val channelName: String = "",
    val text: String = "",
    val flags: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    val eventType: EventType
        get() = EventType.from(type)

    val flagList: List<String>
        get() = flags.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val isWarning: Boolean
        get() = type == EventType.SPAM.name || type == EventType.BAD_WORD.name
}
