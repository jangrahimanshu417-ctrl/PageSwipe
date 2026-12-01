@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.pageswipe.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import java.net.URLEncoder
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun RatingDialog(book: BookVolume, model: PageSwipeViewModel, finished: Boolean = false, close: () -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text("How did ${book.title} feel?") },
        text = {
            Column {
                listOf(ShelfVibe.LOVED to "Loved", ShelfVibe.GOOD to "Good", ShelfVibe.TOO_SLOW to "Too slow").forEach { (vibe, label) ->
                    Button(onClick = { model.rate(book, vibe, finished); close() }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                }
            }
        }, confirmButton = { TextButton(onClick = close) { Text("Cancel") } })
}

@Composable
fun BookActions(book: BookVolume, model: PageSwipeViewModel) {
    var rate by remember(book.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { model.pass(book) }, Modifier.weight(1f)) { Text("Not interested") }
            OutlinedButton(onClick = { rate = true }, Modifier.weight(1f)) { Text("Already read") }
        }
        Button(onClick = { model.save(book) }, Modifier.fillMaxWidth()) { Text("Want to read") }
    }
    if (rate) RatingDialog(book, model, close = { rate = false })
}

@Composable
fun BookDossier(book: BookVolume, profile: CompleteProfile, model: PageSwipeViewModel) {
    val context = LocalContext.current
    var reviewSite by remember { mutableStateOf<String?>(null) }
    var publisherVisible by remember(book.id) { mutableStateOf(false) }
    var chapterText by rememberSaveable(book.id, book.chapter) { mutableStateOf(book.chapter.toString()) }
    var totalText by rememberSaveable(book.id, book.totalChapters) { mutableStateOf(book.totalChapters.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Inside this book", style = MaterialTheme.typography.headlineMedium)
        BoxWithConstraints {
            val synopsis: @Composable () -> Unit = {
                StudioPanel("The story / spoiler-free", paper = true) {
                    Text(book.synopsis)
                    Text(book.style.label, style = MaterialTheme.typography.labelLarge)
                }
            }
            val fit: @Composable () -> Unit = {
                StudioPanel("Your reading fit") {
                    Text(book.whyMatch.ifBlank { "Genre is inferred; rate this book to help refine your recommendations." })
                    Text("Pacing: ${book.pacing?.label ?: "not supplied"}")
                    Text("Pages: ${book.pages?.toString() ?: "not supplied"}")
                    Text(book.metadataNote, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (maxWidth >= 540.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.2f)) { synopsis() }; Box(Modifier.weight(1f)) { fit() }
            } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { synopsis(); fit() }
        }
        if (book.publisherDescription.isNotBlank()) StudioPanel("Publisher description / may contain spoilers") {
            if (publisherVisible) Text(book.publisherDescription)
            else TextButton(onClick = { publisherVisible = true }) { Text("Show unscreened publisher description") }
        }
        StudioPanel("Your three quotes & vibe notes") {
            Text("Your own words or short quotes you supply. PageSwipe does not invent quotations.", style = MaterialTheme.typography.bodySmall)
            val fields: @Composable () -> Unit = {
                OutlinedTextField(book.voiceNote, { model.updateBook(book.copy(voiceNote = it.take(4000))) }, label = { Text("Voice & tone") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(book.premiseNote, { model.updateBook(book.copy(premiseNote = it.take(4000))) }, label = { Text("Core premise") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(book.aftertasteNote, { model.updateBook(book.copy(aftertasteNote = it.take(4000))) }, label = { Text("Aftertaste") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
            BoxWithConstraints {
                if (maxWidth >= 550.dp) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(book.voiceNote, { model.updateBook(book.copy(voiceNote = it.take(4000))) }, label = { Text("Voice & tone") }, modifier = Modifier.weight(1f), minLines = 3)
                    OutlinedTextField(book.premiseNote, { model.updateBook(book.copy(premiseNote = it.take(4000))) }, label = { Text("Core premise") }, modifier = Modifier.weight(1f), minLines = 3)
                    OutlinedTextField(book.aftertasteNote, { model.updateBook(book.copy(aftertasteNote = it.take(4000))) }, label = { Text("Aftertaste") }, modifier = Modifier.weight(1f), minLines = 3)
                } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { fields() }
            }
        }
        StudioPanel("The critics' desk") {
            Text("Review text and scores are not integrated in this test version. Find verified coverage at the source; no endorsement is implied.", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("The Guardian" to "theguardian.com/books", "Kirkus Reviews" to "kirkusreviews.com", "Publishers Weekly" to "publishersweekly.com").forEach { (label, domain) ->
                    OutlinedButton(onClick = { reviewSite = domain }) { Text("Find: $label") }
                }
            }
        }
        StudioPanel("Your reading bookmark") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(chapterText, { chapterText = it }, label = { Text("Chapter") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(totalText, { totalText = it }, label = { Text("Total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
            }
            Button(onClick = {
                val chapter = chapterText.toIntOrNull()
                val total = totalText.toIntOrNull()
                if (chapter == null || total == null || total !in 1..10000 || chapter !in 0..total) model.report("Use a positive total and a chapter between 0 and that total.")
                else model.updateBook(book.copy(chapter = chapter, totalChapters = total))
            }) { Text("Save progress") }
            LinearProgressIndicator(progress = { book.progress.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text("${(book.progress * 100).roundToInt()}% / tracking only, not an ebook reader", style = MaterialTheme.typography.bodySmall)
            Text(if (book.progress < .75) "Late-act twist notes stay locked until 75%. No spoiler notes have been supplied." else "Spoiler shield unlocked. No late-act notes have been supplied.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (reviewSite != null) AlertDialog(onDismissRequest = { reviewSite = null }, title = { Text("External review search") },
        text = { Text("Search results and reviews may contain spoilers. Coverage has not been verified by PageSwipe.") },
        confirmButton = { TextButton(onClick = {
            val query = URLEncoder.encode("site:$reviewSite ${book.title} ${book.author}", "UTF-8")
            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query"))) }
            catch (error: ActivityNotFoundException) { model.report("No browser is available to open reviews.", error) }
            catch (error: SecurityException) { model.report("Opening the review search was blocked.", error) }
            reviewSite = null
        }) { Text("Open search") } }, dismissButton = { TextButton(onClick = { reviewSite = null }) { Text("Cancel") } })
}

@Composable
fun CalibrationScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val top100 = profile.books.filter { it.id.startsWith("top100-") }
    val rated = top100.count { it.rated }
    val current = top100.filter { it.unswiped }.sortedByDescending { it.style in profile.selectedStyles }.firstOrNull()
    Column {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$rated of ${top100.size} rated", style = MaterialTheme.typography.titleLarge)
            LinearProgressIndicator(progress = { if (top100.isEmpty()) 0f else rated.toFloat() / top100.size }, modifier = Modifier.fillMaxWidth())
            if (rated > 0) Button(onClick = model::enterStudio) { Text("See Reading DNA ($rated)") }
        }
        if (current != null) Box(Modifier.weight(1f)) {
            AdaptiveStudio(fold, left = {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    BookSwipe3DDeckCard(current, null, null, { model.save(current) }, { model.pass(current) })
                    BookActions(current, model)
                }
            }, right = { BookDossier(current, profile, model) })
        } else Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("You've explored the deck.", style = MaterialTheme.typography.headlineMedium)
            if (rated > 0) Button(onClick = model::enterStudio) { Text("Enter your studio") }
            else Text("Rate one book below to unlock your Reading DNA.")
            top100.take(20).forEach { book ->
                var show by remember(book.id) { mutableStateOf(false) }
                TextButton(onClick = { show = true }) { Text("Rate ${book.title}") }
                if (show) RatingDialog(book, model, close = { show = false })
            }
        }
    }
}

@Composable
fun RecommendationsScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val recommendations = remember(profile.books, profile.selectedStyles, profile.liveReadingDna) {
        ReadingDnaEngine.rankRecommendations(profile.books, profile.selectedStyles, profile.liveReadingDna)
    }
    val next = recommendations.firstOrNull()
    Column {
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BookThemeStyle.entries.forEach { style ->
                FilterChip(style in profile.selectedStyles, { model.toggleStyle(style) }, label = { Text(style.label) })
            }
        }
        if (next != null) Box(Modifier.weight(1f)) {
            AdaptiveStudio(fold, left = {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("Your next great escape.", style = MaterialTheme.typography.headlineMedium)
                    BookSwipe3DDeckCard(next.book, next.match, next.reason, { model.save(next.book) }, { model.pass(next.book) })
                    BookActions(next.book, model)
                }
            }, right = { BookDossier(next.book, profile, model) })
        } else Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("You've explored this stack.", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = model::bringBackPassed) { Text("Bring back passed books") }
            OutlinedButton(onClick = { model.setTab(3) }) { Text("Discover or add more books") }
        }
    }
}

@Composable
fun ReadingDnaScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?, backup: () -> Unit) {
    val dna = profile.liveReadingDna
    val personality = ReadingDnaEngine.derivePersonality(dna)
    AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel("Your Reading DNA") {
                RadarChart(profile.baselineDna, dna)
                Text("Gray: neutral baseline / Accent: current preferences", style = MaterialTheme.typography.bodySmall)
                Text("Axes clockwise from top: Novelty, Ideas, Immersion, Empathy, Momentum.", style = MaterialTheme.typography.bodySmall)
            }
            StudioPanel("Reading personality") {
                if (profile.books.none { it.rated }) Text("Your profile is still neutral. Rate books to begin.")
                else {
                    Text(personality.primary, style = MaterialTheme.typography.titleLarge)
                    Text("Blended with ${personality.secondary}")
                    Text(personality.summary)
                }
            }
            Button(onClick = { model.setTab(0) }) { Text("Find my next read") }
            OutlinedButton(onClick = backup) { Text("Save local backup") }
            TextButton(onClick = model::resumeCalibration) { Text("Return to Top 100 calibration") }
        }
    }, right = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel("Before / after") {
                ReadingDna.labels.forEachIndexed { index, label ->
                    val before = profile.baselineDna.values()[index].roundToInt()
                    val after = dna.values()[index].roundToInt()
                    val delta = after - before
                    Text("$label: $before% -> $after% (${if (delta >= 0) "+" else ""}$delta%)")
                    LinearProgressIndicator(progress = { dna.values()[index].toFloat() / 100 }, modifier = Modifier.fillMaxWidth())
                }
            }
            StudioPanel("Books shaping your profile") {
                profile.books.filter { it.rated || it.vibe == ShelfVibe.WANT_TO_READ }.forEach {
                    Text("${it.title} / ${it.vibe.name.replace('_', ' ')}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    })
}

@Composable
fun MatchmakerScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val filters = profile.matchFilters
    val matched = profile.books.find { it.id == profile.matchedBookId && it.unswiped }
    val prompts: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your next chapter.", style = MaterialTheme.typography.headlineLarge)
            Text("Three choices. One random unswiped pick.", style = MaterialTheme.typography.bodyMedium)
            if (profile.matchStep < 3) {
                Text("${profile.matchStep + 1} / 3", color = MaterialTheme.colorScheme.primary)
                when (profile.matchStep) {
                    0 -> {
                        Text("What pace feels right?", style = MaterialTheme.typography.titleLarge)
                        Pace.entries.forEach { pace ->
                            Button(onClick = { model.setMatchFilters(filters.copy(pace = pace), 1) }, Modifier.fillMaxWidth()) { Text(pace.label) }
                        }
                    }
                    1 -> {
                        Text("How will you read?", style = MaterialTheme.typography.titleLarge)
                        ReadingCadence.entries.forEach { cadence ->
                            Button(onClick = { model.setMatchFilters(filters.copy(cadence = cadence), 2) }, Modifier.fillMaxWidth()) { Text(cadence.label) }
                        }
                    }
                    2 -> {
                        Text("Which world calls to you?", style = MaterialTheme.typography.titleLarge)
                        BookThemeStyle.entries.forEach { genre ->
                            Button(onClick = { model.setMatchFilters(filters.copy(genre = genre), 3) }, Modifier.fillMaxWidth()) { Text(genre.label) }
                        }
                        OutlinedButton(onClick = { model.setMatchFilters(filters.copy(genre = null), 3) }) { Text("Surprise me") }
                    }
                }
                if (profile.matchStep > 0) TextButton(onClick = { model.setMatchFilters(filters, profile.matchStep - 1) }) { Text("Back") }
            } else {
                StudioPanel("Your choices") {
                    Text("${filters.pace.label} / ${filters.cadence.label} / ${filters.genre?.label ?: "Any genre"}")
                    Text("Random within eligible books, not random outside your choices.", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = model::restartMatch) { Text("Change my three choices") }
                if (matched == null) {
                    Text("No unswiped books have these tags. Change a choice or add a book with known pacing.")
                    OutlinedButton(onClick = { model.setTab(3) }) { Text("Search Open Library & Google Books") }
                }
            }
            Text("Live APIs usually omit pace and chapter length. Unknown metadata is not invented; those books need your pacing tags before matching.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (matched != null && profile.matchStep == 3) AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("One little surprise.", style = MaterialTheme.typography.headlineMedium)
            BookSwipe3DDeckCard(matched, null, OnePickMatchmaker.reason(matched, filters), { model.save(matched) }, { model.pass(matched) })
            BookActions(matched, model)
        }
    }, right = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { prompts(); BookDossier(matched, profile, model) }
    })
    else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) { prompts() }
}

@Composable
fun SearchAndAddScreen(profile: CompleteProfile, model: PageSwipeViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var add by remember { mutableStateOf<BookVolume?>(null) }
    val results by model.searchResults.collectAsStateWithLifecycle()
    val searching by model.searching.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Find a new world.", style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(query, { query = it }, label = { Text("Title, author or subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { model.search(query) }, enabled = !searching) { Text("Search both catalogs") }
            OutlinedButton(onClick = { add = BookVolume("manual-${UUID.randomUUID()}", "", "", BookThemeStyle.FICTION_MAGIC, isUserAdded = true) }) { Text("Manual add") }
        }
        if (searching) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("Live categories are inferred. Verify the style and choose pacing when adding.", style = MaterialTheme.typography.bodySmall)
        results.forEach { book ->
            StudioPanel(book.title) {
                Text("${book.author} / ${book.style.label}")
                Text(book.metadataNote, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { add = profile.books.find { it.title.equals(book.title, true) } ?: book }) {
                    Text(if (profile.books.any { it.title.equals(book.title, true) }) "Update / Rate" else "+ Add / Rate read")
                }
            }
        }
        if (!searching && results.isEmpty()) Text("Search online, or add a book manually.")
    }
    add?.let { book -> AddBookDialog(book, model, close = { add = null }) }
}

@Composable
private fun AddBookDialog(book: BookVolume, model: PageSwipeViewModel, close: () -> Unit) {
    var title by remember(book.id) { mutableStateOf(book.title) }
    var author by remember(book.id) { mutableStateOf(book.author) }
    var style by remember(book.id) { mutableStateOf(book.style) }
    var pace by remember(book.id) { mutableStateOf(book.pacing) }
    var short by remember(book.id) { mutableStateOf(book.shortChapterFriendly) }
    var vibe by remember(book.id) { mutableStateOf(ShelfVibe.GOOD) }
    AlertDialog(onDismissRequest = close, title = { Text("Add or rate a book") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Title") })
            OutlinedTextField(author, { author = it }, label = { Text("Author") })
            BookThemeStyle.entries.forEach { genre -> FilterChip(style == genre, { style = genre }, label = { Text(genre.label) }) }
            Text("Pacing (optional, from your reading experience)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pace.entries.forEach { option -> FilterChip(pace == option, { pace = option }, label = { Text(option.label) }) }
            }
            Row { Checkbox(short, { short = it }); Text("Short chapters work well", Modifier.padding(top = 12.dp)) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(ShelfVibe.GOOD, ShelfVibe.LOVED, ShelfVibe.TOO_SLOW, ShelfVibe.UNRATED).forEach { option ->
                    FilterChip(vibe == option, { vibe = option }, label = { Text(option.name.replace('_', ' ')) })
                }
            }
        }
    }, confirmButton = { TextButton(onClick = {
        if (title.isBlank() || author.isBlank()) model.report("A title and author are required.")
        else {
            model.addAndRate(book.copy(title = title.trim(), author = author.trim(), style = style, pacing = pace, shortChapterFriendly = short), vibe)
            close()
        }
    }) { Text("Save book") } }, dismissButton = { TextButton(onClick = close) { Text("Cancel") } })
}

@Composable
fun LibraryScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    var query by rememberSaveable { mutableStateOf("") }
    var spines by rememberSaveable { mutableStateOf(true) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var ratingId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val shelf = profile.books.filter { it.vibe == ShelfVibe.WANT_TO_READ || it.wasWanted || it.rated || it.dnf }
        .filter { it.title.contains(query, true) || it.author.contains(query, true) }
    val selected = profile.books.find { it.id == selectedId } ?: shelf.firstOrNull()
    AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Your little library.", style = MaterialTheme.typography.headlineLarge)
            OutlinedTextField(query, { query = it }, label = { Text("Search your shelf") }, modifier = Modifier.fillMaxWidth())
            Row { Checkbox(spines, { spines = it }); Text("Spine shelf", Modifier.padding(top = 12.dp)) }
            if (spines) FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shelf.forEach { book ->
                    val width = ((book.pages ?: 300) / 15f).coerceIn(38f, 65f).dp
                    Box(Modifier.width(width).height(170.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .2f), RoundedCornerShape(3.dp))
                        .clickable { selectedId = book.id }.padding(6.dp)) {
                        Text(book.title, fontFamily = FontFamily.Serif, fontSize = 12.sp, maxLines = 10)
                    }
                }
            } else shelf.forEach { book ->
                TextButton(onClick = { selectedId = book.id }) {
                    Text(book.title, textDecoration = if (book.completed) TextDecoration.LineThrough else TextDecoration.None)
                }
            }
            if (shelf.isEmpty()) Text("Save a book from For You or Matchmaker, or add your own.")
        }
    }, right = {
        if (selected != null) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel(selected.title) {
                BookCover(selected)
                Text(selected.author)
                Text("${selected.vibe.name.replace('_', ' ')}${if (selected.completed) " / finished" else ""}${if (selected.dnf) " / DNF" else ""}")
                Button(onClick = { ratingId = selected.id }) { Text("Finished & rate") }
                OutlinedButton(onClick = {
                    val queryText = URLEncoder.encode("${selected.title} ${selected.author}", "UTF-8")
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$queryText&c=books"))) }
                    catch (error: ActivityNotFoundException) { model.report("No app can open the book search.", error) }
                    catch (error: SecurityException) { model.report("Opening book search was blocked.", error) }
                }) { Text("Find book") }
                TextButton(onClick = { model.updateBook(selected.copy(dnf = !selected.dnf)) }) { Text(if (selected.dnf) "Clear DNF" else "Mark did not finish") }
                TextButton(onClick = { model.updateBook(selected.copy(vibe = ShelfVibe.UNRATED, wasWanted = false, completed = false, dnf = false)); selectedId = null }) { Text("Remove shelf status") }
            }
            BookDossier(selected, profile, model)
        }
    })
    profile.books.find { it.id == ratingId }?.let { book ->
        RatingDialog(book, model, finished = true, close = { ratingId = null })
    }
}
