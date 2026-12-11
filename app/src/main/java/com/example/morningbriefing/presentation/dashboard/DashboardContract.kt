package com.example.morningbriefing.presentation.dashboard

import com.example.morningbriefing.data.system.SystemHealthStatus
import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.DailyBriefing
import com.example.morningbriefing.domain.model.PlaybackStatus

data class DashboardData(
    val nextAlarmTimeLabel: String?,
    val nextAlarmCountdownLabel: String?,
    val playbackStatus: PlaybackStatus,
    val previewBriefing: DailyBriefing?,
    val cachedSummary: String,
    val isPreviewLoading: Boolean,
    val isPreviewExpanded: Boolean,
    val useDeviceLocation: Boolean,
    val activeWeatherLocationLabel: String,
    val systemHealth: SystemHealthStatus
)

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(val data: DashboardData) : DashboardUiState
    data class Error(val errorType: AppError) : DashboardUiState
}

sealed interface DashboardUiEvent {
    data class ShowMessage(val message: String) : DashboardUiEvent
    data object RequestPostNotificationsPermission : DashboardUiEvent
    data object RequestCalendarPermission : DashboardUiEvent
    data object RequestLocationPermission : DashboardUiEvent
}
