package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.AudioPlaybackState
import com.example.data.local.SeedState
import com.example.data.remote.ReciterCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareVerseDialog
import com.example.ui.screens.ShareVersePayload
import com.example.ui.screens.VoiceQuranScreen
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorQuranTheme
import com.example.ui.viewmodel.NoorViewModel
import com.example.widget.DailyVerseWidgetProvider
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ReaderRoute
@Serializable data object VoiceRoute
@Serializable data object SearchRoute
@Serializable data object LibraryRoute
@Serializable data object PlansRoute
@Serializable data object SettingsRoute

private data class NavTabItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    private var deepLinkVerse by mutableStateOf<Pair<Int, Int>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractDeepLink(intent)

        val app = application as NoorQuranApplication
        setContent {
            val viewModel: NoorViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { NoorViewModel(app, app.container) }
                }
            )
            NoorQuranAppRoot(
                viewModel = viewModel,
                deepLinkVerse = deepLinkVerse,
                onDeepLinkConsumed = { deepLinkVerse = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        val surah = intent?.getIntExtra(DailyVerseWidgetProvider.EXTRA_SURAH, 0) ?: 0
        val ayah = intent?.getIntExtra(DailyVerseWidgetProvider.EXTRA_AYAH, 0) ?: 0
        if (surah in 1..114 && ayah > 0) {
            deepLinkVerse = surah to ayah
        }
    }
}

@Composable
private fun NoorQuranAppRoot(
    viewModel: NoorViewModel,
    deepLinkVerse: Pair<Int, Int>?,
    onDeepLinkConsumed: () -> Unit
) {
    val seedState by viewModel.seedState.collectAsStateWithLifecycle()
    val initialStateReady by viewModel.initialStateReady.collectAsStateWithLifecycle()
    val initialStartOnReader by viewModel.initialStartOnReader.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val strings = remember(preferences.uiLanguage) { stringsForLanguage(preferences.uiLanguage) }
    val layoutDirection = if (preferences.uiLanguage == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    NoorQuranTheme(
        themeMode = preferences.themeMode,
        accentPalette = preferences.accentPalette
    ) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDirection
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (val state = seedState) {
                    is SeedState.Loading -> OfflineSeedingScreen(state)
                    is SeedState.Error -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                    SeedState.Ready -> {
                        if (!initialStateReady) {
                            OfflineSeedingScreen(SeedState.Loading(0.95f, ""))
                        } else {
                            NoorMainShell(
                                viewModel = viewModel,
                                startOnReader = initialStartOnReader,
                                deepLinkVerse = deepLinkVerse,
                                onDeepLinkConsumed = onDeepLinkConsumed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineSeedingScreen(state: SeedState.Loading) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = strings.appTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Text(strings.appTitle, style = MaterialTheme.typography.displaySmall)
            Text(
                text = state.status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier
                    .width(220.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun NoorMainShell(
    viewModel: NoorViewModel,
    startOnReader: Boolean,
    deepLinkVerse: Pair<Int, Int>?,
    onDeepLinkConsumed: () -> Unit
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val surahs by viewModel.allSurahs.collectAsStateWithLifecycle()
    val dailyVerse by viewModel.dailyVerse.collectAsStateWithLifecycle()
    val bismillahText by viewModel.bismillahText.collectAsStateWithLifecycle()
    val readerTarget by viewModel.readerTarget.collectAsStateWithLifecycle()
    val currentSurahAyahs by viewModel.currentSurahAyahs.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val readingPlans by viewModel.readingPlans.collectAsStateWithLifecycle()
    val readingStats by viewModel.readingStats.collectAsStateWithLifecycle()
    val translationEditions by viewModel.translationEditions.collectAsStateWithLifecycle()
    val downloadingEditions by viewModel.downloadingEditions.collectAsStateWithLifecycle()
    val audioDownloads by viewModel.audioDownloads.collectAsStateWithLifecycle()
    val activeAudioDownloads by viewModel.activeAudioDownloads.collectAsStateWithLifecycle()
    val activePackDownload by viewModel.activePackDownload.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var pendingNavigatorTab by remember { mutableStateOf<Int?>(null) }
    var prefillJournalVerse by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var sharePayload by remember { mutableStateOf<ShareVersePayload?>(null) }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openReaderAt(surah: Int, ayah: Int) {
        viewModel.openSurahAyah(surah, ayah)
        navigateTopLevel(ReaderRoute)
    }

    LaunchedEffect(deepLinkVerse) {
        if (deepLinkVerse != null) {
            openReaderAt(deepLinkVerse.first, deepLinkVerse.second)
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val err = playbackState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.audioController.clearError()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val tabs = listOf(
        NavTabItem(HomeRoute, strings.tabHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        NavTabItem(ReaderRoute, strings.tabRead, Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_reader"),
        NavTabItem(VoiceRoute, strings.tabVoice, Icons.Rounded.Headphones, Icons.Outlined.Headphones, "nav_voice"),
        NavTabItem(SearchRoute, strings.tabSearch, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
        NavTabItem(LibraryRoute, strings.tabLibrary, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_library"),
        NavTabItem(PlansRoute, strings.tabPlans, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_plans"),
        NavTabItem(SettingsRoute, strings.tabSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = playbackState.currentSurahNumber > 0,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it }
                    ) {
                        MiniAudioPlayerBar(
                            state = playbackState,
                            onOpenVerse = {
                                openReaderAt(playbackState.currentSurahNumber, playbackState.currentAyahNumber)
                            },
                            onPrevious = { viewModel.audioController.previousAyah() },
                            onTogglePlay = { viewModel.audioController.togglePlayPause() },
                            onNext = { viewModel.audioController.nextAyah() },
                            onClose = { viewModel.audioController.stopPlayback() }
                        )
                    }

                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                val initialDestination: Any = remember(startOnReader) {
                    if (startOnReader) ReaderRoute else HomeRoute
                }
                NavHost(
                    navController = navController,
                    startDestination = initialDestination,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            preferences = preferences,
                            surahs = surahs,
                            dailyVerse = dailyVerse,
                            playbackState = playbackState,
                            readingStats = readingStats,
                            onContinueReading = {
                                viewModel.openResumeReading()
                                navigateTopLevel(ReaderRoute)
                            },
                            onOpenLastBrowsed = {
                                viewModel.openLastBrowsed()
                                navigateTopLevel(ReaderRoute)
                            },
                            onOpenSurah = { s, a -> openReaderAt(s, a) },
                            onOpenNavigator = { tabIdx ->
                                pendingNavigatorTab = tabIdx
                                navigateTopLevel(ReaderRoute)
                            },
                            onJumpReference = { ref ->
                                viewModel.jumpToReferenceString(ref) { navigateTopLevel(ReaderRoute) }
                            },
                            onPlayDailyVerse = { viewModel.playDailyVerse() },
                            onTogglePause = { viewModel.audioController.togglePlayPause() },
                            onShareVerse = { sharePayload = it },
                            onOpenPlans = { navigateTopLevel(PlansRoute) }
                        )
                    }

                    composable<ReaderRoute> {
                        val mushafRefreshKey = remember(
                            bookmarks.size,
                            notes.size,
                            translationEditions,
                            preferences.showTranslation
                        ) {
                            bookmarks.hashCode() * 31 + notes.hashCode() * 17 + translationEditions.hashCode()
                        }
                        ReaderScreen(
                            target = readerTarget,
                            bismillahText = bismillahText,
                            surahs = surahs,
                            ayahItems = currentSurahAyahs,
                            preferences = preferences,
                            collections = collections,
                            playbackState = playbackState,
                            audioDownloads = audioDownloads,
                            activeAudioDownloads = activeAudioDownloads,
                            activePackDownload = activePackDownload,
                            mushafRefreshKey = mushafRefreshKey,
                            loadMushafPageItems = { page -> viewModel.loadMushafPageItems(page) },
                            resolvePageForGlobalAyah = { global -> viewModel.getPageForGlobalAyah(global) },
                            isSurahBundledOffline = { r, s, c -> viewModel.isSurahBundledOffline(r, s, c) },
                            bundledAyahCount = { r -> viewModel.bundledAyahCount(r) },
                            openNavigatorTabRequest = pendingNavigatorTab,
                            onNavigatorHandled = { pendingNavigatorTab = null },
                            onSelectSurah = { s, a -> viewModel.openSurahAyah(s, a) },
                            onSelectJuz = { viewModel.openJuz(it) },
                            onSelectHizb = { viewModel.openHizb(it) },
                            onSelectPage = { viewModel.openPage(it) },
                            onJumpReference = { viewModel.jumpToReferenceString(it) },
                            onPositionChanged = { s, a, p -> viewModel.updateLastReadPosition(s, a, p) },
                            onSaveReadingRibbon = { s, a, p ->
                                val pageStr = if (strings.isArabic) com.example.data.local.ArabicNormalizer.toArabicDigits(p) else p.toString()
                                viewModel.saveReadingRibbon(s, a, p, "${strings.ribbonSavedToast} $pageStr")
                            },
                            onClearReadingRibbon = {
                                viewModel.clearReadingRibbon(strings.ribbonRemovedToast)
                            },
                            onJumpToSavedRibbon = {
                                viewModel.openResumeReading()
                            },
                            onSetReadingMode = { viewModel.setReadingMode(it) },
                            onToggleTranslation = { viewModel.toggleShowTranslation() },
                            onPlayFromVerse = { s, a, rs, re -> viewModel.playFromVerse(s, a, rs, re) },
                            onTogglePause = { viewModel.audioController.togglePlayPause() },
                            onSelectReciter = { viewModel.selectReciter(it) },
                            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                            onSetRepeatCount = { viewModel.setRepeatAyahCount(it) },
                            onSetSleepTimer = { viewModel.setSleepTimer(it) },
                            onDownloadSurahAudio = { viewModel.downloadSurahAudio(it) },
                            onDownloadJuzAmmaPack = { viewModel.downloadJuzAmmaPack() },
                            onDownloadFullQuranPack = { viewModel.downloadFullQuranPack() },
                            onCancelPackDownload = { viewModel.cancelPackDownload() },
                            onDeleteSurahAudio = { recId, s -> viewModel.deleteSurahAudio(recId, s) },
                            onToggleBookmark = { item, col -> viewModel.toggleBookmark(item.ayah, col) },
                            onSaveNote = { item, text -> viewModel.saveVerseNote(item.ayah, text) },
                            onReflectInJournal = { s, a ->
                                prefillJournalVerse = s to a
                                navigateTopLevel(LibraryRoute)
                            },
                            onShareVerse = { sharePayload = it },
                            onLogSurahRead = { count -> viewModel.logReadingSession(pages = 2, verses = count, minutes = 10) },
                            onSetThemeMode = { viewModel.setThemeMode(it) },
                            onSetArabicFont = { viewModel.setArabicFont(it) },
                            onSetArabicSize = { viewModel.setArabicFontSize(it) },
                            onSetTranslationSize = { viewModel.setTranslationFontSize(it) },
                            onShowToast = { viewModel.showMessage(it) }
                        )
                    }

                    composable<VoiceRoute> {
                        VoiceQuranScreen(
                            surahs = surahs,
                            preferences = preferences,
                            playbackState = playbackState,
                            audioDownloads = audioDownloads,
                            activeAudioDownloads = activeAudioDownloads,
                            activePackDownload = activePackDownload,
                            isSurahBundledOffline = { r, s, c -> viewModel.isSurahBundledOffline(r, s, c) },
                            bundledAyahCount = { r -> viewModel.bundledAyahCount(r) },
                            onSelectReciter = { viewModel.selectReciter(it) },
                            onPlaySurah = { reciterId, surahNum -> viewModel.playSurahWithReciter(reciterId, surahNum) },
                            onTogglePause = { viewModel.audioController.togglePlayPause() },
                            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                            onSetSleepTimer = { viewModel.setSleepTimer(it) },
                            onDownloadSurah = { reciterId, surahNum -> viewModel.downloadSurahAudioForReciter(reciterId, surahNum) },
                            onDeleteSurah = { reciterId, surahNum -> viewModel.deleteSurahAudio(reciterId, surahNum) },
                            onDownloadJuzAmmaPack = { reciterId -> viewModel.downloadJuzAmmaPack(reciterId) },
                            onCancelPackDownload = { viewModel.cancelPackDownload() },
                            onOpenInMushaf = { s, a -> openReaderAt(s, a) }
                        )
                    }

                    composable<SearchRoute> {
                        SearchScreen(
                            searchState = searchState,
                            preferences = preferences,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onFilterChange = { viewModel.updateSearchFilter(it) },
                            onOpenVerse = { s, a -> openReaderAt(s, a) }
                        )
                    }

                    composable<LibraryRoute> {
                        LibraryScreen(
                            surahs = surahs,
                            collections = collections,
                            bookmarks = bookmarks,
                            notes = notes,
                            journalEntries = journalEntries,
                            prefillJournalVerse = prefillJournalVerse,
                            onPrefillHandled = { prefillJournalVerse = null },
                            onOpenVerse = { s, a -> openReaderAt(s, a) },
                            onCreateCollection = { name, color -> viewModel.createCollection(name, color) },
                            onDeleteCollection = { viewModel.deleteCollection(it) },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onDeleteNote = { viewModel.deleteVerseNote(it) },
                            onSaveJournalEntry = { id, t, b, m, s, a ->
                                viewModel.saveJournalEntry(id, t, b, m, s, a)
                            },
                            onDeleteJournalEntry = { viewModel.deleteJournalEntry(it) }
                        )
                    }

                    composable<PlansRoute> {
                        PlansScreen(
                            preferences = preferences,
                            plans = readingPlans,
                            stats = readingStats,
                            journalCount = journalEntries.size,
                            onStartBuiltInPlan = { viewModel.startBuiltInPlan(it) },
                            onCreateCustomPlan = { title, type, daily, total ->
                                viewModel.createCustomPlan(title, type, daily, total)
                            },
                            onActivatePlan = { viewModel.activatePlan(it) },
                            onDeletePlan = { viewModel.deletePlan(it) },
                            onLogReadingSession = { p, v, m -> viewModel.logReadingSession(p, v, m) },
                            onUpdateReminder = { en, h, m -> viewModel.updateDailyReminder(en, h, m) },
                            onShowToast = { viewModel.showMessage(it) }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            translationEditions = translationEditions,
                            downloadingEditions = downloadingEditions,
                            audioDownloads = audioDownloads,
                            activePackDownload = activePackDownload,
                            bundledAyahCount = { r -> viewModel.bundledAyahCount(r) },
                            currentUser = currentUser,
                            cloudSyncState = cloudSyncState,
                            onSetReadingMode = { viewModel.setReadingMode(it) },
                            onSetOpenDirectToLastRead = { viewModel.setOpenDirectToLastRead(it) },
                            onSetThemeMode = { viewModel.setThemeMode(it) },
                            onSetAccentPalette = { viewModel.setAccentPalette(it) },
                            onSetArabicFont = { viewModel.setArabicFont(it) },
                            onSetArabicSize = { viewModel.setArabicFontSize(it) },
                            onSetTranslationSize = { viewModel.setTranslationFontSize(it) },
                            onSetUiLanguage = { viewModel.setUiLanguage(it) },
                            onSelectReciter = { viewModel.selectReciter(it) },
                            onDownloadJuzAmmaPack = { viewModel.downloadJuzAmmaPack(it) },
                            onDownloadFullQuranPack = { viewModel.downloadFullQuranPack(it) },
                            onCancelPackDownload = { viewModel.cancelPackDownload() },
                            onToggleTranslationEdition = { id, en -> viewModel.toggleTranslationEdition(id, en) },
                            onDownloadTranslationEdition = { viewModel.downloadTranslationEdition(it) },
                            onDeleteTranslationEdition = { viewModel.deleteTranslationEdition(it) },
                            onBackupToCloud = { viewModel.backupToCloud() },
                            onRestoreFromCloud = { viewModel.restoreFromCloud() },
                            onShowToast = { viewModel.showMessage(it) }
                        )
                    }
                }
            }
        }
    }

    val share = sharePayload
    if (share != null) {
        ShareVerseDialog(
            payload = share,
            onDismiss = { sharePayload = null }
        )
    }
}

@Composable
private fun MiniAudioPlayerBar(
    state: AudioPlaybackState,
    onOpenVerse: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val reciter = remember(state.reciterId) { ReciterCatalog.byId(state.reciterId) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenVerse() }
            .testTag("mini_audio_player"),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.5f)),
        tonalElevation = 4.dp,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.currentSurahName} • ${state.currentSurahNumber}:${state.currentAyahNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (strings.isArabic) reciter.nameArabic else reciter.nameEnglish} • ${state.playbackSpeed}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous verse")
            }
            IconButton(onClick = onTogglePlay) {
                if (state.isBuffering) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next verse")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close audio player")
            }
        }
    }
}
