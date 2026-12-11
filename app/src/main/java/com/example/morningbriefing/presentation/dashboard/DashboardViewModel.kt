package com.example.morningbriefing.presentation.dashboard

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.morningbriefing.data.local.prefs.UserPreferencesRepository
import com.example.morningbriefing.data.system.DeviceLocationProvider
import com.example.morningbriefing.data.system.OemHelper
import com.example.morningbriefing.data.system.SystemHealthStatus
import com.example.morningbriefing.domain.model.DailyBriefing
import com.example.morningbriefing.domain.model.PlaybackStateHolder
import com.example.morningbriefing.domain.model.PlaybackStatus
import com.example.morningbriefing.domain.usecase.BuildDailyBriefingUseCase
import com.example.morningbriefing.domain.usecase.ScheduleNextAlarmUseCase
import com.example.morningbriefing.domain.usecase.ScheduledAlarmInfo
import com.example.morningbriefing.service.BriefingPlaybackService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val buildDailyBriefingUseCase: BuildDailyBriefingUseCase,
    private val scheduleNextAlarmUseCase: ScheduleNextAlarmUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val playbackStateHolder: PlaybackStateHolder,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val oemHelper: OemHelper
) : ViewModel() {

    private val nextAlarmFlow = MutableStateFlow<ScheduledAlarmInfo?>(null)
    private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val previewBriefingFlow = MutableStateFlow<DailyBriefing?>(null)
    private val previewLoadingFlow = MutableStateFlow(false)
    private val previewExpandedFlow = MutableStateFlow(true)
    private val healthFlow = MutableStateFlow(oemHelper.getSystemHealthStatus())
    private val locationTrackingEnabledFlow = MutableStateFlow(deviceLocationProvider.hasLocationPermission())
    private var lastAutoRefreshLat: Double? = null
    private var lastAutoRefreshLon: Double? = null

    private val _events = MutableSharedFlow<DashboardUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(nextAlarmFlow, nowMillisFlow, playbackStateHolder.status) { nextAlarm, nowMillis, playback ->
            Triple(nextAlarm, nowMillis, playback)
        },
        combine(previewBriefingFlow, previewLoadingFlow, previewExpandedFlow) { preview, loading, expanded ->
            Triple(preview, loading, expanded)
        },
        healthFlow,
        userPreferencesRepository.settingsFlow
    ) { (nextAlarm, nowMillis, playback), (preview, loading, expanded), health, settings ->
        val timeLabel = nextAlarm?.let {
            val zdt = Instant.ofEpochMilli(it.triggerAtMillis).atZone(ZoneId.systemDefault())
            zdt.format(DATE_TIME_FORMATTER)
        }
        val countdownLabel = nextAlarm?.let { formatCountdown(nowMillis, it.triggerAtMillis) }
        val activeLocationLabel = if (settings.useDeviceLocationForWeather) {
            preview?.weather?.cityName
                ?: settings.lastLocationName
                ?: if (health.hasLocationPermission) "Zjišťuji polohu…" else "Záložní město: ${settings.weatherCityDisplayName}"
        } else {
            "Ruční město: ${settings.weatherCityDisplayName}"
        }

        DashboardUiState.Success(
            DashboardData(
                nextAlarmTimeLabel = timeLabel,
                nextAlarmCountdownLabel = countdownLabel,
                playbackStatus = playback,
                previewBriefing = preview,
                cachedSummary = settings.lastBriefingSummary,
                isPreviewLoading = loading,
                isPreviewExpanded = expanded,
                useDeviceLocation = settings.useDeviceLocationForWeather,
                activeWeatherLocationLabel = activeLocationLabel,
                systemHealth = health
            )
        ) as DashboardUiState
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState.Loading
    )

    init {
        refreshSystemState()
        refreshPreview()
        observeLiveLocationChanges()
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                nowMillisFlow.value = System.currentTimeMillis()
                nextAlarmFlow.value = scheduleNextAlarmUseCase.getNextPlannedAlarm()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLiveLocationChanges() {
        viewModelScope.launch {
            combine(
                locationTrackingEnabledFlow,
                userPreferencesRepository.settingsFlow
            ) { hasPerm, settings ->
                hasPerm && settings.useDeviceLocationForWeather
            }.flatMapLatest { active ->
                if (active) {
                    deviceLocationProvider.observeLocationUpdates(
                        minTimeMs = 15_000L,
                        minDistanceMeters = 500f
                    )
                } else {
                    emptyFlow()
                }
            }.collect { update ->
                val prevLat = lastAutoRefreshLat
                val prevLon = lastAutoRefreshLon
                val movedEnough = prevLat == null || prevLon == null ||
                    DeviceLocationProvider.distanceMeters(
                        prevLat,
                        prevLon,
                        update.latitude,
                        update.longitude
                    ) >= 500.0
                if (movedEnough) {
                    lastAutoRefreshLat = update.latitude
                    lastAutoRefreshLon = update.longitude
                    val resolvedName = deviceLocationProvider.reverseGeocodeLocality(
                        update.latitude,
                        update.longitude
                    )
                    userPreferencesRepository.saveLastKnownLocation(
                        latitude = update.latitude,
                        longitude = update.longitude,
                        locationName = resolvedName,
                        updatedAtMillis = update.timestampMillis
                    )
                    refreshPreview()
                }
            }
        }
    }

    fun refreshSystemState() {
        val prevHasLocation = healthFlow.value.hasLocationPermission
        val newHealth = oemHelper.getSystemHealthStatus()
        healthFlow.value = newHealth
        locationTrackingEnabledFlow.value = newHealth.hasLocationPermission
        nowMillisFlow.value = System.currentTimeMillis()
        viewModelScope.launch {
            nextAlarmFlow.value = scheduleNextAlarmUseCase.getNextPlannedAlarm()
            val settings = userPreferencesRepository.getSettingsSnapshot()
            if (settings.useDeviceLocationForWeather && newHealth.hasLocationPermission) {
                if (!prevHasLocation) {
                    refreshPreview()
                } else {
                    val fresh = deviceLocationProvider.fetchCurrentLocation()
                    if (fresh != null) {
                        val cachedLat = settings.lastLocationLat
                        val cachedLon = settings.lastLocationLon
                        val moved = cachedLat == null || cachedLon == null ||
                            DeviceLocationProvider.distanceMeters(
                                cachedLat,
                                cachedLon,
                                fresh.latitude,
                                fresh.longitude
                            ) >= 500.0
                        if (moved) {
                            lastAutoRefreshLat = fresh.latitude
                            lastAutoRefreshLon = fresh.longitude
                            userPreferencesRepository.saveLastKnownLocation(
                                latitude = fresh.latitude,
                                longitude = fresh.longitude,
                                locationName = fresh.localityName,
                                updatedAtMillis = fresh.timestampMillis
                            )
                            refreshPreview()
                        }
                    }
                }
            }
        }
    }

    fun refreshPreview() {
        if (previewLoadingFlow.value) return
        viewModelScope.launch {
            previewLoadingFlow.value = true
            runCatching {
                buildDailyBriefingUseCase()
            }.onSuccess { briefing ->
                previewBriefingFlow.value = briefing
            }.onFailure {
                _events.emit(DashboardUiEvent.ShowMessage("Nepodařilo se sestavit náhled hlášení."))
            }
            previewLoadingFlow.value = false
        }
    }

    fun togglePreviewExpanded() {
        previewExpandedFlow.value = !previewExpandedFlow.value
    }

    fun startTestPlayback() {
        viewModelScope.launch {
            runCatching {
                val intent = BriefingPlaybackService.createStartIntent(
                    context = context,
                    fromScheduledAlarm = false
                )
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                _events.emit(DashboardUiEvent.ShowMessage("Nepodařilo se spustit službu přehrávání."))
            }
        }
    }

    fun stopPlayback() {
        runCatching {
            val intent = BriefingPlaybackService.createStopIntent(context)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun requestNotificationsPermission() {
        viewModelScope.launch {
            _events.emit(DashboardUiEvent.RequestPostNotificationsPermission)
        }
    }

    fun requestCalendarPermission() {
        viewModelScope.launch {
            _events.emit(DashboardUiEvent.RequestCalendarPermission)
        }
    }

    fun requestLocationPermission() {
        viewModelScope.launch {
            _events.emit(DashboardUiEvent.RequestLocationPermission)
        }
    }

    fun openExactAlarmSettings() = oemHelper.openExactAlarmSettings()
    fun openBatteryOptimizationSettings() = oemHelper.openBatteryOptimizationSettings()
    fun openNotificationListenerSettings() = oemHelper.openNotificationListenerSettings()
    fun openXiaomiAutostartSettings() = oemHelper.openXiaomiAutostartSettings()
    fun openXiaomiOtherPermissions() = oemHelper.openXiaomiOtherPermissions()
    fun openAppDetails() = oemHelper.openAppDetails()

    private fun formatCountdown(nowMillis: Long, targetMillis: Long): String {
        val diffMillis = targetMillis - nowMillis
        if (diffMillis <= 0L) return "Právě teď"
        val totalMinutes = Duration.ofMillis(diffMillis).toMinutes()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        return when {
            days > 0 -> "Za $days d $hours hod $minutes min"
            hours > 0 -> "Za $hours hod $minutes min"
            else -> "Za $minutes min"
        }
    }

    companion object {
        private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(
            "EEEE d. M. 'v' HH:mm",
            Locale.forLanguageTag("cs-CZ")
        )
    }
}
