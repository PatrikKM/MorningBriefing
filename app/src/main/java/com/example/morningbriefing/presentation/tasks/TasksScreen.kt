package com.example.morningbriefing.presentation.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.morningbriefing.domain.model.AlertCategory
import com.example.morningbriefing.domain.model.PackageAlert
import com.example.morningbriefing.domain.model.TaskItem
import com.example.morningbriefing.ui.theme.AmberAccent
import com.example.morningbriefing.ui.theme.ColorfulSectionCard
import com.example.morningbriefing.ui.theme.EmeraldAccent
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.SectionHeaderBadge
import com.example.morningbriefing.ui.theme.StatusPill
import com.example.morningbriefing.ui.theme.SunriseCoral
import com.example.morningbriefing.ui.theme.TealAccent
import com.example.morningbriefing.ui.theme.VioletAccent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    onOpenAddTask: () -> Unit,
    onDismissAddTask: () -> Unit,
    onAddTask: (String, String, LocalDate) -> Unit,
    onToggleTask: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onDeleteCompletedTasks: () -> Unit,
    onMarkAllAlertsRead: () -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onClearAllAlerts: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        TasksUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EmeraldAccent)
            }
        }
        is TasksUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.errorType.toCzechMessage(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        is TasksUiState.Success -> {
            val data = uiState.data
            Scaffold(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.background,
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = onOpenAddTask,
                        containerColor = EmeraldAccent,
                        contentColor = Color.White
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Přidat úkol")
                    }
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeaderBadge(
                            icon = Icons.Default.TaskAlt,
                            title = "Lokální úkoly",
                            subtitle = "${data.tasks.count { !it.isCompleted }} aktivních úkolů",
                            accentColor = EmeraldAccent,
                            trailing = if (data.tasks.any { it.isCompleted }) {
                                {
                                    TextButton(onClick = onDeleteCompletedTasks) {
                                        Text("Smazat hotové", color = EmeraldAccent)
                                    }
                                }
                            } else {
                                null
                            }
                        )
                    }

                    if (data.tasks.isEmpty()) {
                        item {
                            ColorfulSectionCard(accentColor = EmeraldAccent) {
                                Text(
                                    text = "Zatím nemáte žádné úkoly. Přidejte úkol tlačítkem + a hlásič ho ráno přečte.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(data.tasks, key = { "task_${it.id}" }) { task ->
                            TaskRowCard(
                                task = task,
                                onToggle = { checked -> onToggleTask(task.id, checked) },
                                onDelete = { onDeleteTask(task.id) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        SectionHeaderBadge(
                            icon = Icons.Default.LocalShipping,
                            title = "Zachycené balíky a slevy",
                            subtitle = "${data.alerts.count { !it.isRead }} nepřečtených",
                            accentColor = TealAccent,
                            trailing = if (data.alerts.isNotEmpty()) {
                                {
                                    Row {
                                        TextButton(onClick = onMarkAllAlertsRead) {
                                            Text("Přečteno", color = TealAccent)
                                        }
                                        TextButton(onClick = onClearAllAlerts) {
                                            Text("Vymazat", color = RoseAccent)
                                        }
                                    }
                                }
                            } else {
                                null
                            }
                        )
                    }

                    if (!data.isNotificationListenerEnabled) {
                        item {
                            ColorfulSectionCard(accentColor = AmberAccent) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = AmberAccent
                                        )
                                        Text(
                                            text = "Přístup k oznámením není aktivní",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Text(
                                        text = "Pro automatické zachytávání zásilek (Zásilkovna, Balíkovna, PPL, DPD, Alza, SMS) povolte přístup k oznámením.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Button(
                                        onClick = onOpenListenerSettings,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AmberAccent,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("Povolit v systému")
                                    }
                                }
                            }
                        }
                    }

                    if (data.alerts.isEmpty()) {
                        item {
                            ColorfulSectionCard(accentColor = TealAccent) {
                                Text(
                                    text = "Zatím nejsou zachycena žádná upozornění na balíky ani slevy.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(data.alerts, key = { "alert_${it.id}" }) { alert ->
                            CapturedAlertCard(
                                alert = alert,
                                onDelete = { onDeleteAlert(alert.id) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }

            if (data.isAddTaskDialogOpen) {
                AddTaskDialog(
                    onDismiss = onDismissAddTask,
                    onSave = onAddTask
                )
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: TaskItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val (dateLabel, dateAccent) = when {
        task.isCompleted -> "Hotovo" to EmeraldAccent
        !task.dueDate.isAfter(today) -> "Dnes" to SunriseCoral
        task.dueDate == today.plusDays(1) -> "Zítra" to AmberAccent
        else -> "${task.dueDate.dayOfMonth}. ${task.dueDate.monthValue}." to VioletAccent
    }

    ColorfulSectionCard(accentColor = if (task.isCompleted) EmeraldAccent else dateAccent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(dateAccent)
            )
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = onToggle,
                colors = CheckboxDefaults.colors(checkedColor = EmeraldAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = dateLabel,
                    containerColor = dateAccent.copy(alpha = 0.16f),
                    contentColor = dateAccent
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Smazat úkol",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CapturedAlertCard(
    alert: PackageAlert,
    onDelete: () -> Unit
) {
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("d. M. HH:mm", Locale.forLanguageTag("cs-CZ"))
    }
    val formattedTime = remember(alert.capturedAtMillis) {
        Instant.ofEpochMilli(alert.capturedAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(timeFormatter)
    }

    val categoryColor = if (alert.category == AlertCategory.PRICE) RoseAccent else TealAccent

    ColorfulSectionCard(accentColor = categoryColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (alert.category == AlertCategory.PRICE) {
                        Icons.Default.Sell
                    } else {
                        Icons.Default.LocalShipping
                    },
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${alert.sourceAppName} • $formattedTime",
                        style = MaterialTheme.typography.labelMedium,
                        color = categoryColor
                    )
                    if (!alert.isRead) {
                        StatusPill(
                            text = "NOVÉ",
                            containerColor = categoryColor,
                            contentColor = Color.White
                        )
                    }
                }
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.titleMedium
                )
                if (alert.text.isNotBlank()) {
                    Text(
                        text = alert.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Odstranit upozornění")
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, LocalDate) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dayOffset by remember { mutableIntStateOf(0) }
    val today = remember { LocalDate.now() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nový úkol") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Název úkolu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Poznámka (volitelné)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Termín:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Dnes", 1 to "Zítra", 2 to "+2 dny", 3 to "+3 dny").forEach { (offset, label) ->
                        FilterChip(
                            selected = dayOffset == offset,
                            onClick = { dayOffset = offset },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes, today.plusDays(dayOffset.toLong())) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = Color.White
                )
            ) {
                Text("Uložit")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}
