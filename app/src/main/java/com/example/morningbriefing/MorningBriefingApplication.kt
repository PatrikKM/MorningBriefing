package com.example.morningbriefing

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MorningBriefingApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val playbackChannel = NotificationChannel(
            CHANNEL_PLAYBACK_ID,
            getString(R.string.channel_playback_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_playback_desc)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS_ID,
            getString(R.string.channel_alerts_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.channel_alerts_desc)
        }

        manager.createNotificationChannels(listOf(playbackChannel, alertsChannel))
    }

    companion object {
        const val CHANNEL_PLAYBACK_ID = "briefing_playback"
        const val CHANNEL_ALERTS_ID = "briefing_alerts"
    }
}
