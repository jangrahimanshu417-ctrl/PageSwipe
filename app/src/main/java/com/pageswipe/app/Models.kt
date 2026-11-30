package com.pageswipe.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class ShelfVibe(val label: String, val badge: String, val scoreWeight: Int) {
    UNRATED("Not asked yet", "Unrated", 0),
    LOVED("Couldn't put it down — stayed up late reading", "Loved It", 4),
    GOOD("Solid, enjoyable read — glad I picked it up", "Liked It", 2),
    TOO_SLOW("Too slow for me — lost interest halfway", "Too Slow", -4),
    YET_TO_READ("Sitting on my Play Books shelf — yet to read", "Yet to Read", 1)
}

enum class DiscoveryScope {
    UNDECIDED,
    INSIDE_PLAY_BOOKS,
    OUTSIDE_STOREFRONT
}

enum class PacingFilter(val label: String) {
    ALL("All Pacing"),
    FAST_BREAKNECK("Fast & Breakneck"),
    NO_SLOW_BURNS("Skip Slow-Burn")
}

enum class LengthFilter(val label: String) {
    ALL("Any Length"),
    QUICK_READ("Quick Read (<360p)"),
    DEEP_JOURNEY("Deep Journey (360p+)")
}

enum class MoodFilter(val label: String) {
    ALL("All Moods"),
    GRIPPING_TWIST("Gripping & Twisty"),
    EMOTIONAL_SOUL("Emotional & Deep"),
    CRISP_INSIGHT("Crisp & Practical")
}

data class BookVolume(
    val id: String,
    val title: String,
    val author: String,
    val genre: String,
    val pacing: String,
    val moodTag: String,
    val pages: Int,
    val bindingColor: Color,
    val foilColor: Color,
    val synopsis: String,
    val baseWhySuggested: String = "",
    val matchedWith: String = "",
    val storeTag: String = "Play Books",
    val vibe: ShelfVibe = ShelfVibe.UNRATED,
    val isOwnedInPlayBooks: Boolean = true,
    val completed: Boolean = false
)

object IlluminatedCatalog {
    val playBooksLibrary = listOf(
        BookVolume(
            id = "pb_1",
            title = "Dark Matter",
            author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers",
            pacing = "Breakneck",
            moodTag = "Gripping & Twisty",
            pages = 342,
            bindingColor = Color(0xFF17253B),
            foilColor = Color(0xFFE0B85A),
            synopsis = "Jason Dessen is abducted into an alternate version of his life and must fight across parallel realities to return to his family.",
            baseWhySuggested = "Unread on your Sci-Fi shelf—matches the breakneck momentum you love.",
            matchedWith = "Your Play Books Sci-Fi Shelf",
            vibe = ShelfVibe.LOVED
        ),
        BookVolume(
            id = "pb_2",
            title = "Recursion",
            author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers",
            pacing = "Breakneck",
            moodTag = "Gripping & Twisty",
            pages = 336,
            bindingColor = Color(0xFF113537),
            foilColor = Color(0xFF5EEAD4),
            synopsis = "A neuroscientist invents a chair that lets people relive memories—accidentally shattering the fabric of time and reality.",
            vibe = ShelfVibe.LOVED
        ),
        BookVolume(
            id = "pb_3",
            title = "Project Hail Mary",
            author = "Andy Weir",
            genre = "Sci-Fi & Mind-Bending Thrillers",
            pacing = "Fast & Clever",
            moodTag = "Gripping & Twisty",
            pages = 496,
            bindingColor = Color(0xFF1E224A),
            foilColor = Color(0xFFC4B5FD),
            synopsis = "Ryland Grace wakes up alone on a spacecraft light-years from Earth with amnesia and must solve an extinction-level solar crisis.",
            baseWhySuggested = "Already in your Play Books library! High-stakes problem solving with zero slow filler.",
            matchedWith = "Dark Matter • Recursion",
            vibe = ShelfVibe.YET_TO_READ
        ),
        BookVolume(
            id = "pb_4",
            title = "The Silent Patient",
            author = "Alex Michaelides",
            genre = "Psychological Thrillers",
            pacing = "Sharp & Twisty",
            moodTag = "Gripping & Twisty",
            pages = 336,
            bindingColor = Color(0xFF4C1420),
            foilColor = Color(0xFFFDA4AF),
            synopsis = "A famous painter shoots her husband five times and never speaks another word—until a forensic psychotherapist becomes obsessed with unlocking her motive.",
            vibe = ShelfVibe.LOVED
        ),
        BookVolume(
            id = "pb_5",
            title = "The Housemaid",
            author = "Freida McFadden",
            genre = "Psychological Thrillers",
            pacing = "Bingeable",
            moodTag = "Gripping & Twisty",
            pages = 338,
            bindingColor = Color(0xFF3E101D),
            foilColor = Color(0xFFFBCFE8),
            synopsis = "Millie takes a live-in housemaid job for a wealthy family, only to realize the locked attic door hides far darker secrets than her own past.",
            baseWhySuggested = "Unread gem on your Play Books shelf—fast chapters and sharp twists like The Silent Patient.",
            matchedWith = "The Silent Patient",
            vibe = ShelfVibe.YET_TO_READ
        ),
        BookVolume(
            id = "pb_6",
            title = "The Stationery Shop of Tehran",
            author = "Marjan Kamali",
            genre = "Emotional Historical Fiction",
            pacing = "Rich & Heartfelt",
            moodTag = "Emotional & Deep",
            pages = 320,
            bindingColor = Color(0xFF4A2B12),
            foilColor = Color(0xFFFCD34D),
            synopsis = "Separated during the 1953 coup in Tehran, two young lovers reunite sixty years later to uncover the truth behind their lost letter.",
            vibe = ShelfVibe.LOVED
        ),
        BookVolume(
            id = "pb_7",
            title = "As Long as the Lemon Trees Grow",
            author = "Zoulfa Katouh",
            genre = "Emotional Historical Fiction",
            pacing = "Sweeping & Moving",
            moodTag = "Emotional & Deep",
            pages = 432,
            bindingColor = Color(0xFF3D2912),
            foilColor = Color(0xFFFDE68A),
            synopsis = "In war-torn Homs, a young pharmacy student torn between duty and survival meets a boy fighting to preserve hope.",
            baseWhySuggested = "Unread on your Play Books shelf—carries the exact emotional resonance of The Stationery Shop of Tehran.",
            matchedWith = "The Stationery Shop of Tehran",
            vibe = ShelfVibe.YET_TO_READ
        ),
        BookVolume(
            id = "pb_8",
            title = "The Night Circus",
            author = "Erin Morgenstern",
            genre = "Atmospheric Fantasy",
            pacing = "Slow-Burn",
            moodTag = "Emotional & Deep",
            pages = 512,
            bindingColor = Color(0xFF27272A),
            foilColor = Color(0xFFD4D4D8),
            synopsis = "A magical black-and-white circus appears without warning, hosting a duel between two young illusionists.",
            vibe = ShelfVibe.TOO_SLOW
        )
    )

    val externalStoreCatalog = listOf(
        BookVolume(
            id = "ext_1",
            title = "Upgrade",
            author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers",
            pacing = "Breakneck",
            moodTag = "Gripping & Twisty",
            pages = 352,
            bindingColor = Color(0xFF0F2D4A),
            foilColor = Color(0xFF7DD3FC),
            synopsis = "Logan Ramsay's genome is hacked, sharpening his memory and cognition exponentially—making him the only person capable of stopping a global genetic rewrite.",
            baseWhySuggested = "Same breakneck chapter velocity and grounded bio-sci-fi premise.",
            matchedWith = "Dark Matter • Recursion",
            storeTag = "Google Play Store • ₹399",
            isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_2",
            title = "The Shadow of the Wind",
            author = "Carlos Ruiz Zafón",
            genre = "Emotional Historical Fiction",
            pacing = "Lush & Gripping",
            moodTag = "Emotional & Deep",
            pages = 487,
            bindingColor = Color(0xFF532A12),
            foilColor = Color(0xFFFBBF24),
            synopsis = "In 1945 Barcelona, a boy discovers a cursed novel in the Cemetery of Forgotten Books and uncovers a labyrinth of love, betrayal, and intrigue.",
            baseWhySuggested = "Pairs heartfelt emotional weight with a driving mystery hook.",
            matchedWith = "The Stationery Shop of Tehran",
            storeTag = "Google Play Store • ₹349",
            isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_3",
            title = "Sometimes I Lie",
            author = "Alice Feeney",
            genre = "Psychological Thrillers",
            pacing = "Sharp & Twisty",
            moodTag = "Gripping & Twisty",
            pages = 387,
            bindingColor = Color(0xFF4F1327),
            foilColor = Color(0xFFFDA4AF),
            synopsis = "Amber Reynolds is in a coma: she can't move or speak, she can hear everyone around her, and she knows her husband doesn't love her anymore.",
            baseWhySuggested = "Unreliable narrator and locked-in psychological tension.",
            matchedWith = "The Silent Patient",
            storeTag = "Google Play Store • ₹299",
            isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_4",
            title = "The 5 Dysfunctions of a Team",
            author = "Patrick Lencioni",
            genre = "Leadership & Human Psychology",
            pacing = "Crisp & Practical",
            moodTag = "Crisp & Practical",
            pages = 229,
            bindingColor = Color(0xFF133A2E),
            foilColor = Color(0xFF6EE7B7),
            synopsis = "A sharp leadership fable dissecting trust, healthy conflict, commitment, and accountability inside high-performing teams.",
            baseWhySuggested = "Direct, zero-fluff pacing tailored to readers who skip slow builds.",
            matchedWith = "Your Pacing Profile",
            storeTag = "Google Play Store • ₹320",
            isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_5",
            title = "The Kite Runner",
            author = "Khaled Hosseini",
            genre = "Emotional Historical Fiction",
            pacing = "Sweeping & Moving",
            moodTag = "Emotional & Deep",
            pages = 371,
            bindingColor = Color(0xFF4A2012),
            foilColor = Color(0xFFFCD34D),
            synopsis = "A gripping story of friendship, betrayal, and redemption stretching across Kabul and California.",
            baseWhySuggested = "Deep emotional payoff with high narrative momentum.",
            matchedWith = "Emotional Historical Fiction",
            storeTag = "Google Play Store • ₹379",
            isOwnedInPlayBooks = false
        )
    )
}

object RecommendationEngine {
    data class RankedMatch(
        val book: BookVolume,
        val matchPercent: Int,
        val dynamicReason: String,
        val anchorBooks: String,
        val dnfShieldAlert: String?
    )

    fun rankBooks(
        candidates: List<BookVolume>,
        library: List<BookVolume>,
        pacingFilter: PacingFilter,
        lengthFilter: LengthFilter,
        moodFilter: MoodFilter,
        selectedGenreFilter: String?
    ): List<RankedMatch> {
        val genreScores = mutableMapOf<String, Int>()
        val lovedBooksByGenre = mutableMapOf<String, MutableList<String>>()
        val tooSlowBooks = library.filter { it.vibe == ShelfVibe.TOO_SLOW }
        val hasSlowBurnAversion = tooSlowBooks.isNotEmpty()

        for (b in library) {
            genreScores[b.genre] = (genreScores[b.genre] ?: 0) + b.vibe.scoreWeight
            if (b.vibe == ShelfVibe.LOVED || b.vibe == ShelfVibe.GOOD) {
                lovedBooksByGenre.getOrPut(b.genre) { mutableListOf() }.add(b.title)
            }
        }

        val filtered = candidates.filter { book ->
            val genreMatch = selectedGenreFilter == null || book.genre == selectedGenreFilter
            val pacingMatch = when (pacingFilter) {
                PacingFilter.ALL -> true
                PacingFilter.FAST_BREAKNECK ->
                    book.pacing.contains("Breakneck", ignoreCase = true) ||
                        book.pacing.contains("Fast", ignoreCase = true) ||
                        book.pacing.contains("Twisty", ignoreCase = true) ||
                        book.pacing.contains("Bingeable", ignoreCase = true)
                PacingFilter.NO_SLOW_BURNS -> !book.pacing.contains("Slow", ignoreCase = true)
            }
            val lengthMatch = when (lengthFilter) {
                LengthFilter.ALL -> true
                LengthFilter.QUICK_READ -> book.pages < 360
                LengthFilter.DEEP_JOURNEY -> book.pages >= 360
            }
            val moodMatch = when (moodFilter) {
                MoodFilter.ALL -> true
                else -> book.moodTag.equals(moodFilter.label, ignoreCase = true)
            }
            genreMatch && pacingMatch && lengthMatch && moodMatch
        }

        return filtered.map { book ->
            val gScore = genreScores[book.genre] ?: 0
            val anchors = lovedBooksByGenre[book.genre]?.distinct() ?: emptyList()
            val isSlowBook = book.pacing.contains("Slow", ignoreCase = true)
            val dnfAlert = if (hasSlowBurnAversion && isSlowBook) {
                "DNF Shield: Mirrors the slow-burn pacing you flagged in ${tooSlowBooks.first().title}."
            } else null

            val rawPercent = 76 + gScore * 4 - if (dnfAlert != null) 14 else 0
            val percent = rawPercent.coerceIn(64, 99)

            val reason = when {
                anchors.isNotEmpty() ->
                    "$percent% DNA Match: Because you rated ${anchors.joinToString(" & ")} positively, we ranked this ${book.pacing.lowercase()} volume high in ${book.genre}."
                book.baseWhySuggested.isNotEmpty() ->
                    "$percent% DNA Match: ${book.baseWhySuggested}"
                else ->
                    "$percent% DNA Match: Tuned to your ${book.moodTag.lowercase()} mood and ${book.pacing.lowercase()} reading rhythm."
            }

            RankedMatch(
                book = book,
                matchPercent = percent,
                dynamicReason = reason,
                anchorBooks = if (anchors.isNotEmpty()) anchors.joinToString(" • ") else book.matchedWith.ifEmpty { book.genre },
                dnfShieldAlert = dnfAlert
            )
        }.sortedByDescending { it.matchPercent }
    }
}

/**
 * Full on-device persistence vault:
 * Saves connection status, custom-added Play Books, conversational shelf vibes,
 * Reading Bag items (including completion checkmarks), dismissed swipe IDs, and active filters.
 */
object IlluminatedVault {
    private const val PREFS_NAME = "pageswipe_v5_illuminated_vault"
    private const val KEY_CONNECTED = "is_connected"
    private const val KEY_CUSTOM_BOOKS = "custom_books_json"
    private const val KEY_VIBES = "vibe_map_json"
    private const val KEY_BAG = "bag_items_json"
    private const val KEY_DISMISSED = "dismissed_ids_json"
    private const val KEY_SCOPE = "discovery_scope"
    private const val KEY_PACING = "pacing_filter"
    private const val KEY_LENGTH = "length_filter"
    private const val KEY_MOOD = "mood_filter"
    private const val KEY_GENRE = "genre_filter"

    data class RestoredPreferences(
        val isConnected: Boolean,
        val library: List<BookVolume>,
        val bag: List<BookVolume>,
        val dismissedIds: Set<String>,
        val scope: DiscoveryScope,
        val pacing: PacingFilter,
        val length: LengthFilter,
        val mood: MoodFilter,
        val selectedGenre: String?
    )

    fun saveAll(
        context: Context,
        connected: Boolean,
        library: List<BookVolume>,
        bag: List<BookVolume>,
        dismissedIds: Set<String>,
        scope: DiscoveryScope,
        pacing: PacingFilter,
        length: LengthFilter,
        mood: MoodFilter,
        selectedGenre: String?
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val vibeObj = JSONObject()
        library.forEach { vibeObj.put(it.id, it.vibe.name) }

        val customArr = JSONArray()
        library.filter { it.id.startsWith("custom_") }.forEach { b ->
            customArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("genre", b.genre)
                    put("pacing", b.pacing)
                    put("moodTag", b.moodTag)
                    put("pages", b.pages)
                    put("synopsis", b.synopsis)
                    put("vibe", b.vibe.name)
                }
            )
        }

        val bagArr = JSONArray()
        bag.forEach { b ->
            bagArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("completed", b.completed)
                }
            )
        }

        val dismissedArr = JSONArray()
        dismissedIds.forEach { dismissedArr.put(it) }

        prefs.edit()
            .putBoolean(KEY_CONNECTED, connected)
            .putString(KEY_CUSTOM_BOOKS, customArr.toString())
            .putString(KEY_VIBES, vibeObj.toString())
            .putString(KEY_BAG, bagArr.toString())
            .putString(KEY_DISMISSED, dismissedArr.toString())
            .putString(KEY_SCOPE, scope.name)
            .putString(KEY_PACING, pacing.name)
            .putString(KEY_LENGTH, length.name)
            .putString(KEY_MOOD, mood.name)
            .putString(KEY_GENRE, selectedGenre)
            .apply()
    }

    fun restoreAll(context: Context): RestoredPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val connected = prefs.getBoolean(KEY_CONNECTED, false)

        val vibeMap = mutableMapOf<String, ShelfVibe>()
        prefs.getString(KEY_VIBES, null)?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { k ->
                    runCatching { ShelfVibe.valueOf(obj.getString(k)) }.getOrNull()?.let { vibeMap[k] = it }
                }
            }
        }

        val customBooks = mutableListOf<BookVolume>()
        prefs.getString(KEY_CUSTOM_BOOKS, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val savedVibe = vibeMap[id] ?: runCatching { ShelfVibe.valueOf(o.optString("vibe")) }.getOrDefault(ShelfVibe.LOVED)
                    customBooks.add(
                        BookVolume(
                            id = id,
                            title = o.getString("title"),
                            author = o.optString("author", "Unknown Author"),
                            genre = o.optString("genre", "General Fiction"),
                            pacing = o.optString("pacing", "Fast & Clever"),
                            moodTag = o.optString("moodTag", "Gripping & Twisty"),
                            pages = o.optInt("pages", 340),
                            bindingColor = Color(0xFF1A3A32),
                            foilColor = Color(0xFFE0B85A),
                            synopsis = o.optString("synopsis", "Added to your Play Books library."),
                            vibe = savedVibe
                        )
                    )
                }
            }
        }

        val mergedLibrary = customBooks + IlluminatedCatalog.playBooksLibrary.map { b ->
            vibeMap[b.id]?.let { b.copy(vibe = it) } ?: b
        }

        val allKnownBooks = mergedLibrary + IlluminatedCatalog.externalStoreCatalog
        val restoredBag = mutableListOf<BookVolume>()
        prefs.getString(KEY_BAG, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val completed = o.optBoolean("completed", false)
                    allKnownBooks.find { it.id == id }?.let { restoredBag.add(it.copy(completed = completed)) }
                }
            }
        }

        val dismissed = mutableSetOf<String>()
        prefs.getString(KEY_DISMISSED, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) dismissed.add(arr.getString(i))
            }
        }

        val scope = prefs.getString(KEY_SCOPE, null)?.let { runCatching { DiscoveryScope.valueOf(it) }.getOrNull() } ?: DiscoveryScope.UNDECIDED
        val pacing = prefs.getString(KEY_PACING, null)?.let { runCatching { PacingFilter.valueOf(it) }.getOrNull() } ?: PacingFilter.ALL
        val length = prefs.getString(KEY_LENGTH, null)?.let { runCatching { LengthFilter.valueOf(it) }.getOrNull() } ?: LengthFilter.ALL
        val mood = prefs.getString(KEY_MOOD, null)?.let { runCatching { MoodFilter.valueOf(it) }.getOrNull() } ?: MoodFilter.ALL
        val genre = prefs.getString(KEY_GENRE, null)

        return RestoredPreferences(
            isConnected = connected,
            library = mergedLibrary,
            bag = restoredBag,
            dismissedIds = dismissed,
            scope = scope,
            pacing = pacing,
            length = length,
            mood = mood,
            selectedGenre = genre
        )
    }
}
