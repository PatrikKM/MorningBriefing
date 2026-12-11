package com.example.morningbriefing.data.remote.scraper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherScraperTest {

    @Test
    fun `parseWeatherHtml extracts temperature condition minmax wind and precipitation`() {
        val html = """
            <html>
              <head>
                <meta name="description" content="Předpověď počasí Praha: polojasno, teploty 4 až 13 °C.">
              </head>
              <body>
                <div class="detail-weather">
                  <span class="alfa">7 °C</span>
                  <span class="podminky">Polojasno</span>
                  <span class="vitr">Vítr slabý 3 m/s</span>
                  <span class="srazky">Srážky 0 mm</span>
                </div>
                <div class="den-predpoved">Dnes 4 až 13 °C</div>
              </body>
            </html>
        """.trimIndent()

        val report = WeatherScraper.parseWeatherHtml(
            html = html,
            cityDisplayName = "Praha",
            fetchedAtMillis = 123456L
        )

        assertNotNull(report)
        assertEquals("Praha", report!!.cityName)
        assertEquals(7, report.currentTempC)
        assertEquals("Polojasno", report.condition)
        assertEquals(4, report.minTempC)
        assertEquals(13, report.maxTempC)
        assertEquals("Vítr slabý 3 m/s", report.windSummary)
        assertEquals("Srážky 0 mm", report.precipitationSummary)
    }

    @Test
    fun `parseWeatherHtml returns null on blank html`() {
        assertNull(WeatherScraper.parseWeatherHtml("", "Praha", 0L))
    }

    @Test
    fun `buildWeatherUrl preserves full url or constructs slug url`() {
        assertEquals(
            "https://www.in-pocasi.cz/predpoved-pocasi/cz/brno/",
            WeatherScraper.buildWeatherUrl("Brno")
        )
        assertEquals(
            "https://www.in-pocasi.cz/predpoved-pocasi/cz/ostrava/",
            WeatherScraper.buildWeatherUrl("https://www.in-pocasi.cz/predpoved-pocasi/cz/ostrava/")
        )
    }

    @Test
    fun `parseOpenMeteoJson extracts current and daily fields in czech`() {
        val rawJson = """
            {
              "current": {
                "temperature_2m": 6.4,
                "weather_code": 2,
                "wind_speed_10m": 14.6,
                "precipitation": 0.0
              },
              "daily": {
                "temperature_2m_max": [11.2],
                "temperature_2m_min": [2.7],
                "precipitation_sum": [1.4],
                "weather_code": [61]
              }
            }
        """.trimIndent()

        val report = WeatherScraper.parseOpenMeteoJson(
            rawJson = rawJson,
            cityDisplayName = "Brno",
            fetchedAtMillis = 999L
        )

        assertNotNull(report)
        assertEquals("Brno", report!!.cityName)
        assertEquals(6, report.currentTempC)
        assertEquals("Polojasno", report.condition)
        assertEquals(3, report.minTempC)
        assertEquals(11, report.maxTempC)
        assertEquals("Vítr 15 km/h", report.windSummary)
        assertEquals("Očekávané srážky 1,4 mm", report.precipitationSummary)
    }

    @Test
    fun `parseOpenMeteoJson returns null on invalid json`() {
        assertNull(WeatherScraper.parseOpenMeteoJson("{bad", "Brno", 0L))
    }

    @Test
    fun `buildOpenMeteoUrl formats coordinates with dot separator`() {
        val url = WeatherScraper.buildOpenMeteoUrl(49.1951, 16.6068)
        assertEquals(
            "https://api.open-meteo.com/v1/forecast?latitude=49.1951&longitude=16.6068&current=temperature_2m,weather_code,wind_speed_10m,precipitation&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code&timezone=auto&forecast_days=1",
            url
        )
    }
}
