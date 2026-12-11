package com.example.morningbriefing.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueDateIso ASC, id DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE isCompleted = 0 AND dueDateIso >= :startDateIso AND dueDateIso <= :endDateIso " +
            "ORDER BY dueDateIso ASC, id ASC"
    )
    suspend fun getOpenInRange(startDateIso: String, endDateIso: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Query("UPDATE tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun deleteCompleted()
}
