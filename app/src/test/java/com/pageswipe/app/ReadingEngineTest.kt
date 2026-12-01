package com.pageswipe.app

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ReadingEngineTest {
    private fun book(id: String, pace: Pace = Pace.STEADY, short: Boolean = false) = BookVolume(
        id, id, "Test author", BookThemeStyle.FICTION_MAGIC, pacing = pace,
        shortChapterFriendly = short, traits = ReadingDna(pacingMomentum = if (pace == Pace.RELAXED) 35.0 else 85.0)
    )

    @Test fun curatedCatalogHasOneHundredUniqueBooksAndTwentyPerStyle() {
        assertEquals(100, Top100Catalog.books.size)
        assertEquals(100, Top100Catalog.books.map { it.id }.distinct().size)
        BookThemeStyle.entries.forEach { style -> assertEquals(20, Top100Catalog.books.count { it.style == style }) }
    }

    @Test fun ratingsChangeDnaButSavingOrPassingDoesNotPretendToBeAReadingRating() {
        val slow = book("slow", Pace.RELAXED)
        assertEquals(ReadingDna(), ReadingDnaEngine.calculate(listOf(slow.copy(vibe = ShelfVibe.WANT_TO_READ))))
        assertEquals(ReadingDna(), ReadingDnaEngine.calculate(listOf(slow.copy(isDismissed = true))))
        assertTrue(ReadingDnaEngine.calculate(listOf(slow.copy(vibe = ShelfVibe.TOO_SLOW))).pacingMomentum > 50)
    }

    @Test fun slowBurnDislikeAppliesSixteenPointPenaltyAndExcludedBooksNeverRank() {
        val candidate = book("candidate", Pace.RELAXED)
        val unrelatedRating = book("rated", Pace.RELAXED).copy(style = BookThemeStyle.THRILLERS_TWISTS, vibe = ShelfVibe.TOO_SLOW)
        val preferred = setOf(BookThemeStyle.FICTION_MAGIC)
        val before = ReadingDnaEngine.rankRecommendations(listOf(candidate), preferred, ReadingDna()).single()
        val after = ReadingDnaEngine.rankRecommendations(listOf(candidate, unrelatedRating), preferred, ReadingDna()).single()
        assertEquals(16.0, before.score - after.score, .001)
        assertTrue(after.match in 65..99)
        assertTrue(ReadingDnaEngine.rankRecommendations(listOf(candidate.copy(isDismissed = true), candidate.copy(id = "saved", vibe = ShelfVibe.WANT_TO_READ)), preferred, ReadingDna()).isEmpty())
    }

    @Test fun matchmakerHonoursAllThreePromptsAndNeverInventsMissingPacing() {
        val eligible = book("eligible", Pace.BREAKNECK, short = true)
        val unknown = eligible.copy(id = "unknown", pacing = null)
        val longChapters = eligible.copy(id = "long", shortChapterFriendly = false)
        val wrongGenre = eligible.copy(id = "genre", style = BookThemeStyle.SCIFI_BIG_IDEAS)
        val saved = eligible.copy(id = "saved", vibe = ShelfVibe.WANT_TO_READ)
        val filters = MatchFilters(Pace.BREAKNECK, ReadingCadence.SHORT, BookThemeStyle.FICTION_MAGIC)
        assertEquals(eligible, OnePickMatchmaker.pick(listOf(unknown, longChapters, wrongGenre, saved, eligible), filters, Random(7)))
        assertNull(OnePickMatchmaker.pick(listOf(eligible.copy(isDismissed = true)), filters))
    }

    @Test fun surpriseGenreRemainsRandomWithinEligibilityAndConsumedPicksAreExcluded() {
        val first = book("first")
        val second = book("second").copy(style = BookThemeStyle.SCIFI_BIG_IDEAS)
        val filters = MatchFilters()
        val picks = (0..20).mapNotNull { OnePickMatchmaker.pick(listOf(first, second), filters, Random(it))?.id }.toSet()
        assertEquals(setOf("first", "second"), picks)
        assertEquals(second, OnePickMatchmaker.pick(listOf(first.copy(vibe = ShelfVibe.LOVED), second), filters, Random(1)))
    }
}
