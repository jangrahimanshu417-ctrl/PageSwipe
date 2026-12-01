package com.pageswipe.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class PersistedState(
    val books: List<BookItem>,
    val themeMode: AppThemeMode,
    val accentIndex: Int,
    val accentLocked: Boolean,
    val currentPickId: String,
    val lastCompletedTitle: String,
    val likedCalibrationIds: Set<String>,
    val passedCalibrationIds: Set<String>
)

object LocalVault {
    private const val PREFS_NAME = "pageswipe_v15_fold7_vault"
    private const val KEY_STATE = "full_state_json"

    fun save(context: Context, state: PersistedState) {
        val json = serializeToJson(state)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATE, json)
            .apply()
    }

    fun load(context: Context): PersistedState {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null)
        return if (raw != null) {
            deserializeFromJson(raw)
        } else {
            PersistedState(
                books = SeedLibrary.initialBooks(),
                themeMode = AppThemeMode.LIBRARY,
                accentIndex = 1,
                accentLocked = false,
                currentPickId = "recursion",
                lastCompletedTitle = "Dark Matter",
                likedCalibrationIds = emptySet(),
                passedCalibrationIds = emptySet()
            )
        }
    }

    fun serializeToJson(state: PersistedState): String {
        return JSONObject().apply {
            put("app", "PageSwipe")
            put("version", "15.0-Fold7")
            put("themeMode", state.themeMode.name)
            put("accentIndex", state.accentIndex)
            put("accentLocked", state.accentLocked)
            put("currentPickId", state.currentPickId)
            put("lastCompletedTitle", state.lastCompletedTitle)
            put("likedCalibrationIds", JSONArray(state.likedCalibrationIds.toList()))
            put("passedCalibrationIds", JSONArray(state.passedCalibrationIds.toList()))
            put("books", JSONArray().apply {
                state.books.forEach { put(it.toJson()) }
            })
        }.toString(2)
    }

    fun deserializeFromJson(raw: String): PersistedState {
        return try {
            val root = JSONObject(raw)
            val booksArr = root.optJSONArray("books")
            val list = mutableListOf<BookItem>()
            if (booksArr != null) {
                for (i in 0 until booksArr.length()) {
                    booksArr.optJSONObject(i)?.let { list.add(BookItem.fromJson(it)) }
                }
            }
            val finalBooks = if (list.isEmpty()) SeedLibrary.initialBooks() else list
            val themeName = root.optString("themeMode", AppThemeMode.LIBRARY.name)
            val theme = AppThemeMode.entries.find { it.name == themeName } ?: AppThemeMode.LIBRARY

            val liked = mutableSetOf<String>()
            root.optJSONArray("likedCalibrationIds")?.let { arr ->
                for (i in 0 until arr.length()) liked.add(arr.optString(i))
            }
            val passed = mutableSetOf<String>()
            root.optJSONArray("passedCalibrationIds")?.let { arr ->
                for (i in 0 until arr.length()) passed.add(arr.optString(i))
            }

            PersistedState(
                books = finalBooks,
                themeMode = theme,
                accentIndex = root.optInt("accentIndex", 1),
                accentLocked = root.optBoolean("accentLocked", false),
                currentPickId = root.optString("currentPickId", finalBooks.first().id),
                lastCompletedTitle = root.optString("lastCompletedTitle", "Dark Matter"),
                likedCalibrationIds = liked,
                passedCalibrationIds = passed
            )
        } catch (_: Throwable) {
            PersistedState(
                books = SeedLibrary.initialBooks(),
                themeMode = AppThemeMode.LIBRARY,
                accentIndex = 1,
                accentLocked = false,
                currentPickId = "recursion",
                lastCompletedTitle = "Dark Matter",
                likedCalibrationIds = emptySet(),
                passedCalibrationIds = emptySet()
            )
        }
    }

    fun parseCsvBooks(csvText: String): List<BookItem> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) return emptyList()
        val imported = mutableListOf<BookItem>()
        for (line in lines.drop(1)) {
            val cols = line.split(",").map { it.trim().trim('"') }
            val title = cols.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: continue
            val author = cols.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: "Unknown Author"
            val mood = cols.getOrNull(2)?.takeIf { it.isNotEmpty() } ?: "Thriller"
            val pages = cols.getOrNull(3)?.toIntOrNull() ?: 320
            val status = cols.getOrNull(4)?.takeIf { it.isNotEmpty() } ?: "Unread"
            imported.add(
                BookItem(
                    id = "csv-${System.nanoTime()}-${imported.size}",
                    title = title,
                    author = author,
                    mood = mood,
                    themes = listOf(mood),
                    pacing = "Fast-Paced",
                    idealCadence = if (pages <= 360) "One Sitting / Vacation" else "Chunks & Breaks",
                    pages = pages,
                    tensionScore = 80,
                    pacingScore = 82,
                    status = status,
                    rating = 0f,
                    synopsis = "Imported from CSV library file.",
                    vibeQuotes = listOf(
                        VibeQuote("Voice & Tone", "An opening line that sets the book's immediate energy."),
                        VibeQuote("Core Premise", "The central mystery or conflict driving the chapters."),
                        VibeQuote("Aftertaste", "The lasting impression left behind on the final page.")
                    )
                )
            )
        }
        return imported
    }
}

object BookDiscoveryClient {
    fun searchParallel(query: String): List<BookItem> {
        if (query.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val results = mutableListOf<BookItem>()

        // 1. Google Books API
        try {
            val url = URL("https://www.googleapis.com/books/v1/volumes?q=$encoded&maxResults=6")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            val body = conn.inputStream.bufferedReader().readText()
            val items = JSONObject(body).optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val info = items.optJSONObject(i)?.optJSONObject("volumeInfo") ?: continue
                    val title = info.optString("title", "").takeIf { it.isNotBlank() } ?: continue
                    val authorsArr = info.optJSONArray("authors")
                    val author = if (authorsArr != null && authorsArr.length() > 0) authorsArr.optString(0) else "Unknown Author"
                    val catsArr = info.optJSONArray("categories")
                    val theme = if (catsArr != null && catsArr.length() > 0) catsArr.optString(0) else "Fiction"
                    val pages = info.optInt("pageCount", 320).let { if (it <= 0) 320 else it }
                    val desc = info.optString("description", "Discovered via Google Books.")
                        .replace(Regex("<.*?>"), "")
                        .take(240)

                    results.add(
                        BookItem(
                            id = "gb-${title.hashCode()}-$i",
                            title = title,
                            author = author,
                            mood = theme,
                            themes = listOf(theme),
                            pacing = if (pages < 360) "Fast-Paced" else "Steady",
                            idealCadence = if (pages <= 360) "One Sitting / Vacation" else "Chunks & Breaks",
                            pages = pages,
                            tensionScore = 78,
                            pacingScore = 82,
                            status = "Unread",
                            rating = 0f,
                            synopsis = desc.ifBlank { "Spoiler-free discovery entry." },
                            vibeQuotes = listOf(
                                VibeQuote("Voice & Tone", "A distinct narrative voice pulled from your discovery search."),
                                VibeQuote("Core Premise", desc.take(110).ifBlank { "A compelling central conflict." }),
                                VibeQuote("Aftertaste", "Added directly to your PageSwipe shelf.")
                            )
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        }

        // 2. Open Library API
        try {
            val url = URL("https://openlibrary.org/search.json?q=$encoded&limit=6")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            val body = conn.inputStream.bufferedReader().readText()
            val docs = JSONObject(body).optJSONArray("docs")
            if (docs != null) {
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val title = doc.optString("title", "").takeIf { it.isNotBlank() } ?: continue
                    if (results.any { it.title.equals(title, ignoreCase = true) }) continue
                    val authorsArr = doc.optJSONArray("author_name")
                    val author = if (authorsArr != null && authorsArr.length() > 0) authorsArr.optString(0) else "Unknown Author"
                    val pages = doc.optInt("number_of_pages_median", 310).let { if (it <= 0) 310 else it }
                    val firstSentence = doc.optJSONArray("first_sentence")?.optString(0)
                        ?: "Discovered via Open Library parallel search."

                    results.add(
                        BookItem(
                            id = "ol-${title.hashCode()}-$i",
                            title = title,
                            author = author,
                            mood = "Open Library Pick",
                            themes = listOf("Discovery", "Fiction"),
                            pacing = "Steady",
                            idealCadence = "Chunks & Breaks",
                            pages = pages,
                            tensionScore = 74,
                            pacingScore = 76,
                            status = "Unread",
                            rating = 0f,
                            synopsis = firstSentence,
                            vibeQuotes = listOf(
                                VibeQuote("Opening Line", firstSentence),
                                VibeQuote("Core Premise", "Surfaced via Open Library parallel catalog search."),
                                VibeQuote("Aftertaste", "Ready for your shelf or next-read matchmaker.")
                            )
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        }

        return results
    }
}
