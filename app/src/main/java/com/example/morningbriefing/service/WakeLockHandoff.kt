package com.example.morningbriefing.service

import android.content.Context
import android.os.PowerManager

/**
 * Coordinates the short-lived PARTIAL_WAKE_LOCK handoff between BriefingAlarmReceiver
 * and BriefingPlaybackService so the CPU stays awake across Doze wakeup until startForeground().
 */
object WakeLockHandoff {
    private val lock = Any()
    private var handoffWakeLock: PowerManager.WakeLock? = null

    fun acquire(context: Context, timeoutMs: Long = 15_000L) {
        synchronized(lock) {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return
            runCatching {
                handoffWakeLock?.let { existing ->
                    if (existing.isHeld) existing.release()
                }
            }
            val wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "MorningBriefing:AlarmHandoffWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
            }
            handoffWakeLock = wakeLock
        }
    }

    fun release() {
        synchronized(lock) {
            runCatching {
                handoffWakeLock?.let { existing ->
                    if (existing.isHeld) existing.release()
                }
            }
            handoffWakeLock = null
        }
    }
}
