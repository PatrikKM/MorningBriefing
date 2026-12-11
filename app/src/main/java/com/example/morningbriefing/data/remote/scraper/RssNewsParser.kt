package com.example.morningbriefing.data.remote.scraper

import com.example.morningbriefing.domain.model.NewsItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RssNewsParser @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchNews(feedUrls: List<String>, maxItems: Int): List<NewsItem> {
        if (feedUrls.isEmpty() || maxItems <= 0) return emptyList()
        val collected = mutableListOf<NewsItem>()
        val seenTitles = HashSet<String>()

        for (url in feedUrls) {
            if (collected.size >= maxItems) break
            val xml = fetchXmlWithTimeout(url) ?: continue
            val remaining = maxItems - collected.size
            val parsed = parseRssXml(
                xml = xml,
                sourceFallback = extractHostLabel(url),
                maxItems = remaining
            )
            for (item in parsed) {
                val normalizedKey = item.title.lowercase().trim()
                if (seenTitles.add(normalizedKey)) {
                    collected.add(item)
                    if (collected.size >= maxItems) break
                }
            }
        }
        return collected
    }

    private suspend fun fetchXmlWithTimeout(url: String): String? = withTimeout(FEED_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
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
        private const val FEED_TIMEOUT_MS = 10_000L
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 16; Mobile) AppleWebKit/537.36 Chrome/134.0.0.0 Mobile Safari/537.36"

        fun parseRssXml(
            xml: String,
            sourceFallback: String,
            maxItems: Int = 5
        ): List<NewsItem> {
            if (xml.isBlank() || maxItems <= 0) return emptyList()

            var xmlDoc: Document? = Jsoup.parse(xml, "", Parser.xmlParser())
            try {
                val doc = xmlDoc ?: return emptyList()
                val channelTitle = cleanText(doc.selectFirst("channel > title, feed > title")?.text())
                    .ifBlank { sourceFallback }

                val items = doc.select("item, entry")
                val result = ArrayList<NewsItem>(minOf(items.size, maxItems))
                for (entry in items) {
                    if (result.size >= maxItems) break
                    val rawTitle = entry.selectFirst("title")?.text().orEmpty()
                    val cleanTitle = cleanText(rawTitle)
                    if (cleanTitle.isBlank()) continue

                    val rawDesc = entry.selectFirst("description, summary, content")?.text().orEmpty()
                    val cleanSummary = cleanText(rawDesc).take(220).takeIf { it.isNotBlank() }

                    val link = entry.selectFirst("link")?.let { linkEl ->
                        linkEl.attr("href").ifBlank { linkEl.text() }
                    }?.trim()?.takeIf { it.isNotBlank() }

                    result.add(
                        NewsItem(
                            title = cleanTitle,
                            source = channelTitle,
                            summary = cleanSummary,
                            link = link
                        )
                    )
                }
                return result
            } finally {
                xmlDoc = null
            }
        }

        fun cleanText(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            var fragmentDoc: Document? = Jsoup.parseBodyFragment(raw)
            return try {
                fragmentDoc?.text()?.replace(WHITESPACE_REGEX, " ")?.trim().orEmpty()
            } finally {
                fragmentDoc = null
            }
        }

        private val WHITESPACE_REGEX = Regex("""\s+""")

        private fun extractHostLabel(url: String): String {
            return try {
                URI(url).host?.removePrefix("www.") ?: "Zprávy"
            } catch (_: Exception) {
                "Zprávy"
            }
        }
    }
}
