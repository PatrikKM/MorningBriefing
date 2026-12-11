package com.example.morningbriefing.data.remote.scraper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PriceScraperTest {

    @Test
    fun `parsePriceFromHtml extracts json-ld product offer price`() {
        val html = """
            <html>
              <head>
                <script type="application/ld+json">
                  {
                    "@context": "https://schema.org",
                    "@type": "Product",
                    "name": "Kávovar",
                    "offers": {
                      "@type": "Offer",
                      "price": "12490",
                      "priceCurrency": "CZK"
                    }
                  }
                </script>
              </head>
              <body></body>
            </html>
        """.trimIndent()

        val extracted = PriceScraper.parsePriceFromHtml(html)
        assertNotNull(extracted)
        assertEquals(12490.0, extracted!!.price, 0.01)
        assertEquals("CZK", extracted.currency)
    }

    @Test
    fun `parsePriceFromHtml extracts graph json-ld array offers`() {
        val html = """
            <html>
              <head>
                <script type="application/ld+json">
                  {
                    "@context": "https://schema.org",
                    "@graph": [
                      { "@type": "WebSite", "name": "Eshop" },
                      {
                        "@type": "Product",
                        "offers": [
                          { "@type": "Offer", "lowPrice": "3 490,50 Kč", "priceCurrency": "CZK" }
                        ]
                      }
                    ]
                  }
                </script>
              </head>
            </html>
        """.trimIndent()

        val extracted = PriceScraper.parsePriceFromHtml(html)
        assertNotNull(extracted)
        assertEquals(3490.5, extracted!!.price, 0.01)
        assertEquals("CZK", extracted.currency)
    }

    @Test
    fun `parsePriceFromHtml falls back to product meta tag`() {
        val html = """
            <html>
              <head>
                <meta property="product:price:amount" content="1 999 Kč" />
                <meta property="product:price:currency" content="CZK" />
              </head>
            </html>
        """.trimIndent()

        val extracted = PriceScraper.parsePriceFromHtml(html)
        assertNotNull(extracted)
        assertEquals(1999.0, extracted!!.price, 0.01)
    }

    @Test
    fun `parsePriceFromHtml returns null when no price metadata exists`() {
        assertNull(PriceScraper.parsePriceFromHtml("<html><body><p>Produkt</p></body></html>"))
    }
}
