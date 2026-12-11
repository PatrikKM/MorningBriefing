package com.example.morningbriefing.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.morningbriefing.ui.theme.AmberAccent
import com.example.morningbriefing.ui.theme.ColorfulSectionCard
import com.example.morningbriefing.ui.theme.EmeraldAccent
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.SectionHeaderBadge
import com.example.morningbriefing.ui.theme.SkyBlueStart
import com.example.morningbriefing.ui.theme.SunriseCoral
import com.example.morningbriefing.ui.theme.VioletAccent
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContentSection(
    uiState: SettingsUiState,
    onToggleUseDeviceLocation: (Boolean) -> Unit,
    onRefreshCurrentLocation: () -> Unit,
    onUpdateCity: (String, String) -> Unit,
    onAddRssFeed: (String) -> Unit,
    onRemoveRssFeed: (String) -> Unit,
    onResetDefaultFeeds: () -> Unit,
    onUpdateTtsSettings: (Float, Float) -> Unit,
    onUpdateAlarmVolume: (Int, Boolean) -> Unit,
    onUpdateMaxNews: (Int) -> Unit,
    onUpdateSections: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAppNotifications: () -> Unit,
    onOpenXiaomiAutostart: () -> Unit,
    onOpenXiaomiOtherPermissions: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        SettingsUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoseAccent)
            }
        }
        is SettingsUiState.Error -> {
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
        is SettingsUiState.Success -> {
            val settings = uiState.data.settings
            val health = uiState.data.systemHealth
            var citySlugInput by remember(settings.weatherCitySlug) {
                mutableStateOf(settings.weatherCitySlug)
            }
            var cityNameInput by remember(settings.weatherCityDisplayName) {
                mutableStateOf(settings.weatherCityDisplayName)
            }
            var newFeedUrl by remember { mutableStateOf("") }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Weather Location & Fallback City
                ColorfulSectionCard(accentColor = SkyBlueStart) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderBadge(
                            icon = Icons.Default.LocationOn,
                            title = "Počasí podle polohy",
                            subtitle = if (settings.useDeviceLocationForWeather) "Automaticky podle GPS" else "Ruční výběr města",
                            accentColor = SkyBlueStart
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Počasí podle aktuální polohy (GPS)",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = settings.useDeviceLocationForWeather,
                                onCheckedChange = onToggleUseDeviceLocation
                            )
                        }
                        if (settings.useDeviceLocationForWeather) {
                            val coordsText = if (settings.lastLocationLat != null && settings.lastLocationLon != null) {
                                val place = settings.lastLocationName ?: "Neznámá obec"
                                String.format(
                                    Locale.ROOT,
                                    "Zjištěná poloha: %s (%.4f, %.4f)",
                                    place,
                                    settings.lastLocationLat,
                                    settings.lastLocationLon
                                )
                            } else if (health.hasLocationPermission) {
                                "Poloha zatím nezjištěna — klepněte na aktualizaci."
                            } else {
                                "Chybí oprávnění k poloze — po klepnutí se zobrazí výzva."
                            }
                            Text(
                                text = coordsText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onRefreshCurrentLocation,
                                enabled = !uiState.data.isLocating,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (uiState.data.isLocating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SkyBlueStart
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        tint = SkyBlueStart
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Aktualizovat polohu nyní", color = SkyBlueStart)
                            }
                        }

                        Text(
                            text = if (settings.useDeviceLocationForWeather) {
                                "Záložní město (bez GPS / při nedostupné poloze):"
                            } else {
                                "Ručně zvolené město (In-počasí.cz):"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.data.cityPresets.forEach { preset ->
                                FilterChip(
                                    selected = settings.weatherCitySlug == preset.slug,
                                    onClick = {
                                        citySlugInput = preset.slug
                                        cityNameInput = preset.displayName
                                        onUpdateCity(preset.slug, preset.displayName)
                                    },
                                    label = { Text(preset.displayName) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = cityNameInput,
                            onValueChange = { cityNameInput = it },
                            label = { Text("Název města pro čtení") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = citySlugInput,
                            onValueChange = { citySlugInput = it },
                            label = { Text("Slug nebo celá URL (např. ceske-budejovice)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onUpdateCity(citySlugInput, cityNameInput) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyBlueStart,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Uložit záložní město")
                        }
                    }
                }

                // 2. RSS Feeds
                ColorfulSectionCard(accentColor = VioletAccent) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderBadge(
                            icon = Icons.Default.RssFeed,
                            title = "RSS zpravodajské kanály",
                            subtitle = "${settings.rssFeeds.size} aktivních zdrojů",
                            accentColor = VioletAccent,
                            trailing = {
                                TextButton(onClick = onResetDefaultFeeds) {
                                    Text("Výchozí", color = VioletAccent)
                                }
                            }
                        )
                        settings.rssFeeds.forEach { feed ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = feed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveRssFeed(feed) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Odebrat kanál")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newFeedUrl,
                                onValueChange = { newFeedUrl = it },
                                label = { Text("Přidat RSS URL") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onAddRssFeed(newFeedUrl)
                                    newFeedUrl = ""
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Přidat RSS",
                                    tint = VioletAccent
                                )
                            }
                        }
                        Text(
                            text = "Počet zpráv ve čtení: ${settings.maxNewsHeadlines}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.maxNewsHeadlines.toFloat(),
                            onValueChange = { onUpdateMaxNews(it.roundToInt()) },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = VioletAccent,
                                activeTrackColor = VioletAccent
                            )
                        )
                    }
                }

                // 3. TTS & Alarm Volume
                ColorfulSectionCard(accentColor = SunriseCoral) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderBadge(
                            icon = Icons.Default.RecordVoiceOver,
                            title = "Hlas (TTS) a hlasitost",
                            subtitle = "Český hlasový výstup budíku",
                            accentColor = SunriseCoral,
                            trailing = {
                                TextButton(onClick = onOpenTtsSettings) {
                                    Text("Systém", color = SunriseCoral)
                                }
                            }
                        )
                        Text(
                            text = "Rychlost čtení: ${String.format(Locale.ROOT, "%.2f", settings.ttsSpeechRate)}×",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.ttsSpeechRate,
                            onValueChange = { onUpdateTtsSettings(it, settings.ttsPitch) },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(
                                thumbColor = SunriseCoral,
                                activeTrackColor = SunriseCoral
                            )
                        )
                        Text(
                            text = "Výška hlasu: ${String.format(Locale.ROOT, "%.2f", settings.ttsPitch)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.ttsPitch,
                            onValueChange = { onUpdateTtsSettings(settings.ttsSpeechRate, it) },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(
                                thumbColor = SunriseCoral,
                                activeTrackColor = SunriseCoral
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Nastavit hlasitost budíku při spuštění", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settings.overrideAlarmVolume,
                                onCheckedChange = { onUpdateAlarmVolume(settings.alarmVolumePercent, it) }
                            )
                        }
                        if (settings.overrideAlarmVolume) {
                            Text(
                                text = "Hlasitost budíku: ${settings.alarmVolumePercent} %",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.alarmVolumePercent.toFloat(),
                                onValueChange = { onUpdateAlarmVolume(it.roundToInt(), true) },
                                valueRange = 10f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = SunriseCoral,
                                    activeTrackColor = SunriseCoral
                                )
                            )
                        }
                    }
                }

                // 4. Briefing Sections
                ColorfulSectionCard(accentColor = EmeraldAccent) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionHeaderBadge(
                            icon = Icons.Default.Tune,
                            title = "Obsah ranního hlášení",
                            subtitle = "Které sekce se ráno přečtou",
                            accentColor = EmeraldAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionToggleRow(
                            label = "Počasí a předpověď",
                            checked = settings.includeWeather
                        ) { checked ->
                            onUpdateSections(
                                checked, settings.includeNews, settings.includeCalendar,
                                settings.includeTasks, settings.includePackages, settings.includePrices
                            )
                        }
                        SectionToggleRow(
                            label = "Hlavní zprávy z RSS",
                            checked = settings.includeNews
                        ) { checked ->
                            onUpdateSections(
                                settings.includeWeather, checked, settings.includeCalendar,
                                settings.includeTasks, settings.includePackages, settings.includePrices
                            )
                        }
                        SectionToggleRow(
                            label = "Události ze systémového kalendáře",
                            checked = settings.includeCalendar
                        ) { checked ->
                            onUpdateSections(
                                settings.includeWeather, settings.includeNews, checked,
                                settings.includeTasks, settings.includePackages, settings.includePrices
                            )
                        }
                        SectionToggleRow(
                            label = "Lokální úkoly",
                            checked = settings.includeTasks
                        ) { checked ->
                            onUpdateSections(
                                settings.includeWeather, settings.includeNews, settings.includeCalendar,
                                checked, settings.includePackages, settings.includePrices
                            )
                        }
                        SectionToggleRow(
                            label = "Balíky a zásilky z notifikací",
                            checked = settings.includePackages
                        ) { checked ->
                            onUpdateSections(
                                settings.includeWeather, settings.includeNews, settings.includeCalendar,
                                settings.includeTasks, checked, settings.includePrices
                            )
                        }
                        SectionToggleRow(
                            label = "Sledování poklesu cen",
                            checked = settings.includePrices
                        ) { checked ->
                            onUpdateSections(
                                settings.includeWeather, settings.includeNews, settings.includeCalendar,
                                settings.includeTasks, settings.includePackages, checked
                            )
                        }
                    }
                }

                // 5. System & OEM Battery / Autostart Wizard
                ColorfulSectionCard(accentColor = AmberAccent) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderBadge(
                            icon = Icons.Default.BatteryChargingFull,
                            title = if (health.isXiaomi) {
                                "Xiaomi HyperOS & oprávnění"
                            } else {
                                "Baterie a oprávnění"
                            },
                            subtitle = "Spolehlivé probuzení v režimu Doze",
                            accentColor = AmberAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onOpenBatterySettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Optimalizace baterie (Bez omezení)")
                        }
                        OutlinedButton(
                            onClick = onOpenExactAlarmSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Přesné budíky a připomenutí")
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationListenerSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Přístup k oznámením (balíky/slevy)")
                        }
                        OutlinedButton(
                            onClick = onOpenAppNotifications,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Oznámení aplikace")
                        }
                        if (health.isXiaomi) {
                            Button(
                                onClick = onOpenXiaomiAutostart,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Xiaomi: Automatické spuštění (Autostart)")
                            }
                            Button(
                                onClick = onOpenXiaomiOtherPermissions,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Xiaomi: Další oprávnění (zamčená obrazovka)")
                            }
                        }
                        TextButton(
                            onClick = onOpenAppDetails,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Detail aplikace v systému Android", color = AmberAccent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
