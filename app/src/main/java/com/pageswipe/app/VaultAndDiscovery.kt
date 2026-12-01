package com.pageswipe.app

import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class DiscoveryResult(val books: List<BookVolume>, val warnings: List<String>)

object LiveBookDiscovery {
    private fun fetch(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.connectTimeout = 7000
        connection.readTimeout = 10000
        connection.setRequestProperty("User-Agent", "PageSwipe/1.0 (Android reading discovery)")
        try {
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    private fun inferStyle(categories: String): BookThemeStyle {
        val text = categories.lowercase(Locale.ROOT)
        return when {
            "science fiction" in text || "space" in text -> BookThemeStyle.SCIFI_BIG_IDEAS
            "thriller" in text || "mystery" in text || "detective" in text -> BookThemeStyle.THRILLERS_TWISTS
            "psychology" in text || "business" in text || "self-help" in text || "leadership" in text -> BookThemeStyle.LEADERSHIP_MIND
            "history" in text || "historical" in text || "romance" in text -> BookThemeStyle.EMOTIONAL_HISTORICAL
            else -> BookThemeStyle.FICTION_MAGIC
        }
    }

    suspend fun search(query: String): DiscoveryResult = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Enter a title, author or subject." }
        coroutineScope {
            suspend fun source(name: String, block: () -> List<BookVolume>): Pair<List<BookVolume>, String?> {
                return try { block() to null }
                catch (error: IOException) { emptyList<BookVolume>() to "$name unavailable: ${error.message}" }
                catch (error: org.json.JSONException) { emptyList<BookVolume>() to "$name returned unreadable data: ${error.message}" }
            }
            val encoded = URLEncoder.encode(query, "UTF-8")
            val google = async {
                source("Google Books") {
                    val data = fetch("https://www.googleapis.com/books/v1/volumes?q=$encoded&maxResults=12").optJSONArray("items")
                    (0 until (data?.length() ?: 0)).mapNotNull { index ->
                        val item = data?.getJSONObject(index) ?: return@mapNotNull null
                        val info = item.optJSONObject("volumeInfo") ?: return@mapNotNull null
                        val title = info.optString("title")
                        if (title.isBlank()) return@mapNotNull null
                        val ids = info.optJSONArray("industryIdentifiers")
                        val isbn = (0 until (ids?.length() ?: 0)).mapNotNull { i -> ids?.getJSONObject(i) }
                            .firstOrNull { it.optString("type") == "ISBN_13" }?.optString("identifier").orEmpty()
                        BookVolume(
                            id = "google-${item.getString("id")}", title = title,
                            author = info.optJSONArray("authors")?.let { authors ->
                                (0 until authors.length()).joinToString(", ") { authors.getString(it) }
                            } ?: "Author unavailable",
                            style = inferStyle(info.optJSONArray("categories")?.toString().orEmpty()),
                            pages = info.optInt("pageCount").takeIf { it > 0 }, isbn = isbn,
                            customCoverUrl = info.optJSONObject("imageLinks")?.optString("thumbnail")?.takeIf { it.isNotBlank() },
                            synopsis = "Publisher description is not spoiler-screened. Add your own spoiler-free notes.",
                            publisherDescription = android.text.Html.fromHtml(info.optString("description"), android.text.Html.FROM_HTML_MODE_LEGACY).toString(),
                            isUserAdded = true, metadataNote = "Google Books: pacing and chapter cadence unavailable; genre inferred from categories."
                        )
                    }
                }
            }
            val library = async {
                source("Open Library") {
                    val data = fetch("https://openlibrary.org/search.json?q=$encoded&limit=12&fields=key,title,author_name,isbn,number_of_pages_median,subject").getJSONArray("docs")
                    (0 until data.length()).mapNotNull { index ->
                        val item = data.getJSONObject(index)
                        val title = item.optString("title")
                        if (title.isBlank()) return@mapNotNull null
                        val isbns = item.optJSONArray("isbn")
                        val isbn = (0 until (isbns?.length() ?: 0)).mapNotNull { i -> isbns?.optString(i) }
                            .firstOrNull { it.matches(Regex("\\d{13}")) }.orEmpty()
                        BookVolume(
                            id = "openlibrary-${item.getString("key")}", title = title,
                            author = item.optJSONArray("author_name")?.optString(0)?.takeIf { it.isNotBlank() } ?: "Author unavailable",
                            style = inferStyle(item.optJSONArray("subject")?.toString().orEmpty()),
                            pages = item.optInt("number_of_pages_median").takeIf { it > 0 }, isbn = isbn,
                            isUserAdded = true, metadataNote = "Open Library: median page estimate; pacing/chapter cadence unavailable; genre inferred."
                        )
                    }
                }
            }
            val results = listOf(google.await(), library.await())
            DiscoveryResult(results.flatMap { it.first }.distinctBy { it.title.lowercase(Locale.ROOT) }, results.mapNotNull { it.second })
        }
    }
}
