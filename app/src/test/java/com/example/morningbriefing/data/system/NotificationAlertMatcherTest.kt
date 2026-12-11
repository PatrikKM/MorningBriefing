package com.example.morningbriefing.data.system

import com.example.morningbriefing.domain.model.AlertCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationAlertMatcherTest {

    @Test
    fun `matches zasilkovna package notification`() {
        val matched = NotificationAlertMatcher.match(
            packageName = "cz.zasilkovna.app",
            title = "Zásilka je připravena v Z-BOXu",
            text = "Kód pro vyzvednutí balíku je 482910."
        )

        assertNotNull(matched)
        assertEquals("Zásilkovna", matched!!.sourceAppName)
        assertEquals(AlertCategory.PACKAGE, matched.category)
    }

    @Test
    fun `matches sms price drop notification`() {
        val matched = NotificationAlertMatcher.match(
            packageName = "com.google.android.apps.messaging",
            title = "Alza.cz",
            text = "Cena klesla u sledovaného zboží o 20 %."
        )

        assertNotNull(matched)
        assertEquals(AlertCategory.PRICE, matched!!.category)
    }

    @Test
    fun `ignores unrelated chat app notification`() {
        val matched = NotificationAlertMatcher.match(
            packageName = "com.example.randomgame",
            title = "Nový level",
            text = "Získali jste 100 bodů!"
        )

        assertNull(matched)
    }
}
