package com.example.morningbriefing.presentation.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.morningbriefing.presentation.calendar.CalendarScreen
import com.example.morningbriefing.presentation.calendar.CalendarUiEvent
import com.example.morningbriefing.presentation.calendar.CalendarViewModel
import com.example.morningbriefing.presentation.dashboard.DashboardScreen
import com.example.morningbriefing.presentation.dashboard.DashboardUiEvent
import com.example.morningbriefing.presentation.dashboard.DashboardViewModel
import com.example.morningbriefing.presentation.prices.PricesUiEvent
import com.example.morningbriefing.presentation.prices.PricesViewModel
import com.example.morningbriefing.presentation.settings.PricesAndSettingsTabScreen
import com.example.morningbriefing.presentation.settings.SettingsUiEvent
import com.example.morningbriefing.presentation.settings.SettingsViewModel
import com.example.morningbriefing.presentation.tasks.TasksScreen
import com.example.morningbriefing.presentation.tasks.TasksUiEvent
import com.example.morningbriefing.presentation.tasks.TasksViewModel
import com.example.morningbriefing.ui.theme.EmeraldAccent
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.StatusPill
import com.example.morningbriefing.ui.theme.SunriseAmber
import com.example.morningbriefing.ui.theme.SunriseCoral
import com.example.morningbriefing.ui.theme.VioletAccent

enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    DASHBOARD("dashboard", "Přehled", Icons.Default.Dashboard, SunriseCoral),
    CALENDAR("calendar", "Kalendář", Icons.Default.CalendarMonth, VioletAccent),
    TASKS("tasks", "Úkoly & Balíky", Icons.Default.CheckCircle, EmeraldAccent),
    PRICES_SETTINGS("prices_settings", "Ceny & Nastavení", Icons.Default.Tune, RoseAccent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorningBriefingRoot() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.DASHBOARD.route

    val navigateToTab: (MainTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        val activeTab = MainTab.entries.firstOrNull { it.route == currentRoute }
            ?: MainTab.DASHBOARD

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(SunriseCoral, SunriseAmber)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Ranní Hlásič",
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = activeTab.label,
                                containerColor = activeTab.accentColor.copy(alpha = 0.15f),
                                contentColor = activeTab.accentColor
                            )
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tab.accentColor,
                                    selectedTextColor = tab.accentColor,
                                    indicatorColor = tab.accentColor.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = tab.accentColor,
                                    selectedTextColor = tab.accentColor,
                                    indicatorColor = tab.accentColor.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MainTab.DASHBOARD.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(MainTab.DASHBOARD.route) {
                        val viewModel: DashboardViewModel = hiltViewModel()
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                        val notificationPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) {
                            viewModel.refreshSystemState()
                        }
                        val calendarPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) {
                            viewModel.refreshSystemState()
                            viewModel.refreshPreview()
                        }
                        val locationPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestMultiplePermissions()
                        ) {
                            viewModel.refreshSystemState()
                            viewModel.refreshPreview()
                        }

                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshSystemState()
                        }

                        LaunchedEffect(viewModel) {
                            viewModel.events.collect { event ->
                                when (event) {
                                    is DashboardUiEvent.ShowMessage ->
                                        snackbarHostState.showSnackbar(event.message)
                                    DashboardUiEvent.RequestPostNotificationsPermission -> {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        } else {
                                            viewModel.openAppDetails()
                                        }
                                    }
                                    DashboardUiEvent.RequestCalendarPermission -> {
                                        calendarPermissionLauncher.launch(
                                            Manifest.permission.READ_CALENDAR
                                        )
                                    }
                                    DashboardUiEvent.RequestLocationPermission -> {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        DashboardScreen(
                            uiState = uiState,
                            onStartPlayback = viewModel::startTestPlayback,
                            onStopPlayback = viewModel::stopPlayback,
                            onRefreshPreview = viewModel::refreshPreview,
                            onTogglePreviewExpanded = viewModel::togglePreviewExpanded,
                            onNavigateToCalendar = { navigateToTab(MainTab.CALENDAR) },
                            onRequestNotificationPermission = viewModel::requestNotificationsPermission,
                            onRequestCalendarPermission = viewModel::requestCalendarPermission,
                            onRequestLocationPermission = viewModel::requestLocationPermission,
                            onOpenExactAlarmSettings = viewModel::openExactAlarmSettings,
                            onOpenBatterySettings = viewModel::openBatteryOptimizationSettings,
                            onOpenNotificationListenerSettings = viewModel::openNotificationListenerSettings,
                            onOpenXiaomiAutostart = viewModel::openXiaomiAutostartSettings,
                            onOpenXiaomiOtherPermissions = viewModel::openXiaomiOtherPermissions,
                            onOpenAppDetails = viewModel::openAppDetails
                        )
                    }

                    composable(MainTab.CALENDAR.route) {
                        val viewModel: CalendarViewModel = hiltViewModel()
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshNextAlarmPreview()
                        }

                        LaunchedEffect(viewModel) {
                            viewModel.events.collect { event ->
                                when (event) {
                                    is CalendarUiEvent.ShowMessage ->
                                        snackbarHostState.showSnackbar(event.message)
                                    CalendarUiEvent.OpenExactAlarmSettings ->
                                        viewModel.onRequestExactAlarmPermission()
                                }
                            }
                        }

                        CalendarScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onJumpToToday = viewModel::jumpToCurrentMonth,
                            onSelectDate = viewModel::selectDate,
                            onDismissDateSheet = viewModel::dismissDateSheet,
                            onSaveDaySchedule = viewModel::saveDaySchedule,
                            onOpenBatchSheet = viewModel::openBatchSheet,
                            onDismissBatchSheet = viewModel::dismissBatchSheet,
                            onApplyBatch = viewModel::applyBatchSchedule,
                            onRequestExactAlarm = viewModel::onRequestExactAlarmPermission
                        )
                    }

                    composable(MainTab.TASKS.route) {
                        val viewModel: TasksViewModel = hiltViewModel()
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshListenerStatus()
                        }

                        LaunchedEffect(viewModel) {
                            viewModel.events.collect { event ->
                                when (event) {
                                    is TasksUiEvent.ShowMessage ->
                                        snackbarHostState.showSnackbar(event.message)
                                }
                            }
                        }

                        TasksScreen(
                            uiState = uiState,
                            onOpenAddTask = viewModel::openAddTaskDialog,
                            onDismissAddTask = viewModel::dismissAddTaskDialog,
                            onAddTask = viewModel::addTask,
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onDeleteTask = viewModel::deleteTask,
                            onDeleteCompletedTasks = viewModel::deleteCompletedTasks,
                            onMarkAllAlertsRead = viewModel::markAllAlertsRead,
                            onDeleteAlert = viewModel::deleteAlert,
                            onClearAllAlerts = viewModel::clearAllAlerts,
                            onOpenListenerSettings = viewModel::openNotificationListenerSettings
                        )
                    }

                    composable(MainTab.PRICES_SETTINGS.route) {
                        val pricesViewModel: PricesViewModel = hiltViewModel()
                        val settingsViewModel: SettingsViewModel = hiltViewModel()
                        val pricesState by pricesViewModel.uiState.collectAsStateWithLifecycle()
                        val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

                        val settingsLocationPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestMultiplePermissions()
                        ) { grants ->
                            settingsViewModel.refreshHealth()
                            if (grants.values.any { it }) {
                                settingsViewModel.refreshCurrentLocationNow()
                            }
                        }

                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            settingsViewModel.refreshHealth()
                        }

                        LaunchedEffect(pricesViewModel) {
                            pricesViewModel.events.collect { event ->
                                when (event) {
                                    is PricesUiEvent.ShowMessage ->
                                        snackbarHostState.showSnackbar(event.message)
                                }
                            }
                        }

                        LaunchedEffect(settingsViewModel) {
                            settingsViewModel.events.collect { event ->
                                when (event) {
                                    is SettingsUiEvent.ShowMessage ->
                                        snackbarHostState.showSnackbar(event.message)
                                    SettingsUiEvent.RequestLocationPermission -> {
                                        settingsLocationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        PricesAndSettingsTabScreen(
                            pricesUiState = pricesState,
                            settingsUiState = settingsState,
                            onOpenAddPriceDialog = pricesViewModel::openAddDialog,
                            onDismissAddPriceDialog = pricesViewModel::dismissAddDialog,
                            onAddPriceWatch = pricesViewModel::addPriceWatch,
                            onTogglePriceWatchActive = pricesViewModel::toggleWatchActive,
                            onDeletePriceWatch = pricesViewModel::deleteWatch,
                            onCheckPricesNow = pricesViewModel::checkPricesNow,
                            onToggleUseDeviceLocation = settingsViewModel::setUseDeviceLocation,
                            onRefreshCurrentLocation = settingsViewModel::refreshCurrentLocationNow,
                            onUpdateCity = settingsViewModel::updateCity,
                            onAddRssFeed = settingsViewModel::addRssFeed,
                            onRemoveRssFeed = settingsViewModel::removeRssFeed,
                            onResetDefaultFeeds = settingsViewModel::resetDefaultFeeds,
                            onUpdateTtsSettings = settingsViewModel::updateTtsSettings,
                            onUpdateAlarmVolume = settingsViewModel::updateAlarmVolume,
                            onUpdateMaxNews = settingsViewModel::updateMaxNewsHeadlines,
                            onUpdateSections = settingsViewModel::updateSectionFlags,
                            onOpenTtsSettings = settingsViewModel::openTtsSettings,
                            onOpenBatterySettings = settingsViewModel::openBatteryOptimizationSettings,
                            onOpenExactAlarmSettings = settingsViewModel::openExactAlarmSettings,
                            onOpenNotificationListenerSettings = settingsViewModel::openNotificationListenerSettings,
                            onOpenAppNotifications = settingsViewModel::openAppNotificationSettings,
                            onOpenXiaomiAutostart = settingsViewModel::openXiaomiAutostartSettings,
                            onOpenXiaomiOtherPermissions = settingsViewModel::openXiaomiOtherPermissions,
                            onOpenAppDetails = settingsViewModel::openAppDetails
                        )
                    }
                }
            }
        }
    }
}
