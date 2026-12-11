package com.example.morningbriefing.domain.usecase

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.morningbriefing.MainActivity
import com.example.morningbriefing.data.repository.ScheduleRepository
import com.example.morningbriefing.di.IoDispatcher
import com.example.morningbriefing.domain.model.DaySchedule
import com.example.morningbriefing.service.BriefingAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

data class ScheduledAlarmInfo(
    val schedule: DaySchedule,
    val triggerAtMillis: Long
)

sealed interface AlarmScheduleResult {
    data class Scheduled(val info: ScheduledAlarmInfo) : AlarmScheduleResult
    data object NoUpcomingSchedule : AlarmScheduleResult
    data object PermissionMissing : AlarmScheduleResult
}

object NextAlarmSelector {
    fun findNext(
        schedules: List<DaySchedule>,
        now: ZonedDateTime,
        zoneId: ZoneId = now.zone
    ): ScheduledAlarmInfo? {
        val thresholdMillis = now.toInstant().toEpochMilli() + 2_000L
        return schedules
            .asSequence()
            .filter { it.isEnabled }
            .mapNotNull { schedule ->
                val targetZdt = schedule.isoDate
                    .atTime(schedule.hour.coerceIn(0, 23), schedule.minute.coerceIn(0, 59))
                    .atZone(zoneId)
                val triggerMillis = targetZdt.toInstant().toEpochMilli()
                if (triggerMillis > thresholdMillis) {
                    ScheduledAlarmInfo(schedule = schedule, triggerAtMillis = triggerMillis)
                } else {
                    null
                }
            }
            .minByOrNull { it.triggerAtMillis }
    }
}

@Singleton
class ScheduleNextAlarmUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val scheduleRepository: ScheduleRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(): AlarmScheduleResult = withContext(ioDispatcher) {
        val now = ZonedDateTime.now()
        val candidates = scheduleRepository.getEnabledFrom(now.toLocalDate())
        val next = NextAlarmSelector.findNext(candidates, now)

        val triggerPendingIntent = createAlarmPendingIntent()
        if (next == null) {
            alarmManager.cancel(triggerPendingIntent)
            return@withContext AlarmScheduleResult.NoUpcomingSchedule
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return@withContext AlarmScheduleResult.PermissionMissing
        }

        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(next.triggerAtMillis, showIntent)
        alarmManager.setAlarmClock(alarmClockInfo, triggerPendingIntent)
        AlarmScheduleResult.Scheduled(next)
    }

    suspend fun getNextPlannedAlarm(): ScheduledAlarmInfo? = withContext(ioDispatcher) {
        val now = ZonedDateTime.now()
        val candidates = scheduleRepository.getEnabledFrom(now.toLocalDate())
        NextAlarmSelector.findNext(candidates, now)
    }

    private fun createAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, BriefingAlarmReceiver::class.java).apply {
            action = BriefingAlarmReceiver.ACTION_TRIGGER_BRIEFING
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val ALARM_REQUEST_CODE = 1001
        private const val SHOW_REQUEST_CODE = 1002
    }
}
