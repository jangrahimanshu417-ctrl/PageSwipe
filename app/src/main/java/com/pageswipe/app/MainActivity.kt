package com.pageswipe.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private val lofiEngine = NativeLofiEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PageSwipeApp(lofiEngine = lofiEngine)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lofiEngine.stop()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageSwipeApp(lofiEngine: NativeLofiEngine) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    // Galaxy Z Fold 7 unfolded inner display is >= 600dp wide; cover screen is ~360-412dp
    val isFoldableExpanded = config.screenWidthDp >= 600

    val initialState = remember { LocalVault.load(context) }

    var books by remember { mutableStateOf(initialState.books) }
    var themeMode by remember { mutableStateOf(initialState.themeMode) }
    var accentIndex by remember { mutableIntStateOf(initialState.accentIndex) }
    var accentLocked by remember { mutableStateOf(initialState.accentLocked) }
    var currentPickId by remember { mutableStateOf(initialState.currentPickId) }
    var lastCompletedTitle by remember { mutableStateOf(initialState.lastCompletedTitle) }
    var likedCalIds by remember { mutableStateOf(initialState.likedCalibrationIds) }
    var passedCalIds by remember { mutableStateOf(initialState.passedCalibrationIds) }

    // Navigation Tabs
    var activeTab by remember { mutableIntStateOf(0) } // 0: Matchmaker, 1: Library & Add, 2: Discover, 3: 100-Deck & DNA

    // Single-Pick Post-Completion Matchmaker Filters
    var prefPacing by remember { mutableStateOf("Fast-Paced") }
    var prefCadence by remember { mutableStateOf("One Sitting / Vacation") }
    var prefMaxPages by remember { mutableFloatStateOf(420f) }
    var prefThemes by remember { mutableStateOf(setOf("Thriller", "Sci-Fi")) }
    var readingPickActive by remember { mutableStateOf(false) }
    var pickRating by remember { mutableFloatStateOf(4.5f) }

    // Audio UI state bound to NativeLofiEngine
    var isSpinning by remember { mutableStateOf(false) }
    var mutedForFocus by remember { mutableStateOf(false) }
    var warmFilter by remember { mutableStateOf(true) }
    var chordVol by remember { mutableFloatStateOf(0.60f) }
    var pulseVol by remember { mutableFloatStateOf(0.35f) }
    var rainVol by remember { mutableFloatStateOf(0.22f) }

    // Status message banner
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Auto-persist every change locally
    LaunchedEffect(books, themeMode, accentIndex, accentLocked, currentPickId, lastCompletedTitle, likedCalIds, passedCalIds) {
        LocalVault.save(
            context,
            PersistedState(
                books = books,
                themeMode = themeMode,
                accentIndex = accentIndex,
                accentLocked = accentLocked,
                currentPickId = currentPickId,
                lastCompletedTitle = lastCompletedTitle,
                likedCalibrationIds = likedCalIds,
                passedCalibrationIds = passedCalIds
            )
        )
    }

    // Storage Access Framework launchers for JSON Backup / Restore & CSV Import
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val payload = LocalVault.serializeToJson(
                PersistedState(books, themeMode, accentIndex, accentLocked, currentPickId, lastCompletedTitle, likedCalIds, passedCalIds)
            )
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }
            statusBanner = "Exported PageSwipe v15 backup JSON."
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            if (!content.isNullOrBlank()) {
                val restored = LocalVault.deserializeFromJson(content)
                books = restored.books
                themeMode = restored.themeMode
                accentIndex = restored.accentIndex
                accentLocked = restored.accentLocked
                currentPickId = restored.currentPickId
                lastCompletedTitle = restored.lastCompletedTitle
                likedCalIds = restored.likedCalibrationIds
                passedCalIds = restored.passedCalibrationIds
                statusBanner = "Restored ${restored.books.size} books from JSON backup."
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            if (!csv.isNullOrBlank()) {
                val parsed = LocalVault.parseCsvBooks(csv)
                if (parsed.isNotEmpty()) {
                    books = parsed + books
                    statusBanner = "Imported ${parsed.size} books from CSV."
                } else {
                    statusBanner = "No rows found in CSV (expected: Title,Author,Mood,Pages,Status)."
                }
            }
        }
    }

    // Theme & Curated Accent Color System
    val activeAccent = CURATED_ACCENTS[accentIndex % CURATED_ACCENTS.size]
    val accentColor = Color(activeAccent.primaryHex)

    val (bgColor, surfaceColor, surfaceAltColor, textColor, mutedColor, isDark) = when (themeMode) {
        AppThemeMode.CLEAN -> Sextuple(Color(0xFFF5F5F7), Color(0xFFFFFFFF), Color(0xFFEDEEF2), Color(0xFF1D1D1F), Color(0xFF6E6E73), false)
        AppThemeMode.LIBRARY -> Sextuple(Color(0xFF18110C), Color(0xFF241912), Color(0xFF312319), Color(0xFFF3E8D8), Color(0xFFC8B69E), true)
        AppThemeMode.DAYLIGHT -> Sextuple(Color(0xFFF7F3EB), Color(0xFFFDFBF7), Color(0xFFF0E9DC), Color(0xFF2C2825), Color(0xFF6F6860), false)
        AppThemeMode.MIDNIGHT -> Sextuple(Color(0xFF0F1219), Color(0xFF171C26), Color(0xFF202736), Color(0xFFE6EBF5), Color(0xFF9AA5B8), true)
        AppThemeMode.CONSERVATORY -> Sextuple(Color(0xFFEEF2ED), Color(0xFFF9FBF8), Color(0xFFE2EBE1), Color(0xFF1F2B22), Color(0xFF58695C), false)
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentColor,
            background = bgColor,
            surface = surfaceColor,
            surfaceVariant = surfaceAltColor,
            onBackground = textColor,
            onSurface = textColor,
            onSurfaceVariant = mutedColor
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            background = bgColor,
            surface = surfaceColor,
            surfaceVariant = surfaceAltColor,
            onBackground = textColor,
            onSurface = textColor,
            onSurfaceVariant = mutedColor
        )
    }

    fun pickNextSingleBook(excludeId: String? = null) {
        val unread = books.filter { it.status != "Completed" && it.status != "DNF" && it.id != excludeId }
        val pool = unread.ifEmpty { books.filter { it.id != excludeId } }
        if (pool.isEmpty()) return

        val scored = pool.map { b ->
            var s = 0.0
            if (b.pacing == prefPacing) s += 4.0
            if (b.idealCadence == prefCadence) s += 3.0
            if (b.pages <= prefMaxPages.toInt()) s += 3.0
            val overlap = b.themes.count { it in prefThemes }
            s += overlap * 3.0
            s += Random.nextDouble(0.0, 1.3)
            b to s
        }.sortedByDescending { it.second }

        currentPickId = scored.first().first.id
        readingPickActive = false
    }

    val currentPick = books.find { it.id == currentPickId } ?: books.firstOrNull()

    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                // Top Header Bar
                TopStudioHeader(
                    themeMode = themeMode,
                    onCycleTheme = {
                        val all = AppThemeMode.entries
                        themeMode = all[(themeMode.ordinal + 1) % all.size]
                    },
                    accentName = activeAccent.name,
                    accentLocked = accentLocked,
                    onShuffleAccent = {
                        if (!accentLocked) {
                            accentIndex = (accentIndex + 1 + Random.nextInt(CURATED_ACCENTS.size - 1)) % CURATED_ACCENTS.size
                        }
                    },
                    onToggleLockAccent = { accentLocked = !accentLocked },
                    onExportJson = { exportJsonLauncher.launch("pageswipe-v15-fold7-backup.json") },
                    onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onImportCsv = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                    isExpanded = isFoldableExpanded
                )

                if (statusBanner != null) {
                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(statusBanner!!, fontSize = 12.sp, color = textColor, modifier = Modifier.weight(1f))
                            IconButton(onClick = { statusBanner = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = textColor, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Dual-Pane Foldable Layout when Z Fold 7 is Unfolded (>= 600dp), Tabbed Single-Pane on Cover Screen
                if (isFoldableExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Foldable Pane: Turntable Lofi Mixer + Single-Pick Matchmaker Controls
                        Column(
                            modifier = Modifier
                                .width(350.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TurntableLofiCard(
                                isSpinning = isSpinning,
                                mutedForFocus = mutedForFocus,
                                warmFilter = warmFilter,
                                chordVol = chordVol,
                                pulseVol = pulseVol,
                                rainVol = rainVol,
                                onToggleSpin = {
                                    if (isSpinning) {
                                        lofiEngine.stop()
                                        isSpinning = false
                                    } else {
                                        lofiEngine.start()
                                        isSpinning = true
                                    }
                                },
                                onToggleMute = {
                                    mutedForFocus = !mutedForFocus
                                    lofiEngine.mutedForFocus = mutedForFocus
                                },
                                onToggleWarm = {
                                    warmFilter = !warmFilter
                                    lofiEngine.warmFilter = warmFilter
                                },
                                onChordVol = { chordVol = it; lofiEngine.chordVolume = it },
                                onPulseVol = { pulseVol = it; lofiEngine.pulseVolume = it },
                                onRainVol = { rainVol = it; lofiEngine.rainVolume = it },
                                surfaceColor = surfaceColor,
                                surfaceAltColor = surfaceAltColor,
                                accentColor = accentColor,
                                mutedColor = mutedColor
                            )

                            MatchmakerControlsCard(
                                allThemes = books.flatMap { it.themes }.distinct(),
                                prefPacing = prefPacing,
                                onPacingChange = { prefPacing = it },
                                prefCadence = prefCadence,
                                onCadenceChange = { prefCadence = it },
                                prefMaxPages = prefMaxPages,
                                onMaxPagesChange = { prefMaxPages = it },
                                prefThemes = prefThemes,
                                onToggleTheme = { t ->
                                    prefThemes = if (t in prefThemes) prefThemes - t else prefThemes + t
                                },
                                onSuggestNext = { pickNextSingleBook(currentPick?.id) },
                                surfaceColor = surfaceColor,
                                surfaceAltColor = surfaceAltColor,
                                accentColor = accentColor,
                                mutedColor = mutedColor
                            )
                        }

                        // Right Foldable Pane: Sub-navigation + Visual Spine Shelf + Active Workspace
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            NavigationBar(containerColor = surfaceColor, tonalElevation = 2.dp, modifier = Modifier.clip(RoundedCornerShape(14.dp))) {
                                NavigationBarItem(
                                    selected = activeTab == 0,
                                    onClick = { activeTab = 0 },
                                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                                    label = { Text("1-Pick Focus") }
                                )
                                NavigationBarItem(
                                    selected = activeTab == 1,
                                    onClick = { activeTab = 1 },
                                    icon = { Icon(Icons.Default.LibraryBooks, contentDescription = null) },
                                    label = { Text("Library (${books.size})") }
                                )
                                NavigationBarItem(
                                    selected = activeTab == 2,
                                    onClick = { activeTab = 2 },
                                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    label = { Text("Discover") }
                                )
                                NavigationBarItem(
                                    selected = activeTab == 3,
                                    onClick = { activeTab = 3 },
                                    icon = { Icon(Icons.Default.Insights, contentDescription = null) },
                                    label = { Text("100-Deck & DNA") }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(modifier = Modifier.weight(1f)) {
                                RightWorkspaceContent(
                                    activeTab = activeTab,
                                    books = books,
                                    onUpdateBooks = { books = it },
                                    currentPick = currentPick,
                                    onSelectPick = { id -> currentPickId = id; readingPickActive = false },
                                    prefPacing = prefPacing,
                                    prefCadence = prefCadence,
                                    prefMaxPages = prefMaxPages.toInt(),
                                    prefThemes = prefThemes,
                                    lastCompletedTitle = lastCompletedTitle,
                                    readingPickActive = readingPickActive,
                                    onStartReadingPick = {
                                        currentPick?.let { p ->
                                            books = books.map { if (it.id == p.id) it.copy(status = "Reading") else it }
                                            readingPickActive = true
                                        }
                                    },
                                    pickRating = pickRating,
                                    onPickRatingChange = { pickRating = it },
                                    onCompleteAndRollNext = {
                                        currentPick?.let { p ->
                                            books = books.map {
                                                if (it.id == p.id) it.copy(status = "Completed", rating = pickRating, currentChapter = it.totalChapters) else it
                                            }
                                            lastCompletedTitle = p.title
                                            pickNextSingleBook(p.id)
                                            statusBanner = "Completed '${p.title}' (${pickRating}★) and rolled your next match!"
                                        }
                                    },
                                    onReRollPick = { pickNextSingleBook(currentPick?.id) },
                                    likedCalIds = likedCalIds,
                                    passedCalIds = passedCalIds,
                                    onSwipeCal = { id, liked ->
                                        if (liked) likedCalIds = likedCalIds + id else passedCalIds = passedCalIds + id
                                    },
                                    surfaceColor = surfaceColor,
                                    surfaceAltColor = surfaceAltColor,
                                    accentColor = accentColor,
                                    textColor = textColor,
                                    mutedColor = mutedColor
                                )
                            }
                        }
                    }
                } else {
                    // Cover Screen Compact Layout (Single-Column + Bottom Nav)
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        when (activeTab) {
                            0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                item {
                                    TurntableLofiCard(
                                        isSpinning = isSpinning,
                                        mutedForFocus = mutedForFocus,
                                        warmFilter = warmFilter,
                                        chordVol = chordVol,
                                        pulseVol = pulseVol,
                                        rainVol = rainVol,
                                        onToggleSpin = {
                                            if (isSpinning) { lofiEngine.stop(); isSpinning = false }
                                            else { lofiEngine.start(); isSpinning = true }
                                        },
                                        onToggleMute = { mutedForFocus = !mutedForFocus; lofiEngine.mutedForFocus = mutedForFocus },
                                        onToggleWarm = { warmFilter = !warmFilter; lofiEngine.warmFilter = warmFilter },
                                        onChordVol = { chordVol = it; lofiEngine.chordVolume = it },
                                        onPulseVol = { pulseVol = it; lofiEngine.pulseVolume = it },
                                        onRainVol = { rainVol = it; lofiEngine.rainVolume = it },
                                        surfaceColor = surfaceColor,
                                        surfaceAltColor = surfaceAltColor,
                                        accentColor = accentColor,
                                        mutedColor = mutedColor
                                    )
                                }
                                item {
                                    MatchmakerControlsCard(
                                        allThemes = books.flatMap { it.themes }.distinct(),
                                        prefPacing = prefPacing,
                                        onPacingChange = { prefPacing = it },
                                        prefCadence = prefCadence,
                                        onCadenceChange = { prefCadence = it },
                                        prefMaxPages = prefMaxPages,
                                        onMaxPagesChange = { prefMaxPages = it },
                                        prefThemes = prefThemes,
                                        onToggleTheme = { t -> prefThemes = if (t in prefThemes) prefThemes - t else prefThemes + t },
                                        onSuggestNext = { pickNextSingleBook(currentPick?.id) },
                                        surfaceColor = surfaceColor,
                                        surfaceAltColor = surfaceAltColor,
                                        accentColor = accentColor,
                                        mutedColor = mutedColor
                                    )
                                }
                                item {
                                    RightWorkspaceContent(
                                        activeTab = 0,
                                        books = books,
                                        onUpdateBooks = { books = it },
                                        currentPick = currentPick,
                                        onSelectPick = { id -> currentPickId = id; readingPickActive = false },
                                        prefPacing = prefPacing,
                                        prefCadence = prefCadence,
                                        prefMaxPages = prefMaxPages.toInt(),
                                        prefThemes = prefThemes,
                                        lastCompletedTitle = lastCompletedTitle,
                                        readingPickActive = readingPickActive,
                                        onStartReadingPick = {
                                            currentPick?.let { p ->
                                                books = books.map { if (it.id == p.id) it.copy(status = "Reading") else it }
                                                readingPickActive = true
                                            }
                                        },
                                        pickRating = pickRating,
                                        onPickRatingChange = { pickRating = it },
                                        onCompleteAndRollNext = {
                                            currentPick?.let { p ->
                                                books = books.map {
                                                    if (it.id == p.id) it.copy(status = "Completed", rating = pickRating, currentChapter = it.totalChapters) else it
                                                }
                                                lastCompletedTitle = p.title
                                                pickNextSingleBook(p.id)
                                            }
                                        },
                                        onReRollPick = { pickNextSingleBook(currentPick?.id) },
                                        likedCalIds = likedCalIds,
                                        passedCalIds = passedCalIds,
                                        onSwipeCal = { id, liked ->
                                            if (liked) likedCalIds = likedCalIds + id else passedCalIds = passedCalIds + id
                                        },
                                        surfaceColor = surfaceColor,
                                        surfaceAltColor = surfaceAltColor,
                                        accentColor = accentColor,
                                        textColor = textColor,
                                        mutedColor = mutedColor
                                    )
                                }
                            }
                            else -> RightWorkspaceContent(
                                activeTab = activeTab,
                                books = books,
                                onUpdateBooks = { books = it },
                                currentPick = currentPick,
                                onSelectPick = { id -> currentPickId = id; activeTab = 0 },
                                prefPacing = prefPacing,
                                prefCadence = prefCadence,
                                prefMaxPages = prefMaxPages.toInt(),
                                prefThemes = prefThemes,
                                lastCompletedTitle = lastCompletedTitle,
                                readingPickActive = readingPickActive,
                                onStartReadingPick = {},
                                pickRating = pickRating,
                                onPickRatingChange = { pickRating = it },
                                onCompleteAndRollNext = {},
                                onReRollPick = { pickNextSingleBook(currentPick?.id) },
                                likedCalIds = likedCalIds,
                                passedCalIds = passedCalIds,
                                onSwipeCal = { id, liked ->
                                    if (liked) likedCalIds = likedCalIds + id else passedCalIds = passedCalIds + id
                                },
                                surfaceColor = surfaceColor,
                                surfaceAltColor = surfaceAltColor,
                                accentColor = accentColor,
                                textColor = textColor,
                                mutedColor = mutedColor
                            )
                        }
                    }

                    NavigationBar(containerColor = surfaceColor) {
                        NavigationBarItem(selected = activeTab == 0, onClick = { activeTab = 0 }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("1-Pick") })
                        NavigationBarItem(selected = activeTab == 1, onClick = { activeTab = 1 }, icon = { Icon(Icons.Default.LibraryBooks, null) }, label = { Text("Shelf") })
                        NavigationBarItem(selected = activeTab == 2, onClick = { activeTab = 2 }, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Discover") })
                        NavigationBarItem(selected = activeTab == 3, onClick = { activeTab = 3 }, icon = { Icon(Icons.Default.Insights, null) }, label = { Text("DNA") })
                    }
                }
            }
        }
    }
}

data class Sextuple<A, B, C, D, E, F>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E, val sixth: F)

@Composable
fun TopStudioHeader(
    themeMode: AppThemeMode,
    onCycleTheme: () -> Unit,
    accentName: String,
    accentLocked: Boolean,
    onShuffleAccent: () -> Unit,
    onToggleLockAccent: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onImportCsv: () -> Unit,
    isExpanded: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PageSwipe", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), shape = CircleShape) {
                Text(
                    text = if (isExpanded) "v15 Fold7 Split" else "v15 Cover",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onCycleTheme, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Theme: ${themeMode.label}", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onShuffleAccent, enabled = !accentLocked, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Shuffle ($accentName)", fontSize = 12.sp)
            }
            IconButton(onClick = onToggleLockAccent, modifier = Modifier.size(34.dp)) {
                Icon(
                    if (accentLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "Lock Accent",
                    modifier = Modifier.size(18.dp)
                )
            }
            OutlinedButton(onClick = onExportJson, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)) {
                Text("Backup", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onImportJson, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)) {
                Text("Restore", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onImportCsv, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)) {
                Text("CSV", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun TurntableLofiCard(
    isSpinning: Boolean,
    mutedForFocus: Boolean,
    warmFilter: Boolean,
    chordVol: Float,
    pulseVol: Float,
    rainVol: Float,
    onToggleSpin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleWarm: () -> Unit,
    onChordVol: (Float) -> Unit,
    onPulseVol: (Float) -> Unit,
    onRainVol: (Float) -> Unit,
    surfaceColor: Color,
    surfaceAltColor: Color,
    accentColor: Color,
    mutedColor: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Turntable & Lofi Mixer", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(if (warmFilter) "Warm High-Cut" else "Open", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(surfaceAltColor)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Spinning Vinyl Disc
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .rotate(if (isSpinning && !mutedForFocus) rotation else 0f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(accentColor, Color(0xFF18181B), Color(0xFF2B2B30), Color(0xFF111113))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(surfaceColor))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !isSpinning -> "Turntable Ready"
                            mutedForFocus -> "Muted for Focus"
                            else -> "Spinning Warm Rhodes"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text("Zero white noise · low-passed chords", color = mutedColor, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onToggleSpin, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(if (isSpinning) "Stop" else "Spin Lofi", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onToggleMute, enabled = isSpinning, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(if (mutedForFocus) "Resume" else "Focus Mute", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onToggleWarm, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(if (warmFilter) "Warm: ON" else "Warm: OFF", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Rhodes Chords (${(chordVol * 100).toInt()}%)", fontSize = 11.sp, color = mutedColor)
            Slider(value = chordVol, onValueChange = onChordVol)

            Text("Muted Bass Pulse (${(pulseVol * 100).toInt()}%)", fontSize = 11.sp, color = mutedColor)
            Slider(value = pulseVol, onValueChange = onPulseVol)

            Text("Soft Rain & Vinyl Warmth (${(rainVol * 100).toInt()}%)", fontSize = 11.sp, color = mutedColor)
            Slider(value = rainVol, onValueChange = onRainVol)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchmakerControlsCard(
    allThemes: List<String>,
    prefPacing: String,
    onPacingChange: (String) -> Unit,
    prefCadence: String,
    onCadenceChange: (String) -> Unit,
    prefMaxPages: Float,
    onMaxPagesChange: (Float) -> Unit,
    prefThemes: Set<String>,
    onToggleTheme: (String) -> Unit,
    onSuggestNext: () -> Unit,
    surfaceColor: Color,
    surfaceAltColor: Color,
    accentColor: Color,
    mutedColor: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Post-Completion 1-Pick Matchmaker", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text("Choose rhythm, cadence & themes for 1 sharp suggestion.", fontSize = 12.sp, color = mutedColor)

            Spacer(modifier = Modifier.height(10.dp))
            Text("Preferred Pacing", fontSize = 11.sp, color = mutedColor)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Fast-Paced", "Steady", "Conversational").forEach { p ->
                    FilterChip(
                        selected = prefPacing == p,
                        onClick = { onPacingChange(p) },
                        label = { Text(p, fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("How You'll Read It", fontSize = 11.sp, color = mutedColor)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("One Sitting / Vacation", "Chunks & Breaks", "Daily Short Chapters").forEach { c ->
                    FilterChip(
                        selected = prefCadence == c,
                        onClick = { onCadenceChange(c) },
                        label = { Text(c, fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Max Pages: Up to ${prefMaxPages.toInt()} pages", fontSize = 11.sp, color = mutedColor)
            Slider(value = prefMaxPages, onValueChange = onMaxPagesChange, valueRange = 200f..600f)

            Text("Open Themes", fontSize = 11.sp, color = mutedColor)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                allThemes.take(10).forEach { t ->
                    FilterChip(
                        selected = t in prefThemes,
                        onClick = { onToggleTheme(t) },
                        label = { Text(t, fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(onClick = onSuggestNext, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Suggest 1 Next Book")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RightWorkspaceContent(
    activeTab: Int,
    books: List<BookItem>,
    onUpdateBooks: (List<BookItem>) -> Unit,
    currentPick: BookItem?,
    onSelectPick: (String) -> Unit,
    prefPacing: String,
    prefCadence: String,
    prefMaxPages: Int,
    prefThemes: Set<String>,
    lastCompletedTitle: String,
    readingPickActive: Boolean,
    onStartReadingPick: () -> Unit,
    pickRating: Float,
    onPickRatingChange: (Float) -> Unit,
    onCompleteAndRollNext: () -> Unit,
    onReRollPick: () -> Unit,
    likedCalIds: Set<String>,
    passedCalIds: Set<String>,
    onSwipeCal: (String, Boolean) -> Unit,
    surfaceColor: Color,
    surfaceAltColor: Color,
    accentColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val scope = rememberCoroutineScope()

    when (activeTab) {
        0 -> {
            // 1-Pick Spotlight + Visual Book Spine Shelf + Chapter Spoiler Guard + Top 3 Vibe Quotes
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Visual Book Spine Shelf", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Tap spine to focus", fontSize = 11.sp, color = mutedColor)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val spineColors = listOf(
                                    Color(0xFF23486A), Color(0xFF6B2D3E), Color(0xFF2A5A46),
                                    Color(0xFF5A402E), Color(0xFF363D52), Color(0xFF47366E)
                                )
                                books.forEachIndexed { idx, b ->
                                    val selected = b.id == currentPick?.id
                                    Box(
                                        modifier = Modifier
                                            .width(68.dp)
                                            .height(112.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(spineColors[idx % spineColors.size])
                                            .border(
                                                width = if (selected) 2.5.dp else 0.dp,
                                                color = if (selected) accentColor else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { onSelectPick(b.id) }
                                            .padding(6.dp),
                                        contentAlignment = Alignment.BottomStart
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${b.pages}p",
                                                color = Color.White.copy(alpha = 0.75f),
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = b.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (currentPick != null) {
                    item {
                        var editingQuotes by remember(currentPick.id) { mutableStateOf(false) }
                        var q1 by remember(currentPick.id) { mutableStateOf(currentPick.vibeQuotes.getOrNull(0)?.text ?: "") }
                        var q2 by remember(currentPick.id) { mutableStateOf(currentPick.vibeQuotes.getOrNull(1)?.text ?: "") }
                        var q3 by remember(currentPick.id) { mutableStateOf(currentPick.vibeQuotes.getOrNull(2)?.text ?: "") }

                        val reasons = mutableListOf<String>()
                        if (currentPick.pacing == prefPacing) reasons.add("matches your $prefPacing pacing")
                        if (currentPick.idealCadence == prefCadence) reasons.add("fits $prefCadence reading")
                        if (currentPick.pages <= prefMaxPages) reasons.add("stays inside your $prefMaxPages-page ceiling (${currentPick.pages}p)")
                        val matchedThemes = currentPick.themes.filter { it in prefThemes }
                        if (matchedThemes.isNotEmpty()) reasons.add("aligns with your open themes (${matchedThemes.joinToString(", ")})")
                        if (lastCompletedTitle.isNotBlank()) reasons.add("keeps momentum going right after '$lastCompletedTitle'")

                        val whySummary = if (reasons.isNotEmpty()) {
                            "Chosen because it ${reasons.joinToString(", ")}."
                        } else {
                            "Chosen as a fresh unread selection inside your ${currentPick.pages}-page window."
                        }

                        val estFinish = when (prefCadence) {
                            "One Sitting / Vacation" -> "~${maxOf(2, currentPick.pages / 55)} hrs (1–2 vacation sittings)"
                            "Daily Short Chapters" -> "~${maxOf(3, currentPick.pages / 22)} days at 20 mins/day"
                            else -> "~${maxOf(2, currentPick.pages / 50)} focused chunks"
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = surfaceColor),
                            border = BorderStroke(1.5.dp, accentColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "YOUR 1 CURATED PICK · ${currentPick.status.uppercase()}",
                                            color = accentColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                        Text(currentPick.title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                        Text(
                                            "${currentPick.author} · ${currentPick.pages} pages · ${currentPick.pacing}",
                                            color = mutedColor,
                                            fontSize = 13.sp
                                        )
                                    }
                                    OutlinedButton(onClick = onReRollPick) {
                                        Text("Re-Roll 1 Pick", fontSize = 12.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // WHY Box
                                Surface(
                                    color = accentColor.copy(alpha = 0.13f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Why PageSwipe picked this: $whySummary",
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Pacing & Tension Strip + Finish Estimate
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(surfaceAltColor).padding(8.dp)
                                    ) {
                                        Text("Pacing: ${currentPick.pacingScore}%", fontSize = 11.sp, color = mutedColor)
                                        LinearProgressIndicator(
                                            progress = { currentPick.pacingScore / 100f },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(surfaceAltColor).padding(8.dp)
                                    ) {
                                        Text("Tension: ${currentPick.tensionScore}%", fontSize = 11.sp, color = mutedColor)
                                        LinearProgressIndicator(
                                            progress = { currentPick.tensionScore / 100f },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(surfaceAltColor).padding(8.dp)
                                    ) {
                                        Text("Est. Finish", fontSize = 11.sp, color = mutedColor)
                                        Text(estFinish, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(currentPick.synopsis, fontSize = 13.sp, color = mutedColor)

                                // Chapter-Gated Spoiler Guard
                                Spacer(modifier = Modifier.height(10.dp))
                                val progressPct = if (currentPick.totalChapters > 0) (currentPick.currentChapter * 100) / currentPick.totalChapters else 0
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(surfaceAltColor).padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Chapter Progress & Spoiler Shield: Ch ${currentPick.currentChapter}/${currentPick.totalChapters} ($progressPct%)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val nextCh = (currentPick.currentChapter - 2).coerceAtLeast(0)
                                                    onUpdateBooks(books.map { if (it.id == currentPick.id) it.copy(currentChapter = nextCh) else it })
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) { Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp)) }
                                            IconButton(
                                                onClick = {
                                                    val nextCh = (currentPick.currentChapter + 2).coerceAtMost(currentPick.totalChapters)
                                                    onUpdateBooks(books.map { if (it.id == currentPick.id) it.copy(currentChapter = nextCh) else it })
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)) }
                                        }
                                    }
                                    if (progressPct >= 75 || currentPick.status == "Completed") {
                                        Text("Unlocked Twist Note: ${currentPick.spoilerNote}", fontSize = 12.sp, color = accentColor)
                                    } else {
                                        Text("Spoiler Shield Active: Twist notes stay locked until 75% chapter progress.", fontSize = 11.sp, color = mutedColor)
                                    }
                                }

                                // Top 3 Vibe Quotes
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Top 3 Vibe Quotes (Spoiler-Safe)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    TextButton(onClick = { editingQuotes = !editingQuotes }) {
                                        Text(if (editingQuotes) "Cancel" else "Edit Quotes", fontSize = 12.sp)
                                    }
                                }

                                if (editingQuotes) {
                                    OutlinedTextField(value = q1, onValueChange = { q1 = it }, label = { Text("1. Voice & Tone") }, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = q2, onValueChange = { q2 = it }, label = { Text("2. Core Premise") }, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = q3, onValueChange = { q3 = it }, label = { Text("3. Aftertaste") }, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(onClick = {
                                        val updatedQuotes = listOf(
                                            VibeQuote("Voice & Tone", q1),
                                            VibeQuote("Core Premise", q2),
                                            VibeQuote("Aftertaste", q3)
                                        )
                                        onUpdateBooks(books.map { if (it.id == currentPick.id) it.copy(vibeQuotes = updatedQuotes) else it })
                                        editingQuotes = false
                                    }) {
                                        Text("Save Top 3 Quotes")
                                    }
                                } else {
                                    currentPick.vibeQuotes.take(3).forEach { vq ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(surfaceAltColor)
                                                .padding(10.dp)
                                        ) {
                                            Text(vq.role.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentColor)
                                            Text("“${vq.text}”", fontSize = 13.sp, fontStyle = FontStyle.Italic)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Read -> Rate -> Auto-Suggest Next in Same Filter
                                if (!readingPickActive && currentPick.status != "Reading") {
                                    Button(onClick = onStartReadingPick, modifier = Modifier.fillMaxWidth()) {
                                        Text("Start Reading This Pick")
                                    }
                                } else {
                                    Surface(
                                        color = accentColor.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                "Finished '${currentPick.title}'? Rate it to pull your next match in this exact filter:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(3.0f, 3.5f, 4.0f, 4.5f, 5.0f).forEach { r ->
                                                    FilterChip(
                                                        selected = pickRating == r,
                                                        onClick = { onPickRatingChange(r) },
                                                        label = { Text("$r ★", fontSize = 12.sp) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Button(onClick = onCompleteAndRollNext, modifier = Modifier.fillMaxWidth()) {
                                                Text("Complete, Rate ($pickRating★) & Suggest Next Pick")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        1 -> {
            // Full Library Shelf + Multi-Axis Search + Manual Add Book + DNF Status
            var searchQuery by remember { mutableStateOf("") }
            var statusFilter by remember { mutableStateOf("All") }
            var newTitle by remember { mutableStateOf("") }
            var newAuthor by remember { mutableStateOf("") }
            var newTheme by remember { mutableStateOf("Thriller") }
            var newPages by remember { mutableStateOf("320") }
            var newSynopsis by remember { mutableStateOf("") }

            val filtered = books.filter { b ->
                val matchesStatus = statusFilter == "All" || b.status == statusFilter
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    b.title.contains(q, ignoreCase = true) ||
                    b.author.contains(q, ignoreCase = true) ||
                    b.themes.any { it.contains(q, ignoreCase = true) }
                matchesStatus && matchesQuery
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Filter Library (${filtered.size} of ${books.size})", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search title, author, theme...") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("All", "Unread", "Reading", "Completed", "DNF").forEach { st ->
                                    FilterChip(
                                        selected = statusFilter == st,
                                        onClick = { statusFilter = st },
                                        label = { Text(st, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Add Book to Shelf", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Title") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = newAuthor, onValueChange = { newAuthor = it }, label = { Text("Author") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = newTheme, onValueChange = { newTheme = it }, label = { Text("Theme") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = newPages, onValueChange = { newPages = it }, label = { Text("Pages") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = newSynopsis, onValueChange = { newSynopsis = it }, label = { Text("Spoiler-free synopsis") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (newTitle.isNotBlank()) {
                                        val pg = newPages.toIntOrNull() ?: 320
                                        val added = BookItem(
                                            id = "manual-${System.currentTimeMillis()}",
                                            title = newTitle.trim(),
                                            author = newAuthor.trim().ifBlank { "Unknown Author" },
                                            mood = newTheme.trim().ifBlank { "Fiction" },
                                            themes = listOf(newTheme.trim().ifBlank { "Fiction" }),
                                            pacing = if (pg <= 360) "Fast-Paced" else "Steady",
                                            idealCadence = if (pg <= 360) "One Sitting / Vacation" else "Chunks & Breaks",
                                            pages = pg,
                                            tensionScore = 80,
                                            pacingScore = 82,
                                            status = "Unread",
                                            rating = 0f,
                                            synopsis = newSynopsis.trim().ifBlank { "Added manually to your shelf." },
                                            vibeQuotes = listOf(
                                                VibeQuote("Voice & Tone", "Sets the opening tempo of the book."),
                                                VibeQuote("Core Premise", "The central question driving the plot."),
                                                VibeQuote("Aftertaste", "The final impression left after closing the cover.")
                                            )
                                        )
                                        onUpdateBooks(listOf(added) + books)
                                        newTitle = ""
                                        newAuthor = ""
                                        newSynopsis = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Add Book")
                            }
                        }
                    }
                }

                items(filtered, key = { it.id }) { b ->
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("${b.author} · ${b.pages}p · ${b.status}${if (b.rating > 0f) " (${b.rating}★)" else ""}", fontSize = 12.sp, color = mutedColor)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { onSelectPick(b.id) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                                        Text("Focus", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val nextStatus = if (b.status == "DNF") "Unread" else "DNF"
                                            onUpdateBooks(books.map { if (it.id == b.id) it.copy(status = nextStatus) else it })
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (b.status == "DNF") "Restore" else "DNF", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        2 -> {
            // Parallel Google Books & Open Library Live Discovery
            var apiQuery by remember { mutableStateOf("") }
            var searching by remember { mutableStateOf(false) }
            var results by remember { mutableStateOf<List<BookItem>>(emptyList()) }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Parallel Google Books + Open Library Search", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("Search live catalogs and add books with spoiler-free summaries straight to your shelf.", fontSize = 12.sp, color = mutedColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = apiQuery,
                                    onValueChange = { apiQuery = it },
                                    placeholder = { Text("e.g., Project Hail Mary, Blake Crouch...") },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (apiQuery.isNotBlank()) {
                                            searching = true
                                            scope.launch {
                                                val found = withContext(Dispatchers.IO) {
                                                    BookDiscoveryClient.searchParallel(apiQuery)
                                                }
                                                results = found
                                                searching = false
                                            }
                                        }
                                    },
                                    enabled = !searching
                                ) {
                                    Text(if (searching) "..." else "Search")
                                }
                            }
                        }
                    }
                }

                items(results, key = { it.id }) { item ->
                    val alreadyAdded = books.any { it.title.equals(item.title, ignoreCase = true) }
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${item.author} · ${item.pages} pages · ${item.mood}", fontSize = 12.sp, color = accentColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.synopsis, fontSize = 12.sp, color = mutedColor, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (!alreadyAdded) {
                                        onUpdateBooks(listOf(item) + books)
                                    }
                                },
                                enabled = !alreadyAdded
                            ) {
                                Text(if (alreadyAdded) "On Your Shelf" else "Add to Library")
                            }
                        }
                    }
                }
            }
        }

        else -> {
            // 100-Book Calibration Swipe Deck & Research-Backed Reading DNA Radar Profile
            val deck = remember { SeedLibrary.calibrationDeck100() }
            val remaining = deck.filter { it.id !in likedCalIds && it.id !in passedCalIds }
            val topCard = remaining.firstOrNull()

            val completedBooks = books.filter { it.status == "Completed" }
            val fastAffinity = ((books.count { it.pacing == "Fast-Paced" } + likedCalIds.size).coerceAtLeast(1) * 100 / (books.size + likedCalIds.size).coerceAtLeast(1)).coerceIn(35, 96)
            val twistAffinity = (books.map { it.tensionScore }.average().toInt()).coerceIn(40, 95)
            val emotionalDepth = (books.count { "Emotional" in it.themes || "Philosophy" in it.themes } * 18 + 42).coerceIn(40, 94)
            val philosophyDrive = (books.count { "Philosophy" in it.themes || "Psychology" in it.themes } * 22 + 38).coerceIn(35, 92)
            val momentumScore = (completedBooks.size * 16 + 45).coerceIn(45, 98)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Reading DNA Profile", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "Calibrated from ${likedCalIds.size + passedCalIds.size}/100 deck swipes & ${completedBooks.size} completed books.",
                                fontSize = 12.sp,
                                color = mutedColor
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Native Radar Chart on Canvas
                            val axes = listOf(
                                "Fast Pacing" to (fastAffinity / 100f),
                                "Twist Hunger" to (twistAffinity / 100f),
                                "Emotional Depth" to (emotionalDepth / 100f),
                                "Philosophy" to (philosophyDrive / 100f),
                                "Momentum" to (momentumScore / 100f)
                            )

                            Box(modifier = Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(180.dp)) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val radius = size.minDimension * 0.42f
                                    for (ring in 1..3) {
                                        drawCircle(
                                            color = mutedColor.copy(alpha = 0.22f),
                                            radius = radius * (ring / 3f),
                                            center = center,
                                            style = Stroke(width = 1.5f)
                                        )
                                    }
                                    val path = Path()
                                    axes.forEachIndexed { i, (_, value) ->
                                        val angle = (2.0 * PI * i / axes.size) - (PI / 2.0)
                                        val pt = Offset(
                                            center.x + (radius * value * cos(angle)).toFloat(),
                                            center.y + (radius * value * sin(angle)).toFloat()
                                        )
                                        drawLine(mutedColor.copy(alpha = 0.25f), center, Offset(
                                            center.x + (radius * cos(angle)).toFloat(),
                                            center.y + (radius * sin(angle)).toFloat()
                                        ), strokeWidth = 1f)
                                        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                                    }
                                    path.close()
                                    drawPath(path, color = accentColor.copy(alpha = 0.28f))
                                    drawPath(path, color = accentColor, style = Stroke(width = 3f))
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                axes.forEach { (label, v) ->
                                    AssistChip(onClick = {}, label = { Text("$label: ${(v * 100).toInt()}%", fontSize = 11.sp) })
                                }
                            }
                        }
                    }
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "100-Book Taste Calibration Deck (${likedCalIds.size + passedCalIds.size}/100)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (topCard != null) {
                                Surface(color = surfaceAltColor, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("${topCard.genre} · ${topCard.paceTag} Pace · ${topCard.twistTag} Twists", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                                        Text(topCard.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Text(topCard.author, fontSize = 12.sp, color = mutedColor)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(topCard.hook, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(onClick = { onSwipeCal(topCard.id, false) }, modifier = Modifier.weight(1f)) {
                                                Text("Pass / Too Slow")
                                            }
                                            Button(onClick = { onSwipeCal(topCard.id, true) }, modifier = Modifier.weight(1f)) {
                                                Text("Matches My Taste")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text("All 100 calibration cards completed! Your Reading DNA profile is fully tuned.", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
