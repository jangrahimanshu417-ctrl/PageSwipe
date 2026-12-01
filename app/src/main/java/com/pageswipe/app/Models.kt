package com.pageswipe.app

import org.json.JSONArray
import org.json.JSONObject

data class VibeQuote(
    val role: String,
    val text: String
)

data class BookItem(
    val id: String,
    val title: String,
    val author: String,
    val mood: String,
    val themes: List<String>,
    val pacing: String, // "Fast-Paced", "Steady", "Conversational"
    val idealCadence: String, // "One Sitting / Vacation", "Chunks & Breaks", "Daily Short Chapters"
    val pages: Int,
    val tensionScore: Int,
    val pacingScore: Int,
    val status: String, // "Unread", "Reading", "Completed", "DNF"
    val rating: Float,
    val currentChapter: Int = 0,
    val totalChapters: Int = 24,
    val synopsis: String,
    val spoilerNote: String = "Late-act twist unlocked once you pass 75% progress.",
    val vibeQuotes: List<VibeQuote>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("author", author)
        put("mood", mood)
        put("themes", JSONArray(themes))
        put("pacing", pacing)
        put("idealCadence", idealCadence)
        put("pages", pages)
        put("tensionScore", tensionScore)
        put("pacingScore", pacingScore)
        put("status", status)
        put("rating", rating.toDouble())
        put("currentChapter", currentChapter)
        put("totalChapters", totalChapters)
        put("synopsis", synopsis)
        put("spoilerNote", spoilerNote)
        put("vibeQuotes", JSONArray().apply {
            vibeQuotes.forEach { q ->
                put(JSONObject().apply {
                    put("role", q.role)
                    put("text", q.text)
                })
            }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject): BookItem {
            val themesArr = obj.optJSONArray("themes")
            val themesList = mutableListOf<String>()
            if (themesArr != null) {
                for (i in 0 until themesArr.length()) {
                    themesList.add(themesArr.optString(i))
                }
            }
            if (themesList.isEmpty()) {
                themesList.add(obj.optString("mood", "General"))
            }

            val quotesArr = obj.optJSONArray("vibeQuotes")
            val quotesList = mutableListOf<VibeQuote>()
            if (quotesArr != null) {
                for (i in 0 until quotesArr.length()) {
                    val qObj = quotesArr.optJSONObject(i)
                    if (qObj != null) {
                        quotesList.add(
                            VibeQuote(
                                role = qObj.optString("role", "Vibe Line"),
                                text = qObj.optString("text", "")
                            )
                        )
                    }
                }
            }
            while (quotesList.size < 3) {
                val role = when (quotesList.size) {
                    0 -> "Voice & Tone"
                    1 -> "Core Premise"
                    else -> "Aftertaste"
                }
                quotesList.add(VibeQuote(role, "A signature line setting the book's atmosphere."))
            }

            return BookItem(
                id = obj.optString("id", "book-${System.nanoTime()}"),
                title = obj.optString("title", "Untitled"),
                author = obj.optString("author", "Unknown Author"),
                mood = obj.optString("mood", themesList.first()),
                themes = themesList,
                pacing = obj.optString("pacing", "Fast-Paced"),
                idealCadence = obj.optString("idealCadence", "Chunks & Breaks"),
                pages = obj.optInt("pages", 320),
                tensionScore = obj.optInt("tensionScore", 75),
                pacingScore = obj.optInt("pacingScore", 80),
                status = obj.optString("status", "Unread"),
                rating = obj.optDouble("rating", 0.0).toFloat(),
                currentChapter = obj.optInt("currentChapter", 0),
                totalChapters = obj.optInt("totalChapters", 24),
                synopsis = obj.optString("synopsis", "Spoiler-free summary."),
                spoilerNote = obj.optString("spoilerNote", "Late-act twist revealed after chapter 18."),
                vibeQuotes = quotesList.take(3)
            )
        }
    }
}

data class CalibrationCard(
    val id: String,
    val title: String,
    val author: String,
    val genre: String,
    val paceTag: String,
    val emotionTag: String,
    val twistTag: String,
    val hook: String
)

enum class AppThemeMode(val label: String) {
    CLEAN("Clean Slim"),
    LIBRARY("Grand Library & Vinyl"),
    DAYLIGHT("Daylight Study"),
    MIDNIGHT("Midnight Lounge"),
    CONSERVATORY("Botanical Conservatory")
}

data class AccentPalette(
    val name: String,
    val primaryHex: Long,
    val secondaryHex: Long
)

val CURATED_ACCENTS = listOf(
    AccentPalette("Cobalt Crisp", 0xFF0071E3, 0xFF409CFF),
    AccentPalette("Antique Brass", 0xFFC58B2A, 0xFFE0A94F),
    AccentPalette("Forest Study", 0xFF2E7D5B, 0xFF4EA37E),
    AccentPalette("Burgundy Spine", 0xFF9E2A3B, 0xFFC44D5E),
    AccentPalette("Slate Ink", 0xFF3B5998, 0xFF607EC2),
    AccentPalette("Amber Vinyl", 0xFFD97706, 0xFFF59E0B)
)
