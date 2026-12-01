package com.pageswipe.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.*
import org.junit.Test

class ProfileVaultTest {
    @Test fun completeProfileRoundTripsNotesProgressThemesFiltersAndMixer() {
        val books = Top100Catalog.books.mapIndexed { index, book ->
            if (index == 0) book.copy(vibe = ShelfVibe.LOVED, chapter = 9, totalChapters = 12,
                voiceNote = "My own note", premiseNote = "A premise", aftertasteNote = "Stayed with me", completed = true, wasWanted = true)
            else book
        }
        val profile = CompleteProfile(
            books = books, phase = AppPhase.MAIN_STUDIO, visualTheme = VisualTheme.BOTANICAL,
            tab = 2, matchFilters = MatchFilters(Pace.RELAXED, ReadingCadence.SHORT, BookThemeStyle.FICTION_MAGIC),
            rainGain = .17f, chordGain = .8f, liveReadingDna = ReadingDnaEngine.calculate(books)
        )
        assertEquals(profile, ProfileCodec.decode(ProfileCodec.encode(profile)))
    }

    @Test fun importedDerivedDnaIsRecomputedRatherThanTrusted() {
        val profile = CompleteProfile(books = Top100Catalog.books.mapIndexed { index, book ->
            if (index == 0) book.copy(vibe = ShelfVibe.LOVED) else book
        })
        val encoded = Json.parseToJsonElement(ProfileCodec.encode(profile)) as JsonObject
        val tampered = JsonObject(encoded + ("liveReadingDna" to Json.parseToJsonElement("""{"openness":0,"needForCognition":0,"narrativeTransportation":0,"socialCognition":0,"pacingMomentum":0}""")))
        assertEquals(ReadingDnaEngine.calculate(profile.books), ProfileCodec.decode(tampered.toString()).liveReadingDna)
    }

    @Test fun emptyJsonAndBrowserDesignBackupsCannotResetTheNativeLibrary() {
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.decode("{}") }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.decode("""{"format":"PageSwipeDesignPreview","version":1}""") }
    }

    @Test fun invalidLibraryProgressAndDuplicateIdsAreRejectedBeforeImport() {
        val valid = CompleteProfile()
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(books = listOf(valid.books[0], valid.books[0]))) }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(books = listOf(valid.books[0].copy(chapter = 5, totalChapters = 2)))) }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(selectedStyles = emptySet())) }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(rainGain = Float.NaN)) }
    }

    @Test fun csvSupportsQuotedTitlesAndRejectsMalformedFieldsWithoutPartialImports() {
        val csv = "title,author,style,pacing,pages\r\n\"A book, with commas\",Writer,FICTION_MAGIC,STEADY,200\r\n"
        val imported = CsvLibraryImport.decode(csv).single()
        assertEquals("A book, with commas", imported.title)
        assertEquals(200, imported.pages)
        assertThrows(IllegalArgumentException::class.java) { CsvLibraryImport.decode("title,author,pages\nFirst,Writer,200\nSecond,Writer,nope") }
        assertThrows(IllegalArgumentException::class.java) { CsvLibraryImport.decode("title,author\n\"Unclosed,Writer") }
    }
}
