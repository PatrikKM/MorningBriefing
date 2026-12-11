package com.example.morningbriefing.domain.usecase

import com.example.morningbriefing.domain.model.AlertCategory
import com.example.morningbriefing.domain.model.CalendarEvent
import com.example.morningbriefing.domain.model.NewsItem
import com.example.morningbriefing.domain.model.PackageAlert
import com.example.morningbriefing.domain.model.PriceAlert
import com.example.morningbriefing.domain.model.TaskItem
import com.example.morningbriefing.domain.model.UserSettings
import com.example.morningbriefing.domain.model.WeatherReport
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

@Singleton
class FormatBriefingSpeechUseCase @Inject constructor() {

    private val czechLocale = Locale.forLanguageTag("cs-CZ")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", czechLocale)

    fun formatSegments(
        today: LocalDate,
        hourOfDay: Int,
        settings: UserSettings,
        isOffline: Boolean,
        weather: WeatherReport?,
        news: List<NewsItem>,
        todayEvents: List<CalendarEvent>,
        upcomingEvents: List<CalendarEvent>,
        todayTasks: List<TaskItem>,
        upcomingTasks: List<TaskItem>,
        packageAlerts: List<PackageAlert>,
        priceAlerts: List<PriceAlert>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> {
        val segments = mutableListOf<String>()

        // 1. Greeting and date
        val greeting = when (hourOfDay) {
            in 4..10 -> "Dobré ráno"
            in 11..17 -> "Dobrý den"
            else -> "Dobrý večer"
        }
        val dayName = czechDayName(today)
        val monthNameGenitive = czechMonthGenitive(today.monthValue)
        segments.add("$greeting. Dnes je $dayName ${today.dayOfMonth}. $monthNameGenitive ${today.year}.")

        // 2. Offline notice OR Weather + News
        if (isOffline && (settings.includeWeather || settings.includeNews)) {
            segments.add(OFFLINE_MESSAGE)
        } else {
            if (settings.includeWeather) {
                segments.add(formatWeatherSegment(weather, settings.weatherCityDisplayName))
            }
        }

        // 3. Today's calendar events & upcoming 3 days
        if (settings.includeCalendar) {
            if (todayEvents.isEmpty()) {
                segments.add("V kalendáři na dnešek nemáte žádné události.")
            } else {
                val countLabel = pluralize(todayEvents.size, "událost", "události", "událostí")
                val builder = StringBuilder("Dnešní kalendář obsahuje $countLabel. ")
                todayEvents.forEach { event ->
                    builder.append(formatEventPhrase(event, zoneId, includeDate = false)).append(' ')
                }
                segments.add(builder.toString().trim())
            }

            if (upcomingEvents.isNotEmpty()) {
                val upcomingLimited = upcomingEvents.take(5)
                val builder = StringBuilder("V nejbližších třech dnech vás čeká: ")
                upcomingLimited.forEach { event ->
                    builder.append(formatEventPhrase(event, zoneId, includeDate = true)).append(' ')
                }
                segments.add(builder.toString().trim())
            }
        }

        // 4. Local tasks
        if (settings.includeTasks) {
            if (todayTasks.isEmpty()) {
                segments.add("Na dnešek nemáte žádné nedokončené úkoly.")
            } else {
                val taskWord = pluralize(todayTasks.size, "úkol", "úkoly", "úkolů")
                val builder = StringBuilder("Pro dnešek máte $taskWord: ")
                todayTasks.forEach { task ->
                    builder.append(task.title.trimEnd('.')).append(". ")
                }
                segments.add(builder.toString().trim())
            }

            if (upcomingTasks.isNotEmpty()) {
                val builder = StringBuilder("Nadcházející úkoly v dalších dnech: ")
                upcomingTasks.take(4).forEach { task ->
                    builder.append("${task.dueDate.dayOfMonth}. ${task.dueDate.monthValue}. ${task.title.trimEnd('.')}. ")
                }
                segments.add(builder.toString().trim())
            }
        }

        // 5. Captured package / delivery alerts
        if (settings.includePackages && packageAlerts.isNotEmpty()) {
            val packages = packageAlerts.filter { it.category == AlertCategory.PACKAGE }
            if (packages.isNotEmpty()) {
                val pkgWord = pluralize(packages.size, "upozornění na zásilku", "upozornění na zásilky", "upozornění na zásilky")
                val builder = StringBuilder("Máte $pkgWord: ")
                packages.take(4).forEach { alert ->
                    builder.append("${alert.sourceAppName}: ${alert.title}. ${alert.text.take(120).trimEnd('.')}. ")
                }
                segments.add(builder.toString().trim())
            }
        }

        // 6. Price drop alerts (scraped + captured price notifications)
        if (settings.includePrices) {
            val capturedPriceAlerts = packageAlerts.filter { it.category == AlertCategory.PRICE }
            if (priceAlerts.isNotEmpty() || capturedPriceAlerts.isNotEmpty()) {
                val builder = StringBuilder("Hlášení změn cen: ")
                priceAlerts.forEach { drop ->
                    val currentRounded = drop.currentPriceCzk.roundToInt()
                    val targetRounded = drop.targetPriceCzk.roundToInt()
                    val currencyWord = if (drop.currency == "CZK") "korun" else drop.currency
                    builder.append(
                        "Produkt ${drop.productName} klesl na $currentRounded $currencyWord, " +
                            "což je pod vaším limitem $targetRounded $currencyWord. "
                    )
                }
                capturedPriceAlerts.take(3).forEach { alert ->
                    builder.append("${alert.sourceAppName}: ${alert.title}. ${alert.text.take(100).trimEnd('.')}. ")
                }
                segments.add(builder.toString().trim())
            }
        }

        // 7. Top news headlines (when online)
        if (!isOffline && settings.includeNews) {
            if (news.isNotEmpty()) {
                segments.add("Přehled hlavních zpráv.")
                news.forEachIndexed { idx, item ->
                    val number = idx + 1
                    segments.add("Zpráva číslo $number ze zdroje ${item.source}: ${item.title.trimEnd('.')}.")
                }
            } else {
                segments.add("Zprávy se momentálně nepodařilo načíst.")
            }
        }

        // 8. Closing
        segments.add("To je z ranního hlášení vše. Přeji vám úspěšný den.")
        return segments
    }

    private fun formatWeatherSegment(weather: WeatherReport?, fallbackCity: String): String {
        if (weather == null) {
            return "Počasí pro město $fallbackCity se nepodařilo načíst."
        }
        val parts = mutableListOf<String>()
        val tempPart = weather.currentTempC?.let { temp ->
            "aktuálně je ${formatDegrees(temp)}"
        }
        val conditionPart = weather.condition.takeIf { it.isNotBlank() }?.lowercase()
        val intro = listOfNotNull(tempPart, conditionPart).joinToString(", ")
        if (intro.isNotBlank()) {
            parts.add("Počasí pro ${weather.cityName}: $intro.")
        } else {
            parts.add("Počasí pro ${weather.cityName}.")
        }
        if (weather.minTempC != null && weather.maxTempC != null) {
            parts.add("Denní teploty se budou pohybovat od ${formatDegrees(weather.minTempC)} do ${formatDegrees(weather.maxTempC)}.")
        } else if (weather.maxTempC != null) {
            parts.add("Nejvyšší denní teplota bude ${formatDegrees(weather.maxTempC)}.")
        }
        weather.windSummary?.takeIf { it.isNotBlank() }?.let {
            parts.add("${it.trimEnd('.')}.")
        }
        weather.precipitationSummary?.takeIf { it.isNotBlank() }?.let {
            parts.add("${it.trimEnd('.')}.")
        }
        return parts.joinToString(" ")
    }

    private fun formatEventPhrase(
        event: CalendarEvent,
        zoneId: ZoneId,
        includeDate: Boolean
    ): String {
        val datePrefix = if (includeDate) {
            "${event.localDate.dayOfMonth}. ${event.localDate.monthValue}. "
        } else {
            ""
        }
        val timePrefix = if (event.isAllDay) {
            "celodenní událost"
        } else {
            val startTime = Instant.ofEpochMilli(event.startMillis).atZone(zoneId).toLocalTime()
            "v ${startTime.format(timeFormatter)}"
        }
        val locationSuffix = event.location?.let { ", místo: $it" }.orEmpty()
        return "$datePrefix$timePrefix ${event.title.trimEnd('.')}$locationSuffix."
    }

    private fun formatDegrees(value: Int): String {
        val absVal = abs(value)
        val unit = when {
            absVal == 1 -> "stupeň Celsia"
            absVal in 2..4 -> "stupně Celsia"
            else -> "stupňů Celsia"
        }
        return "$value $unit"
    }

    private fun pluralize(count: Int, one: String, twoToFour: String, many: String): String {
        val word = when {
            count == 1 -> one
            count in 2..4 -> twoToFour
            else -> many
        }
        return "$count $word"
    }

    private fun czechDayName(date: LocalDate): String = when (date.dayOfWeek.value) {
        1 -> "pondělí"
        2 -> "úterý"
        3 -> "středa"
        4 -> "čtvrtek"
        5 -> "pátek"
        6 -> "sobota"
        7 -> "neděle"
        else -> ""
    }

    private fun czechMonthGenitive(month: Int): String = when (month) {
        1 -> "ledna"
        2 -> "února"
        3 -> "března"
        4 -> "dubna"
        5 -> "května"
        6 -> "června"
        7 -> "července"
        8 -> "srpna"
        9 -> "září"
        10 -> "října"
        11 -> "listopadu"
        12 -> "prosince"
        else -> ""
    }

    companion object {
        const val OFFLINE_MESSAGE =
            "Nepodařilo se načíst počasí a zprávy, telefon je bez připojení k internetu."
    }
}
