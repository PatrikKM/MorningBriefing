package com.example.morningbriefing.domain.usecase

import com.example.morningbriefing.domain.model.AlertCategory
import com.example.morningbriefing.domain.model.NewsItem
import com.example.morningbriefing.domain.model.PackageAlert
import com.example.morningbriefing.domain.model.TaskItem
import com.example.morningbriefing.domain.model.UserSettings
import com.example.morningbriefing.domain.model.WeatherReport
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FormatBriefingSpeechUseCaseTest {

    private val useCase = FormatBriefingSpeechUseCase()

    @Test
    fun `offline briefing includes exact czech offline sentence and local tasks`() {
        val today = LocalDate.of(2026, 12, 11)
        val segments = useCase.formatSegments(
            today = today,
            hourOfDay = 7,
            settings = UserSettings(),
            isOffline = true,
            weather = null,
            news = emptyList(),
            todayEvents = emptyList(),
            upcomingEvents = emptyList(),
            todayTasks = listOf(
                TaskItem(
                    id = 1L,
                    title = "Koupit jízdenku",
                    notes = "",
                    dueDate = today,
                    isCompleted = false
                )
            ),
            upcomingTasks = emptyList(),
            packageAlerts = listOf(
                PackageAlert(
                    id = 1L,
                    sourcePackage = "cz.zasilkovna.app",
                    sourceAppName = "Zásilkovna",
                    category = AlertCategory.PACKAGE,
                    title = "Balík uložen",
                    text = "Kód 123456",
                    capturedAtMillis = 1000L,
                    isRead = false
                )
            ),
            priceAlerts = emptyList(),
            zoneId = ZoneId.of("Europe/Prague")
        )

        val joined = segments.joinToString(" ")
        assertTrue(joined.contains(FormatBriefingSpeechUseCase.OFFLINE_MESSAGE))
        assertTrue(joined.contains("Koupit jízdenku"))
        assertTrue(joined.contains("Zásilkovna"))
    }

    @Test
    fun `online briefing formats weather and news headlines in czech`() {
        val today = LocalDate.of(2026, 12, 11)
        val segments = useCase.formatSegments(
            today = today,
            hourOfDay = 6,
            settings = UserSettings(),
            isOffline = false,
            weather = WeatherReport(
                cityName = "Praha",
                currentTempC = 3,
                condition = "Polojasno",
                minTempC = 1,
                maxTempC = 8,
                windSummary = "Vítr mírný",
                precipitationSummary = null,
                fetchedAtMillis = 1000L
            ),
            news = listOf(
                NewsItem(title = "Nová tramvajová trať otevřena", source = "ČT24")
            ),
            todayEvents = emptyList(),
            upcomingEvents = emptyList(),
            todayTasks = emptyList(),
            upcomingTasks = emptyList(),
            packageAlerts = emptyList(),
            priceAlerts = emptyList(),
            zoneId = ZoneId.of("Europe/Prague")
        )

        val joined = segments.joinToString(" ")
        assertTrue(joined.contains("Dobré ráno"))
        assertTrue(joined.contains("3 stupně Celsia"))
        assertTrue(joined.contains("1 stupeň Celsia"))
        assertTrue(joined.contains("8 stupňů Celsia"))
        assertTrue(joined.contains("Nová tramvajová trať otevřena"))
    }
}
