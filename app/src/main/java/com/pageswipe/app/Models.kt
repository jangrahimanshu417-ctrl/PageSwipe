package com.pageswipe.app

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random

@Serializable
enum class BookThemeStyle(val label: String, val subject: String) {
    FICTION_MAGIC("Fiction & Magic", "fantasy"),
    THRILLERS_TWISTS("Thrillers & Twists", "thriller"),
    EMOTIONAL_HISTORICAL("Emotional & Historical", "historical fiction"),
    LEADERSHIP_MIND("Leadership & Mind", "psychology"),
    SCIFI_BIG_IDEAS("Sci-Fi & Big Ideas", "science fiction")
}

@Serializable
enum class VisualTheme(val label: String) {
    VINTAGE("Vintage Study"), CLEAN("Clean & Modern"),
    BOTANICAL("Botanical Conservatory"), MIDNIGHT("Midnight Lounge")
}

@Serializable
enum class AppPhase { STYLE_AND_THEME_SETUP, TOP_100_CALIBRATION, MAIN_STUDIO }

@Serializable
enum class ShelfVibe { UNRATED, LOVED, GOOD, TOO_SLOW, WANT_TO_READ }

@Serializable
enum class Pace(val label: String) { BREAKNECK("Breakneck"), STEADY("Steady"), RELAXED("Relaxed") }

@Serializable
enum class ReadingCadence(val label: String) {
    ESCAPE("One sitting / vacation"), BREAKS("Chunks & breaks"), SHORT("Short daily chapters")
}

@Serializable
data class ReadingDna(
    val openness: Double = 50.0,
    val needForCognition: Double = 50.0,
    val narrativeTransportation: Double = 50.0,
    val socialCognition: Double = 50.0,
    val pacingMomentum: Double = 50.0
) {
    fun values() = listOf(openness, needForCognition, narrativeTransportation, socialCognition, pacingMomentum)
    companion object {
        val labels = listOf("Novelty & worlds", "Ideas & puzzles", "Story immersion", "Human empathy", "Pacing momentum")
        fun from(values: List<Double>) = ReadingDna(values[0], values[1], values[2], values[3], values[4])
    }
}

@Serializable
data class BookVolume(
    val id: String,
    val title: String,
    val author: String,
    val style: BookThemeStyle,
    val pacing: Pace? = null,
    val pages: Int? = null,
    val isbn: String = "",
    val customCoverUrl: String? = null,
    val traits: ReadingDna = ReadingDna(),
    val synopsis: String = "No spoiler-reviewed synopsis is available for this edition.",
    val publisherDescription: String = "",
    val whyMatch: String = "",
    val shortChapterFriendly: Boolean = false,
    val metadataNote: String = "Editorial reading tags; page counts vary by edition.",
    val vibe: ShelfVibe = ShelfVibe.UNRATED,
    val isDismissed: Boolean = false,
    val completed: Boolean = false,
    val isUserAdded: Boolean = false,
    val wasWanted: Boolean = false,
    val dnf: Boolean = false,
    val chapter: Int = 0,
    val totalChapters: Int = 0,
    val voiceNote: String = "",
    val premiseNote: String = "",
    val aftertasteNote: String = ""
) {
    val rated: Boolean get() = vibe in setOf(ShelfVibe.LOVED, ShelfVibe.GOOD, ShelfVibe.TOO_SLOW)
    val unswiped: Boolean get() = vibe == ShelfVibe.UNRATED && !isDismissed && !completed && !dnf
    val coverUrl: String? get() = customCoverUrl?.replaceFirst("http://", "https://")
        ?: isbn.takeIf { it.isNotBlank() }?.let { "https://covers.openlibrary.org/b/isbn/$it-L.jpg?default=false" }
    val progress: Double get() = if (totalChapters > 0) chapter.toDouble() / totalChapters else 0.0
}

@Serializable
data class MatchFilters(
    val pace: Pace = Pace.STEADY,
    val cadence: ReadingCadence = ReadingCadence.BREAKS,
    val genre: BookThemeStyle? = null
)

@Serializable
data class CompleteProfile(
    val format: String = "PageSwipeNativeProfile",
    val version: Int = 1,
    val phase: AppPhase = AppPhase.STYLE_AND_THEME_SETUP,
    val visualTheme: VisualTheme = VisualTheme.VINTAGE,
    val customBackdropUri: String? = null,
    val selectedStyles: Set<BookThemeStyle> = setOf(BookThemeStyle.FICTION_MAGIC),
    val books: List<BookVolume> = Top100Catalog.books,
    val baselineDna: ReadingDna = ReadingDna(),
    val liveReadingDna: ReadingDna = ReadingDna(),
    val tab: Int = 0,
    val matchFilters: MatchFilters = MatchFilters(),
    val matchStep: Int = 0,
    val matchedBookId: String? = null,
    val warmHighCut: Boolean = true,
    val chordGain: Float = 0.65f,
    val rainGain: Float = 0.25f,
    val bassGain: Float = 0.3f,
    val accentLocked: Boolean = true
)

data class Recommendation(val book: BookVolume, val score: Double, val match: Int, val reason: String)
data class ReadingPersonality(val primary: String, val secondary: String, val summary: String)

object ReadingDnaEngine {
    private val archetypes = listOf(
        "Novelty & World Architect", "Cognitive Puzzle & Idea Seeker", "Immersive Story Explorer",
        "Human Motive & Empathy Reader", "High-Velocity Momentum Reader"
    )

    fun calculate(books: List<BookVolume>): ReadingDna {
        val rated = books.filter { it.rated }
        if (rated.isEmpty()) return ReadingDna()
        val values = (0..4).map { index ->
            val shift = rated.sumOf { book ->
                val weight = when (book.vibe) {
                    ShelfVibe.LOVED -> 1.0
                    ShelfVibe.GOOD -> 0.5
                    ShelfVibe.TOO_SLOW -> if (index == 4) -1.0 else -0.25
                    else -> 0.0
                }
                if (index == 4 && book.vibe == ShelfVibe.TOO_SLOW) (100 - book.traits.pacingMomentum) * 0.7
                else (book.traits.values()[index] - 50) * weight
            }
            (50 + shift / maxOf(2.0, rated.size.toDouble()) * 1.5).coerceIn(0.0, 100.0)
        }
        return ReadingDna.from(values)
    }

    fun derivePersonality(dna: ReadingDna): ReadingPersonality {
        val order = dna.values().withIndex().sortedByDescending { it.value }
        val primary = archetypes[order[0].index]
        val secondary = archetypes[order[1].index]
        return ReadingPersonality(primary, secondary,
            "Your current ratings lean toward ${ReadingDna.labels[order[0].index].lowercase()}, " +
                "with ${ReadingDna.labels[order[1].index].lowercase()} as a secondary preference. " +
                "This is an evolving reading profile, not a clinical personality assessment.")
    }

    fun rankRecommendations(books: List<BookVolume>, preferred: Set<BookThemeStyle>, dna: ReadingDna): List<Recommendation> {
        val dislikesSlow = books.any { it.vibe == ShelfVibe.TOO_SLOW && it.traits.pacingMomentum < 55 }
        return books.filter { it.unswiped && it.style in preferred }.map { book ->
            val distance = book.traits.values().zip(dna.values()).sumOf { (a, b) -> abs(a - b) } / 5
            val styleWeight = books.filter { it.style == book.style && it.rated }.sumOf {
                when (it.vibe) { ShelfVibe.LOVED -> 5.0; ShelfVibe.GOOD -> 2.0; else -> -3.0 }
            }.coerceIn(-12.0, 12.0)
            val penalty = if (dislikesSlow && book.traits.pacingMomentum < 55) 16 else 0
            val score = 88 - distance * 0.4 + styleWeight + 5 - penalty
            val trait = book.traits.values().withIndex().maxBy { it.value }.index
            Recommendation(book, score, score.toInt().coerceIn(65, 99),
                "${book.style.label} for your interest in ${ReadingDna.labels[trait].lowercase()}" +
                    if (penalty > 0) "; note its slower pace." else ".")
        }.sortedByDescending { it.score }
    }
}

object OnePickMatchmaker {
    fun eligible(books: List<BookVolume>, filters: MatchFilters) = books.filter {
        it.unswiped && it.pacing == filters.pace &&
            (filters.genre == null || it.style == filters.genre) &&
            (filters.cadence != ReadingCadence.SHORT || it.shortChapterFriendly)
    }

    fun pick(books: List<BookVolume>, filters: MatchFilters, random: Random = Random.Default): BookVolume? {
        val eligible = eligible(books, filters)
        return eligible.takeIf { it.isNotEmpty() }?.let { it[random.nextInt(it.size)] }
    }

    fun reason(book: BookVolume, filters: MatchFilters): String {
        val rhythm = when (filters.cadence) {
            ReadingCadence.ESCAPE -> "an extended reading escape"
            ReadingCadence.BREAKS -> "reading in breaks"
            ReadingCadence.SHORT -> "short daily chapters, based on an editorial tag"
        }
        return "An unswiped ${book.style.label.lowercase()} pick with ${book.pacing?.label?.lowercase()} pacing for $rhythm."
    }
}
