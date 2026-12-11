package com.example.morningbriefing.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val notes: String,
    val dueDateIso: String,
    val isCompleted: Boolean,
    val createdAtMillis: Long
)
