package com.example.morningbriefing.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DayScheduleEntity::class,
        TaskEntity::class,
        PriceWatchEntity::class,
        CapturedAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dayScheduleDao(): DayScheduleDao
    abstract fun taskDao(): TaskDao
    abstract fun priceWatchDao(): PriceWatchDao
    abstract fun capturedAlertDao(): CapturedAlertDao
}
