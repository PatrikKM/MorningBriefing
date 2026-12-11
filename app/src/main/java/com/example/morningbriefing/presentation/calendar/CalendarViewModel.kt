package com.example.morningbriefing.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.morningbriefing.data.repository.ScheduleRepository
import com.example.morningbriefing.data.system.OemHelper
import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.DaySchedule
import com.example.morningbriefing.domain.usecase.AlarmScheduleResult
import com.example.morningbriefing.domain.usecase.ScheduleNextAlarmUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val scheduleNextAlarmUseCase: ScheduleNextAlarmUseCase,
    private val oemHelper: OemHelper
) : ViewModel() {

    private val visibleMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val batchSheetOpenFlow = MutableStateFlow(false)
    private val nextAlarmLabelFlow = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<CalendarUiEvent>()
    val events = _events.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val schedulesForMonthFlow = visibleMonthFlow.flatMapLatest { month ->
        scheduleRepository.observeMonth(month)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        visibleMonthFlow,
        schedulesForMonthFlow,
        selectedDateFlow,
        batchSheetOpenFlow,
        nextAlarmLabelFlow
    ) { month, schedules, selectedDate, isBatchOpen, nextAlarmLabel ->
        val selectedSchedule = selectedDate?.let { date ->
            schedules[date] ?: DaySchedule(
                isoDate = date,
                isEnabled = false,
                hour = 7,
                minute = 0
            )
        }
        val health = oemHelper.getSystemHealthStatus()
        CalendarUiState.Success(
            CalendarData(
                visibleMonth = month,
                schedulesByDate = schedules,
                selectedDate = selectedDate,
                selectedSchedule = selectedSchedule,
                isBatchSheetOpen = isBatchOpen,
                nextAlarmLabel = nextAlarmLabel,
                canScheduleExactAlarms = health.canScheduleExactAlarms
            )
        ) as CalendarUiState
    }.catch { throwable ->
        emit(CalendarUiState.Error(AppError.DatabaseError(throwable.message)))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CalendarUiState.Loading
    )

    init {
        refreshNextAlarmPreview()
    }

    fun refreshNextAlarmPreview() {
        viewModelScope.launch {
            val next = scheduleNextAlarmUseCase.getNextPlannedAlarm()
            val formatter = DateTimeFormatter.ofPattern("d. M. yyyy 'v' HH:mm", Locale.forLanguageTag("cs-CZ"))
            nextAlarmLabelFlow.value = next?.let {
                val localDateTime = it.schedule.isoDate.atTime(it.schedule.hour, it.schedule.minute)
                localDateTime.format(formatter)
            }
        }
    }

    fun previousMonth() {
        visibleMonthFlow.value = visibleMonthFlow.value.minusMonths(1)
    }

    fun nextMonth() {
        visibleMonthFlow.value = visibleMonthFlow.value.plusMonths(1)
    }

    fun jumpToCurrentMonth() {
        visibleMonthFlow.value = YearMonth.now()
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun dismissDateSheet() {
        selectedDateFlow.value = null
    }

    fun openBatchSheet() {
        batchSheetOpenFlow.value = true
    }

    fun dismissBatchSheet() {
        batchSheetOpenFlow.value = false
    }

    fun saveDaySchedule(date: LocalDate, isEnabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            runCatching {
                scheduleRepository.upsertSchedule(
                    DaySchedule(
                        isoDate = date,
                        isEnabled = isEnabled,
                        hour = hour,
                        minute = minute
                    )
                )
            }.onFailure {
                _events.emit(CalendarUiEvent.ShowMessage("Nepodařilo se uložit plán pro vybraný den."))
                return@launch
            }
            selectedDateFlow.value = null
            rescheduleAndNotify(
                if (isEnabled) {
                    "Budík pro ${date.dayOfMonth}. ${date.monthValue}. nastaven na %02d:%02d.".format(hour, minute)
                } else {
                    "Budík pro ${date.dayOfMonth}. ${date.monthValue}. vypnut."
                }
            )
        }
    }

    fun applyBatchSchedule(scope: BatchScope, isEnabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            val month = visibleMonthFlow.value
            val today = LocalDate.now()
            val targetDates = when (scope) {
                BatchScope.WEEKDAYS_IN_MONTH -> datesInMonth(month).filter {
                    !it.isBefore(today) && it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY
                }
                BatchScope.WEEKENDS_IN_MONTH -> datesInMonth(month).filter {
                    !it.isBefore(today) && (it.dayOfWeek == DayOfWeek.SATURDAY || it.dayOfWeek == DayOfWeek.SUNDAY)
                }
                BatchScope.ALL_DAYS_IN_MONTH -> datesInMonth(month).filter { !it.isBefore(today) }
                BatchScope.NEXT_30_DAYS_WEEKDAYS -> (0L until 30L).map { today.plusDays(it) }
                    .filter { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }
            }

            if (targetDates.isEmpty()) {
                batchSheetOpenFlow.value = false
                _events.emit(CalendarUiEvent.ShowMessage("Ve zvoleném rozsahu nejsou žádné budoucí dny."))
                return@launch
            }

            val items = targetDates.map { date ->
                DaySchedule(
                    isoDate = date,
                    isEnabled = isEnabled,
                    hour = hour,
                    minute = minute
                )
            }

            runCatching {
                scheduleRepository.upsertBatch(items)
            }.onFailure {
                _events.emit(CalendarUiEvent.ShowMessage("Hromadné uložení selhalo."))
                return@launch
            }

            batchSheetOpenFlow.value = false
            rescheduleAndNotify(
                if (isEnabled) {
                    "Hromadně nastaveno ${items.size} dnů na %02d:%02d.".format(hour, minute)
                } else {
                    "Hromadně vypnuto ${items.size} dnů."
                }
            )
        }
    }

    fun onRequestExactAlarmPermission() {
        oemHelper.openExactAlarmSettings()
    }

    private suspend fun rescheduleAndNotify(successMessage: String) {
        val result = scheduleNextAlarmUseCase()
        refreshNextAlarmPreview()
        when (result) {
            is AlarmScheduleResult.PermissionMissing -> {
                _events.emit(CalendarUiEvent.OpenExactAlarmSettings)
                _events.emit(
                    CalendarUiEvent.ShowMessage(
                        "Plán uložen, ale chybí oprávnění pro přesné budíky."
                    )
                )
            }
            is AlarmScheduleResult.Scheduled,
            AlarmScheduleResult.NoUpcomingSchedule -> {
                _events.emit(CalendarUiEvent.ShowMessage(successMessage))
            }
        }
    }

    private fun datesInMonth(month: YearMonth): List<LocalDate> =
        (1..month.lengthOfMonth()).map { month.atDay(it) }
}
