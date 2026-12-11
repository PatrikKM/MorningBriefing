package com.example.morningbriefing.domain.model

import java.time.LocalDate

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val location: String?,
    val localDate: LocalDate
)
