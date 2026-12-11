package com.example.morningbriefing.data.remote.scraper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RssNewsParserTest {

    @Test
    fun `parseRssXml extracts items decodes html entities and respects maxItems`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" ?>
            <rss version="2.0">
              <channel>
                <title>ČT24 — Hlavní zprávy</title>
                <item>
                  <title>Vláda &amp; parlament jednají o rozpočtu</title>
                  <description>&lt;p&gt;Podrobnosti z jednání.&lt;/p&gt;</description>
                  <link>https://ct24.ceskatelevize.cz/clanek/1</link>
                </item>
                <item>
                  <title>Doprava na D1 je plynulá</title>
                  <description>Bez omezení.</description>
                  <link>https://ct24.ceskatelevize.cz/clanek/2</link>
                </item>
                <item>
                  <title>Třetí zpráva mimo limit</title>
                  <link>https://ct24.ceskatelevize.cz/clanek/3</link>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = RssNewsParser.parseRssXml(xml = xml, sourceFallback = "ct24", maxItems = 2)

        assertEquals(2, items.size)
        assertEquals("Vláda & parlament jednají o rozpočtu", items[0].title)
        assertEquals("ČT24 — Hlavní zprávy", items[0].source)
        assertEquals("Podrobnosti z jednání.", items[0].summary)
        assertEquals("Doprava na D1 je plynulá", items[1].title)
    }

    @Test
    fun `parseRssXml returns empty list for blank xml`() {
        assertTrue(RssNewsParser.parseRssXml("  ", "source", 5).isEmpty())
    }
}
