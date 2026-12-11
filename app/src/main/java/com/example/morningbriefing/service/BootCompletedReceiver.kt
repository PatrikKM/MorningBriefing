package com.example.morningbriefing.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.example.morningbriefing.di.IoDispatcher
import com.example.morningbriefing.domain.usecase.ScheduleNextAlarmUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var scheduleNextAlarmUseCase: ScheduleNextAlarmUseCase

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val relevantActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (action !in relevantActions) return

        // Room & DataStore live in credential-encrypted storage; wait until user unlocks on direct boot.
        val userManager = context.getSystemService(UserManager::class.java)
        if (action == Intent.ACTION_LOCKED_BOOT_COMPLETED && userManager?.isUserUnlocked == false) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                scheduleNextAlarmUseCase()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
