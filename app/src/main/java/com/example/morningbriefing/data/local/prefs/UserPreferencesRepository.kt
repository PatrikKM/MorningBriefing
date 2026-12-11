package com.example.morningbriefing.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.morningbriefing.domain.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "morning_briefing_preferences"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USE_DEVICE_LOCATION = booleanPreferencesKey("use_device_location_for_weather")
        val LAST_LOCATION_LAT = doublePreferencesKey("last_location_lat")
        val LAST_LOCATION_LON = doublePreferencesKey("last_location_lon")
        val LAST_LOCATION_NAME = stringPreferencesKey("last_location_name")
        val LAST_LOCATION_UPDATED = longPreferencesKey("last_location_updated")
        val WEATHER_CITY_SLUG = stringPreferencesKey("weather_city_slug")
        val WEATHER_CITY_NAME = stringPreferencesKey("weather_city_name")
        val RSS_FEEDS_RAW = stringPreferencesKey("rss_feeds_raw")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val ALARM_VOLUME_PERCENT = intPreferencesKey("alarm_volume_percent")
        val OVERRIDE_ALARM_VOLUME = booleanPreferencesKey("override_alarm_volume")
        val INCLUDE_WEATHER = booleanPreferencesKey("include_weather")
        val INCLUDE_NEWS = booleanPreferencesKey("include_news")
        val INCLUDE_CALENDAR = booleanPreferencesKey("include_calendar")
        val INCLUDE_TASKS = booleanPreferencesKey("include_tasks")
        val INCLUDE_PACKAGES = booleanPreferencesKey("include_packages")
        val INCLUDE_PRICES = booleanPreferencesKey("include_prices")
        val MAX_NEWS_HEADLINES = intPreferencesKey("max_news_headlines")
        val LAST_BRIEFING_SUMMARY = stringPreferencesKey("last_briefing_summary")
        val LAST_BRIEFING_TIMESTAMP = longPreferencesKey("last_briefing_timestamp")
    }

    val settingsFlow: Flow<UserSettings> = context.userPrefsDataStore.data.map { prefs ->
        val rawFeeds = prefs[Keys.RSS_FEEDS_RAW]
        val feeds = if (rawFeeds.isNullOrBlank()) {
            UserSettings.DEFAULT_RSS_FEEDS
        } else {
            rawFeeds.lines()
                .map { it.trim() }
                .filter { it.startsWith("http://") || it.startsWith("https://") }
                .ifEmpty { UserSettings.DEFAULT_RSS_FEEDS }
        }
        UserSettings(
            useDeviceLocationForWeather = prefs[Keys.USE_DEVICE_LOCATION] ?: true,
            lastLocationLat = prefs[Keys.LAST_LOCATION_LAT],
            lastLocationLon = prefs[Keys.LAST_LOCATION_LON],
            lastLocationName = prefs[Keys.LAST_LOCATION_NAME]?.takeIf { it.isNotBlank() },
            lastLocationUpdatedMillis = prefs[Keys.LAST_LOCATION_UPDATED] ?: 0L,
            weatherCitySlug = prefs[Keys.WEATHER_CITY_SLUG]?.takeIf { it.isNotBlank() }
                ?: UserSettings.DEFAULT_CITY_SLUG,
            weatherCityDisplayName = prefs[Keys.WEATHER_CITY_NAME]?.takeIf { it.isNotBlank() }
                ?: UserSettings.DEFAULT_CITY_NAME,
            rssFeeds = feeds,
            ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.7f, 1.4f),
            alarmVolumePercent = (prefs[Keys.ALARM_VOLUME_PERCENT] ?: 80).coerceIn(10, 100),
            overrideAlarmVolume = prefs[Keys.OVERRIDE_ALARM_VOLUME] ?: true,
            includeWeather = prefs[Keys.INCLUDE_WEATHER] ?: true,
            includeNews = prefs[Keys.INCLUDE_NEWS] ?: true,
            includeCalendar = prefs[Keys.INCLUDE_CALENDAR] ?: true,
            includeTasks = prefs[Keys.INCLUDE_TASKS] ?: true,
            includePackages = prefs[Keys.INCLUDE_PACKAGES] ?: true,
            includePrices = prefs[Keys.INCLUDE_PRICES] ?: true,
            maxNewsHeadlines = (prefs[Keys.MAX_NEWS_HEADLINES] ?: 5).coerceIn(1, 10),
            lastBriefingSummary = prefs[Keys.LAST_BRIEFING_SUMMARY].orEmpty(),
            lastBriefingTimestampMillis = prefs[Keys.LAST_BRIEFING_TIMESTAMP] ?: 0L
        )
    }

    suspend fun getSettingsSnapshot(): UserSettings = settingsFlow.first()

    suspend fun updateCity(slug: String, displayName: String) {
        val cleanSlug = slug.trim().lowercase()
        val cleanName = displayName.trim()
        if (cleanSlug.isBlank() || cleanName.isBlank()) return
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.WEATHER_CITY_SLUG] = cleanSlug
            prefs[Keys.WEATHER_CITY_NAME] = cleanName
        }
    }

    suspend fun updateRssFeeds(feeds: List<String>) {
        val sanitized = feeds.map { it.trim() }
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .distinct()
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.RSS_FEEDS_RAW] = sanitized.joinToString("\n")
        }
    }

    suspend fun updateTtsSettings(speechRate: Float, pitch: Float) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.TTS_SPEECH_RATE] = speechRate.coerceIn(0.6f, 1.6f)
            prefs[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.4f)
        }
    }

    suspend fun updateAlarmVolume(volumePercent: Int, overrideVolume: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.ALARM_VOLUME_PERCENT] = volumePercent.coerceIn(10, 100)
            prefs[Keys.OVERRIDE_ALARM_VOLUME] = overrideVolume
        }
    }

    suspend fun updateSectionFlags(
        includeWeather: Boolean,
        includeNews: Boolean,
        includeCalendar: Boolean,
        includeTasks: Boolean,
        includePackages: Boolean,
        includePrices: Boolean
    ) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_WEATHER] = includeWeather
            prefs[Keys.INCLUDE_NEWS] = includeNews
            prefs[Keys.INCLUDE_CALENDAR] = includeCalendar
            prefs[Keys.INCLUDE_TASKS] = includeTasks
            prefs[Keys.INCLUDE_PACKAGES] = includePackages
            prefs[Keys.INCLUDE_PRICES] = includePrices
        }
    }

    suspend fun updateMaxNewsHeadlines(count: Int) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.MAX_NEWS_HEADLINES] = count.coerceIn(1, 10)
        }
    }

    suspend fun updateUseDeviceLocation(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.USE_DEVICE_LOCATION] = enabled
        }
    }

    suspend fun saveLastKnownLocation(
        latitude: Double,
        longitude: Double,
        locationName: String?,
        updatedAtMillis: Long
    ) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_LOCATION_LAT] = latitude
            prefs[Keys.LAST_LOCATION_LON] = longitude
            if (!locationName.isNullOrBlank()) {
                prefs[Keys.LAST_LOCATION_NAME] = locationName.trim()
            } else {
                prefs.remove(Keys.LAST_LOCATION_NAME)
            }
            prefs[Keys.LAST_LOCATION_UPDATED] = updatedAtMillis
        }
    }

    suspend fun saveLastBriefingPreview(summary: String, timestampMillis: Long) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_BRIEFING_SUMMARY] = summary
            prefs[Keys.LAST_BRIEFING_TIMESTAMP] = timestampMillis
        }
    }
}
