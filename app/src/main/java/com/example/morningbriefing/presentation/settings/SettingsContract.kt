package com.example.morningbriefing.presentation.settings

import com.example.morningbriefing.data.system.SystemHealthStatus
import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.UserSettings

data class CityPreset(
    val slug: String,
    val displayName: String
)

data class SettingsData(
    val settings: UserSettings,
    val systemHealth: SystemHealthStatus,
    val cityPresets: List<CityPreset>,
    val isLocating: Boolean = false
)

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(val data: SettingsData) : SettingsUiState
    data class Error(val errorType: AppError) : SettingsUiState
}

sealed interface SettingsUiEvent {
    data class ShowMessage(val message: String) : SettingsUiEvent
    data object RequestLocationPermission : SettingsUiEvent
}
