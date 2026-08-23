package dev.smstotelegram.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Insert suspend fun insertEvent(event: EventEntity): Long

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun event(id: Long): EventEntity?

    @Query("SELECT * FROM events ORDER BY created_at DESC")
    fun events(): Flow<List<EventEntity>>

    @Query("UPDATE events SET status = :status, detail = :detail, truncated = :truncated WHERE id = :id AND status = 'PENDING'")
    suspend fun completeEvent(id: Long, status: EventStatus, detail: String?, truncated: Boolean): Int

    @Query("DELETE FROM events")
    suspend fun clearEvents()

    @Query("DELETE FROM events WHERE created_at < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)

    @Query("DELETE FROM events WHERE id NOT IN (SELECT id FROM events ORDER BY created_at DESC LIMIT :limit)")
    suspend fun keepNewest(limit: Int)

    @Query("SELECT * FROM statistics WHERE id = 1")
    fun statistics(): Flow<StatisticsEntity?>

    @Query("SELECT * FROM statistics WHERE id = 1")
    suspend fun currentStatistics(): StatisticsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStatistics(statistics: StatisticsEntity)
}
