package com.example.morningbriefing.domain.model

data class WeatherReport(
    val cityName: String,
    val currentTempC: Int?,
    val condition: String,
    val minTempC: Int?,
    val maxTempC: Int?,
    val windSummary: String?,
    val precipitationSummary: String?,
    val fetchedAtMillis: Long
)
