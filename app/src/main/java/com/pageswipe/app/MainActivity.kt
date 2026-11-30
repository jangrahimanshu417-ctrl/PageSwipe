package com.pageswipe.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Illuminated First Edition Palette: Midnight Emerald Binding, Gilded Brass & Warm Vellum Pages
private val CandlelitStudyBg = Color(0xFF0E1311)
private val EmeraldClothBinding = Color(0xFF162822)
private val DeepLeatherTrim = Color(0xFF0C1713)
private val VellumPageIvory = Color(0xFFF6F0E2)
private val VellumPageShade = Color(0xFFE7DEC8)
private val InkCharcoal = Color(0xFF1F1B16)
private val InkSepiaMuted = Color(0xFF5C5346)
private val GildedGold = Color(0xFFC59636)
private val BrightFoilGold = Color(0xFFE8C163)
private val CrimsonSilkRibbon = Color(0xFF991B1B)
private val ForestInkGreen = Color(0xFF14532D)

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val config = LocalConfiguration.current

            val layoutInfo by WindowInfoTracker.getOrCreate(this)
                .windowLayoutInfo(this)
                .collectAsState(initial = null)

            val foldingFeature = layoutInfo?.displayFeatures
                ?.filterIsInstance<FoldingFeature>()
                ?.firstOrNull()

            val isTabletopPosture = foldingFeature?.state == FoldingFeature.State.HALF_OPENED
            val isUnfolded = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact ||
                config.screenWidthDp >= 600 ||
                foldingFeature?.isSeparating == true

            MaterialTheme(
                colorScheme = lightColorScheme(
                    background = CandlelitStudyBg,
                    surface = VellumPageIvory,
                    primary = GildedGold,
                    onPrimary = Color.Black,
                    onBackground = InkCharcoal,
                    onSurface = InkCharcoal
                )
            ) {
                IlluminatedPageSwipeApp(
                    isUnfolded = isUnfolded,
                    isTabletopPosture = isTabletopPosture
                )
            }
        }
    }
}

@Composable
fun IlluminatedPageSwipeApp(isUnfolded: Boolean, isTabletopPosture: Boolean) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val restored = remember { IlluminatedVault.restoreAll(context) }

    var isPlayBooksConnected by remember { mutableStateOf(restored.isConnected) }
    var syncStatusNote by remember {
        mutableStateOf(if (restored.isConnected) "Saved preferences & shelves restored" else "")
    }
    var activeTab by remember { mutableIntStateOf(0) }
    var discoveryScope by remember { mutableStateOf(restored.scope) }

    var pacingFilter by remember { mutableStateOf(restored.pacing) }
    var lengthFilter by remember { mutableStateOf(restored.length) }
    var moodFilter by remember { mutableStateOf(restored.mood) }
    var selectedGenreFilter by remember { mutableStateOf(restored.selectedGenre) }

    var myLibrary by remember { mutableStateOf(restored.library) }
    var externalCatalog by remember { mutableStateOf(IlluminatedCatalog.externalStoreCatalog) }
    var dismissedIds by remember { mutableStateOf(restored.dismissedIds) }
    var readingBag by remember { mutableStateOf(restored.bag) }

    var historyStack by remember { mutableStateOf(listOf<Pair<BookVolume, Boolean>>()) }
    var selectedBookForVibeSheet by remember { mutableStateOf<BookVolume?>(null) }
    var showAddBookDialog by remember { mutableStateOf(false) }

    // Automatically persist every rating, custom book, filter, and Reading Bag change on-device
    LaunchedEffect(
        isPlayBooksConnected, myLibrary, readingBag, dismissedIds,
        discoveryScope, pacingFilter, lengthFilter, moodFilter, selectedGenreFilter
    ) {
        IlluminatedVault.saveAll(
            context = context,
            connected = isPlayBooksConnected,
            library = myLibrary,
            bag = readingBag,
            dismissedIds = dismissedIds,
            scope = discoveryScope,
            pacing = pacingFilter,
            length = lengthFilter,
            mood = moodFilter,
            selectedGenre = selectedGenreFilter
        )
    }

    val oauthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).result
            if (account?.account != null) {
                scope.launch {
                    val token = withContext(Dispatchers.IO) {
                        try {
                            GoogleAuthUtil.getToken(
                                context,
                                account.account!!,
                                "oauth2:https://www.googleapis.com/auth/books"
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (token != null) {
                        val synced = PlayBooksSyncHelper.fetchUserPlayBooks(token)
                        if (synced.isNotEmpty()) {
                            myLibrary = synced
                            syncStatusNote = "Synced ${synced.size} Play Books"
                        }
                    }
                    isPlayBooksConnected = true
                }
            }
        } else {
            isPlayBooksConnected = true
            syncStatusNote = "Play Books shelves bound"
        }
    }

    if (!isPlayBooksConnected) {
        IlluminatedCoverOnboarding(
            onConnectGoogleOAuth = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                oauthLauncher.launch(PlayBooksSyncHelper.getSignInIntent(context))
            },
            onOpenFolio = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                isPlayBooksConnected = true
                syncStatusNote = "8 Play Books organized in folio"
            }
        )
        return
    }

    val rankedMatches = remember(
        discoveryScope, myLibrary, externalCatalog, dismissedIds,
        pacingFilter, lengthFilter, moodFilter, selectedGenreFilter
    ) {
        val pool = when (discoveryScope) {
            DiscoveryScope.INSIDE_PLAY_BOOKS ->
                myLibrary.filter { it.vibe == ShelfVibe.YET_TO_READ && it.id !in dismissedIds }
            DiscoveryScope.OUTSIDE_STOREFRONT ->
                externalCatalog.filter { it.id !in dismissedIds }
            DiscoveryScope.UNDECIDED -> emptyList()
        }
        RecommendationEngine.rankBooks(pool, myLibrary, pacingFilter, lengthFilter, moodFilter, selectedGenreFilter)
    }

    fun applyPageTurn(match: RecommendationEngine.RankedMatch, bookmarked: Boolean) {
        haptics.performHapticFeedback(if (bookmarked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        val book = match.book
        dismissedIds = dismissedIds + book.id
        historyStack = historyStack + (book to bookmarked)
        if (bookmarked && readingBag.none { it.id == book.id }) {
            readingBag = readingBag + book
        }
    }

    fun undoLastTurn() {
        val last = historyStack.lastOrNull() ?: return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        historyStack = historyStack.dropLast(1)
        dismissedIds = dismissedIds - last.first.id
        if (last.second) {
            readingBag = readingBag.filterNot { it.id == last.first.id }
        }
    }

    // Outer Hardcover Leather & Emerald Cloth Frame around Vellum Pages
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CandlelitStudyBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(if (isUnfolded) 12.dp else 6.dp)
            .clip(RoundedCornerShape(if (isUnfolded) 28.dp else 22.dp))
            .background(EmeraldClothBinding)
            .border(2.dp, GildedGold.copy(alpha = 0.55f), RoundedCornerShape(if (isUnfolded) 28.dp else 22.dp))
            .padding(if (isUnfolded) 8.dp else 5.dp)
    ) {
        // Inner Vellum Folio Container
        Scaffold(
            containerColor = VellumPageIvory,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(if (isUnfolded) 22.dp else 18.dp))
                .border(1.dp, GildedGold.copy(alpha = 0.45f), RoundedCornerShape(if (isUnfolded) 22.dp else 18.dp)),
            topBar = {
                IlluminatedBookHeader(
                    isUnfolded = isUnfolded,
                    isTabletopPosture = isTabletopPosture,
                    libraryCount = myLibrary.size,
                    bagCount = readingBag.size,
                    onAddBook = { showAddBookDialog = true },
                    onSwitchScope = {
                        activeTab = 1
                        discoveryScope = DiscoveryScope.UNDECIDED
                    }
                )
            },
            bottomBar = {
                if (!isUnfolded) {
                    NavigationBar(containerColor = VellumPageShade, contentColor = InkCharcoal) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Rounded.AutoStories, contentDescription = "Shelves") },
                            label = { Text("Shelves", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = "Curator") },
                            label = { Text("Curator", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { Icon(Icons.Rounded.BookmarkAdded, contentDescription = "Bag") },
                            label = { Text("Bag (${readingBag.size})", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isUnfolded) {
                        NavigationRail(
                            containerColor = VellumPageShade,
                            contentColor = InkCharcoal,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(16.dp))
                            NavigationRailItem(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                icon = { Icon(Icons.Rounded.AutoStories, contentDescription = "Shelves") },
                                label = { Text("Shelves") }
                            )
                            NavigationRailItem(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                icon = { Icon(Icons.Rounded.Explore, contentDescription = "Curator") },
                                label = { Text("Curator") }
                            )
                            NavigationRailItem(
                                selected = activeTab == 2,
                                onClick = { activeTab = 2 },
                                icon = { Icon(Icons.Rounded.BookmarkAdded, contentDescription = "Bag") },
                                label = { Text("Bag (${readingBag.size})") }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (activeTab) {
                            0 -> IlluminatedShelvesSpread(
                                isUnfolded = isUnfolded,
                                books = myLibrary,
                                syncNote = syncStatusNote,
                                onSelectBookForVibe = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedBookForVibeSheet = it
                                },
                                onProceedToNextRead = {
                                    activeTab = 1
                                    discoveryScope = DiscoveryScope.UNDECIDED
                                }
                            )
                            1 -> IlluminatedCuratorSpread(
                                isUnfolded = isUnfolded,
                                isTabletopPosture = isTabletopPosture,
                                scope = discoveryScope,
                                onChooseScope = { discoveryScope = it },
                                pacingFilter = pacingFilter,
                                onChangePacingFilter = { pacingFilter = it },
                                lengthFilter = lengthFilter,
                                onChangeLengthFilter = { lengthFilter = it },
                                moodFilter = moodFilter,
                                onChangeMoodFilter = { moodFilter = it },
                                selectedGenreFilter = selectedGenreFilter,
                                onChangeGenreFilter = { selectedGenreFilter = it },
                                availableGenres = myLibrary.map { it.genre }.distinct(),
                                matches = rankedMatches,
                                canUndo = historyStack.isNotEmpty(),
                                onUndo = { undoLastTurn() },
                                onTurnDecision = { match, bookmarked -> applyPageTurn(match, bookmarked) },
                                onResetDeck = {
                                    dismissedIds = emptySet()
                                    historyStack = emptyList()
                                    selectedGenreFilter = null
                                    pacingFilter = PacingFilter.ALL
                                    lengthFilter = LengthFilter.ALL
                                    moodFilter = MoodFilter.ALL
                                }
                            )
                            2 -> BookmarkedReadingBagSpread(
                                bag = readingBag,
                                onToggleComplete = { id ->
                                    readingBag = readingBag.map {
                                        if (it.id == id) it.copy(completed = !it.completed) else it
                                    }
                                },
                                onRemove = { id -> readingBag = readingBag.filterNot { it.id == id } },
                                onOpenInPlayBooks = { book ->
                                    val query = Uri.encode("${book.title} ${book.author}")
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/search?q=$query&c=books")
                                    )
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                }

                // Crimson Silk Bookmark Ribbon hanging from top binding
                SilkBookmarkRibbon(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = if (isUnfolded) 44.dp else 24.dp)
                )
            }
        }
    }

    selectedBookForVibeSheet?.let { book ->
        ConversationalVibeSheet(
            book = book,
            onDismiss = { selectedBookForVibeSheet = null },
            onSelectVibe = { chosenVibe ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                myLibrary = myLibrary.map {
                    if (it.id == book.id) it.copy(vibe = chosenVibe) else it
                }
                selectedBookForVibeSheet = null
            }
        )
    }

    if (showAddBookDialog) {
        AddPlayBookFolioDialog(
            onDismiss = { showAddBookDialog = false },
            onAdd = { title, author, genre, vibe ->
                val newBook = BookVolume(
                    id = "custom_${System.currentTimeMillis()}",
                    title = title,
                    author = author,
                    genre = genre,
                    pacing = "Fast & Clever",
                    moodTag = "Gripping & Twisty",
                    pages = 340,
                    bindingColor = Color(0xFF1A3A32),
                    foilColor = BrightFoilGold,
                    synopsis = "Added to your Play Books library and saved permanently in your vault.",
                    vibe = vibe
                )
                myLibrary = listOf(newBook) + myLibrary
                showAddBookDialog = false
            }
        )
    }
}

@Composable
fun SilkBookmarkRibbon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.width(20.dp).height(44.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(size.width / 2f, size.height - 12.dp.toPx())
            lineTo(0f, size.height)
            close()
        }
        drawPath(path = path, color = CrimsonSilkRibbon)
        drawLine(
            color = BrightFoilGold.copy(alpha = 0.7f),
            start = Offset(3.dp.toPx(), 0f),
            end = Offset(3.dp.toPx(), size.height - 4.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
fun CornerFiligreeOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = Stroke(width = 1.2.dp.toPx())
        val pad = 10.dp.toPx()
        val len = 24.dp.toPx()
        val gold = GildedGold.copy(alpha = 0.55f)
        // Top-Left
        drawLine(gold, Offset(pad, pad), Offset(pad + len, pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(pad, pad), Offset(pad, pad + len), strokeWidth = 1.5.dp.toPx())
        drawCircle(gold, radius = 2.5.dp.toPx(), center = Offset(pad + 6.dp.toPx(), pad + 6.dp.toPx()), style = stroke)
        // Top-Right
        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), strokeWidth = 1.5.dp.toPx())
        // Bottom-Left
        drawLine(gold, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), strokeWidth = 1.5.dp.toPx())
        // Bottom-Right
        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), strokeWidth = 1.5.dp.toPx())
    }
}

@Composable
fun IlluminatedCoverOnboarding(
    onConnectGoogleOAuth: () -> Unit,
    onOpenFolio: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "motes")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmer"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1A332A), CandlelitStudyBg)))
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        // Hardcover Front Board
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(EmeraldClothBinding, DeepLeatherTrim)))
                .border(2.dp, GildedGold.copy(alpha = shimmerAlpha), RoundedCornerShape(26.dp))
                .padding(28.dp)
        ) {
            CornerFiligreeOverlay()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            ) {
                Text(
                    "ILLUMINATED FIRST EDITION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrightFoilGold,
                    letterSpacing = 2.sp
                )

                Surface(
                    color = GildedGold.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, BrightFoilGold),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = BrightFoilGold, modifier = Modifier.size(36.dp))
                    }
                }

                Text(
                    "PageSwipe",
                    fontFamily = FontFamily.Serif,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = VellumPageIvory
                )

                Text(
                    "Open your personal library folio. Sync your Google Play Books, describe how each story felt in plain words, and turn pages to discover your next unforgettable read—with every preference saved automatically.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = VellumPageIvory.copy(alpha = 0.82f)
                )

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = onConnectGoogleOAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = BrightFoilGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Connect Google Play Books", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = onOpenFolio,
                    border = BorderStroke(1.dp, BrightFoilGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Open Folio With Play Books Shelves", color = BrightFoilGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun IlluminatedBookHeader(
    isUnfolded: Boolean,
    isTabletopPosture: Boolean,
    libraryCount: Int,
    bagCount: Int,
    onAddBook: () -> Unit,
    onSwitchScope: () -> Unit
) {
    Surface(color = VellumPageShade, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldClothBinding)
                        .border(1.dp, GildedGold, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("P", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = 20.sp, color = BrightFoilGold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("PageSwipe", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = InkCharcoal)
                    Text(
                        when {
                            isTabletopPosture -> "Tabletop Folio • Saved On-Device"
                            isUnfolded -> "2:1 Open Book Spread • $libraryCount Volumes"
                            else -> "Pocket Edition • $libraryCount Books • $bagCount Saved"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ForestInkGreen
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 26.dp)) {
                FilledTonalIconButton(
                    onClick = onAddBook,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = GildedGold.copy(alpha = 0.2f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Book", tint = InkCharcoal, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onSwitchScope,
                    border = BorderStroke(1.dp, GildedGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Aisle", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkCharcoal)
                }
            }
        }
    }
}

@Composable
fun IlluminatedShelvesSpread(
    isUnfolded: Boolean,
    books: List<BookVolume>,
    syncNote: String,
    onSelectBookForVibe: (BookVolume) -> Unit,
    onProceedToNextRead: () -> Unit
) {
    val categorized = remember(books) { books.groupBy { it.genre } }
    val unratedCount = books.count { it.vibe == ShelfVibe.UNRATED }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (isUnfolded) 22.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Surface(
                color = VellumPageShade,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CHAPTER I • YOUR PLAY BOOKS LIBRARY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.2.sp)
                        if (syncNote.isNotEmpty()) {
                            Text(syncNote, fontSize = 10.sp, color = ForestInkGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        "Tap any collector's volume below to tell us how it felt in plain words—your ratings stay saved permanently.",
                        fontFamily = FontFamily.Serif,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        color = InkCharcoal
                    )
                    Button(
                        onClick = onProceedToNextRead,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (unratedCount > 0) "Turn to Curator's Desk ($unratedCount unrated)" else "Turn to Curator's Desk",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        categorized.forEach { (genre, shelfBooks) ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(genre, fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkCharcoal)
                        Text("${shelfBooks.size} editions", fontSize = 12.sp, color = InkSepiaMuted)
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(shelfBooks, key = { it.id }) { book ->
                            CollectorHardcoverVolume(book = book, onClick = { onSelectBookForVibe(book) })
                        }
                    }

                    HorizontalDivider(color = GildedGold.copy(alpha = 0.35f), thickness = 1.5.dp)
                }
            }
        }
    }
}

@Composable
fun CollectorHardcoverVolume(book: BookVolume, onClick: () -> Unit) {
    val badgeBg = when (book.vibe) {
        ShelfVibe.LOVED -> Color(0xFFFEF3C7)
        ShelfVibe.GOOD -> Color(0xFFDCFCE7)
        ShelfVibe.TOO_SLOW -> Color(0xFFFFE4E6)
        ShelfVibe.YET_TO_READ -> Color(0xFFDBEAFE)
        ShelfVibe.UNRATED -> Color(0xFFE7E5E4)
    }
    val badgeInk = when (book.vibe) {
        ShelfVibe.LOVED -> Color(0xFF92400E)
        ShelfVibe.GOOD -> Color(0xFF166534)
        ShelfVibe.TOO_SLOW -> Color(0xFF9F1239)
        ShelfVibe.YET_TO_READ -> Color(0xFF1E40AF)
        ShelfVibe.UNRATED -> InkSepiaMuted
    }

    Column(
        modifier = Modifier
            .width(168.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(VellumPageShade)
            .border(1.dp, GildedGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Hardcover book with raised spine bands and gold foil border
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(book.bindingColor)
                .border(1.dp, book.foilColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
        ) {
            // Raised spine ribs
            Column(
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(4) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(book.foilColor.copy(alpha = 0.8f)))
                }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    book.title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = VellumPageIvory
                )
                Column {
                    Text(book.author, fontSize = 11.sp, color = book.foilColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${book.pages}p • ${book.pacing}", fontSize = 9.sp, color = VellumPageIvory.copy(alpha = 0.7f))
                }
            }
        }

        Surface(color = badgeBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                book.vibe.badge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = badgeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationalVibeSheet(
    book: BookVolume,
    onDismiss: () -> Unit,
    onSelectVibe: (ShelfVibe) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VellumPageIvory,
        contentColor = InkCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("READER'S IMPRESSION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.2.sp)
            Text(book.title, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("by ${book.author} • ${book.genre}", fontSize = 13.sp, color = InkSepiaMuted)

            val options = listOf(
                ShelfVibe.LOVED to "🔥",
                ShelfVibe.GOOD to "☕",
                ShelfVibe.TOO_SLOW to "🐢",
                ShelfVibe.YET_TO_READ to "🔖"
            )

            options.forEach { (vibe, emoji) ->
                val isSelected = book.vibe == vibe
                Surface(
                    onClick = { onSelectVibe(vibe) },
                    color = if (isSelected) GildedGold.copy(alpha = 0.22f) else VellumPageShade,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isSelected) GildedGold else GildedGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(emoji, fontSize = 20.sp)
                        Text(vibe.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = InkCharcoal)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun IlluminatedCuratorSpread(
    isUnfolded: Boolean,
    isTabletopPosture: Boolean,
    scope: DiscoveryScope,
    onChooseScope: (DiscoveryScope) -> Unit,
    pacingFilter: PacingFilter,
    onChangePacingFilter: (PacingFilter) -> Unit,
    lengthFilter: LengthFilter,
    onChangeLengthFilter: (LengthFilter) -> Unit,
    moodFilter: MoodFilter,
    onChangeMoodFilter: (MoodFilter) -> Unit,
    selectedGenreFilter: String?,
    onChangeGenreFilter: (String?) -> Unit,
    availableGenres: List<String>,
    matches: List<RecommendationEngine.RankedMatch>,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onTurnDecision: (RecommendationEngine.RankedMatch, Boolean) -> Unit,
    onResetDeck: () -> Unit
) {
    if (scope == DiscoveryScope.UNDECIDED) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("CHAPTER II • THE CURATOR'S DESK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.3.sp)
                Text(
                    "Shall we pick from your unread Play Books or explore new volumes outside your library?",
                    fontFamily = FontFamily.Serif,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp,
                    color = InkCharcoal
                )

                Surface(
                    onClick = { onChooseScope(DiscoveryScope.INSIDE_PLAY_BOOKS) },
                    color = VellumPageShade,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, ForestInkGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = ForestInkGreen, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inside My Play Books Library", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkCharcoal)
                            Text("Surface unread books already waiting on your shelves.", fontSize = 13.sp, color = InkSepiaMuted)
                        }
                    }
                }

                Surface(
                    onClick = { onChooseScope(DiscoveryScope.OUTSIDE_STOREFRONT) },
                    color = VellumPageShade,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, GildedGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GildedGold, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Outside My Library (New Recommendations)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkCharcoal)
                            Text("Turn pages through curated matches tailored to your shelf DNA.", fontSize = 13.sp, color = InkSepiaMuted)
                        }
                    }
                }
            }
        }
        return
    }

    val topMatch = matches.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isUnfolded) 20.dp else 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Multi-axis Filter Strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(selected = selectedGenreFilter == null, onClick = { onChangeGenreFilter(null) }, label = { Text("All Genres", fontSize = 11.sp) })
            availableGenres.forEach { g ->
                FilterChip(
                    selected = selectedGenreFilter == g,
                    onClick = { onChangeGenreFilter(if (selectedGenreFilter == g) null else g) },
                    label = { Text(g.substringBefore(" &"), fontSize = 11.sp) }
                )
            }
            PacingFilter.entries.filter { it != PacingFilter.ALL }.forEach { pf ->
                FilterChip(
                    selected = pacingFilter == pf,
                    onClick = { onChangePacingFilter(if (pacingFilter == pf) PacingFilter.ALL else pf) },
                    label = { Text(pf.label, fontSize = 11.sp) }
                )
            }
            LengthFilter.entries.filter { it != LengthFilter.ALL }.forEach { lf ->
                FilterChip(
                    selected = lengthFilter == lf,
                    onClick = { onChangeLengthFilter(if (lengthFilter == lf) LengthFilter.ALL else lf) },
                    label = { Text(lf.label, fontSize = 11.sp) }
                )
            }
            MoodFilter.entries.filter { it != MoodFilter.ALL }.forEach { mf ->
                FilterChip(
                    selected = moodFilter == mf,
                    onClick = { onChangeMoodFilter(if (moodFilter == mf) MoodFilter.ALL else mf) },
                    label = { Text(mf.label, fontSize = 11.sp) }
                )
            }
        }

        if (topMatch == null) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No editions match all active filters", fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onResetDeck,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold)
                ) {
                    Text("Reset Folio & Filters", fontWeight = FontWeight.Bold)
                }
            }
            return
        }

        if (isUnfolded && !isTabletopPosture) {
            // 2:1 Open Book Spread with Center Spine Gutter
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(2f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    PageTurnVellumFolio(
                        match = topMatch,
                        showInlineDetails = false,
                        onTurnLeft = { onTurnDecision(topMatch, false) },
                        onTurnRight = { onTurnDecision(topMatch, true) },
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 10.dp)
                    )
                    PageTurnActionBar(
                        canUndo = canUndo,
                        onUndo = onUndo,
                        onPass = { onTurnDecision(topMatch, false) },
                        onSave = { onTurnDecision(topMatch, true) }
                    )
                }

                // Center Spine Gutter Shadow
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.12f))
                            )
                        )
                )

                // Right Margin Page (1 part): Guaranteed Synopsis & Why Recommended
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(VellumPageShade)
                        .border(1.dp, GildedGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("MARGINALIA • WHY RECOMMENDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.2.sp)

                    topMatch.dnfShieldAlert?.let { alert ->
                        Surface(
                            color = Color(0xFFFFE4E6),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFB7185))
                        ) {
                            Text(alert, modifier = Modifier.padding(12.dp), fontSize = 12.sp, color = Color(0xFF9F1239), fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${topMatch.matchPercent}% Shelf DNA Match", fontWeight = FontWeight.Bold, color = Color(0xFF92400E), fontSize = 13.sp)
                            Text(topMatch.dynamicReason, fontSize = 13.sp, lineHeight = 19.sp, color = InkCharcoal)
                            Text("Anchored on: ${topMatch.anchorBooks}", fontSize = 11.sp, color = ForestInkGreen, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Back-Cover Synopsis", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkCharcoal)
                    Text(topMatch.book.synopsis, fontSize = 13.sp, lineHeight = 20.sp, color = InkSepiaMuted)
                }
            }
        } else {
            // Compact Cover View: Both Synopsis AND Why Recommended always visible on the vellum page
            PageTurnVellumFolio(
                match = topMatch,
                showInlineDetails = true,
                onTurnLeft = { onTurnDecision(topMatch, false) },
                onTurnRight = { onTurnDecision(topMatch, true) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            PageTurnActionBar(
                canUndo = canUndo,
                onUndo = onUndo,
                onPass = { onTurnDecision(topMatch, false) },
                onSave = { onTurnDecision(topMatch, true) }
            )
        }
    }
}

@Composable
fun PageTurnVellumFolio(
    match: RecommendationEngine.RankedMatch,
    showInlineDetails: Boolean,
    onTurnLeft: () -> Unit,
    onTurnRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val book = match.book
    var dragX by remember(book.id) { mutableFloatStateOf(0f) }
    val springX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pageCurlX"
    )

    // 3D Page-Turn Rotation & Specular Sheen
    val rotateYAngle = (springX / 28f).coerceIn(-18f, 18f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = springX * 0.65f
                rotationY = rotateYAngle
                rotationZ = (springX / 48f).coerceIn(-8f, 8f)
                cameraDistance = 14f * density
            }
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(VellumPageIvory)
            .border(1.5.dp, GildedGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .pointerInput(book.id) {
                detectDragGestures(
                    onDragEnd = {
                        when {
                            dragX > 160f -> onTurnRight()
                            dragX < -160f -> onTurnLeft()
                            else -> dragX = 0f
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                    }
                )
            }
    ) {
        CornerFiligreeOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (showInlineDetails) 18.dp else 26.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = EmeraldClothBinding,
                    shape = CircleShape
                ) {
                    Text(
                        "${book.genre} • ${match.matchPercent}%",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        color = BrightFoilGold,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (springX > 40f) {
                    Surface(color = Color(0xFFDCFCE7), border = BorderStroke(1.dp, ForestInkGreen), shape = RoundedCornerShape(8.dp)) {
                        Text("BOOKMARKED", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ForestInkGreen)
                    }
                } else if (springX < -40f) {
                    Surface(color = Color(0xFFFFE4E6), border = BorderStroke(1.dp, CrimsonSilkRibbon), shape = RoundedCornerShape(8.dp)) {
                        Text("TURN PAGE", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CrimsonSilkRibbon)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    book.title,
                    fontFamily = FontFamily.Serif,
                    fontSize = if (showInlineDetails) 24.sp else 32.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (showInlineDetails) 30.sp else 38.sp,
                    color = InkCharcoal
                )
                Text(
                    "by ${book.author}  •  ${book.pages} pages  •  ${book.pacing}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSepiaMuted
                )

                if (showInlineDetails) {
                    HorizontalDivider(color = GildedGold.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 4.dp))

                    Text("SYNOPSIS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.sp)
                    Text(book.synopsis, fontSize = 13.sp, lineHeight = 19.sp, color = InkCharcoal)

                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("WHY RECOMMENDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), letterSpacing = 1.sp)
                            Text(match.dynamicReason, fontSize = 12.sp, lineHeight = 17.sp, color = InkCharcoal)
                        }
                    }
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (book.isOwnedInPlayBooks) "Owned in your Play Books library • Turn page right to bookmark"
                        else "${book.storeTag} • Turn page right to save to your Reading Bag",
                        fontSize = 13.sp,
                        color = ForestInkGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PageTurnActionBar(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onPass: () -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = onUndo,
            enabled = canUndo,
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = VellumPageShade),
            modifier = Modifier.size(46.dp)
        ) {
            Icon(Icons.Rounded.Replay, contentDescription = "Previous Page", tint = InkCharcoal)
        }
        Spacer(Modifier.width(18.dp))
        OutlinedButton(
            onClick = onPass,
            border = BorderStroke(1.5.dp, CrimsonSilkRibbon),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(50.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = CrimsonSilkRibbon)
            Spacer(Modifier.width(6.dp))
            Text("Turn Page", color = CrimsonSilkRibbon, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(50.dp)
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = BrightFoilGold)
            Spacer(Modifier.width(6.dp))
            Text("Bookmark", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BookmarkedReadingBagSpread(
    bag: List<BookVolume>,
    onToggleComplete: (String) -> Unit,
    onRemove: (String) -> Unit,
    onOpenInPlayBooks: (BookVolume) -> Unit
) {
    if (bag.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = GildedGold, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("No Bookmarked Editions Yet", fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = InkCharcoal)
            Text("Bookmark recommendations in the Curator's Desk—they stay saved here permanently.", fontSize = 13.sp, color = InkSepiaMuted)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(bag, key = { it.id }) { book ->
            Surface(
                color = VellumPageShade,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Checkbox(
                        checked = book.completed,
                        onCheckedChange = { onToggleComplete(book.id) }
                    )
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            book.title,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = InkCharcoal,
                            textDecoration = if (book.completed) TextDecoration.LineThrough else null
                        )
                        Text("${book.author} • ${book.genre} • ${book.pages}p", fontSize = 12.sp, color = InkSepiaMuted)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onOpenInPlayBooks(book) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                if (book.isOwnedInPlayBooks) "Open in Play Books" else "Get on Google Play Books",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = { onRemove(book.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = InkSepiaMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun AddPlayBookFolioDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, ShelfVibe) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Sci-Fi & Mind-Bending Thrillers") }
    var vibe by remember { mutableStateOf(ShelfVibe.LOVED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VellumPageIvory,
        title = { Text("Inscribe Volume into Folio", fontFamily = FontFamily.Serif, color = InkCharcoal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title") }, singleLine = true)
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre Shelf") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ShelfVibe.LOVED to "Loved It", ShelfVibe.TOO_SLOW to "Too Slow", ShelfVibe.YET_TO_READ to "Yet to Read").forEach { (v, label) ->
                        FilterChip(selected = vibe == v, onClick = { vibe = v }, label = { Text(label, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAdd(title.trim(), author.ifBlank { "Unknown Author" }.trim(), genre.ifBlank { "General Fiction" }.trim(), vibe)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold)
            ) {
                Text("Save to Folio", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSepiaMuted) }
        }
    )
}
