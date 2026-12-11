package com.example.morningbriefing.data.repository

import com.example.morningbriefing.data.local.db.DayScheduleDao
import com.example.morningbriefing.data.local.db.DayScheduleEntity
import com.example.morningbriefing.domain.model.DaySchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

interface ScheduleRepository {
    fun observeMonth(month: YearMonth): Flow<Map<LocalDate, DaySchedule>>
    suspend fun getEnabledFrom(date: LocalDate): List<DaySchedule>
    suspend fun getByDate(date: LocalDate): DaySchedule?
    suspend fun upsertSchedule(schedule: DaySchedule)
    suspend fun upsertBatch(schedules: List<DaySchedule>)
}

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val dayScheduleDao: DayScheduleDao
) : ScheduleRepository {

    override fun observeMonth(month: YearMonth): Flow<Map<LocalDate, DaySchedule>> {
        val startIso = month.atDay(1).toString()
        val endIso = month.atEndOfMonth().toString()
        return dayScheduleDao.observeInRange(startIso, endIso).map { entities ->
            entities.mapNotNull { it.toDomainOrNull() }
                .associateBy { it.isoDate }
        }
    }

    override suspend fun getEnabledFrom(date: LocalDate): List<DaySchedule> {
        return dayScheduleDao.getEnabledFrom(date.toString())
            .mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun getByDate(date: LocalDate): DaySchedule? {
        return dayScheduleDao.getByDate(date.toString())?.toDomainOrNull()
    }

    override suspend fun upsertSchedule(schedule: DaySchedule) {
        dayScheduleDao.upsert(schedule.toEntity())
    }

    override suspend fun upsertBatch(schedules: List<DaySchedule>) {
        if (schedules.isEmpty()) return
        dayScheduleDao.upsertAll(schedules.map { it.toEntity() })
    }

    private fun DayScheduleEntity.toDomainOrNull(): DaySchedule? {
        val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return null
        return DaySchedule(
            isoDate = parsed,
            isEnabled = isEnabled,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )
    }

    private fun DaySchedule.toEntity(): DayScheduleEntity = DayScheduleEntity(
        isoDate = isoDate.toString(),
        isEnabled = isEnabled,
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59)
    )
}
