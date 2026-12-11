package com.example.morningbriefing.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.morningbriefing.MainActivity
import com.example.morningbriefing.MorningBriefingApplication
import com.example.morningbriefing.R
import com.example.morningbriefing.data.local.prefs.UserPreferencesRepository
import com.example.morningbriefing.data.repository.AlertRepository
import com.example.morningbriefing.di.IoDispatcher
import com.example.morningbriefing.domain.model.PlaybackStateHolder
import com.example.morningbriefing.domain.model.PlaybackStatus
import com.example.morningbriefing.domain.usecase.BuildDailyBriefingUseCase
import com.example.morningbriefing.domain.usecase.ScheduleNextAlarmUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint
class BriefingPlaybackService : Service() {

    @Inject
    lateinit var buildDailyBriefingUseCase: BuildDailyBriefingUseCase

    @Inject
    lateinit var scheduleNextAlarmUseCase: ScheduleNextAlarmUseCase

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var alertRepository: AlertRepository

    @Inject
    lateinit var playbackStateHolder: PlaybackStateHolder

    @Inject
    lateinit var audioManager: AudioManager

    @Inject
    lateinit var powerManager: PowerManager

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val serviceScope = CoroutineScope(SupervisorJob() + DispatchersPlaceholder.mainImmediate)
    private var playbackJob: Job? = null
    private var serviceWakeLock: PowerManager.WakeLock? = null
    private var textToSpeech: TextToSpeech? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var previousAlarmVolume: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // CRITICAL ANDROID 17 RULE: Call startForeground() immediately BEFORE any TTS, AudioFocus,
        // or STREAM_ALARM volume interaction.
        val initialNotification = buildPlaybackNotification(
            statusText = "Připravuji ranní hlášení…"
        )
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            initialNotification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        if (intent?.action == ACTION_STOP) {
            playbackJob?.cancel()
            stopPlaybackAndService()
            return START_NOT_STICKY
        }

        if (playbackJob?.isActive == true) {
            return START_NOT_STICKY
        }

        val fromAlarm = intent?.getBooleanExtra(EXTRA_FROM_ALARM, false) == true
        acquireServiceWakeLock()
        WakeLockHandoff.release()

        playbackJob = serviceScope.launch {
            runBriefingPlayback(fromAlarm = fromAlarm)
        }

        return START_NOT_STICKY
    }

    private suspend fun runBriefingPlayback(fromAlarm: Boolean) {
        try {
            playbackStateHolder.update(PlaybackStatus.Preparing)
            updateNotification("Načítám data pro ranní hlášení…")

            val settings = withContext(ioDispatcher) {
                userPreferencesRepository.getSettingsSnapshot()
            }
            val briefing = buildDailyBriefingUseCase()
            val segments = briefing.spokenSegments

            if (segments.isEmpty()) {
                playbackStateHolder.update(PlaybackStatus.Error("Žádný text k přečtení."))
                return
            }

            val alarmAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val tts = initializeTts(alarmAttributes, settings.ttsSpeechRate, settings.ttsPitch)
            if (tts == null) {
                playbackStateHolder.update(
                    PlaybackStatus.Error("Hlasový syntezátor (TTS) není v zařízení dostupný.")
                )
                return
            }
            textToSpeech = tts

            requestAlarmAudioFocus(alarmAttributes)
            if (settings.overrideAlarmVolume) {
                applyAlarmVolume(settings.alarmVolumePercent)
            }

            var completedAll = true
            for ((index, segment) in segments.withIndex()) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                    completedAll = false
                    break
                }
                playbackStateHolder.update(
                    PlaybackStatus.Speaking(
                        currentSegmentIndex = index + 1,
                        totalSegments = segments.size,
                        currentText = segment
                    )
                )
                updateNotification("Čtu hlášení (${index + 1}/${segments.size})")

                val spoken = speakSegment(
                    tts = tts,
                    text = segment,
                    utteranceId = "briefing_seg_$index"
                )
                if (!spoken) {
                    completedAll = false
                    break
                }
            }

            if (completedAll && fromAlarm && briefing.packageAlerts.isNotEmpty()) {
                withContext(ioDispatcher + NonCancellable) {
                    alertRepository.markRead(briefing.packageAlerts.map { it.id })
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            playbackStateHolder.update(
                PlaybackStatus.Error("Chyba při přehrávání hlášení: ${e.message ?: "neznámá chyba"}")
            )
        } finally {
            withContext(NonCancellable) {
                cleanupAudioAndResources()
                withContext(ioDispatcher) {
                    runCatching { scheduleNextAlarmUseCase() }
                }
                if (playbackStateHolder.status.value !is PlaybackStatus.Error) {
                    playbackStateHolder.update(PlaybackStatus.Idle)
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private suspend fun initializeTts(
        attributes: AudioAttributes,
        speechRate: Float,
        pitch: Float
    ): TextToSpeech? {
        val initDeferred = CompletableDeferred<Int>()
        var createdTts: TextToSpeech? = null
        createdTts = TextToSpeech(applicationContext) { status ->
            initDeferred.complete(status)
        }

        val status = withTimeoutOrNull(TTS_INIT_TIMEOUT_MS) {
            initDeferred.await()
        }
        if (status != TextToSpeech.SUCCESS) {
            runCatching { createdTts.shutdown() }
            return null
        }

        val czechLocale = Locale.forLanguageTag("cs-CZ")
        val langResult = createdTts.setLanguage(czechLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Keep default engine locale if Czech voice pack isn't downloaded yet, still allow speech.
            createdTts.language = Locale.getDefault()
        }
        createdTts.setAudioAttributes(attributes)
        createdTts.setSpeechRate(speechRate)
        createdTts.setPitch(pitch)
        return createdTts
    }

    private suspend fun speakSegment(
        tts: TextToSpeech,
        text: String,
        utteranceId: String
    ): Boolean {
        val doneDeferred = CompletableDeferred<Boolean>()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit

            override fun onDone(id: String?) {
                if (id == utteranceId) doneDeferred.complete(true)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId) doneDeferred.complete(false)
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId) doneDeferred.complete(false)
            }

            override fun onStop(id: String?, interrupted: Boolean) {
                if (id == utteranceId) doneDeferred.complete(false)
            }
        })

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
        }
        val enqueueResult = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (enqueueResult != TextToSpeech.SUCCESS) {
            return false
        }

        return withTimeoutOrNull(SEGMENT_TIMEOUT_MS) {
            doneDeferred.await()
        } ?: false
    }

    private fun requestAlarmAudioFocus(attributes: AudioAttributes) {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { /* handled gracefully for transient alarm playback */ }
            .build()
        audioFocusRequest = request
        runCatching { audioManager.requestAudioFocus(request) }
    }

    private fun applyAlarmVolume(volumePercent: Int) {
        runCatching {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (max > 0) {
                previousAlarmVolume = current
                val target = ((volumePercent / 100f) * max).roundToInt().coerceIn(1, max)
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
            }
        }
    }

    private fun cleanupAudioAndResources() {
        previousAlarmVolume?.let { previous ->
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, previous, 0)
            }
            previousAlarmVolume = null
        }

        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
        textToSpeech = null

        audioFocusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
        audioFocusRequest = null

        releaseServiceWakeLock()
        WakeLockHandoff.release()
    }

    private fun stopPlaybackAndService() {
        cleanupAudioAndResources()
        playbackStateHolder.update(PlaybackStatus.Idle)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireServiceWakeLock() {
        releaseServiceWakeLock()
        serviceWakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MorningBriefing:PlaybackWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(SERVICE_WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseServiceWakeLock() {
        runCatching {
            serviceWakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
        }
        serviceWakeLock = null
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildPlaybackNotification(statusText))
    }

    private fun buildPlaybackNotification(statusText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            OPEN_APP_REQ_CODE,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQ_CODE,
            createStopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, MorningBriefingApplication.CHANNEL_PLAYBACK_ID)
            .setSmallIcon(R.drawable.ic_notification_sun)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Zastavit čtení", stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        playbackJob?.cancel()
        cleanupAudioAndResources()
        serviceScope.cancel()
        super.onDestroy()
    }

    private object DispatchersPlaceholder {
        val mainImmediate = kotlinx.coroutines.Dispatchers.Main.immediate
    }

    companion object {
        const val ACTION_START = "com.example.morningbriefing.action.START_PLAYBACK"
        const val ACTION_STOP = "com.example.morningbriefing.action.STOP_PLAYBACK"
        const val EXTRA_FROM_ALARM = "extra_from_alarm"

        private const val NOTIFICATION_ID = 4201
        private const val OPEN_APP_REQ_CODE = 4202
        private const val STOP_REQ_CODE = 4203
        private const val SERVICE_WAKE_LOCK_TIMEOUT_MS = 5L * 60L * 1000L
        private const val TTS_INIT_TIMEOUT_MS = 10_000L
        private const val SEGMENT_TIMEOUT_MS = 60_000L

        fun createStartIntent(context: Context, fromScheduledAlarm: Boolean): Intent {
            return Intent(context, BriefingPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_FROM_ALARM, fromScheduledAlarm)
            }
        }

        fun createStopIntent(context: Context): Intent {
            return Intent(context, BriefingPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
