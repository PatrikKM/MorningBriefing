package com.example.morningbriefing.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.morningbriefing.data.repository.AlertRepository
import com.example.morningbriefing.data.repository.TaskRepository
import com.example.morningbriefing.data.system.OemHelper
import com.example.morningbriefing.domain.model.AppError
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
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alertRepository: AlertRepository,
    private val oemHelper: OemHelper
) : ViewModel() {

    private val addDialogOpenFlow = MutableStateFlow(false)
    private val listenerEnabledFlow = MutableStateFlow(oemHelper.getSystemHealthStatus().isNotificationListenerEnabled)

    private val _events = MutableSharedFlow<TasksUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeAllTasks(),
        alertRepository.observeAlerts(),
        listenerEnabledFlow,
        addDialogOpenFlow
    ) { tasks, alerts, listenerEnabled, dialogOpen ->
        TasksUiState.Success(
            TasksData(
                tasks = tasks,
                alerts = alerts,
                isNotificationListenerEnabled = listenerEnabled,
                isAddTaskDialogOpen = dialogOpen
            )
        ) as TasksUiState
    }.catch { throwable ->
        emit(TasksUiState.Error(AppError.DatabaseError(throwable.message)))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TasksUiState.Loading
    )

    fun refreshListenerStatus() {
        listenerEnabledFlow.value = oemHelper.getSystemHealthStatus().isNotificationListenerEnabled
    }

    fun openAddTaskDialog() {
        addDialogOpenFlow.value = true
    }

    fun dismissAddTaskDialog() {
        addDialogOpenFlow.value = false
    }

    fun addTask(title: String, notes: String, dueDate: LocalDate) {
        viewModelScope.launch {
            if (title.isBlank()) {
                _events.emit(TasksUiEvent.ShowMessage("Zadejte název úkolu."))
                return@launch
            }
            taskRepository.addTask(title = title, notes = notes, dueDate = dueDate)
            addDialogOpenFlow.value = false
            _events.emit(TasksUiEvent.ShowMessage("Úkol uložen."))
        }
    }

    fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        viewModelScope.launch {
            taskRepository.setTaskCompleted(taskId, completed)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
        }
    }

    fun deleteCompletedTasks() {
        viewModelScope.launch {
            taskRepository.deleteCompletedTasks()
            _events.emit(TasksUiEvent.ShowMessage("Dokončené úkoly smazány."))
        }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            alertRepository.markAllRead()
            _events.emit(TasksUiEvent.ShowMessage("Všechna upozornění označena jako přečtená."))
        }
    }

    fun deleteAlert(alertId: Long) {
        viewModelScope.launch {
            alertRepository.deleteAlert(alertId)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            alertRepository.clearAllAlerts()
            _events.emit(TasksUiEvent.ShowMessage("Záznam upozornění vymazán."))
        }
    }

    fun openNotificationListenerSettings() {
        oemHelper.openNotificationListenerSettings()
    }
}
