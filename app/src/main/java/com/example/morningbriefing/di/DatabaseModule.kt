package com.example.morningbriefing.di

import android.content.Context
import androidx.room.Room
import com.example.morningbriefing.data.local.db.AppDatabase
import com.example.morningbriefing.data.local.db.CapturedAlertDao
import com.example.morningbriefing.data.local.db.DayScheduleDao
import com.example.morningbriefing.data.local.db.PriceWatchDao
import com.example.morningbriefing.data.local.db.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "morning_briefing.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }

    @Provides
    fun provideDayScheduleDao(database: AppDatabase): DayScheduleDao = database.dayScheduleDao()

    @Provides
    fun provideTaskDao(database: AppDatabase): TaskDao = database.taskDao()

    @Provides
    fun providePriceWatchDao(database: AppDatabase): PriceWatchDao = database.priceWatchDao()

    @Provides
    fun provideCapturedAlertDao(database: AppDatabase): CapturedAlertDao = database.capturedAlertDao()
}
