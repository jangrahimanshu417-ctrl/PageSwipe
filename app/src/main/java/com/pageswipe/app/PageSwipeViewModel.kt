package com.pageswipe.app

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class)
class PageSwipeViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = CompleteProfileVault(application)
    private val vaultLock = Mutex()
    private val _profile = MutableStateFlow(CompleteProfile())
    val profile = _profile.asStateFlow()
    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()
    private val _notice = MutableStateFlow<String?>(null)
    val notice = _notice.asStateFlow()
    private val _searchResults = MutableStateFlow<List<BookVolume>>(emptyList())
    val searchResults = _searchResults.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching = _searching.asStateFlow()
    private var persistenceEnabled = true
    private var searchGeneration = 0

    init {
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) { vault.load() }
                if (saved != null) _profile.value = saved
            } catch (error: IllegalArgumentException) {
                persistenceEnabled = false
                report("Local profile is unreadable. It was not overwritten. Restore a valid native JSON backup.", error)
            } catch (error: SecurityException) {
                persistenceEnabled = false
                report("Local storage could not be accessed. Export JSON to keep this session's changes.", error)
            }
            _ready.value = true
            _profile.debounce(250).collect {
                if (persistenceEnabled) {
                    try { withContext(Dispatchers.IO) { vaultLock.withLock { vault.save(_profile.value) } } }
                    catch (error: IOException) { report("Auto-save failed: ${error.message}. Export a backup now.", error) }
                    catch (error: IllegalArgumentException) { report("Profile validation failed: ${error.message}", error) }
                    catch (error: SecurityException) { report("Local storage permission denied: ${error.message}", error) }
                }
            }
        }
    }

    fun report(message: String, error: Throwable? = null) {
        if (error != null) Log.e("PageSwipe", message, error)
        _notice.value = message
    }

    fun clearNotice() { _notice.value = null }

    private fun change(transform: (CompleteProfile) -> CompleteProfile) {
        val next = transform(_profile.value)
        val calibrated = next.copy(liveReadingDna = ReadingDnaEngine.calculate(next.books))
        try {
            ProfileCodec.validate(calibrated)
            _profile.value = calibrated
            if (!persistenceEnabled) report("Auto-save is paused. Export your current profile or restore a valid backup.")
        } catch (error: IllegalArgumentException) { report("Change rejected: ${error.message}", error) }
    }

    fun setTheme(theme: VisualTheme) = change { it.copy(visualTheme = theme) }
    fun setBackdrop(uri: String) = change { it.copy(customBackdropUri = uri) }
    fun clearBackdrop() = change { it.copy(customBackdropUri = null) }
    fun setTab(tab: Int) = change { it.copy(tab = tab) }
    fun toggleStyle(style: BookThemeStyle) {
        if (style in _profile.value.selectedStyles && _profile.value.selectedStyles.size == 1) {
            report("Keep at least one reading style selected.")
            return
        }
        change { state ->
            state.copy(selectedStyles = if (style in state.selectedStyles) state.selectedStyles - style else state.selectedStyles + style)
        }
    }
    fun startCalibration() = change { it.copy(phase = AppPhase.TOP_100_CALIBRATION, baselineDna = ReadingDna()) }
    fun enterStudio() = change { it.copy(phase = AppPhase.MAIN_STUDIO, tab = 1) }
    fun resumeCalibration() = change { it.copy(phase = AppPhase.TOP_100_CALIBRATION) }
    fun warmHighCut(value: Boolean) = change { it.copy(warmHighCut = value) }
    fun chordGain(value: Float) = change { it.copy(chordGain = value) }
    fun rainGain(value: Float) = change { it.copy(rainGain = value) }
    fun bassGain(value: Float) = change { it.copy(bassGain = value) }

    fun updateBook(book: BookVolume) = change { state ->
        val books = state.books.map { if (it.id == book.id) book else it }
        val current = books.find { it.id == state.matchedBookId }
        state.copy(books = books, matchedBookId = if (state.matchStep == 3 && current?.unswiped != true)
            OnePickMatchmaker.pick(books, state.matchFilters)?.id else state.matchedBookId)
    }

    fun rate(book: BookVolume, vibe: ShelfVibe, finished: Boolean = false) {
        updateBook(book.copy(vibe = vibe, completed = finished || book.completed, dnf = false, isDismissed = false))
    }
    fun save(book: BookVolume) = updateBook(book.copy(vibe = ShelfVibe.WANT_TO_READ, wasWanted = true, isDismissed = false))
    fun pass(book: BookVolume) = updateBook(book.copy(isDismissed = true))
    fun bringBackPassed() = change { state ->
        state.copy(books = state.books.map { if (it.style in state.selectedStyles) it.copy(isDismissed = false) else it })
    }

    fun addBooks(books: List<BookVolume>) {
        val existingTitles = _profile.value.books.map { it.title.lowercase(Locale.ROOT) }.toSet()
        val fresh = books.distinctBy { it.title.lowercase(Locale.ROOT) }.filter { it.title.lowercase(Locale.ROOT) !in existingTitles }
        change { it.copy(books = it.books + fresh) }
        if (_profile.value.books.any { it.id == fresh.firstOrNull()?.id }) {
            report("${fresh.size} book(s) added. ${books.size - fresh.size} duplicate title(s) left unchanged.")
        } else if (fresh.isEmpty()) report("Those titles are already in your library.")
    }

    fun addAndRate(book: BookVolume, vibe: ShelfVibe) {
        val existing = _profile.value.books.find { it.title.equals(book.title, true) }
        if (existing != null) rate(existing.copy(title = book.title, author = book.author, style = book.style,
            pacing = book.pacing, shortChapterFriendly = book.shortChapterFriendly), vibe)
        else {
            val updated = book.copy(vibe = vibe, isUserAdded = true)
            change { it.copy(books = it.books + updated) }
        }
    }

    fun setMatchFilters(filters: MatchFilters, nextStep: Int) = change {
        it.copy(matchFilters = filters, matchStep = nextStep,
            matchedBookId = if (nextStep == 3) OnePickMatchmaker.pick(it.books, filters)?.id else null)
    }

    fun newMatch() = change {
        it.copy(matchedBookId = OnePickMatchmaker.pick(it.books, it.matchFilters)?.id)
    }
    fun restartMatch() = change { it.copy(matchStep = 0, matchedBookId = null) }

    fun restore(profile: CompleteProfile) {
        try {
            ProfileCodec.validate(profile)
            persistenceEnabled = true
            _profile.value = profile.copy(liveReadingDna = ReadingDnaEngine.calculate(profile.books))
            viewModelScope.launch {
                try {
                    withContext(Dispatchers.IO) { vaultLock.withLock { vault.save(_profile.value) } }
                    report("Native profile restored and saved on this device.")
                } catch (error: IOException) { report("Restored in memory, but saving failed: ${error.message}", error) }
                catch (error: SecurityException) { report("Restored in memory, but local storage was denied.", error) }
            }

            fun flushLocalProfile() {
                if (!persistenceEnabled || !_ready.value) return
                viewModelScope.launch {
                    try { withContext(Dispatchers.IO) { vaultLock.withLock { vault.save(_profile.value) } } }
                    catch (error: IOException) { report("Saving before backgrounding failed: ${error.message}", error) }
                    catch (error: IllegalArgumentException) { report("The profile could not be saved: ${error.message}", error) }
                    catch (error: SecurityException) { report("Local storage could not be accessed.", error) }
                }
            }
        } catch (error: IllegalArgumentException) { report("Restore rejected: ${error.message}. Current library unchanged.", error) }
    }

    fun search(query: String) {
        if (query.isBlank()) { report("Enter a title, author or subject."); return }
        val generation = ++searchGeneration
        viewModelScope.launch {
            _searching.value = true
            val local = _profile.value.books.filter { it.title.contains(query, true) || it.author.contains(query, true) }
            _searchResults.value = local
            try {
                val remote = LiveBookDiscovery.search(query.trim())
                if (generation == searchGeneration) {
                    _searchResults.value = (local + remote.books).distinctBy { it.title.lowercase(Locale.ROOT) }
                    if (remote.warnings.isNotEmpty()) report(remote.warnings.joinToString("\n"))
                }
            } finally {
                if (generation == searchGeneration) _searching.value = false
            }
        }
    }
}
