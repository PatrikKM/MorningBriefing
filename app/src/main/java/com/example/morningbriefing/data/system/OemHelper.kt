package com.example.morningbriefing.data.system

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SystemHealthStatus(
    val isXiaomi: Boolean,
    val isMotorola: Boolean,
    val manufacturerLabel: String,
    val hasPostNotificationsPermission: Boolean,
    val hasCalendarPermission: Boolean,
    val hasLocationPermission: Boolean,
    val hasBackgroundLocationPermission: Boolean,
    val canScheduleExactAlarms: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isNotificationListenerEnabled: Boolean
) {
    val allCriticalReady: Boolean
        get() = canScheduleExactAlarms && isIgnoringBatteryOptimizations && hasPostNotificationsPermission
}

@Singleton
class OemHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val powerManager: PowerManager
) {
    val isXiaomi: Boolean
        get() {
            val manufacturer = Build.MANUFACTURER.orEmpty()
            val brand = Build.BRAND.orEmpty()
            return manufacturer.equals("Xiaomi", ignoreCase = true) ||
                manufacturer.equals("Redmi", ignoreCase = true) ||
                manufacturer.equals("POCO", ignoreCase = true) ||
                brand.equals("Xiaomi", ignoreCase = true) ||
                brand.equals("Redmi", ignoreCase = true) ||
                brand.equals("POCO", ignoreCase = true)
        }

    val isMotorola: Boolean
        get() {
            val manufacturer = Build.MANUFACTURER.orEmpty()
            return manufacturer.equals("motorola", ignoreCase = true)
        }

    fun getSystemHealthStatus(): SystemHealthStatus {
        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        val hasCalendar = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasBackgroundLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val canExactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        val ignoringBattery = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        val listenerEnabled = isNotificationListenerEnabled()

        val label = listOfNotNull(
            Build.MANUFACTURER?.takeIf { it.isNotBlank() },
            Build.MODEL?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Android" }

        return SystemHealthStatus(
            isXiaomi = isXiaomi,
            isMotorola = isMotorola,
            manufacturerLabel = label,
            hasPostNotificationsPermission = hasNotifications,
            hasCalendarPermission = hasCalendar,
            hasLocationPermission = hasLocation,
            hasBackgroundLocationPermission = hasBackgroundLocation,
            canScheduleExactAlarms = canExactAlarm,
            isIgnoringBatteryOptimizations = ignoringBattery,
            isNotificationListenerEnabled = listenerEnabled
        )
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val expectedComponent = ComponentName(context, BriefingNotificationListener::class.java)
        return flat.split(':').any { entry ->
            ComponentName.unflattenFromString(entry) == expectedComponent
        }
    }

    fun openXiaomiAutostartSettings() {
        val candidates = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            Intent("miui.intent.action.OP_AUTO_START").apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        )
        launchFirstSupportedOrFallback(candidates)
    }

    fun openXiaomiOtherPermissions() {
        val candidates = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
                putExtra("extra_pkgname", context.packageName)
            },
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", context.packageName)
            }
        )
        launchFirstSupportedOrFallback(candidates)
    }

    fun openBatteryOptimizationSettings() {
        val requestDirect = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        val listSettings = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        launchFirstSupportedOrFallback(listOf(requestDirect, listSettings))
    }

    fun openExactAlarmSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            buildAppDetailsIntent()
        }
        launchFirstSupportedOrFallback(listOf(intent))
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        launchFirstSupportedOrFallback(listOf(intent))
    }

    fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        launchFirstSupportedOrFallback(listOf(intent))
    }

    fun openTtsSettings() {
        val intent = Intent("com.android.settings.TTS_SETTINGS")
        launchFirstSupportedOrFallback(listOf(intent))
    }

    fun openAppDetails() {
        launchSafely(buildAppDetailsIntent())
    }

    private fun launchFirstSupportedOrFallback(intents: List<Intent>) {
        for (intent in intents) {
            if (launchSafely(intent)) return
        }
        launchSafely(buildAppDetailsIntent())
    }

    private fun launchSafely(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun buildAppDetailsIntent(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
}
