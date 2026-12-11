package com.example.morningbriefing.domain.usecase

import com.example.morningbriefing.domain.model.DaySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class NextAlarmSelectorTest {

    private val zone = ZoneId.of("Europe/Prague")

    @Test
    fun `selects earliest enabled schedule strictly in future`() {
        val now = ZonedDateTime.of(2026, 12, 11, 7, 30, 0, 0, zone)
        val schedules = listOf(
            DaySchedule(LocalDate.of(2026, 12, 11), isEnabled = true, hour = 7, minute = 0),   // past
            DaySchedule(LocalDate.of(2026, 12, 12), isEnabled = false, hour = 6, minute = 30), // disabled
            DaySchedule(LocalDate.of(2026, 12, 13), isEnabled = true, hour = 8, minute = 15),  // later
            DaySchedule(LocalDate.of(2026, 12, 11), isEnabled = true, hour = 7, minute = 45)   // earliest future
        )

        val next = NextAlarmSelector.findNext(schedules, now, zone)
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 11), next!!.schedule.isoDate)
        assertEquals(7, next.schedule.hour)
        assertEquals(45, next.schedule.minute)
    }

    @Test
    fun `returns null when all schedules are disabled or in past`() {
        val now = ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, zone)
        val schedules = listOf(
            DaySchedule(LocalDate.of(2026, 12, 11), isEnabled = true, hour = 8, minute = 0),
            DaySchedule(LocalDate.of(2026, 12, 12), isEnabled = false, hour = 7, minute = 0)
        )

        assertNull(NextAlarmSelector.findNext(schedules, now, zone))
    }
}
