package com.example.morningbriefing.data.remote.scraper

import com.example.morningbriefing.domain.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class WeatherScraper @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchWeather(citySlug: String, cityDisplayName: String): WeatherReport? {
        val targetUrl = buildWeatherUrl(citySlug)
        val html = fetchHtmlWithTimeout(targetUrl) ?: return null
        return parseWeatherHtml(
            html = html,
            cityDisplayName = cityDisplayName,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun fetchWeatherByCoordinates(
        latitude: Double,
        longitude: Double,
        cityDisplayName: String
    ): WeatherReport? {
        val url = buildOpenMeteoUrl(latitude, longitude)
        val jsonBody = fetchHtmlWithTimeout(url) ?: return null
        return parseOpenMeteoJson(
            rawJson = jsonBody,
            cityDisplayName = cityDisplayName,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private suspend fun fetchHtmlWithTimeout(url: String): String? = withTimeout(SCRAPE_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "cs-CZ,cs;q=0.9,en;q=0.5")
                .build()
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body?.string()
                }
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    companion object {
        private const val SCRAPE_TIMEOUT_MS = 10_000L
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 16; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun buildOpenMeteoUrl(latitude: Double, longitude: Double): String {
            val latStr = String.format(Locale.ROOT, "%.4f", latitude)
            val lonStr = String.format(Locale.ROOT, "%.4f", longitude)
            return "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latStr&longitude=$lonStr" +
                "&current=temperature_2m,weather_code,wind_speed_10m,precipitation" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code" +
                "&timezone=auto&forecast_days=1"
        }

        fun parseOpenMeteoJson(
            rawJson: String,
            cityDisplayName: String,
            fetchedAtMillis: Long
        ): WeatherReport? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val current = root["current"]?.jsonObject
                val daily = root["daily"]?.jsonObject

                val currentTemp = current?.get("temperature_2m")?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val currentCode = current?.get("weather_code")?.jsonPrimitive?.intOrNull
                val windSpeed = current?.get("wind_speed_10m")?.jsonPrimitive?.doubleOrNull?.roundToInt()

                val dailyMin = daily?.get("temperature_2m_min")?.jsonArray?.firstOrNull()
                    ?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val dailyMax = daily?.get("temperature_2m_max")?.jsonArray?.firstOrNull()
                    ?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val dailyPrecip = daily?.get("precipitation_sum")?.jsonArray?.firstOrNull()
                    ?.jsonPrimitive?.doubleOrNull
                val dailyCode = daily?.get("weather_code")?.jsonArray?.firstOrNull()
                    ?.jsonPrimitive?.intOrNull

                if (currentTemp == null && dailyMin == null && dailyMax == null) {
                    return null
                }

                val effectiveCode = currentCode ?: dailyCode
                val condition = effectiveCode?.let { mapWmoCodeToCzech(it) }
                    ?: "Aktuální stav není blíže specifikován"

                val windSummary = windSpeed?.let { "Vítr $it km/h" }
                val precipSummary = dailyPrecip?.let { precip ->
                    if (precip > 0.05) {
                        val formatted = String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", precip)
                        "Očekávané srážky $formatted mm"
                    } else {
                        "Beze srážek"
                    }
                }

                WeatherReport(
                    cityName = cityDisplayName,
                    currentTempC = currentTemp,
                    condition = condition,
                    minTempC = dailyMin,
                    maxTempC = dailyMax,
                    windSummary = windSummary,
                    precipitationSummary = precipSummary,
                    fetchedAtMillis = fetchedAtMillis
                )
            }.getOrNull()
        }

        fun mapWmoCodeToCzech(code: Int): String = when (code) {
            0 -> "Jasno"
            1 -> "Skoro jasno"
            2 -> "Polojasno"
            3 -> "Zataženo"
            45, 48 -> "Mlha"
            51, 53, 55, 56, 57 -> "Mrholení"
            61, 63, 65, 66, 67 -> "Déšť"
            71, 73, 75, 77 -> "Sněžení"
            80, 81, 82 -> "Dešťové přeháňky"
            85, 86 -> "Sněhové přeháňky"
            95, 96, 99 -> "Bouřka"
            else -> "Oblačno"
        }

        fun buildWeatherUrl(citySlugOrUrl: String): String {
            val trimmed = citySlugOrUrl.trim()
            if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
                return trimmed
            }
            val cleanSlug = trimmed
                .lowercase()
                .replace(" ", "-")
                .trim('/')
                .ifBlank { "praha" }
            return "https://www.in-pocasi.cz/predpoved-pocasi/cz/$cleanSlug/"
        }

        fun parseWeatherHtml(
            html: String,
            cityDisplayName: String,
            fetchedAtMillis: Long
        ): WeatherReport? {
            if (html.isBlank()) return null

            var doc: Document? = Jsoup.parse(html)
            try {
                val parsed = doc ?: return null

                val tempText = listOf(
                    ".alfa",
                    ".teplota",
                    ".actual-temp",
                    ".temperature",
                    "[data-temp]",
                    ".detail-weather .temp"
                ).firstNotNullOfOrNull { selector ->
                    parsed.selectFirst(selector)?.text()?.takeIf { it.contains("°") || TEMP_REGEX.containsMatchIn(it) }
                }

                val metaDescription = parsed.selectFirst("meta[name=description]")?.attr("content").orEmpty()
                val titleText = parsed.title()

                val currentTemp = extractFirstInt(tempText)
                    ?: extractCurrentTempFromText(metaDescription)
                    ?: extractCurrentTempFromText(parsed.body().text().take(1200))

                val condition = listOf(
                    ".podminky",
                    ".weather-desc",
                    ".actual-desc",
                    ".stav",
                    ".detail-weather .desc"
                ).firstNotNullOfOrNull { selector ->
                    parsed.selectFirst(selector)?.text()?.trim()?.takeIf { it.isNotBlank() }
                } ?: extractConditionFromDescription(metaDescription)
                    ?: extractConditionFromText(parsed.body().text().take(800))
                    ?: "Aktuální stav není blíže specifikován"

                val daySummaryBlock = parsed.select(".den-predpoved, .forecast-day, .day-row, .pocasi-den, tr")
                    .firstOrNull { it.text().contains("°C") || it.text().contains("°") }
                    ?.text()
                    .orEmpty()

                val minMaxPair = extractMinMaxTemperatures(daySummaryBlock.ifBlank { metaDescription })
                    ?: extractMinMaxTemperatures(parsed.body().text().take(1600))

                val windText = listOf(".vitr", ".wind", ".detail-wind")
                    .firstNotNullOfOrNull { selector ->
                        parsed.selectFirst(selector)?.text()?.trim()?.takeIf { it.isNotBlank() }
                    } ?: extractKeywordFragment(metaDescription + " " + daySummaryBlock, WIND_REGEX)

                val precipText = listOf(".srazky", ".rain", ".precipitation")
                    .firstNotNullOfOrNull { selector ->
                        parsed.selectFirst(selector)?.text()?.trim()?.takeIf { it.isNotBlank() }
                    } ?: extractKeywordFragment(metaDescription + " " + daySummaryBlock, PRECIP_REGEX)

                if (currentTemp == null && minMaxPair == null && metaDescription.isBlank() && titleText.isBlank()) {
                    return null
                }

                return WeatherReport(
                    cityName = cityDisplayName,
                    currentTempC = currentTemp,
                    condition = condition,
                    minTempC = minMaxPair?.first,
                    maxTempC = minMaxPair?.second,
                    windSummary = windText,
                    precipitationSummary = precipText,
                    fetchedAtMillis = fetchedAtMillis
                )
            } finally {
                // Release Jsoup DOM immediately to minimize memory retention.
                doc = null
            }
        }

        private val TEMP_REGEX = Regex("""(-?\d{1,2})\s*°\s*C?""")
        private val MIN_MAX_REGEX = Regex("""(-?\d{1,2})\s*(?:až|/|–|-|\.\.)\s*(-?\d{1,2})\s*°\s*C?""")
        private val WIND_REGEX = Regex("""([Vv]ítr[^.,;\n]{0,45})""")
        private val PRECIP_REGEX = Regex("""([Ss]rážk[^.,;\n]{0,45}|[Dd]éšť[^.,;\n]{0,45}|[Ss]něh[^.,;\n]{0,45})""")

        private fun extractFirstInt(text: String?): Int? {
            if (text.isNullOrBlank()) return null
            return TEMP_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }

        private fun extractCurrentTempFromText(text: String): Int? {
            return TEMP_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }

        private fun extractMinMaxTemperatures(text: String): Pair<Int, Int>? {
            val match = MIN_MAX_REGEX.find(text)
            if (match != null) {
                val a = match.groupValues[1].toIntOrNull()
                val b = match.groupValues[2].toIntOrNull()
                if (a != null && b != null) {
                    return minOf(a, b) to maxOf(a, b)
                }
            }
            val allTemps = TEMP_REGEX.findAll(text)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in -45..50 }
                .toList()
            if (allTemps.size >= 2) {
                return allTemps.min() to allTemps.max()
            }
            return null
        }

        private fun extractConditionFromDescription(description: String): String? {
            if (description.isBlank()) return null
            val knownConditions = listOf(
                "jasno", "skoro jasno", "polojasno", "oblačno", "skoro zataženo",
                "zataženo", "déšť", "přeháňky", "bouřky", "sněžení", "mlha", "mrholení"
            )
            val lower = description.lowercase()
            return knownConditions.firstOrNull { lower.contains(it) }
                ?.replaceFirstChar { it.uppercase() }
        }

        private fun extractConditionFromText(text: String): String? =
            extractConditionFromDescription(text)

        private fun extractKeywordFragment(text: String, regex: Regex): String? {
            return regex.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
        }
    }
}
