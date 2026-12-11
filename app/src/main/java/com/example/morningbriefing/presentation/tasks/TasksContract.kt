package com.example.morningbriefing.presentation.tasks

import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.PackageAlert
import com.example.morningbriefing.domain.model.TaskItem

data class TasksData(
    val tasks: List<TaskItem>,
    val alerts: List<PackageAlert>,
    val isNotificationListenerEnabled: Boolean,
    val isAddTaskDialogOpen: Boolean
)

sealed interface TasksUiState {
    data object Loading : TasksUiState
    data class Success(val data: TasksData) : TasksUiState
    data class Error(val errorType: AppError) : TasksUiState
}

sealed interface TasksUiEvent {
    data class ShowMessage(val message: String) : TasksUiEvent
}
