package com.example.morningbriefing.presentation.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.morningbriefing.domain.model.DaySchedule
import com.example.morningbriefing.ui.theme.ColorfulSectionCard
import com.example.morningbriefing.ui.theme.GradientHeroCard
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.SunriseAmber
import com.example.morningbriefing.ui.theme.SunriseCoral
import com.example.morningbriefing.ui.theme.VioletAccent
import com.example.morningbriefing.ui.theme.VioletEnd
import com.example.morningbriefing.ui.theme.VioletStart
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onDismissDateSheet: () -> Unit,
    onSaveDaySchedule: (LocalDate, Boolean, Int, Int) -> Unit,
    onOpenBatchSheet: () -> Unit,
    onDismissBatchSheet: () -> Unit,
    onApplyBatch: (BatchScope, Boolean, Int, Int) -> Unit,
    onRequestExactAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        CalendarUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletAccent)
            }
        }
        is CalendarUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.errorType.toCzechMessage(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
        is CalendarUiState.Success -> {
            CalendarContent(
                data = uiState.data,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onJumpToToday = onJumpToToday,
                onSelectDate = onSelectDate,
                onOpenBatchSheet = onOpenBatchSheet,
                onRequestExactAlarm = onRequestExactAlarm,
                modifier = modifier
            )

            val selectedSchedule = uiState.data.selectedSchedule
            if (uiState.data.selectedDate != null && selectedSchedule != null) {
                DayScheduleBottomSheet(
                    date = uiState.data.selectedDate,
                    initialSchedule = selectedSchedule,
                    onDismiss = onDismissDateSheet,
                    onSave = { enabled, hour, minute ->
                        onSaveDaySchedule(uiState.data.selectedDate, enabled, hour, minute)
                    }
                )
            }

            if (uiState.data.isBatchSheetOpen) {
                BatchScheduleBottomSheet(
                    onDismiss = onDismissBatchSheet,
                    onApply = onApplyBatch
                )
            }
        }
    }
}

@Composable
private fun CalendarContent(
    data: CalendarData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenBatchSheet: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val today = remember { LocalDate.now() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!data.canScheduleExactAlarms) {
            ColorfulSectionCard(accentColor = RoseAccent) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = RoseAccent
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chybí oprávnění pro přesné budíky",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoseAccent
                        )
                        Text(
                            text = "Pro spolehlivé probuzení v režimu Doze povolte přesné budíky.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    TextButton(onClick = onRequestExactAlarm) {
                        Text("Povolit", color = RoseAccent)
                    }
                }
            }
        }

        // Indigo-Violet Gradient Hero Header
        GradientHeroCard(colors = listOf(VioletStart, VioletEnd)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEJBLIŽŠÍ NAPLÁNOVANÉ HLÁŠENÍ",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = data.nextAlarmLabel ?: "Žádný aktivní budík v budoucnu",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Button(
                    onClick = onOpenBatchSheet,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = VioletStart
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hromadné", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Monthly Calendar Card
        ColorfulSectionCard(accentColor = VioletAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Předchozí měsíc",
                            tint = VioletAccent
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${czechMonthNominative(data.visibleMonth.monthValue)} ${data.visibleMonth.year}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(onClick = onJumpToToday) {
                            Text("Dnešní měsíc", color = VioletAccent)
                        }
                    }
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Následující měsíc",
                            tint = VioletAccent
                        )
                    }
                }

                val weekdayLabels = listOf("Po", "Út", "St", "Čt", "Pá", "So", "Ne")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekdayLabels.forEachIndexed { idx, label ->
                        val isWeekend = idx >= 5
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isWeekend) RoseAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                MonthlyGrid(
                    month = data.visibleMonth,
                    today = today,
                    schedulesByDate = data.schedulesByDate,
                    onSelectDate = onSelectDate
                )
            }
        }

        Text(
            text = "Klepnutím na libovolný den nastavíte individuální čas buzení nebo hlášení pro dané datum vypnete.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthlyGrid(
    month: YearMonth,
    today: LocalDate,
    schedulesByDate: Map<LocalDate, DaySchedule>,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOfMonth = month.atDay(1)
    val leadingEmptyCells = firstDayOfMonth.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val totalCells = leadingEmptyCells + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNumber = cellIndex - leadingEmptyCells + 1
                    if (dayNumber in 1..daysInMonth) {
                        val date = month.atDay(dayNumber)
                        val schedule = schedulesByDate[date]
                        CalendarDayCell(
                            date = date,
                            isToday = date == today,
                            isPast = date.isBefore(today),
                            schedule = schedule,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.88f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    isPast: Boolean,
    schedule: DaySchedule?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = schedule?.isEnabled == true
    val containerColor = when {
        isActive -> SunriseCoral.copy(alpha = if (isPast) 0.10f else 0.18f)
        isToday -> VioletAccent.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isPast) 0.45f else 0.85f)
    }
    val contentColor = when {
        isActive -> SunriseCoral
        isToday -> VioletAccent
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = if (isPast) 0.48f else 1f)
    }
    val border = when {
        isToday -> BorderStroke(2.dp, SunriseCoral)
        isActive -> BorderStroke(1.dp, SunriseCoral.copy(alpha = 0.45f))
        else -> null
    }

    Surface(
        modifier = modifier
            .aspectRatio(0.88f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isActive) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
            if (schedule != null && schedule.isEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.horizontalGradient(listOf(SunriseCoral, SunriseAmber)))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = schedule.formattedTime(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = if (schedule != null) "Vyp" else "—",
                    fontSize = 10.sp,
                    color = contentColor.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayScheduleBottomSheet(
    date: LocalDate,
    initialSchedule: DaySchedule,
    onDismiss: () -> Unit,
    onSave: (Boolean, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isEnabled by remember(date) { mutableStateOf(initialSchedule.isEnabled) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialSchedule.hour,
        initialMinute = initialSchedule.minute,
        is24Hour = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Plán pro ${date.dayOfMonth}. ${date.monthValue}. ${date.year}",
                style = MaterialTheme.typography.titleLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnabled) "Ranní hlášení aktivní" else "Hlášení pro tento den vypnuto",
                    style = MaterialTheme.typography.titleMedium
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { isEnabled = it }
                )
            }

            if (isEnabled) {
                TimePicker(state = timePickerState)
            } else {
                Text(
                    text = "Budík se v tento den nespustí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Zrušit")
                }
                Button(
                    onClick = {
                        onSave(isEnabled, timePickerState.hour, timePickerState.minute)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Uložit")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchScheduleBottomSheet(
    onDismiss: () -> Unit,
    onApply: (BatchScope, Boolean, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedScope by remember { mutableStateOf(BatchScope.WEEKDAYS_IN_MONTH) }
    var isEnabled by remember { mutableStateOf(true) }
    val timePickerState = rememberTimePickerState(
        initialHour = 6,
        initialMinute = 45,
        is24Hour = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Hromadné nastavení dnů",
                style = MaterialTheme.typography.titleLarge
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BatchScope.entries.forEach { scope ->
                    FilterChip(
                        selected = selectedScope == scope,
                        onClick = { selectedScope = scope },
                        label = { Text(scope.label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnabled) "Zapnout budík na vybrané dny" else "Vypnout vybrané dny",
                    style = MaterialTheme.typography.titleMedium
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { isEnabled = it }
                )
            }

            if (isEnabled) {
                TimePicker(state = timePickerState)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Zrušit")
                }
                Button(
                    onClick = {
                        onApply(selectedScope, isEnabled, timePickerState.hour, timePickerState.minute)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Použít")
                }
            }
        }
    }
}

private fun czechMonthNominative(month: Int): String = when (month) {
    1 -> "Leden"
    2 -> "Únor"
    3 -> "Březen"
    4 -> "Duben"
    5 -> "Květen"
    6 -> "Červen"
    7 -> "Červenec"
    8 -> "Srpen"
    9 -> "Září"
    10 -> "Říjen"
    11 -> "Listopad"
    12 -> "Prosinec"
    else -> ""
}
