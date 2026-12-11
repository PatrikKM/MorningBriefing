package com.example.morningbriefing.domain.usecase

import com.example.morningbriefing.data.local.prefs.UserPreferencesRepository
import com.example.morningbriefing.data.repository.AlertRepository
import com.example.morningbriefing.data.repository.BriefingDataRepository
import com.example.morningbriefing.data.repository.PriceWatchRepository
import com.example.morningbriefing.data.repository.TaskRepository
import com.example.morningbriefing.data.system.DeviceLocationProvider
import com.example.morningbriefing.di.IoDispatcher
import com.example.morningbriefing.domain.model.DailyBriefing
import com.example.morningbriefing.domain.model.NewsItem
import com.example.morningbriefing.domain.model.PriceAlert
import com.example.morningbriefing.domain.model.UserSettings
import com.example.morningbriefing.domain.model.WeatherReport
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuildDailyBriefingUseCase @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val briefingDataRepository: BriefingDataRepository,
    private val taskRepository: TaskRepository,
    private val alertRepository: AlertRepository,
    private val priceWatchRepository: PriceWatchRepository,
    private val formatBriefingSpeechUseCase: FormatBriefingSpeechUseCase,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(): DailyBriefing = withContext(ioDispatcher) {
        val settings = userPreferencesRepository.getSettingsSnapshot()
        val now = ZonedDateTime.now()
        val today: LocalDate = now.toLocalDate()
        val lookaheadDate = today.plusDays(3)
        val isOnline = briefingDataRepository.isNetworkConnected()
        val isOffline = !isOnline

        coroutineScope {
            val weatherDeferred = async<WeatherReport?> {
                if (isOnline && settings.includeWeather) {
                    resolveWeatherForSettings(settings)
                } else {
                    null
                }
            }

            val newsDeferred = async<List<NewsItem>> {
                if (isOnline && settings.includeNews) {
                    runCatching {
                        briefingDataRepository.fetchNews(
                            feedUrls = settings.rssFeeds,
                            maxItems = settings.maxNewsHeadlines
                        )
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val calendarDeferred = async {
                if (settings.includeCalendar) {
                    runCatching {
                        briefingDataRepository.readCalendarEvents(
                            startDate = today,
                            daysAhead = 3L
                        )
                    }.getOrNull()
                } else {
                    null
                }
            }

            val tasksDeferred = async {
                if (settings.includeTasks) {
                    runCatching {
                        taskRepository.getOpenTasksInRange(today, lookaheadDate)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val alertsDeferred = async {
                if (settings.includePackages || settings.includePrices) {
                    val sinceMillis = System.currentTimeMillis() - ALERT_LOOKBACK_MS
                    runCatching {
                        alertRepository.getUnreadAlertsSince(sinceMillis)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val priceDropsDeferred = async<List<PriceAlert>> {
                if (isOnline && settings.includePrices) {
                    runCatching {
                        priceWatchRepository.checkAllActivePrices()
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val weather = weatherDeferred.await()
            val news = newsDeferred.await()
            val calendarResult = calendarDeferred.await()
            val allTasks = tasksDeferred.await()
            val unreadAlerts = alertsDeferred.await()
            val priceDrops = priceDropsDeferred.await()

            val allEvents = calendarResult?.events.orEmpty()
            val todayEvents = allEvents.filter { it.localDate == today }
            val upcomingEvents = allEvents.filter { it.localDate.isAfter(today) }

            val todayTasks = allTasks.filter { !it.dueDate.isAfter(today) }
            val upcomingTasks = allTasks.filter { it.dueDate.isAfter(today) }

            val segments = formatBriefingSpeechUseCase.formatSegments(
                today = today,
                hourOfDay = now.hour,
                settings = settings,
                isOffline = isOffline,
                weather = weather,
                news = news,
                todayEvents = todayEvents,
                upcomingEvents = upcomingEvents,
                todayTasks = todayTasks,
                upcomingTasks = upcomingTasks,
                packageAlerts = unreadAlerts,
                priceAlerts = priceDrops
            )

            val generatedAt = System.currentTimeMillis()
            val briefing = DailyBriefing(
                weather = weather,
                news = news,
                todayEvents = todayEvents,
                upcomingEvents = upcomingEvents,
                todayTasks = todayTasks,
                upcomingTasks = upcomingTasks,
                packageAlerts = unreadAlerts,
                priceAlerts = priceDrops,
                isOffline = isOffline,
                calendarPermissionGranted = calendarResult?.permissionGranted ?: true,
                spokenSegments = segments,
                generatedAtMillis = generatedAt
            )

            runCatching {
                userPreferencesRepository.saveLastBriefingPreview(
                    summary = briefing.fullTranscript,
                    timestampMillis = generatedAt
                )
            }

            briefing
        }
    }

    private suspend fun resolveWeatherForSettings(settings: UserSettings): WeatherReport? {
        if (!settings.useDeviceLocationForWeather) {
            return runCatching {
                briefingDataRepository.fetchWeather(
                    citySlug = settings.weatherCitySlug,
                    cityDisplayName = settings.weatherCityDisplayName
                )
            }.getOrNull()
        }

        val freshLocation = runCatching { briefingDataRepository.resolveCurrentLocation() }.getOrNull()
        if (freshLocation != null) {
            val cachedLat = settings.lastLocationLat
            val cachedLon = settings.lastLocationLon
            val movedFar = cachedLat == null || cachedLon == null ||
                DeviceLocationProvider.distanceMeters(
                    cachedLat,
                    cachedLon,
                    freshLocation.latitude,
                    freshLocation.longitude
                ) > LOCATION_LABEL_STALE_DISTANCE_METERS

            val resolvedLocality = freshLocation.localityName
                ?: if (!movedFar) settings.lastLocationName else null
            val spokenLabel = resolvedLocality ?: DEFAULT_LOCATION_SPEECH_LABEL

            runCatching {
                userPreferencesRepository.saveLastKnownLocation(
                    latitude = freshLocation.latitude,
                    longitude = freshLocation.longitude,
                    locationName = resolvedLocality,
                    updatedAtMillis = freshLocation.timestampMillis
                )
            }

            val byCoords = runCatching {
                briefingDataRepository.fetchWeatherByCoordinates(
                    latitude = freshLocation.latitude,
                    longitude = freshLocation.longitude,
                    locationLabel = spokenLabel
                )
            }.getOrNull()
            if (byCoords != null) return byCoords
        }

        val cachedLat = settings.lastLocationLat
        val cachedLon = settings.lastLocationLon
        if (cachedLat != null && cachedLon != null) {
            val cachedLabel = settings.lastLocationName ?: DEFAULT_LOCATION_SPEECH_LABEL
            val byCachedCoords = runCatching {
                briefingDataRepository.fetchWeatherByCoordinates(
                    latitude = cachedLat,
                    longitude = cachedLon,
                    locationLabel = cachedLabel
                )
            }.getOrNull()
            if (byCachedCoords != null) return byCachedCoords
        }

        return runCatching {
            briefingDataRepository.fetchWeather(
                citySlug = settings.weatherCitySlug,
                cityDisplayName = settings.weatherCityDisplayName
            )
        }.getOrNull()
    }

    companion object {
        private const val ALERT_LOOKBACK_MS = 48L * 60L * 60L * 1000L
        private const val LOCATION_LABEL_STALE_DISTANCE_METERS = 2_000.0
        private const val DEFAULT_LOCATION_SPEECH_LABEL = "aktuální polohu"
    }
}
