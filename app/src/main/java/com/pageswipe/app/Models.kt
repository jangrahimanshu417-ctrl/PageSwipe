package com.pageswipe.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class ShelfVibe(val label: String, val badge: String, val scoreWeight: Int) {
    UNRATED("Not calibrated yet", "Unrated", 0),
    LOVED("Loved it — couldn't put it down", "Loved It", 5),
    GOOD("Liked it — solid read", "Liked It", 2),
    TOO_SLOW("Not for me / Too slow", "Passed", -4),
    YET_TO_READ("Yet to read — on my shelf", "Yet to Read", 1)
}

enum class AppPhase {
    ONBOARDING,
    CALIBRATION_SWIPE,
    RECOMMENDATIONS
}

enum class DiscoveryScope {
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
    val coverUrl: String? = null,
    val isbn: String? = null,
    val bindingColor: Color = Color(0xFF17253B),
    val foilColor: Color = Color(0xFFE0B85A),
    val synopsis: String,
    val baseWhySuggested: String = "",
    val matchedWith: String = "",
    val storeTag: String = "Play Books",
    val vibe: ShelfVibe = ShelfVibe.UNRATED,
    val isOwnedInPlayBooks: Boolean = true,
    val completed: Boolean = false
) {
    fun resolvedCoverUrl(): String? {
        if (!coverUrl.isNullOrBlank()) {
            return coverUrl.replace("http://", "https://")
        }
        if (!isbn.isNullOrBlank()) {
            return "https://covers.openlibrary.org/b/isbn/${isbn}-L.jpg?default=false"
        }
        return null
    }
}

object MasterCatalog {
    val fallbackPlayBooksLibrary = listOf(
        BookVolume(
            id = "pb_1", title = "Dark Matter", author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 342, isbn = "9781101904220", bindingColor = Color(0xFF17253B), foilColor = Color(0xFFE0B85A),
            synopsis = "Jason Dessen is abducted into an alternate version of his life and must fight across parallel realities to return to his family.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_2", title = "Recursion", author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 336, isbn = "9781524759780", bindingColor = Color(0xFF113537), foilColor = Color(0xFF5EEAD4),
            synopsis = "A neuroscientist invents a chair that lets people relive memories—accidentally shattering the fabric of time and reality.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_3", title = "Project Hail Mary", author = "Andy Weir",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Fast & Clever", moodTag = "Gripping & Twisty",
            pages = 496, isbn = "9780593135204", bindingColor = Color(0xFF1E224A), foilColor = Color(0xFFC4B5FD),
            synopsis = "Ryland Grace wakes up alone on a spacecraft light-years from Earth with amnesia and must solve an extinction-level solar crisis.",
            baseWhySuggested = "Unread on your Play Books shelf—breakneck science puzzle with zero slow filler.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_4", title = "The Silent Patient", author = "Alex Michaelides",
            genre = "Psychological Thrillers", pacing = "Sharp & Twisty", moodTag = "Gripping & Twisty",
            pages = 336, isbn = "9781250301697", bindingColor = Color(0xFF4C1420), foilColor = Color(0xFFFDA4AF),
            synopsis = "A famous painter shoots her husband five times and never speaks another word—until a forensic psychotherapist becomes obsessed with unlocking her motive.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_5", title = "The Housemaid", author = "Freida McFadden",
            genre = "Psychological Thrillers", pacing = "Bingeable", moodTag = "Gripping & Twisty",
            pages = 338, isbn = "9781538742570", bindingColor = Color(0xFF3E101D), foilColor = Color(0xFFFBCFE8),
            synopsis = "Millie takes a live-in housemaid job for a wealthy family, only to realize the locked attic door hides far darker secrets.",
            baseWhySuggested = "Fast chapters and razor-sharp psychological twists.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_6", title = "Verity", author = "Colleen Hoover",
            genre = "Psychological Thrillers", pacing = "Bingeable", moodTag = "Gripping & Twisty",
            pages = 336, isbn = "9781538724736", bindingColor = Color(0xFF3B1224), foilColor = Color(0xFFFDA4AF),
            synopsis = "Lowen Ashleigh is hired to complete the remaining books of an injured bestselling author, only to uncover a chilling unfinished autobiography.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_7", title = "The Stationery Shop of Tehran", author = "Marjan Kamali",
            genre = "Emotional Historical Fiction", pacing = "Rich & Heartfelt", moodTag = "Emotional & Deep",
            pages = 320, isbn = "9781489293572", bindingColor = Color(0xFF4A2B12), foilColor = Color(0xFFFCD34D),
            synopsis = "Separated during the 1953 coup in Tehran, two young lovers reunite sixty years later to uncover the truth behind their lost letter.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_8", title = "As Long as the Lemon Trees Grow", author = "Zoulfa Katouh",
            genre = "Emotional Historical Fiction", pacing = "Sweeping & Moving", moodTag = "Emotional & Deep",
            pages = 432, isbn = "9780316351393", bindingColor = Color(0xFF3D2912), foilColor = Color(0xFFFDE68A),
            synopsis = "In war-torn Homs, a young pharmacy student torn between duty and survival meets a boy fighting to preserve hope.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_9", title = "The Night Circus", author = "Erin Morgenstern",
            genre = "Atmospheric Fantasy", pacing = "Slow-Burn", moodTag = "Emotional & Deep",
            pages = 512, isbn = "9780307744432", bindingColor = Color(0xFF27272A), foilColor = Color(0xFFD4D4D8),
            synopsis = "A magical black-and-white circus appears without warning, hosting a slow-unfolding duel between two young illusionists.",
            vibe = ShelfVibe.UNRATED
        ),
        BookVolume(
            id = "pb_10", title = "Extreme Ownership", author = "Jocko Willink & Leif Babin",
            genre = "Leadership & Human Psychology", pacing = "Crisp & Practical", moodTag = "Crisp & Practical",
            pages = 320, isbn = "9781250067050", bindingColor = Color(0xFF133A2E), foilColor = Color(0xFF6EE7B7),
            synopsis = "Combat-tested leadership principles on decentralized command, accountability, and leading high-stakes teams.",
            vibe = ShelfVibe.UNRATED
        )
    )

    val curatedStoreCatalog = listOf(
        BookVolume(
            id = "ext_1", title = "Upgrade", author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 352, isbn = "9780593157534",
            synopsis = "Logan Ramsay's genome is hacked, sharpening his cognition exponentially—making him the only person able to stop a global genetic rewrite.",
            baseWhySuggested = "Same breakneck chapter velocity and grounded bio-sci-fi premise.",
            storeTag = "Google Play Books • ₹399", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_2", title = "The Shadow of the Wind", author = "Carlos Ruiz Zafón",
            genre = "Emotional Historical Fiction", pacing = "Lush & Gripping", moodTag = "Emotional & Deep",
            pages = 487, isbn = "9780143034902",
            synopsis = "In 1945 Barcelona, a boy discovers a cursed novel in the Cemetery of Forgotten Books and uncovers a labyrinth of love and intrigue.",
            baseWhySuggested = "Pairs heartfelt emotional weight with a driving mystery hook.",
            storeTag = "Google Play Books • ₹349", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_3", title = "Sometimes I Lie", author = "Alice Feeney",
            genre = "Psychological Thrillers", pacing = "Sharp & Twisty", moodTag = "Gripping & Twisty",
            pages = 387, isbn = "9781250144843",
            synopsis = "Amber Reynolds is in a coma: she can't move or speak, she can hear everyone around her, and she knows her husband doesn't love her anymore.",
            baseWhySuggested = "Unreliable narrator and locked-in psychological tension.",
            storeTag = "Google Play Books • ₹299", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_4", title = "The 5 Dysfunctions of a Team", author = "Patrick Lencioni",
            genre = "Leadership & Human Psychology", pacing = "Crisp & Practical", moodTag = "Crisp & Practical",
            pages = 229, isbn = "9780787960759",
            synopsis = "A sharp leadership fable dissecting trust, healthy conflict, commitment, and accountability inside high-performing teams.",
            baseWhySuggested = "Direct, zero-fluff pacing tailored to practical leadership readers.",
            storeTag = "Google Play Books • ₹320", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_5", title = "The Kite Runner", author = "Khaled Hosseini",
            genre = "Emotional Historical Fiction", pacing = "Sweeping & Moving", moodTag = "Emotional & Deep",
            pages = 371, isbn = "9781594631931",
            synopsis = "A gripping story of friendship, betrayal, and redemption stretching across Kabul and California.",
            baseWhySuggested = "Deep emotional payoff with relentless narrative momentum.",
            storeTag = "Google Play Books • ₹379", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_6", title = "The Martian", author = "Andy Weir",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Fast & Clever", moodTag = "Gripping & Twisty",
            pages = 387, isbn = "9780553418026",
            synopsis = "Stranded alone on Mars after a dust storm, astronaut Mark Watney uses ingenuity and wit to engineer his survival.",
            baseWhySuggested = "Witty, high-stakes problem solving with brisk chapters.",
            storeTag = "Google Play Books • ₹350", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_7", title = "Gone Girl", author = "Gillian Flynn",
            genre = "Psychological Thrillers", pacing = "Sharp & Twisty", moodTag = "Gripping & Twisty",
            pages = 432, isbn = "9780307588371",
            synopsis = "On his fifth wedding anniversary, Nick Dunne reports that his wife Amy has suddenly vanished—and every clue points directly to him.",
            baseWhySuggested = "Razor-sharp dual perspective with unforgettable mid-book reversals.",
            storeTag = "Google Play Books • ₹399", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_8", title = "The Family Upstairs", author = "Lisa Jewell",
            genre = "Psychological Thrillers", pacing = "Bingeable", moodTag = "Gripping & Twisty",
            pages = 352, isbn = "9781501190100",
            synopsis = "On her twenty-fifth birthday, Libby inherits a Chelsea mansion—and uncovers the dark cult history of the babies left behind inside.",
            baseWhySuggested = "Atmospheric domestic suspense that hooks from chapter one.",
            storeTag = "Google Play Books • ₹329", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_9", title = "Behind Closed Doors", author = "B.A. Paris",
            genre = "Psychological Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 304, isbn = "9781250132369",
            synopsis = "Jack and Grace appear to be the perfect couple—until you realize Grace never answers the phone and the bedroom windows have bars.",
            baseWhySuggested = "Claustrophobic, fast-paced thriller you can finish in two sittings.",
            storeTag = "Google Play Books • ₹289", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_10", title = "The Girl on the Train", author = "Paula Hawkins",
            genre = "Psychological Thrillers", pacing = "Sharp & Twisty", moodTag = "Gripping & Twisty",
            pages = 336, isbn = "9781594634024",
            synopsis = "Rachel watches the same couple every morning from her commuter train—until she witnesses something shocking that pulls her into a missing-person case.",
            baseWhySuggested = "Layered unreliable perspectives with accelerating tension.",
            storeTag = "Google Play Books • ₹310", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_11", title = "A Thousand Splendid Suns", author = "Khaled Hosseini",
            genre = "Emotional Historical Fiction", pacing = "Sweeping & Moving", moodTag = "Emotional & Deep",
            pages = 384, isbn = "9781594483851",
            synopsis = "Two generations of Afghan women form an unbreakable bond of survival, sacrifice, and hope across three decades of upheaval.",
            baseWhySuggested = "Unforgettable emotional storytelling with powerful human resilience.",
            storeTag = "Google Play Books • ₹399", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_12", title = "The Nightingale", author = "Kristin Hannah",
            genre = "Emotional Historical Fiction", pacing = "Lush & Gripping", moodTag = "Emotional & Deep",
            pages = 440, isbn = "9780312577223",
            synopsis = "Two estranged sisters in Nazi-occupied France risk everything on separate paths of resistance and survival.",
            baseWhySuggested = "High-stakes historical drama with deeply moving character arcs.",
            storeTag = "Google Play Books • ₹410", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_13", title = "Before We Were Strangers", author = "Renée Carlino",
            genre = "Emotional Historical Fiction", pacing = "Rich & Heartfelt", moodTag = "Emotional & Deep",
            pages = 336, isbn = "9781501105777",
            synopsis = "Fifteen years after losing touch in New York, two former lovers reconnect through a missed-connection ad.",
            baseWhySuggested = "Warm, bittersweet second-chance narrative.",
            storeTag = "Google Play Books • ₹299", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_14", title = "Pines (Wayward Pines #1)", author = "Blake Crouch",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 320, isbn = "9781612183954",
            synopsis = "Secret Service agent Ethan Burke wakes up in an idyllic Idaho town where no one can leave and an electrified fence surrounds the valley.",
            baseWhySuggested = "Pure mystery-box adrenaline from the author of Dark Matter.",
            storeTag = "Google Play Books • ₹279", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_15", title = "The Three-Body Problem", author = "Cixin Liu",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Fast & Clever", moodTag = "Gripping & Twisty",
            pages = 400, isbn = "9780765382030",
            synopsis = "A secret military project sends signals into space and makes contact with an alien civilization on the brink of destruction.",
            baseWhySuggested = "Mind-expanding physics mystery on a cosmic scale.",
            storeTag = "Google Play Books • ₹420", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_16", title = "Ready Player One", author = "Ernest Cline",
            genre = "Sci-Fi & Mind-Bending Thrillers", pacing = "Breakneck", moodTag = "Gripping & Twisty",
            pages = 384, isbn = "9780307887443",
            synopsis = "In 2045, humanity escapes into the OASIS virtual universe, where a high-stakes Easter egg hunt holds the key to a trillion-dollar fortune.",
            baseWhySuggested = "Fast-moving quest packed with puzzles and nostalgic energy.",
            storeTag = "Google Play Books • ₹340", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_17", title = "The Advantage", author = "Patrick Lencioni",
            genre = "Leadership & Human Psychology", pacing = "Crisp & Practical", moodTag = "Crisp & Practical",
            pages = 240, isbn = "9780470941522",
            synopsis = "Why organizational health trumps every other competitive advantage—and a clear playbook to align leadership teams.",
            baseWhySuggested = "Actionable, fluff-free leadership clarity.",
            storeTag = "Google Play Books • ₹450", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_18", title = "Radical Candor", author = "Kim Scott",
            genre = "Leadership & Human Psychology", pacing = "Crisp & Practical", moodTag = "Crisp & Practical",
            pages = 272, isbn = "9781250103505",
            synopsis = "How to care personally while challenging directly so your team grows without micromanagement.",
            baseWhySuggested = "Practical day-to-day coaching frameworks for people managers.",
            storeTag = "Google Play Books • ₹399", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_19", title = "Thinking, Fast and Slow", author = "Daniel Kahneman",
            genre = "Leadership & Human Psychology", pacing = "Fast & Clever", moodTag = "Crisp & Practical",
            pages = 499, isbn = "9780374533557",
            synopsis = "Nobel laureate Daniel Kahneman reveals the two systems that drive how we think, judge, and make decisions.",
            baseWhySuggested = "Deep cognitive psychology insights into decision biases.",
            storeTag = "Google Play Books • ₹449", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_20", title = "The Courage to Be Disliked", author = "Ichiro Kishimi",
            genre = "Leadership & Human Psychology", pacing = "Crisp & Practical", moodTag = "Crisp & Practical",
            pages = 288, isbn = "9781501197277",
            synopsis = "A philosophical dialogue exploring Adlerian psychology, personal freedom, and releasing the need for external validation.",
            baseWhySuggested = "Conversational, piercing dialogue that shifts perspective.",
            storeTag = "Google Play Books • ₹349", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_21", title = "The House in the Cerulean Sea", author = "TJ Klune",
            genre = "Atmospheric Fantasy", pacing = "Rich & Heartfelt", moodTag = "Emotional & Deep",
            pages = 398, isbn = "9781250217288",
            synopsis = "A by-the-book caseworker investigates a classified orphanage of magical youths and discovers an unexpected found family.",
            baseWhySuggested = "Uplifting, character-driven fantasy with warmth and humor.",
            storeTag = "Google Play Books • ₹389", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_22", title = "The Invisible Life of Addie LaRue", author = "V.E. Schwab",
            genre = "Atmospheric Fantasy", pacing = "Lush & Gripping", moodTag = "Emotional & Deep",
            pages = 448, isbn = "9780765387561",
            synopsis = "Cursed to be forgotten by everyone she meets, Addie lives across centuries—until a young man in a New York bookshop remembers her name.",
            baseWhySuggested = "Romantic, high-concept premise with strong emotional stakes.",
            storeTag = "Google Play Books • ₹399", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_23", title = "The Maidens", author = "Alex Michaelides",
            genre = "Psychological Thrillers", pacing = "Sharp & Twisty", moodTag = "Gripping & Twisty",
            pages = 352, isbn = "9781250304452",
            synopsis = "At Cambridge University, a group therapist investigates a secret society of female students linked to a series of ritualistic murders.",
            baseWhySuggested = "From the author of The Silent Patient—academic mystery and twist ending.",
            storeTag = "Google Play Books • ₹330", isOwnedInPlayBooks = false
        ),
        BookVolume(
            id = "ext_24", title = "The Guest List", author = "Lucy Foley",
            genre = "Psychological Thrillers", pacing = "Bingeable", moodTag = "Gripping & Twisty",
            pages = 320, isbn = "9780062868930",
            synopsis = "A glamorous wedding on a remote Irish island turns deadly when a storm cuts off the mainland and everyone has a secret motive.",
            baseWhySuggested = "Locked-island whodunit with fast alternating viewpoints.",
            storeTag = "Google Play Books • ₹315", isOwnedInPlayBooks = false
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

        // Exclude any book already marked as read/rated in library from new recommendations
        val ownedTitlesLower = library.map { it.title.lowercase().trim() }.toSet()

        for (b in library) {
            genreScores[b.genre] = (genreScores[b.genre] ?: 0) + b.vibe.scoreWeight
            if (b.vibe == ShelfVibe.LOVED || b.vibe == ShelfVibe.GOOD) {
                lovedBooksByGenre.getOrPut(b.genre) { mutableListOf() }.add(b.title)
            }
        }

        val filtered = candidates.filter { book ->
            val notAlreadyOwnedWhenExternal = book.isOwnedInPlayBooks || (book.title.lowercase().trim() !in ownedTitlesLower)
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
            notAlreadyOwnedWhenExternal && genreMatch && pacingMatch && lengthMatch && moodMatch
        }

        return filtered.map { book ->
            val gScore = genreScores[book.genre] ?: 0
            val anchors = lovedBooksByGenre[book.genre]?.distinct() ?: emptyList()
            val isSlowBook = book.pacing.contains("Slow", ignoreCase = true)
            val dnfAlert = if (hasSlowBurnAversion && isSlowBook) {
                "DNF Shield: Mirrors the slow-burn pacing you disliked in ${tooSlowBooks.first().title}."
            } else null

            val rawPercent = 76 + gScore * 3 - if (dnfAlert != null) 15 else 0
            val percent = rawPercent.coerceIn(64, 99)

            val reason = when {
                anchors.isNotEmpty() ->
                    "$percent% Taste Match: Because you loved ${anchors.take(3).joinToString(", ")}, this ${book.pacing.lowercase()} read fits your shelf DNA."
                book.baseWhySuggested.isNotEmpty() ->
                    "$percent% Taste Match: ${book.baseWhySuggested}"
                else ->
                    "$percent% Taste Match: Matched to your ${book.moodTag.lowercase()} preference and ${book.pacing.lowercase()} rhythm."
            }

            RankedMatch(
                book = book,
                matchPercent = percent,
                dynamicReason = reason,
                anchorBooks = if (anchors.isNotEmpty()) anchors.take(3).joinToString(" • ") else book.genre,
                dnfShieldAlert = dnfAlert
            )
        }.sortedByDescending { it.matchPercent }
    }
}

object MasterVault {
    private const val PREFS_NAME = "pageswipe_v7_royal_vault"
    private const val KEY_PHASE = "app_phase"
    private const val KEY_LIBRARY = "library_json"
    private const val KEY_BAG = "bag_json"
    private const val KEY_DISMISSED = "dismissed_json"
    private const val KEY_SCOPE = "scope"
    private const val KEY_PACING = "pacing"
    private const val KEY_LENGTH = "length"
    private const val KEY_MOOD = "mood"
    private const val KEY_GENRE = "genre"

    data class RestoredState(
        val phase: AppPhase,
        val library: List<BookVolume>,
        val bag: List<BookVolume>,
        val dismissedIds: Set<String>,
        val scope: DiscoveryScope,
        val pacing: PacingFilter,
        val length: LengthFilter,
        val mood: MoodFilter,
        val selectedGenre: String?
    )

    private fun bookToJson(b: BookVolume): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("title", b.title)
        put("author", b.author)
        put("genre", b.genre)
        put("pacing", b.pacing)
        put("moodTag", b.moodTag)
        put("pages", b.pages)
        put("coverUrl", b.coverUrl ?: "")
        put("isbn", b.isbn ?: "")
        put("synopsis", b.synopsis)
        put("baseWhySuggested", b.baseWhySuggested)
        put("storeTag", b.storeTag)
        put("vibe", b.vibe.name)
        put("isOwnedInPlayBooks", b.isOwnedInPlayBooks)
        put("completed", b.completed)
    }

    private fun jsonToBook(o: JSONObject): BookVolume = BookVolume(
        id = o.getString("id"),
        title = o.getString("title"),
        author = o.optString("author", "Unknown Author"),
        genre = o.optString("genre", "General Fiction"),
        pacing = o.optString("pacing", "Fast & Clever"),
        moodTag = o.optString("moodTag", "Gripping & Twisty"),
        pages = o.optInt("pages", 320),
        coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
        isbn = o.optString("isbn").takeIf { it.isNotBlank() },
        synopsis = o.optString("synopsis", "No synopsis available."),
        baseWhySuggested = o.optString("baseWhySuggested", ""),
        storeTag = o.optString("storeTag", "Play Books"),
        vibe = runCatching { ShelfVibe.valueOf(o.optString("vibe")) }.getOrDefault(ShelfVibe.UNRATED),
        isOwnedInPlayBooks = o.optBoolean("isOwnedInPlayBooks", true),
        completed = o.optBoolean("completed", false)
    )

    fun saveAll(
        context: Context,
        phase: AppPhase,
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
        val libArr = JSONArray().apply { library.forEach { put(bookToJson(it)) } }
        val bagArr = JSONArray().apply { bag.forEach { put(bookToJson(it)) } }
        val disArr = JSONArray().apply { dismissedIds.forEach { put(it) } }

        prefs.edit()
            .putString(KEY_PHASE, phase.name)
            .putString(KEY_LIBRARY, libArr.toString())
            .putString(KEY_BAG, bagArr.toString())
            .putString(KEY_DISMISSED, disArr.toString())
            .putString(KEY_SCOPE, scope.name)
            .putString(KEY_PACING, pacing.name)
            .putString(KEY_LENGTH, length.name)
            .putString(KEY_MOOD, mood.name)
            .putString(KEY_GENRE, selectedGenre)
            .apply()
    }

    fun restoreAll(context: Context): RestoredState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val phase = prefs.getString(KEY_PHASE, null)?.let { runCatching { AppPhase.valueOf(it) }.getOrNull() }
            ?: AppPhase.ONBOARDING

        val restoredLib = mutableListOf<BookVolume>()
        prefs.getString(KEY_LIBRARY, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) restoredLib.add(jsonToBook(arr.getJSONObject(i)))
            }
        }
        val library = if (restoredLib.isNotEmpty()) restoredLib else MasterCatalog.fallbackPlayBooksLibrary

        val restoredBag = mutableListOf<BookVolume>()
        prefs.getString(KEY_BAG, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) restoredBag.add(jsonToBook(arr.getJSONObject(i)))
            }
        }

        val dismissed = mutableSetOf<String>()
        prefs.getString(KEY_DISMISSED, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) dismissed.add(arr.getString(i))
            }
        }

        val scope = prefs.getString(KEY_SCOPE, null)?.let { runCatching { DiscoveryScope.valueOf(it) }.getOrNull() }
            ?: DiscoveryScope.OUTSIDE_STOREFRONT
        val pacing = prefs.getString(KEY_PACING, null)?.let { runCatching { PacingFilter.valueOf(it) }.getOrNull() }
            ?: PacingFilter.ALL
        val length = prefs.getString(KEY_LENGTH, null)?.let { runCatching { LengthFilter.valueOf(it) }.getOrNull() }
            ?: LengthFilter.ALL
        val mood = prefs.getString(KEY_MOOD, null)?.let { runCatching { MoodFilter.valueOf(it) }.getOrNull() }
            ?: MoodFilter.ALL
        val genre = prefs.getString(KEY_GENRE, null)

        return RestoredState(phase, library, restoredBag, dismissed, scope, pacing, length, mood, genre)
    }
}
