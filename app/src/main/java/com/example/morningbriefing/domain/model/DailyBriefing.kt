package com.example.morningbriefing.domain.model

data class DailyBriefing(
    val weather: WeatherReport?,
    val news: List<NewsItem>,
    val todayEvents: List<CalendarEvent>,
    val upcomingEvents: List<CalendarEvent>,
    val todayTasks: List<TaskItem>,
    val upcomingTasks: List<TaskItem>,
    val packageAlerts: List<PackageAlert>,
    val priceAlerts: List<PriceAlert>,
    val isOffline: Boolean,
    val calendarPermissionGranted: Boolean,
    val spokenSegments: List<String>,
    val generatedAtMillis: Long
) {
    val fullTranscript: String
        get() = spokenSegments.joinToString(separator = "\n\n")
}
