package com.example.morningbriefing.domain.model

data class UserSettings(
    val useDeviceLocationForWeather: Boolean = true,
    val lastLocationLat: Double? = null,
    val lastLocationLon: Double? = null,
    val lastLocationName: String? = null,
    val lastLocationUpdatedMillis: Long = 0L,
    val weatherCitySlug: String = DEFAULT_CITY_SLUG,
    val weatherCityDisplayName: String = DEFAULT_CITY_NAME,
    val rssFeeds: List<String> = DEFAULT_RSS_FEEDS,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val alarmVolumePercent: Int = 80,
    val overrideAlarmVolume: Boolean = true,
    val includeWeather: Boolean = true,
    val includeNews: Boolean = true,
    val includeCalendar: Boolean = true,
    val includeTasks: Boolean = true,
    val includePackages: Boolean = true,
    val includePrices: Boolean = true,
    val maxNewsHeadlines: Int = 5,
    val lastBriefingSummary: String = "",
    val lastBriefingTimestampMillis: Long = 0L
) {
    companion object {
        const val DEFAULT_CITY_SLUG = "praha"
        const val DEFAULT_CITY_NAME = "Praha"
        val DEFAULT_RSS_FEEDS = listOf(
            "https://ct24.ceskatelevize.cz/rss/hlavni-zpravy",
            "https://www.irozhlas.cz/rss/irozhlas"
        )
    }
}
