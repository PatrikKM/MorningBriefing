package com.example.morningbriefing.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.morningbriefing.presentation.prices.PricesContentSection
import com.example.morningbriefing.presentation.prices.PricesUiState
import com.example.morningbriefing.ui.theme.RoseAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PricesAndSettingsTabScreen(
    pricesUiState: PricesUiState,
    settingsUiState: SettingsUiState,
    onOpenAddPriceDialog: () -> Unit,
    onDismissAddPriceDialog: () -> Unit,
    onAddPriceWatch: (String, String, String) -> Unit,
    onTogglePriceWatchActive: (Long, Boolean) -> Unit,
    onDeletePriceWatch: (Long) -> Unit,
    onCheckPricesNow: () -> Unit,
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
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }
    val options = listOf("Hlídač cen", "Nastavení")

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedSection == index,
                    onClick = { selectedSection = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = RoseAccent.copy(alpha = 0.16f),
                        activeContentColor = RoseAccent
                    )
                ) {
                    Text(label)
                }
            }
        }

        if (selectedSection == 0) {
            PricesContentSection(
                uiState = pricesUiState,
                onOpenAddDialog = onOpenAddPriceDialog,
                onDismissAddDialog = onDismissAddPriceDialog,
                onAddWatch = onAddPriceWatch,
                onToggleActive = onTogglePriceWatchActive,
                onDeleteWatch = onDeletePriceWatch,
                onCheckPricesNow = onCheckPricesNow,
                modifier = Modifier.weight(1f)
            )
        } else {
            SettingsContentSection(
                uiState = settingsUiState,
                onToggleUseDeviceLocation = onToggleUseDeviceLocation,
                onRefreshCurrentLocation = onRefreshCurrentLocation,
                onUpdateCity = onUpdateCity,
                onAddRssFeed = onAddRssFeed,
                onRemoveRssFeed = onRemoveRssFeed,
                onResetDefaultFeeds = onResetDefaultFeeds,
                onUpdateTtsSettings = onUpdateTtsSettings,
                onUpdateAlarmVolume = onUpdateAlarmVolume,
                onUpdateMaxNews = onUpdateMaxNews,
                onUpdateSections = onUpdateSections,
                onOpenTtsSettings = onOpenTtsSettings,
                onOpenBatterySettings = onOpenBatterySettings,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                onOpenAppNotifications = onOpenAppNotifications,
                onOpenXiaomiAutostart = onOpenXiaomiAutostart,
                onOpenXiaomiOtherPermissions = onOpenXiaomiOtherPermissions,
                onOpenAppDetails = onOpenAppDetails,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
