package com.anthony.teamtalkshield.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {

    @Query("SELECT * FROM servers ORDER BY label COLLATE NOCASE")
    fun observeAll(): Flow<List<ServerEntity>>

    @Query("SELECT * FROM servers ORDER BY label COLLATE NOCASE")
    suspend fun getAll(): List<ServerEntity>

    @Query("SELECT * FROM servers WHERE id = :id")
    fun observeOne(id: Long): Flow<ServerEntity?>

    @Query("SELECT * FROM servers WHERE id = :id")
    suspend fun get(id: Long): ServerEntity?

    @Insert
    suspend fun insert(server: ServerEntity): Long

    @Update
    suspend fun update(server: ServerEntity)

    @Delete
    suspend fun delete(server: ServerEntity)

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface EventDao {

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Query(
        """
        SELECT * FROM events
        WHERE serverId = :serverId
          AND (:type IS NULL OR type = :type)
          AND (
            :query = ''
            OR text LIKE '%' || :query || '%'
            OR nickname LIKE '%' || :query || '%'
            OR channelName LIKE '%' || :query || '%'
          )
        ORDER BY timestamp DESC, id DESC
        LIMIT 500
        """
    )
    fun search(serverId: Long, type: String?, query: String): Flow<List<EventEntity>>

    @Query(
        """
        SELECT * FROM events
        WHERE serverId = :serverId AND type IN ('CHAT', 'PRIVATE_CHAT')
        ORDER BY timestamp DESC, id DESC
        LIMIT 300
        """
    )
    fun observeChat(serverId: Long): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) FROM events WHERE serverId = :serverId")
    fun observeCount(serverId: Long): Flow<Int>

    @Query("SELECT * FROM events ORDER BY timestamp DESC, id DESC LIMIT 500")
    suspend fun recentForExport(): List<EventEntity>

    @Query("DELETE FROM events WHERE serverId = :serverId")
    suspend fun deleteForServer(serverId: Long)

    @Query("DELETE FROM events WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
}
