package com.example.morningbriefing.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_schedules")
data class DayScheduleEntity(
    @PrimaryKey
    val isoDate: String,
    val isEnabled: Boolean,
    val hour: Int,
    val minute: Int
)
