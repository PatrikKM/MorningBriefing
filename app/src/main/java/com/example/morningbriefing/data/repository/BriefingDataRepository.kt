package com.example.morningbriefing.data.repository

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.morningbriefing.data.remote.scraper.RssNewsParser
import com.example.morningbriefing.data.remote.scraper.WeatherScraper
import com.example.morningbriefing.data.system.CalendarReadResult
import com.example.morningbriefing.data.system.DeviceLocation
import com.example.morningbriefing.data.system.DeviceLocationProvider
import com.example.morningbriefing.data.system.SystemCalendarReader
import com.example.morningbriefing.domain.model.NewsItem
import com.example.morningbriefing.domain.model.WeatherReport
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface BriefingDataRepository {
    fun isNetworkConnected(): Boolean
    suspend fun resolveCurrentLocation(): DeviceLocation?
    suspend fun fetchWeather(citySlug: String, cityDisplayName: String): WeatherReport?
    suspend fun fetchWeatherByCoordinates(
        latitude: Double,
        longitude: Double,
        locationLabel: String
    ): WeatherReport?
    suspend fun fetchNews(feedUrls: List<String>, maxItems: Int): List<NewsItem>
    suspend fun readCalendarEvents(startDate: LocalDate, daysAhead: Long): CalendarReadResult
}

@Singleton
class BriefingDataRepositoryImpl @Inject constructor(
    private val connectivityManager: ConnectivityManager,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val weatherScraper: WeatherScraper,
    private val rssNewsParser: RssNewsParser,
    private val systemCalendarReader: SystemCalendarReader
) : BriefingDataRepository {

    override fun isNetworkConnected(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override suspend fun resolveCurrentLocation(): DeviceLocation? {
        return deviceLocationProvider.fetchCurrentLocation()
    }

    override suspend fun fetchWeather(citySlug: String, cityDisplayName: String): WeatherReport? {
        return weatherScraper.fetchWeather(citySlug, cityDisplayName)
    }

    override suspend fun fetchWeatherByCoordinates(
        latitude: Double,
        longitude: Double,
        locationLabel: String
    ): WeatherReport? {
        return weatherScraper.fetchWeatherByCoordinates(latitude, longitude, locationLabel)
    }

    override suspend fun fetchNews(feedUrls: List<String>, maxItems: Int): List<NewsItem> {
        return rssNewsParser.fetchNews(feedUrls, maxItems)
    }

    override suspend fun readCalendarEvents(
        startDate: LocalDate,
        daysAhead: Long
    ): CalendarReadResult {
        return systemCalendarReader.readEventsForRange(startDate, daysAhead)
    }
}
