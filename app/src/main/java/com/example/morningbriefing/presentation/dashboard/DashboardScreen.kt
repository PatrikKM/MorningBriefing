package com.example.morningbriefing.presentation.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.morningbriefing.data.system.SystemHealthStatus
import com.example.morningbriefing.domain.model.PlaybackStatus
import com.example.morningbriefing.domain.model.WeatherReport
import com.example.morningbriefing.ui.theme.AmberAccent
import com.example.morningbriefing.ui.theme.ColorfulSectionCard
import com.example.morningbriefing.ui.theme.EmeraldAccent
import com.example.morningbriefing.ui.theme.GradientHeroCard
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.SectionHeaderBadge
import com.example.morningbriefing.ui.theme.SkyBlueEnd
import com.example.morningbriefing.ui.theme.SkyBlueStart
import com.example.morningbriefing.ui.theme.StatusPill
import com.example.morningbriefing.ui.theme.SunriseAmber
import com.example.morningbriefing.ui.theme.SunriseCoral
import com.example.morningbriefing.ui.theme.TealAccent
import com.example.morningbriefing.ui.theme.VioletAccent

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onStartPlayback: () -> Unit,
    onStopPlayback: () -> Unit,
    onRefreshPreview: () -> Unit,
    onTogglePreviewExpanded: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenXiaomiAutostart: () -> Unit,
    onOpenXiaomiOtherPermissions: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        DashboardUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SunriseCoral)
            }
        }
        is DashboardUiState.Error -> {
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
        is DashboardUiState.Success -> {
            DashboardContent(
                data = uiState.data,
                onStartPlayback = onStartPlayback,
                onStopPlayback = onStopPlayback,
                onRefreshPreview = onRefreshPreview,
                onTogglePreviewExpanded = onTogglePreviewExpanded,
                onNavigateToCalendar = onNavigateToCalendar,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenBatterySettings = onOpenBatterySettings,
                onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                onOpenXiaomiAutostart = onOpenXiaomiAutostart,
                onOpenXiaomiOtherPermissions = onOpenXiaomiOtherPermissions,
                onOpenAppDetails = onOpenAppDetails,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun DashboardContent(
    data: DashboardData,
    onStartPlayback: () -> Unit,
    onStopPlayback: () -> Unit,
    onRefreshPreview: () -> Unit,
    onTogglePreviewExpanded: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenXiaomiAutostart: () -> Unit,
    onOpenXiaomiOtherPermissions: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isPlaying = data.playbackStatus is PlaybackStatus.Preparing ||
        data.playbackStatus is PlaybackStatus.Speaking

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Sunrise Gradient Hero Alarm Card
        GradientHeroCard(colors = listOf(SunriseCoral, SunriseAmber)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DALŠÍ RANNÍ HLÁŠENÍ",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text = data.nextAlarmCountdownLabel ?: "Není naplánováno",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }
                    Surface(
                        onClick = onNavigateToCalendar,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "Kalendář",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (data.nextAlarmTimeLabel != null) {
                    StatusPill(
                        text = data.nextAlarmTimeLabel,
                        containerColor = Color.White.copy(alpha = 0.20f),
                        contentColor = Color.White
                    )
                }

                when (val status = data.playbackStatus) {
                    PlaybackStatus.Idle -> Unit
                    PlaybackStatus.Preparing -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "Připravuji data a hlasový výstup…",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                    is PlaybackStatus.Speaking -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "Čtu (${status.currentSegmentIndex}/${status.totalSegments}): ${status.currentText}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                    is PlaybackStatus.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.28f)
                        ) {
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartPlayback,
                        enabled = !isPlaying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = SunriseCoral,
                            disabledContainerColor = Color.White.copy(alpha = 0.55f),
                            disabledContentColor = SunriseCoral.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test hlášení", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onStopPlayback,
                        enabled = isPlaying,
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            SolidColor(Color.White.copy(alpha = if (isPlaying) 0.9f else 0.45f))
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Zastavit")
                    }
                }
            }
        }

        // 2. Sky-Blue Gradient Live Weather Card (when weather is available)
        val weather = data.previewBriefing?.weather
        if (weather != null) {
            WeatherHeroCard(
                weather = weather,
                useDeviceLocation = data.useDeviceLocation
            )
        }

        // 3. Colorful Daily Snapshot Pills
        val briefing = data.previewBriefing
        if (briefing != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SnapshotStatCard(
                    label = "Kalendář",
                    value = briefing.todayEvents.size.toString(),
                    icon = Icons.Default.CalendarToday,
                    accentColor = VioletAccent,
                    modifier = Modifier.weight(1f)
                )
                SnapshotStatCard(
                    label = "Úkoly",
                    value = briefing.todayTasks.size.toString(),
                    icon = Icons.Default.TaskAlt,
                    accentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                SnapshotStatCard(
                    label = "Balíky",
                    value = briefing.packageAlerts.size.toString(),
                    icon = Icons.Default.LocalShipping,
                    accentColor = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                SnapshotStatCard(
                    label = "Zprávy",
                    value = briefing.news.size.toString(),
                    icon = Icons.Default.Article,
                    accentColor = RoseAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Collapsible Today's Briefing Preview
        ColorfulSectionCard(accentColor = VioletAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val offlineNote = if (data.previewBriefing?.isOffline == true) {
                    "Režim bez připojení k internetu"
                } else if (data.useDeviceLocation) {
                    "Poloha: ${data.activeWeatherLocationLabel}"
                } else {
                    data.activeWeatherLocationLabel
                }

                SectionHeaderBadge(
                    icon = Icons.Default.AutoAwesome,
                    title = "Náhled dnešního hlášení",
                    subtitle = offlineNote,
                    accentColor = VioletAccent,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (data.isPreviewLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = VioletAccent
                                )
                            } else {
                                IconButton(onClick = onRefreshPreview) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Obnovit náhled",
                                        tint = VioletAccent
                                    )
                                }
                            }
                            IconButton(onClick = onTogglePreviewExpanded) {
                                Icon(
                                    imageVector = if (data.isPreviewExpanded) {
                                        Icons.Default.ExpandLess
                                    } else {
                                        Icons.Default.ExpandMore
                                    },
                                    contentDescription = "Rozbalit nebo sbalit náhled"
                                )
                            }
                        }
                    }
                )

                AnimatedVisibility(visible = data.isPreviewExpanded) {
                    val previewText = data.previewBriefing?.fullTranscript
                        ?: data.cachedSummary.ifBlank { "Klepněte na obnovení pro vygenerování náhledu." }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VioletAccent.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        // 5. Permission & OEM Health Card
        SystemHealthCard(
            health = data.systemHealth,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onRequestCalendarPermission = onRequestCalendarPermission,
            onRequestLocationPermission = onRequestLocationPermission,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenBatterySettings = onOpenBatterySettings,
            onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
            onOpenAppDetails = onOpenAppDetails
        )

        // 6. Dedicated Xiaomi HyperOS Checklist Card
        if (data.systemHealth.isXiaomi) {
            XiaomiHyperOsChecklistCard(
                isIgnoringBattery = data.systemHealth.isIgnoringBatteryOptimizations,
                onOpenXiaomiAutostart = onOpenXiaomiAutostart,
                onOpenBatterySettings = onOpenBatterySettings,
                onOpenXiaomiOtherPermissions = onOpenXiaomiOtherPermissions,
                onOpenAppDetails = onOpenAppDetails
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeatherHeroCard(
    weather: WeatherReport,
    useDeviceLocation: Boolean
) {
    val weatherIcon = pickWeatherIcon(weather.condition)
    GradientHeroCard(colors = listOf(SkyBlueStart, SkyBlueEnd)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (useDeviceLocation) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = weather.cityName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                StatusPill(
                    text = if (useDeviceLocation) "GPS počasí" else "Vybrané město",
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weather.currentTempC?.let { "$it °C" } ?: "— °C",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = weather.condition,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (weather.minTempC != null && weather.maxTempC != null) {
                    StatusPill(
                        text = "Den: ${weather.minTempC} až ${weather.maxTempC} °C",
                        containerColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                }
                weather.windSummary?.takeIf { it.isNotBlank() }?.let { wind ->
                    StatusPill(
                        text = wind,
                        containerColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                }
                weather.precipitationSummary?.takeIf { it.isNotBlank() }?.let { precip ->
                    StatusPill(
                        text = precip,
                        containerColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapshotStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    ColorfulSectionCard(
        accentColor = accentColor,
        cornerRadius = 16.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SystemHealthCard(
    health: SystemHealthStatus,
    onRequestNotificationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAppDetails: () -> Unit
) {
    ColorfulSectionCard(accentColor = SkyBlueStart) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderBadge(
                icon = Icons.Default.Shield,
                title = "Oprávnění a stav systému",
                subtitle = "Zařízení: ${health.manufacturerLabel}",
                accentColor = SkyBlueStart
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            HealthCheckRow(
                label = "Přesné budíky (Doze)",
                isOk = health.canScheduleExactAlarms,
                actionLabel = "Nastavit",
                onAction = onOpenExactAlarmSettings
            )
            HealthCheckRow(
                label = "Bez omezení baterie",
                isOk = health.isIgnoringBatteryOptimizations,
                actionLabel = "Povolit",
                onAction = onOpenBatterySettings
            )
            HealthCheckRow(
                label = "Oznámení přehrávání",
                isOk = health.hasPostNotificationsPermission,
                actionLabel = "Povolit",
                onAction = onRequestNotificationPermission
            )
            HealthCheckRow(
                label = "Čtení systémového kalendáře",
                isOk = health.hasCalendarPermission,
                actionLabel = "Povolit",
                onAction = onRequestCalendarPermission
            )
            HealthCheckRow(
                label = "Poloha pro počasí (GPS)",
                isOk = health.hasLocationPermission,
                actionLabel = "Povolit",
                onAction = onRequestLocationPermission
            )
            if (health.hasLocationPermission && !health.hasBackgroundLocationPermission) {
                HealthCheckRow(
                    label = "Poloha na pozadí (vždy při probuzení)",
                    isOk = false,
                    actionLabel = "Nastavit",
                    onAction = onOpenAppDetails
                )
            }
            HealthCheckRow(
                label = "Sledování notifikací (balíky a slevy)",
                isOk = health.isNotificationListenerEnabled,
                actionLabel = "Otevřít",
                onAction = onOpenNotificationListenerSettings
            )
        }
    }
}

@Composable
private fun HealthCheckRow(
    label: String,
    isOk: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (isOk) EmeraldAccent.copy(alpha = 0.16f) else RoseAccent.copy(alpha = 0.16f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isOk) EmeraldAccent else RoseAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (!isOk) {
            FilledTonalButton(
                onClick = onAction,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = SunriseCoral.copy(alpha = 0.16f),
                    contentColor = SunriseCoral
                )
            ) {
                Text(actionLabel)
            }
        } else {
            StatusPill(
                text = "OK",
                containerColor = EmeraldAccent.copy(alpha = 0.16f),
                contentColor = EmeraldAccent
            )
        }
    }
}

@Composable
private fun XiaomiHyperOsChecklistCard(
    isIgnoringBattery: Boolean,
    onOpenXiaomiAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenXiaomiOtherPermissions: () -> Unit,
    onOpenAppDetails: () -> Unit
) {
    ColorfulSectionCard(accentColor = AmberAccent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderBadge(
                icon = Icons.Default.Warning,
                title = "Nastavení pro Xiaomi HyperOS",
                subtitle = "Pro 100% spolehlivé ranní buzení v režimu spánku",
                accentColor = AmberAccent
            )

            HyperOsStepRow(
                stepNumber = "1",
                text = "Povolit Automatické spuštění (Autostart)",
                buttonText = "Otevřít",
                onClick = onOpenXiaomiAutostart
            )
            HyperOsStepRow(
                stepNumber = "2",
                text = "Spořič baterie: Bez omezení" + if (isIgnoringBattery) " (OK)" else "",
                buttonText = "Nastavit",
                onClick = onOpenBatterySettings
            )
            HyperOsStepRow(
                stepNumber = "3",
                text = "Další oprávnění: Zobrazovat na zamykací obrazovce",
                buttonText = "Otevřít",
                onClick = onOpenXiaomiOtherPermissions
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "4. Tip: V přehledu nedávných aplikací (Recents) podržte kartu Ranní Hlásič a zamkněte ji ikonou zámku.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenAppDetails) {
                    Text("Detail", color = AmberAccent)
                }
            }
        }
    }
}

@Composable
private fun HyperOsStepRow(
    stepNumber: String,
    text: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(AmberAccent.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AmberAccent
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = AmberAccent,
                contentColor = Color.White
            )
        ) {
            Text(buttonText)
        }
    }
}

private fun pickWeatherIcon(condition: String): ImageVector {
    val lower = condition.lowercase()
    return when {
        lower.contains("sněh") || lower.contains("sněž") -> Icons.Default.AcUnit
        lower.contains("déšť") || lower.contains("přeháň") || lower.contains("mrhol") || lower.contains("bouř") ->
            Icons.Default.Grain
        lower.contains("jasno") -> Icons.Default.WbSunny
        else -> Icons.Default.Cloud
    }
}
