package com.example.morningbriefing.domain.model

import java.time.LocalDate
import java.util.Locale

data class DaySchedule(
    val isoDate: LocalDate,
    val isEnabled: Boolean,
    val hour: Int,
    val minute: Int
) {
    fun formattedTime(): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)
}
