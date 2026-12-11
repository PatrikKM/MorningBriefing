package com.example.morningbriefing.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BriefingAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        WakeLockHandoff.acquire(context, HANDOFF_TIMEOUT_MS)
        val serviceIntent = BriefingPlaybackService.createStartIntent(
            context = context,
            fromScheduledAlarm = true
        )
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: Exception) {
            WakeLockHandoff.release()
        }
    }

    companion object {
        const val ACTION_TRIGGER_BRIEFING = "com.example.morningbriefing.ACTION_TRIGGER_BRIEFING"
        private const val HANDOFF_TIMEOUT_MS = 15_000L
    }
}
