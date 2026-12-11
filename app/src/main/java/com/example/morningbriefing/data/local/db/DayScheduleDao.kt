package com.example.morningbriefing.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DayScheduleDao {
    @Query("SELECT * FROM day_schedules WHERE isoDate >= :startDateIso AND isoDate <= :endDateIso ORDER BY isoDate ASC")
    fun observeInRange(startDateIso: String, endDateIso: String): Flow<List<DayScheduleEntity>>

    @Query("SELECT * FROM day_schedules WHERE isEnabled = 1 AND isoDate >= :fromDateIso ORDER BY isoDate ASC")
    suspend fun getEnabledFrom(fromDateIso: String): List<DayScheduleEntity>

    @Query("SELECT * FROM day_schedules WHERE isoDate = :isoDate LIMIT 1")
    suspend fun getByDate(isoDate: String): DayScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: DayScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(schedules: List<DayScheduleEntity>)

    @Query("DELETE FROM day_schedules WHERE isoDate = :isoDate")
    suspend fun deleteByDate(isoDate: String)
}
