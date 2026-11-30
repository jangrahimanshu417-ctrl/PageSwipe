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
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.SubcomposeAsyncImage
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                MasterPageSwipeApp(
                    isUnfolded = isUnfolded,
                    isTabletopPosture = isTabletopPosture
                )
            }
        }
    }
}

@Composable
fun MasterPageSwipeApp(isUnfolded: Boolean, isTabletopPosture: Boolean) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val restored = remember { MasterVault.restoreAll(context) }

    var appPhase by remember { mutableStateOf(restored.phase) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf("") }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Curator Swipe, 1 = Play Books Shelves, 2 = Reading Bag
    var discoveryScope by remember { mutableStateOf(restored.scope) }

    var pacingFilter by remember { mutableStateOf(restored.pacing) }
    var lengthFilter by remember { mutableStateOf(restored.length) }
    var moodFilter by remember { mutableStateOf(restored.mood) }
    var selectedGenreFilter by remember { mutableStateOf(restored.selectedGenre) }

    var myLibrary by remember { mutableStateOf(restored.library) }
    var externalCatalog by remember { mutableStateOf(MasterCatalog.curatedStoreCatalog) }
    var dismissedIds by remember { mutableStateOf(restored.dismissedIds) }
    var readingBag by remember { mutableStateOf(restored.bag) }

    var historyStack by remember { mutableStateOf(listOf<Pair<BookVolume, Boolean>>()) }
    var selectedBookForVibeSheet by remember { mutableStateOf<BookVolume?>(null) }
    var showAddBookDialog by remember { mutableStateOf(false) }

    LaunchedEffect(
        appPhase, myLibrary, readingBag, dismissedIds,
        discoveryScope, pacingFilter, lengthFilter, moodFilter, selectedGenreFilter
    ) {
        MasterVault.saveAll(
            context = context,
            phase = appPhase,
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
                isSyncing = true
                syncMessage = "Fetching all shelves from Google Play Books..."
                coroutineScope.launch {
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
                        val synced = PlayBooksSyncHelper.fetchAllUserPlayBooks(token)
                        if (synced.isNotEmpty()) {
                            myLibrary = synced
                            syncMessage = "Imported ${synced.size} books from your Play Books"
                        } else {
                            syncMessage = "Loaded library folio (${myLibrary.size} volumes)"
                        }
                    }
                    isSyncing = false
                    // Enter Taste Calibration swipe deck FIRST so user swipes their own Play Books before seeing recommendations
                    appPhase = AppPhase.CALIBRATION_SWIPE
                }
            } else {
                appPhase = AppPhase.CALIBRATION_SWIPE
            }
        } else {
            appPhase = AppPhase.CALIBRATION_SWIPE
        }
    }

    // 1. ONBOARDING: Connect Play Books First
    if (appPhase == AppPhase.ONBOARDING) {
        IlluminatedCoverOnboarding(
            isSyncing = isSyncing,
            syncMessage = syncMessage,
            onConnectGoogleOAuth = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                oauthLauncher.launch(PlayBooksSyncHelper.getSignInIntent(context))
            },
            onStartWithStarterLibrary = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                appPhase = AppPhase.CALIBRATION_SWIPE
            }
        )
        return
    }

    // 2. TASTE CALIBRATION PHASE: Swipe Right / Left on Your Own Play Books BEFORE Seeing Suggestions
    if (appPhase == AppPhase.CALIBRATION_SWIPE) {
        val uncalibratedBooks = remember(myLibrary) {
            myLibrary.filter { it.vibe == ShelfVibe.UNRATED }
        }
        val calibratedCount = myLibrary.count { it.vibe != ShelfVibe.UNRATED }

        TasteCalibrationScreen(
            isUnfolded = isUnfolded,
            totalLibraryCount = myLibrary.size,
            calibratedCount = calibratedCount,
            remainingBooks = uncalibratedBooks,
            onSwipeCalibration = { book, liked ->
                haptics.performHapticFeedback(if (liked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                val newVibe = if (liked) ShelfVibe.LOVED else ShelfVibe.TOO_SLOW
                myLibrary = myLibrary.map { if (it.id == book.id) it.copy(vibe = newVibe) else it }
                if (uncalibratedBooks.size <= 1) {
                    appPhase = AppPhase.RECOMMENDATIONS
                    activeTab = 0
                }
            },
            onMarkYetToRead = { book ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                myLibrary = myLibrary.map { if (it.id == book.id) it.copy(vibe = ShelfVibe.YET_TO_READ) else it }
                if (uncalibratedBooks.size <= 1) {
                    appPhase = AppPhase.RECOMMENDATIONS
                    activeTab = 0
                }
            },
            onRevealRecommendationsNow = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                appPhase = AppPhase.RECOMMENDATIONS
                activeTab = 0
            }
        )
        return
    }

    // 3. RECOMMENDATIONS & LIBRARY FOLIO PHASE
    val rankedMatches = remember(
        discoveryScope, myLibrary, externalCatalog, dismissedIds,
        pacingFilter, lengthFilter, moodFilter, selectedGenreFilter
    ) {
        val pool = when (discoveryScope) {
            DiscoveryScope.INSIDE_PLAY_BOOKS ->
                myLibrary.filter { it.vibe == ShelfVibe.YET_TO_READ && it.id !in dismissedIds }
            DiscoveryScope.OUTSIDE_STOREFRONT ->
                externalCatalog.filter { it.id !in dismissedIds }
        }
        RecommendationEngine.rankBooks(pool, myLibrary, pacingFilter, lengthFilter, moodFilter, selectedGenreFilter)
    }

    fun applyRecommendationTurn(match: RecommendationEngine.RankedMatch, bookmarked: Boolean) {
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
                    remainingSuggestions = rankedMatches.size,
                    onAddBook = { showAddBookDialog = true },
                    onRecalibrate = { appPhase = AppPhase.CALIBRATION_SWIPE }
                )
            },
            bottomBar = {
                if (!isUnfolded) {
                    NavigationBar(containerColor = VellumPageShade, contentColor = InkCharcoal) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = "For You") },
                            label = { Text("For You (${rankedMatches.size})", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Rounded.AutoStories, contentDescription = "Play Books") },
                            label = { Text("Library (${myLibrary.size})", fontWeight = FontWeight.Bold) }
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
                                icon = { Icon(Icons.Rounded.Explore, contentDescription = "For You") },
                                label = { Text("For You") }
                            )
                            NavigationRailItem(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                icon = { Icon(Icons.Rounded.AutoStories, contentDescription = "Play Books") },
                                label = { Text("Library") }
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
                            0 -> IlluminatedCuratorSpread(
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
                                availableGenres = (myLibrary + externalCatalog).map { it.genre }.distinct(),
                                matches = rankedMatches,
                                canUndo = historyStack.isNotEmpty(),
                                onUndo = { undoLastTurn() },
                                onTurnDecision = { match, bookmarked -> applyRecommendationTurn(match, bookmarked) },
                                onResetDeck = {
                                    dismissedIds = emptySet()
                                    historyStack = emptyList()
                                    selectedGenreFilter = null
                                    pacingFilter = PacingFilter.ALL
                                    lengthFilter = LengthFilter.ALL
                                    moodFilter = MoodFilter.ALL
                                }
                            )
                            1 -> IlluminatedShelvesSpread(
                                isUnfolded = isUnfolded,
                                books = myLibrary,
                                syncNote = syncMessage,
                                onReSyncGoogleBooks = {
                                    oauthLauncher.launch(PlayBooksSyncHelper.getSignInIntent(context))
                                },
                                onSelectBookForVibe = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedBookForVibeSheet = it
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

                SilkBookmarkRibbon(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = if (isUnfolded) 44.dp else 22.dp)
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
                    synopsis = "Added to your Play Books library.",
                    vibe = vibe
                )
                myLibrary = listOf(newBook) + myLibrary
                showAddBookDialog = false
            }
        )
    }
}

/**
 * Displays real book cover artwork via Coil with automatic fallback to an embossed hardcover spine design.
 */
@Composable
fun RealBookCoverArtwork(
    book: BookVolume,
    modifier: Modifier = Modifier
) {
    val coverUrl = remember(book.id, book.coverUrl, book.isbn) { book.resolvedCoverUrl() }

    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(book.bindingColor)
            .border(1.dp, book.foilColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
    ) {
        if (coverUrl != null) {
            SubcomposeAsyncImage(
                model = coverUrl,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    EmbossedFallbackCover(book)
                },
                error = {
                    EmbossedFallbackCover(book)
                }
            )
        } else {
            EmbossedFallbackCover(book)
        }
    }
}

@Composable
fun EmbossedFallbackCover(book: BookVolume) {
    Row(modifier = Modifier.fillMaxSize().background(book.bindingColor)) {
        Column(
            modifier = Modifier
                .width(10.dp)
                .fillMaxHeight()
                .background(Color.Black.copy(alpha = 0.38f))
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            repeat(4) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(book.foilColor.copy(alpha = 0.85f)))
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
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                color = VellumPageIvory
            )
            Text(
                book.author,
                fontSize = 10.sp,
                color = book.foilColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-fly-off 3D Page-Turn Swipe Deck:
 * Swiping left or right physically animates the card completely off-screen (translationX = ±1400f, rotationY = ±42°, alpha -> 0)
 * before triggering the state transition, so every swipe feels decisive and complete.
 */
@Composable
fun FlyOffPageTurnCard(
    book: BookVolume,
    badgeText: String,
    whyRecommendedText: String?,
    showInlineSynopsis: Boolean,
    rightStampLabel: String,
    leftStampLabel: String,
    onCompletedSwipeLeft: () -> Unit,
    onCompletedSwipeRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember(book.id) { Animatable(0f) }

    fun triggerFullFlyOff(toRight: Boolean) {
        coroutineScope.launch {
            val targetX = if (toRight) 1400f else -1400f
            offsetX.animateTo(
                targetValue = targetX,
                animationSpec = tween(durationMillis = 310, easing = FastOutSlowInEasing)
            )
            if (toRight) onCompletedSwipeRight() else onCompletedSwipeLeft()
        }
    }

    val currentX = offsetX.value
    val progress = (kotlin.math.abs(currentX) / 600f).coerceIn(0f, 1f)
    val pageAlpha = (1f - progress * 0.45f).coerceIn(0.35f, 1f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = currentX
                rotationY = (currentX / 24f).coerceIn(-45f, 45f)
                rotationZ = (currentX / 36f).coerceIn(-16f, 16f)
                alpha = pageAlpha
                cameraDistance = 14f * density
            }
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(VellumPageIvory)
            .border(1.5.dp, GildedGold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .pointerInput(book.id) {
                detectDragGestures(
                    onDragEnd = {
                        when {
                            offsetX.value > 150f -> triggerFullFlyOff(toRight = true)
                            offsetX.value < -150f -> triggerFullFlyOff(toRight = false)
                            else -> coroutineScope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                )
                            }
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        coroutineScope.launch {
                            offsetX.snapTo(offsetX.value + amount.x)
                        }
                    }
                )
            }
    ) {
        CornerFiligreeOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header Badge + Dynamic Swipe Stamp
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = EmeraldClothBinding, shape = CircleShape) {
                    Text(
                        badgeText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        color = BrightFoilGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (currentX > 35f) {
                    Surface(
                        color = Color(0xFFDCFCE7),
                        border = BorderStroke(1.5.dp, ForestInkGreen),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            rightStampLabel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = ForestInkGreen
                        )
                    }
                } else if (currentX < -35f) {
                    Surface(
                        color = Color(0xFFFFE4E6),
                        border = BorderStroke(1.5.dp, CrimsonSilkRibbon),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            leftStampLabel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = CrimsonSilkRibbon
                        )
                    }
                }
            }

            // Real Book Cover + Title & Author Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                RealBookCoverArtwork(
                    book = book,
                    modifier = Modifier.width(108.dp).height(162.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        book.title,
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp,
                        color = InkCharcoal
                    )
                    Text(
                        "by ${book.author}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSepiaMuted
                    )
                    Text(
                        "${book.pages} pages • ${book.pacing}",
                        fontSize = 12.sp,
                        color = ForestInkGreen,
                        fontWeight = FontWeight.Bold
                    )
                    if (!book.isOwnedInPlayBooks) {
                        Text(
                            book.storeTag,
                            fontSize = 11.sp,
                            color = GildedGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showInlineSynopsis) {
                HorizontalDivider(color = GildedGold.copy(alpha = 0.35f))
                Text("SYNOPSIS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.1.sp)
                Text(book.synopsis, fontSize = 13.sp, lineHeight = 19.sp, color = InkCharcoal)
            }

            if (!whyRecommendedText.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("WHY RECOMMENDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), letterSpacing = 1.sp)
                        Text(whyRecommendedText, fontSize = 12.sp, lineHeight = 17.sp, color = InkCharcoal)
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Step-1 Taste Calibration Screen:
 * Imports ALL books from Play Books and lets the user swipe right (Loved) / swipe left (Not for me)
 * to assess their taste BEFORE revealing recommendations.
 */
@Composable
fun TasteCalibrationScreen(
    isUnfolded: Boolean,
    totalLibraryCount: Int,
    calibratedCount: Int,
    remainingBooks: List<BookVolume>,
    onSwipeCalibration: (BookVolume, Boolean) -> Unit,
    onMarkYetToRead: (BookVolume) -> Unit,
    onRevealRecommendationsNow: () -> Unit
) {
    val currentBook = remainingBooks.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CandlelitStudyBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(if (isUnfolded) 16.dp else 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(EmeraldClothBinding)
            .border(2.dp, GildedGold.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(VellumPageIvory)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "STEP 1 • ASSESS YOUR PLAY BOOKS TASTE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GildedGold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        "Swipe Right if you loved it • Left if not ($calibratedCount/$totalLibraryCount rated)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkCharcoal
                    )
                }

                Button(
                    onClick = onRevealRecommendationsNow,
                    enabled = calibratedCount >= 1,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldClothBinding,
                        contentColor = BrightFoilGold
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (calibratedCount >= 1) "See Matches ($calibratedCount)" else "Swipe 1+ First",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (totalLibraryCount > 0) calibratedCount.toFloat() / totalLibraryCount else 0f },
                color = GildedGold,
                trackColor = VellumPageShade,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
            )

            if (currentBook == null) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("All $totalLibraryCount Play Books Calibrated!", fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRevealRecommendationsNow,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold)
                    ) {
                        Text("Open Your Personalized Recommendations", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                FlyOffPageTurnCard(
                    book = currentBook,
                    badgeText = "YOUR PLAY BOOKS • ${currentBook.genre}",
                    whyRecommendedText = null,
                    showInlineSynopsis = true,
                    rightStampLabel = "LOVED IT ♥",
                    leftStampLabel = "NOT FOR ME ✕",
                    onCompletedSwipeLeft = { onSwipeCalibration(currentBook, false) },
                    onCompletedSwipeRight = { onSwipeCalibration(currentBook, true) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onSwipeCalibration(currentBook, false) },
                        border = BorderStroke(1.5.dp, CrimsonSilkRibbon),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CrimsonSilkRibbon)
                        Spacer(Modifier.width(4.dp))
                        Text("Not For Me", color = CrimsonSilkRibbon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { onMarkYetToRead(currentBook) },
                        border = BorderStroke(1.dp, InkSepiaMuted),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Yet to Read", color = InkCharcoal, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = { onSwipeCalibration(currentBook, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = BrightFoilGold)
                        Spacer(Modifier.width(4.dp))
                        Text("Loved It", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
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
        drawLine(gold, Offset(pad, pad), Offset(pad + len, pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(pad, pad), Offset(pad, pad + len), strokeWidth = 1.5.dp.toPx())
        drawCircle(gold, radius = 2.5.dp.toPx(), center = Offset(pad + 6.dp.toPx(), pad + 6.dp.toPx()), style = stroke)
        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), strokeWidth = 1.5.dp.toPx())
    }
}

@Composable
fun IlluminatedCoverOnboarding(
    isSyncing: Boolean,
    syncMessage: String,
    onConnectGoogleOAuth: () -> Unit,
    onStartWithStarterLibrary: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1A332A), CandlelitStudyBg)))
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(EmeraldClothBinding, DeepLeatherTrim)))
                .border(2.dp, GildedGold, RoundedCornerShape(26.dp))
                .padding(28.dp)
        ) {
            CornerFiligreeOverlay()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            ) {
                Text(
                    "ILLUMINATED MASTER FOLIO",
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
                    "First, we import your entire Google Play Books library with real covers. Next, you swipe right and left on your own books so PageSwipe learns your exact taste before recommending your next read.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = VellumPageIvory.copy(alpha = 0.85f)
                )

                if (isSyncing) {
                    CircularProgressIndicator(color = BrightFoilGold)
                    if (syncMessage.isNotEmpty()) {
                        Text(syncMessage, color = BrightFoilGold, fontSize = 13.sp)
                    }
                } else {
                    Button(
                        onClick = onConnectGoogleOAuth,
                        colors = ButtonDefaults.buttonColors(containerColor = BrightFoilGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import All My Google Play Books", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    OutlinedButton(
                        onClick = onStartWithStarterLibrary,
                        border = BorderStroke(1.dp, BrightFoilGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Calibrate With Starter Shelf", color = BrightFoilGold, fontWeight = FontWeight.SemiBold)
                    }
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
    remainingSuggestions: Int,
    onAddBook: () -> Unit,
    onRecalibrate: () -> Unit
) {
    Surface(color = VellumPageShade, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("PageSwipe", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = InkCharcoal)
                    Text(
                        when {
                            isTabletopPosture -> "Tabletop Folio • $remainingSuggestions Matches"
                            isUnfolded -> "2:1 Open Book Spread • $remainingSuggestions Matches"
                            else -> "$libraryCount Library Books • $remainingSuggestions Matches"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ForestInkGreen
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 24.dp)) {
                FilledTonalIconButton(
                    onClick = onAddBook,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = GildedGold.copy(alpha = 0.2f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Book", tint = InkCharcoal, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onRecalibrate,
                    border = BorderStroke(1.dp, GildedGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Swipe Taste", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkCharcoal)
                }
            }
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
    val topMatch = matches.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isUnfolded) 20.dp else 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Scope Switcher + Multi-axis Filter Strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = scope == DiscoveryScope.OUTSIDE_STOREFRONT,
                onClick = { onChooseScope(DiscoveryScope.OUTSIDE_STOREFRONT) },
                label = { Text("New Suggestions", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = scope == DiscoveryScope.INSIDE_PLAY_BOOKS,
                onClick = { onChooseScope(DiscoveryScope.INSIDE_PLAY_BOOKS) },
                label = { Text("Unread in Play Books", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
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
                    Text("Reset Deck & Filters", fontWeight = FontWeight.Bold)
                }
            }
            return
        }

        if (isUnfolded && !isTabletopPosture) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(2f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    FlyOffPageTurnCard(
                        book = topMatch.book,
                        badgeText = "${topMatch.book.genre} • ${topMatch.matchPercent}% Match",
                        whyRecommendedText = null,
                        showInlineSynopsis = false,
                        rightStampLabel = "BOOKMARKED ♥",
                        leftStampLabel = "NEXT PAGE ✕",
                        onCompletedSwipeLeft = { onTurnDecision(topMatch, false) },
                        onCompletedSwipeRight = { onTurnDecision(topMatch, true) },
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 10.dp)
                    )
                    PageTurnActionBar(
                        canUndo = canUndo,
                        onUndo = onUndo,
                        onPass = { onTurnDecision(topMatch, false) },
                        onSave = { onTurnDecision(topMatch, true) }
                    )
                }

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
                            Text("${topMatch.matchPercent}% Shelf Taste Match", fontWeight = FontWeight.Bold, color = Color(0xFF92400E), fontSize = 13.sp)
                            Text(topMatch.dynamicReason, fontSize = 13.sp, lineHeight = 19.sp, color = InkCharcoal)
                            Text("Anchored on: ${topMatch.anchorBooks}", fontSize = 11.sp, color = ForestInkGreen, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Back-Cover Synopsis", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkCharcoal)
                    Text(topMatch.book.synopsis, fontSize = 13.sp, lineHeight = 20.sp, color = InkSepiaMuted)
                }
            }
        } else {
            FlyOffPageTurnCard(
                book = topMatch.book,
                badgeText = "${topMatch.book.genre} • ${topMatch.matchPercent}% Match",
                whyRecommendedText = topMatch.dynamicReason,
                showInlineSynopsis = true,
                rightStampLabel = "BOOKMARKED ♥",
                leftStampLabel = "NEXT PAGE ✕",
                onCompletedSwipeLeft = { onTurnDecision(topMatch, false) },
                onCompletedSwipeRight = { onTurnDecision(topMatch, true) },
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
            Text("Pass", color = CrimsonSilkRibbon, fontWeight = FontWeight.Bold)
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
fun IlluminatedShelvesSpread(
    isUnfolded: Boolean,
    books: List<BookVolume>,
    syncNote: String,
    onReSyncGoogleBooks: () -> Unit,
    onSelectBookForVibe: (BookVolume) -> Unit
) {
    val categorized = remember(books) { books.groupBy { it.genre } }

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
                    Text("YOUR PLAY BOOKS SHELVES (${books.size} VOLUMES)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GildedGold, letterSpacing = 1.2.sp)
                    if (syncNote.isNotEmpty()) {
                        Text(syncNote, fontSize = 12.sp, color = ForestInkGreen, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Tap any book cover below to adjust its rating or mark it Yet to Read.",
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        color = InkCharcoal
                    )
                    OutlinedButton(
                        onClick = onReSyncGoogleBooks,
                        border = BorderStroke(1.dp, GildedGold)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp), tint = InkCharcoal)
                        Spacer(Modifier.width(6.dp))
                        Text("Re-Sync All Play Books Shelves", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkCharcoal)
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
                            Column(
                                modifier = Modifier
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VellumPageShade)
                                    .border(1.dp, GildedGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .clickable { onSelectBookForVibe(book) }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RealBookCoverArtwork(
                                    book = book,
                                    modifier = Modifier.fillMaxWidth().height(165.dp)
                                )
                                Text(
                                    book.title,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = InkCharcoal
                                )
                                Surface(
                                    color = Color(0xFFFEF3C7),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        book.vibe.badge,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GildedGold.copy(alpha = 0.35f), thickness = 1.5.dp)
                }
            }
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(book.title, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("by ${book.author} • ${book.genre}", fontSize = 13.sp, color = InkSepiaMuted)

            listOf(
                ShelfVibe.LOVED to "🔥",
                ShelfVibe.GOOD to "☕",
                ShelfVibe.TOO_SLOW to "🐢",
                ShelfVibe.YET_TO_READ to "🔖"
            ).forEach { (vibe, emoji) ->
                Surface(
                    onClick = { onSelectVibe(vibe) },
                    color = if (book.vibe == vibe) GildedGold.copy(alpha = 0.22f) else VellumPageShade,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GildedGold.copy(alpha = 0.35f)),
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
            Text("Swipe right on recommendations to save them here permanently.", fontSize = 13.sp, color = InkSepiaMuted)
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
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Checkbox(checked = book.completed, onCheckedChange = { onToggleComplete(book.id) })
                    RealBookCoverArtwork(book = book, modifier = Modifier.width(56.dp).height(84.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            book.title,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = InkCharcoal,
                            textDecoration = if (book.completed) TextDecoration.LineThrough else null
                        )
                        Text("${book.author} • ${book.pages}p", fontSize = 12.sp, color = InkSepiaMuted)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onOpenInPlayBooks(book) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldClothBinding, contentColor = BrightFoilGold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                if (book.isOwnedInPlayBooks) "Open in Play Books" else "Get on Google Play Books",
                                fontSize = 11.sp,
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
