package com.example.morningbriefing.data.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.morningbriefing.domain.model.CalendarEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

data class CalendarReadResult(
    val permissionGranted: Boolean,
    val events: List<CalendarEvent>
)

@Singleton
class SystemCalendarReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun readEventsForRange(
        startDate: LocalDate,
        daysAhead: Long = 3L
    ): CalendarReadResult = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) {
            return@withContext CalendarReadResult(permissionGranted = false, events = emptyList())
        }

        val zone = ZoneId.systemDefault()
        val endDate = startDate.plusDays(daysAhead)
        val rangeStartMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEndMillis = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, rangeStartMillis)
        ContentUris.appendId(uriBuilder, rangeEndMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION
        )

        val results = mutableListOf<CalendarEvent>()
        try {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val locationIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)

                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(idIdx)
                    val title = cursor.getString(titleIdx)?.trim().orEmpty()
                    if (title.isBlank()) continue

                    val beginMillis = cursor.getLong(beginIdx)
                    val endMillis = cursor.getLong(endIdx)
                    val isAllDay = cursor.getInt(allDayIdx) == 1
                    val location = cursor.getString(locationIdx)?.trim()?.takeIf { it.isNotBlank() }

                    val eventDate = if (isAllDay) {
                        Instant.ofEpochMilli(beginMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    } else {
                        Instant.ofEpochMilli(beginMillis).atZone(zone).toLocalDate()
                    }

                    if (eventDate.isBefore(startDate) || eventDate.isAfter(endDate)) {
                        continue
                    }

                    results.add(
                        CalendarEvent(
                            id = eventId,
                            title = title,
                            startMillis = beginMillis,
                            endMillis = endMillis,
                            isAllDay = isAllDay,
                            location = location,
                            localDate = eventDate
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext CalendarReadResult(permissionGranted = false, events = emptyList())
        }

        CalendarReadResult(
            permissionGranted = true,
            events = results
        )
    }
}
