package com.example.morningbriefing.data.remote.scraper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class ExtractedPrice(
    val price: Double,
    val currency: String
)

@Singleton
class PriceScraper @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchPrice(url: String): ExtractedPrice? {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://")) return null

        val html = withTimeout(SCRAPE_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                val request = Request.Builder()
                    .url(cleanUrl)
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
        } ?: return null

        return parsePriceFromHtml(html)
    }

    companion object {
        private const val SCRAPE_TIMEOUT_MS = 10_000L
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 16; Mobile) AppleWebKit/537.36 Chrome/134.0.0.0 Mobile Safari/537.36"

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parsePriceFromHtml(html: String): ExtractedPrice? {
            if (html.isBlank()) return null

            var doc: Document? = Jsoup.parse(html)
            try {
                val parsed = doc ?: return null

                // 1. Try JSON-LD structured data (<script type="application/ld+json">)
                val ldScripts = parsed.select("script[type=application/ld+json]")
                for (script in ldScripts) {
                    val rawJson = script.data().ifBlank { script.html() }.trim()
                    if (rawJson.isBlank()) continue
                    val fromLd = extractFromJsonLd(rawJson)
                    if (fromLd != null) return fromLd
                }

                // 2. Fallback to standard OpenGraph / product meta tags
                val metaAmount = listOf(
                    "meta[property=product:price:amount]",
                    "meta[property=og:price:amount]",
                    "meta[itemprop=price]",
                    "meta[name=twitter:data1]"
                ).firstNotNullOfOrNull { selector ->
                    parsed.selectFirst(selector)?.attr("content")?.trim()?.takeIf { it.isNotBlank() }
                } ?: parsed.selectFirst("[itemprop=price]")?.let { el ->
                    el.attr("content").ifBlank { el.text() }
                }

                val numericPrice = parseNumericPrice(metaAmount) ?: return null
                val currency = listOf(
                    "meta[property=product:price:currency]",
                    "meta[property=og:price:currency]",
                    "meta[itemprop=priceCurrency]"
                ).firstNotNullOfOrNull { selector ->
                    parsed.selectFirst(selector)?.attr("content")?.trim()?.takeIf { it.isNotBlank() }
                } ?: parsed.selectFirst("[itemprop=priceCurrency]")?.let { el ->
                    el.attr("content").ifBlank { el.text() }
                }?.trim()?.takeIf { it.isNotBlank() } ?: "CZK"

                return ExtractedPrice(price = numericPrice, currency = currency.uppercase())
            } finally {
                doc = null
            }
        }

        private fun extractFromJsonLd(rawJson: String): ExtractedPrice? {
            return try {
                val root = json.parseToJsonElement(rawJson)
                findProductOfferPrice(root)
            } catch (_: Exception) {
                null
            }
        }

        private fun findProductOfferPrice(element: JsonElement): ExtractedPrice? {
            when (element) {
                is JsonArray -> {
                    for (child in element) {
                        val found = findProductOfferPrice(child)
                        if (found != null) return found
                    }
                }
                is JsonObject -> {
                    if (isProductType(element["@type"])) {
                        val offers = element["offers"]
                        if (offers != null) {
                            val fromOffers = extractOfferPrice(offers)
                            if (fromOffers != null) return fromOffers
                        }
                    }
                    val graph = element["@graph"]
                    if (graph != null) {
                        val fromGraph = findProductOfferPrice(graph)
                        if (fromGraph != null) return fromGraph
                    }
                    for ((_, value) in element) {
                        if (value is JsonObject || value is JsonArray) {
                            val nested = findProductOfferPrice(value)
                            if (nested != null) return nested
                        }
                    }
                }
                is JsonPrimitive -> Unit
            }
            return null
        }

        private fun isProductType(typeElement: JsonElement?): Boolean {
            return when (typeElement) {
                is JsonPrimitive -> typeElement.contentOrNull?.equals("Product", ignoreCase = true) == true
                is JsonArray -> typeElement.any {
                    it is JsonPrimitive && it.contentOrNull?.equals("Product", ignoreCase = true) == true
                }
                else -> false
            }
        }

        private fun extractOfferPrice(offersElement: JsonElement): ExtractedPrice? {
            return when (offersElement) {
                is JsonObject -> {
                    val priceRaw = offersElement["price"]?.jsonPrimitive?.contentOrNull
                        ?: offersElement["lowPrice"]?.jsonPrimitive?.contentOrNull
                    val price = parseNumericPrice(priceRaw)
                    if (price != null) {
                        val currency = offersElement["priceCurrency"]?.jsonPrimitive?.contentOrNull
                            ?.trim()?.takeIf { it.isNotBlank() } ?: "CZK"
                        ExtractedPrice(price = price, currency = currency.uppercase())
                    } else {
                        offersElement["offers"]?.let { extractOfferPrice(it) }
                    }
                }
                is JsonArray -> {
                    offersElement.firstNotNullOfOrNull { extractOfferPrice(it) }
                }
                else -> null
            }
        }

        fun parseNumericPrice(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw
                .replace("\u00A0", "")
                .replace(" ", "")
                .replace("Kč", "", ignoreCase = true)
                .replace("CZK", "", ignoreCase = true)
                .replace("EUR", "", ignoreCase = true)
                .replace("€", "")
                .trim()

            val match = PRICE_REGEX.find(cleaned) ?: return null
            val token = match.value
            val normalized = if (token.contains(',') && token.contains('.')) {
                // Assume last separator is decimal if followed by 1-2 digits, else strip commas
                if (token.lastIndexOf(',') > token.lastIndexOf('.')) {
                    token.replace(".", "").replace(',', '.')
                } else {
                    token.replace(",", "")
                }
            } else if (token.contains(',')) {
                val afterComma = token.substringAfterLast(',')
                if (afterComma.length <= 2) {
                    token.replace(',', '.')
                } else {
                    token.replace(",", "")
                }
            } else {
                token
            }
            return normalized.toDoubleOrNull()?.takeIf { it > 0.0 }
        }

        private val PRICE_REGEX = Regex("""\d+(?:[.,]\d{1,3})?""")
    }
}
