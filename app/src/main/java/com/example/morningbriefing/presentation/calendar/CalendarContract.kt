package com.example.morningbriefing.presentation.calendar

import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.DaySchedule
import java.time.LocalDate
import java.time.YearMonth

enum class BatchScope(val label: String) {
    WEEKDAYS_IN_MONTH("Pracovní dny v měsíci"),
    WEEKENDS_IN_MONTH("Víkendy v měsíci"),
    ALL_DAYS_IN_MONTH("Celý vybraný měsíc"),
    NEXT_30_DAYS_WEEKDAYS("Pracovní dny (příštích 30 dní)")
}

data class CalendarData(
    val visibleMonth: YearMonth,
    val schedulesByDate: Map<LocalDate, DaySchedule>,
    val selectedDate: LocalDate?,
    val selectedSchedule: DaySchedule?,
    val isBatchSheetOpen: Boolean,
    val nextAlarmLabel: String?,
    val canScheduleExactAlarms: Boolean
)

sealed interface CalendarUiState {
    data object Loading : CalendarUiState
    data class Success(val data: CalendarData) : CalendarUiState
    data class Error(val errorType: AppError) : CalendarUiState
}

sealed interface CalendarUiEvent {
    data class ShowMessage(val message: String) : CalendarUiEvent
    data object OpenExactAlarmSettings : CalendarUiEvent
}
