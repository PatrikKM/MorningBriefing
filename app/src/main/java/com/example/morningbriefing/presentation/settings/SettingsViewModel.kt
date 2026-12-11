package com.example.morningbriefing.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.morningbriefing.data.local.prefs.UserPreferencesRepository
import com.example.morningbriefing.data.system.DeviceLocationProvider
import com.example.morningbriefing.data.system.OemHelper
import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val oemHelper: OemHelper
) : ViewModel() {

    private val healthFlow = MutableStateFlow(oemHelper.getSystemHealthStatus())
    private val locatingFlow = MutableStateFlow(false)

    private val _events = MutableSharedFlow<SettingsUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        userPreferencesRepository.settingsFlow,
        healthFlow,
        locatingFlow
    ) { settings, health, isLocating ->
        SettingsUiState.Success(
            SettingsData(
                settings = settings,
                systemHealth = health,
                cityPresets = DEFAULT_CITY_PRESETS,
                isLocating = isLocating
            )
        ) as SettingsUiState
    }.catch { throwable ->
        emit(SettingsUiState.Error(AppError.DatabaseError(throwable.message)))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState.Loading
    )

    fun refreshHealth() {
        healthFlow.value = oemHelper.getSystemHealthStatus()
    }

    fun setUseDeviceLocation(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateUseDeviceLocation(enabled)
            if (enabled) {
                if (!deviceLocationProvider.hasLocationPermission()) {
                    _events.emit(SettingsUiEvent.RequestLocationPermission)
                } else {
                    refreshCurrentLocationNow()
                }
            }
        }
    }

    fun refreshCurrentLocationNow() {
        if (locatingFlow.value) return
        viewModelScope.launch {
            if (!deviceLocationProvider.hasLocationPermission()) {
                _events.emit(SettingsUiEvent.RequestLocationPermission)
                return@launch
            }
            locatingFlow.value = true
            val location = runCatching { deviceLocationProvider.fetchCurrentLocation() }.getOrNull()
            locatingFlow.value = false
            if (location != null) {
                userPreferencesRepository.saveLastKnownLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    locationName = location.localityName,
                    updatedAtMillis = location.timestampMillis
                )
                val label = location.localityName
                    ?: String.format(java.util.Locale.ROOT, "%.3f, %.3f", location.latitude, location.longitude)
                _events.emit(SettingsUiEvent.ShowMessage("Poloha aktualizována: $label"))
            } else {
                _events.emit(
                    SettingsUiEvent.ShowMessage("Nepodařilo se určit aktuální polohu. Zkontrolujte zapnutou GPS.")
                )
            }
        }
    }

    fun updateCity(slug: String, displayName: String) {
        viewModelScope.launch {
            if (slug.isBlank() || displayName.isBlank()) {
                _events.emit(SettingsUiEvent.ShowMessage("Vyplňte název města i slug pro In-počasí."))
                return@launch
            }
            userPreferencesRepository.updateCity(slug, displayName)
            _events.emit(SettingsUiEvent.ShowMessage("Město pro počasí uloženo: $displayName"))
        }
    }

    fun addRssFeed(url: String) {
        viewModelScope.launch {
            val clean = url.trim()
            if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
                _events.emit(SettingsUiEvent.ShowMessage("Zadejte platnou URL RSS zdroje (https://...)."))
                return@launch
            }
            val current = userPreferencesRepository.getSettingsSnapshot().rssFeeds
            userPreferencesRepository.updateRssFeeds(current + clean)
            _events.emit(SettingsUiEvent.ShowMessage("RSS zdroj přidán."))
        }
    }

    fun removeRssFeed(url: String) {
        viewModelScope.launch {
            val current = userPreferencesRepository.getSettingsSnapshot().rssFeeds
            val updated = current.filterNot { it == url }
            if (updated.isEmpty()) {
                _events.emit(SettingsUiEvent.ShowMessage("Musí zůstat alespoň jeden RSS zdroj."))
                return@launch
            }
            userPreferencesRepository.updateRssFeeds(updated)
        }
    }

    fun resetDefaultFeeds() {
        viewModelScope.launch {
            userPreferencesRepository.updateRssFeeds(UserSettings.DEFAULT_RSS_FEEDS)
            _events.emit(SettingsUiEvent.ShowMessage("Obnoveny výchozí české RSS kanály (ČT24, iROZHLAS)."))
        }
    }

    fun updateTtsSettings(speechRate: Float, pitch: Float) {
        viewModelScope.launch {
            userPreferencesRepository.updateTtsSettings(speechRate, pitch)
        }
    }

    fun updateAlarmVolume(volumePercent: Int, overrideVolume: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateAlarmVolume(volumePercent, overrideVolume)
        }
    }

    fun updateMaxNewsHeadlines(count: Int) {
        viewModelScope.launch {
            userPreferencesRepository.updateMaxNewsHeadlines(count)
        }
    }

    fun updateSectionFlags(
        includeWeather: Boolean,
        includeNews: Boolean,
        includeCalendar: Boolean,
        includeTasks: Boolean,
        includePackages: Boolean,
        includePrices: Boolean
    ) {
        viewModelScope.launch {
            userPreferencesRepository.updateSectionFlags(
                includeWeather = includeWeather,
                includeNews = includeNews,
                includeCalendar = includeCalendar,
                includeTasks = includeTasks,
                includePackages = includePackages,
                includePrices = includePrices
            )
        }
    }

    fun openTtsSettings() = oemHelper.openTtsSettings()
    fun openBatteryOptimizationSettings() = oemHelper.openBatteryOptimizationSettings()
    fun openExactAlarmSettings() = oemHelper.openExactAlarmSettings()
    fun openNotificationListenerSettings() = oemHelper.openNotificationListenerSettings()
    fun openAppNotificationSettings() = oemHelper.openAppNotificationSettings()
    fun openXiaomiAutostartSettings() = oemHelper.openXiaomiAutostartSettings()
    fun openXiaomiOtherPermissions() = oemHelper.openXiaomiOtherPermissions()
    fun openAppDetails() = oemHelper.openAppDetails()

    companion object {
        val DEFAULT_CITY_PRESETS = listOf(
            CityPreset("praha", "Praha"),
            CityPreset("brno", "Brno"),
            CityPreset("ostrava", "Ostrava"),
            CityPreset("plzen", "Plzeň"),
            CityPreset("liberec", "Liberec"),
            CityPreset("olomouc", "Olomouc")
        )
    }
}
