package com.example.morningbriefing.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedAlertDao {
    @Query("SELECT * FROM captured_alerts ORDER BY capturedAtMillis DESC")
    fun observeAll(): Flow<List<CapturedAlertEntity>>

    @Query("SELECT * FROM captured_alerts WHERE isRead = 0 AND capturedAtMillis >= :sinceMillis ORDER BY capturedAtMillis DESC")
    suspend fun getUnreadSince(sinceMillis: Long): List<CapturedAlertEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CapturedAlertEntity): Long

    @Query("UPDATE captured_alerts SET isRead = 1 WHERE id IN (:ids)")
    suspend fun markRead(ids: List<Long>)

    @Query("UPDATE captured_alerts SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM captured_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM captured_alerts")
    suspend fun deleteAll()
}
