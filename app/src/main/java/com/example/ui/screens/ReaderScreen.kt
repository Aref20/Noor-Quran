package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.audio.PackDownloadProgress
import com.example.audio.SleepTimerOption
import com.example.audio.SurahDownloadProgress
import com.example.data.local.AppThemeMode
import com.example.data.local.ArabicNormalizer
import com.example.data.local.AudioDownloadEntity
import com.example.data.local.AyahDisplayItem
import com.example.data.local.BookmarkCollectionEntity
import com.example.data.local.QuranArabicFont
import com.example.data.local.ReadingMode
import com.example.data.local.SurahEntity
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.formatAyahMarker
import com.example.ui.theme.formatQuranText
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.ReaderTarget
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun ReaderScreen(
    target: ReaderTarget,
    bismillahText: String,
    surahs: List<SurahEntity>,
    ayahItems: List<AyahDisplayItem>,
    preferences: UserPreferences,
    collections: List<BookmarkCollectionEntity>,
    playbackState: AudioPlaybackState,
    audioDownloads: List<AudioDownloadEntity>,
    activeAudioDownloads: Map<String, SurahDownloadProgress>,
    activePackDownload: PackDownloadProgress?,
    mushafRefreshKey: Int,
    loadMushafPageItems: suspend (Int) -> List<AyahDisplayItem>,
    resolvePageForGlobalAyah: suspend (Int) -> Int?,
    isSurahBundledOffline: (String, Int, Int) -> Boolean,
    bundledAyahCount: (String) -> Int,
    openNavigatorTabRequest: Int?,
    onNavigatorHandled: () -> Unit,
    onSelectSurah: (Int, Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onSelectHizb: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onJumpReference: (String) -> Boolean,
    onPositionChanged: (Int, Int, Int) -> Unit,
    onSaveReadingRibbon: (surah: Int, ayah: Int, page: Int) -> Unit,
    onClearReadingRibbon: () -> Unit,
    onJumpToSavedRibbon: () -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onToggleTranslation: () -> Unit,
    onPlayFromVerse: (Int, Int, Int?, Int?) -> Unit,
    onTogglePause: () -> Unit,
    onSelectReciter: (String) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetRepeatCount: (Int) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onDownloadSurahAudio: (Int) -> Unit,
    onDownloadJuzAmmaPack: () -> Unit,
    onDownloadFullQuranPack: () -> Unit,
    onCancelPackDownload: () -> Unit,
    onDeleteSurahAudio: (String, Int) -> Unit,
    onToggleBookmark: (AyahDisplayItem, String) -> Unit,
    onSaveNote: (AyahDisplayItem, String) -> Unit,
    onReflectInJournal: (Int, Int) -> Unit,
    onShareVerse: (ShareVersePayload) -> Unit,
    onLogSurahRead: (Int) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetArabicFont: (QuranArabicFont) -> Unit,
    onSetArabicSize: (Int) -> Unit,
    onSetTranslationSize: (Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    val currentSurah = remember(surahs, target.surahNumber) {
        surahs.firstOrNull { it.number == target.surahNumber }
    }
    var showNavigatorTab by remember { mutableStateOf<Int?>(null) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showReadabilitySheet by remember { mutableStateOf(false) }
    var activeVerseForSheet by remember { mutableStateOf<AyahDisplayItem?>(null) }

    LaunchedEffect(openNavigatorTabRequest) {
        if (openNavigatorTabRequest != null) {
            showNavigatorTab = openNavigatorTabRequest
            onNavigatorHandled()
        }
    }

    // Scroll to target Ayah whenever Surah/Ayah navigation happens
    LaunchedEffect(target.requestToken, ayahItems.size) {
        if (ayahItems.isNotEmpty() && target.scrollToAyah > 1) {
            val idx = ayahItems.indexOfFirst { it.ayah.ayahNumber == target.scrollToAyah }
            if (idx >= 0) {
                listState.scrollToItem(idx + 1) // +1 for Surah header item
            }
        } else if (ayahItems.isNotEmpty() && target.scrollToAyah == 1) {
            listState.scrollToItem(0)
        }
    }

    // Auto-scroll smoothly along with active audio recitation
    LaunchedEffect(playbackState.currentSurahNumber, playbackState.currentAyahNumber) {
        if (playbackState.currentSurahNumber == target.surahNumber && playbackState.currentAyahNumber > 0) {
            val idx = ayahItems.indexOfFirst { it.ayah.ayahNumber == playbackState.currentAyahNumber }
            if (idx >= 0) {
                listState.animateScrollToItem(idx + 1)
            }
        }
    }

    // Track visible position in Verse-by-Verse mode ONLY (never overwrite while in Mushaf Page mode!)
    var visibleCardPage by remember(target.pageNumber) { mutableStateOf(target.pageNumber) }
    var visibleCardAyah by remember(target.scrollToAyah) { mutableStateOf(target.scrollToAyah) }
    LaunchedEffect(listState, ayahItems, preferences.readingMode) {
        if (preferences.readingMode != ReadingMode.VERSE_CARDS) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { firstIdx ->
                val ayahIdx = (firstIdx - 1).coerceAtLeast(0)
                val visibleItem = ayahItems.getOrNull(ayahIdx)
                if (visibleItem != null) {
                    visibleCardPage = visibleItem.ayah.page
                    visibleCardAyah = visibleItem.ayah.ayahNumber
                    onPositionChanged(
                        visibleItem.ayah.surahNumber,
                        visibleItem.ayah.ayahNumber,
                        visibleItem.ayah.page
                    )
                }
            }
    }

    val currentDownloadKey = "${preferences.selectedReciterId}:${target.surahNumber}"
    val downloadProgress = activeAudioDownloads[currentDownloadKey]
    val isCurrentSurahBundled = remember(preferences.selectedReciterId, currentSurah) {
        currentSurah != null && isSurahBundledOffline(
            preferences.selectedReciterId,
            currentSurah.number,
            currentSurah.ayahCount
        )
    }
    val isCurrentSurahDownloaded = remember(audioDownloads, preferences.selectedReciterId, target.surahNumber, isCurrentSurahBundled) {
        isCurrentSurahBundled || audioDownloads.any {
            it.reciterId == preferences.selectedReciterId &&
                it.surahNumber == target.surahNumber &&
                it.completed
        }
    }
    var visibleMushafPage by remember(target.pageNumber) { mutableStateOf(target.pageNumber) }
    var visibleMushafSurah by remember(target.surahNumber) { mutableStateOf(target.surahNumber) }
    var visibleMushafAyah by remember(target.scrollToAyah) { mutableStateOf(target.scrollToAyah) }
    val activePage = if (preferences.readingMode == ReadingMode.MUSHAF_PAGE) {
        visibleMushafPage
    } else {
        visibleCardPage
    }
    val activeSurahNum = if (preferences.readingMode == ReadingMode.MUSHAF_PAGE) {
        visibleMushafSurah
    } else {
        target.surahNumber
    }
    val activeAyahNum = if (preferences.readingMode == ReadingMode.MUSHAF_PAGE) {
        visibleMushafAyah
    } else {
        visibleCardAyah
    }
    val isOnSavedRibbonPage = preferences.hasSavedRibbon && preferences.savedBookmarkPage == activePage
    val savedRibbonSurah = remember(surahs, preferences.savedBookmarkSurah) {
        surahs.firstOrNull { it.number == preferences.savedBookmarkSurah }
    }
    val headerSurah = remember(surahs, activeSurahNum) {
        surahs.firstOrNull { it.number == activeSurahNum }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Calm Reader Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showNavigatorTab = 0 }
                        .testTag("reader_surah_picker"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerSurah?.let {
                                    val name = if (strings.isArabic) it.nameArabic else it.nameEnglish
                                    "${it.number}. $name"
                                } ?: "${strings.surahs} ${target.surahNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val firstAyah = ayahItems.firstOrNull()?.ayah
                            Text(
                                text = "${strings.juz} ${firstAyah?.juz ?: headerSurah?.startJuz ?: 1} • ${strings.page} $activePage",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = strings.quickNavigate)
                    }
                }

                Spacer(Modifier.width(4.dp))

                // One-Tap Save / Pin Reading Ribbon Button
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isOnSavedRibbonPage) {
                            onClearReadingRibbon()
                        } else {
                            onSaveReadingRibbon(activeSurahNum, activeAyahNum, activePage)
                        }
                    },
                    modifier = Modifier.testTag("reader_save_ribbon_button")
                ) {
                    Icon(
                        imageVector = if (isOnSavedRibbonPage) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = if (isOnSavedRibbonPage) strings.savedHereLabel else strings.saveReadingPage,
                        tint = if (isOnSavedRibbonPage) noorColors.goldAccent else MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onToggleTranslation,
                    modifier = Modifier.testTag("reader_toggle_translation")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = if (preferences.showTranslation) strings.translationOn else strings.translationOff,
                        tint = if (preferences.showTranslation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { showAudioSheet = true },
                    modifier = Modifier.testTag("reader_audio_controls_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = strings.audioControls,
                        tint = if (playbackState.isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { showReadabilitySheet = true },
                    modifier = Modifier.testTag("reader_readability_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = strings.readabilityTitle
                    )
                }
            }
        }

        // Multiple Reading Modes Switcher (Full Page Mushaf / Verse-by-Verse / Continuous Flow)
        ReadingModeSwitcherBar(
            selectedMode = preferences.readingMode,
            onSelectMode = { newMode ->
                if (preferences.readingMode == ReadingMode.MUSHAF_PAGE && newMode != ReadingMode.MUSHAF_PAGE) {
                    onSelectSurah(visibleMushafSurah, visibleMushafAyah)
                } else if (preferences.readingMode != ReadingMode.MUSHAF_PAGE && newMode == ReadingMode.MUSHAF_PAGE) {
                    onSelectPage(visibleCardPage)
                }
                onSetReadingMode(newMode)
            }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when (preferences.readingMode) {
            ReadingMode.MUSHAF_PAGE -> {
                FullPageMushafPager(
                    initialPage = target.pageNumber,
                    requestToken = target.requestToken,
                    bismillahText = bismillahText,
                    surahs = surahs,
                    preferences = preferences,
                    playbackState = playbackState,
                    refreshKey = mushafRefreshKey,
                    loadPageItems = loadMushafPageItems,
                    resolvePageForGlobalAyah = resolvePageForGlobalAyah,
                    onPageChanged = { page, s, a ->
                        visibleMushafPage = page
                        visibleMushafSurah = s
                        visibleMushafAyah = a
                        onPositionChanged(s, a, page)
                    },
                    onPlayFromVerse = { s, a -> onPlayFromVerse(s, a, null, null) },
                    onTogglePause = onTogglePause,
                    onToggleBookmark = onToggleBookmark,
                    onOpenVerseSheet = { activeVerseForSheet = it },
                    onLogPageRead = {
                        onLogSurahRead(15)
                        onShowToast(strings.loggedReadingToast)
                    }
                )
            }

            ReadingMode.CONTINUOUS_FLOW -> {
                ContinuousFlowSurahView(
                    surah = currentSurah,
                    bismillahText = bismillahText,
                    ayahItems = ayahItems,
                    preferences = preferences,
                    playbackState = playbackState,
                    onSelectSurah = onSelectSurah,
                    onPlayFromVerse = { s, a -> onPlayFromVerse(s, a, null, null) },
                    onTogglePause = onTogglePause,
                    onToggleBookmark = onToggleBookmark,
                    onOpenVerseSheet = { activeVerseForSheet = it },
                    onLogSurahRead = {
                        onLogSurahRead(currentSurah?.ayahCount ?: 15)
                        onShowToast(strings.loggedReadingToast)
                    }
                )
            }

            ReadingMode.VERSE_CARDS -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Illuminated Surah Header Plaque
                item(key = "surah_header_${target.surahNumber}") {
                    if (currentSurah != null) {
                        SurahHeaderPlaque(
                            surah = currentSurah,
                            bismillahText = bismillahText,
                            arabicFont = preferences.arabicFont,
                            isPlayingThisSurah = playbackState.isPlaying && playbackState.currentSurahNumber == currentSurah.number,
                            isDownloaded = isCurrentSurahDownloaded,
                            downloadProgress = downloadProgress,
                            onPlaySurah = {
                                if (playbackState.isPlaying && playbackState.currentSurahNumber == currentSurah.number) {
                                    onTogglePause()
                                } else {
                                    onPlayFromVerse(currentSurah.number, 1, null, null)
                                }
                            },
                            onDownloadSurah = { onDownloadSurahAudio(currentSurah.number) },
                            onLogRead = {
                                onLogSurahRead(currentSurah.ayahCount)
                                onShowToast(strings.loggedReadingToast)
                            }
                        )
                    }
                }

                // Verses List
                items(ayahItems, key = { it.ayah.globalNumber }) { item ->
                    val isBeingRecited = playbackState.currentGlobalNumber == item.ayah.globalNumber &&
                        (playbackState.isPlaying || playbackState.isBuffering)

                    val cardColor by animateColorAsState(
                        targetValue = if (isBeingRecited) noorColors.activeVerseBg else MaterialTheme.colorScheme.surface,
                        label = "verse_highlight"
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ayah_card_${item.ayah.surahNumber}_${item.ayah.ayahNumber}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        border = BorderStroke(
                            width = if (isBeingRecited) 1.5.dp else 1.dp,
                            color = if (isBeingRecited) MaterialTheme.colorScheme.primary else noorColors.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                            // Top Verse Utility Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "${item.ayah.surahNumber}:${item.ayah.ayahNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${strings.juz} ${item.ayah.juz} • p.${item.ayah.page}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (isBeingRecited) onTogglePause()
                                            else onPlayFromVerse(item.ayah.surahNumber, item.ayah.ayahNumber, null, null)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isBeingRecited) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = strings.playFromHere,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleBookmark(item, "col_favorites") }
                                    ) {
                                        Icon(
                                            imageVector = if (item.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (item.bookmarked) strings.bookmarked else strings.bookmark,
                                            tint = if (item.bookmarked) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { activeVerseForSheet = item }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreHoriz,
                                            contentDescription = strings.share,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Verified Uthmani Arabic Script (strictly RTL)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "${preferences.arabicFont.formatQuranText(item.ayah.arabicUthmani)} ${preferences.arabicFont.formatAyahMarker(item.ayah.ayahNumber)}",
                                    fontFamily = preferences.arabicFont.toFontFamily(),
                                    fontSize = preferences.arabicFontSizeSp.sp,
                                    lineHeight = (preferences.arabicFontSizeSp * 1.9f).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Toggleable Translations
                            if (preferences.showTranslation && item.translations.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    item.translations.forEach { (editionName, text) ->
                                        val isRtlTranslation = text.any { it in '\u0600'..'\u06FF' }
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (isRtlTranslation) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = text,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontSize = preferences.translationFontSizeSp.sp,
                                                        lineHeight = (preferences.translationFontSizeSp * 1.55f).sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Start,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                if (item.translations.size > 1) {
                                                    Text(
                                                        text = "— $editionName",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Personal Note Preview Pill
                            if (!item.noteContent.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { activeVerseForSheet = item },
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.EditNote,
                                            contentDescription = null,
                                            tint = noorColors.goldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item.noteContent,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Next / Previous Surah Footer Navigation
                item(key = "surah_footer_${target.surahNumber}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 84.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (target.surahNumber > 1) {
                            OutlinedButton(onClick = { onSelectSurah(target.surahNumber - 1, 1) }) {
                                Text("← Surah ${target.surahNumber - 1}")
                            }
                        } else Spacer(Modifier.width(8.dp))

                        if (target.surahNumber < 114) {
                            Button(onClick = { onSelectSurah(target.surahNumber + 1, 1) }) {
                                Text("Surah ${target.surahNumber + 1} →")
                            }
                        }
                    }
                }
            }
        }
        }
        }

        // Thumb-Zone Return-to-Saved-Page / Move-Ribbon-Here Bar (visible whenever browsing away from pinned ribbon)
        AnimatedVisibility(
            visible = preferences.hasSavedRibbon && preferences.savedBookmarkPage != activePage,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("return_to_saved_ribbon_bar"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.55f)),
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onJumpToSavedRibbon()
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        val savedSurahLabel = savedRibbonSurah?.let {
                            if (strings.isArabic) it.nameArabic else it.nameEnglish
                        } ?: ""
                        val savedPageText = if (strings.isArabic) {
                            "${strings.returnToSavedPage}: ص ${ArabicNormalizer.toArabicDigits(preferences.savedBookmarkPage)}" +
                                if (savedSurahLabel.isNotBlank()) " • $savedSurahLabel" else ""
                        } else {
                            "${strings.returnToSavedPage}: p.${preferences.savedBookmarkPage}" +
                                if (savedSurahLabel.isNotBlank()) " • $savedSurahLabel" else ""
                        }
                        Text(
                            text = savedPageText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveReadingRibbon(activeSurahNum, activeAyahNum, activePage)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = strings.moveRibbonHere,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Modal Sheets
    if (showNavigatorTab != null) {
        QuranNavigatorSheet(
            initialTab = showNavigatorTab!!,
            surahs = surahs,
            arabicFont = preferences.arabicFont,
            onSelectSurah = { onSelectSurah(it, 1) },
            onSelectJuz = onSelectJuz,
            onSelectHizb = onSelectHizb,
            onSelectPage = onSelectPage,
            onJumpReference = onJumpReference,
            onDismiss = { showNavigatorTab = null }
        )
    }

    if (showAudioSheet) {
        AudioControlsSheet(
            surah = headerSurah,
            playbackState = playbackState,
            selectedReciterId = preferences.selectedReciterId,
            isCurrentSurahBundled = isCurrentSurahBundled,
            isCurrentSurahDownloaded = isCurrentSurahDownloaded,
            downloadProgress = downloadProgress,
            activePackDownload = activePackDownload,
            bundledAyahCount = bundledAyahCount,
            onSelectReciter = onSelectReciter,
            onSetSpeed = onSetSpeed,
            onSetRepeatCount = onSetRepeatCount,
            onPlayRange = { start, end ->
                onPlayFromVerse(headerSurah?.number ?: target.surahNumber, start, start, end)
            },
            onSetSleepTimer = onSetSleepTimer,
            onDownloadSurah = { onDownloadSurahAudio(headerSurah?.number ?: target.surahNumber) },
            onDownloadJuzAmmaPack = onDownloadJuzAmmaPack,
            onDownloadFullQuranPack = onDownloadFullQuranPack,
            onCancelPackDownload = onCancelPackDownload,
            onDeleteSurahAudio = { onDeleteSurahAudio(preferences.selectedReciterId, headerSurah?.number ?: target.surahNumber) },
            onDismiss = { showAudioSheet = false }
        )
    }

    if (showReadabilitySheet) {
        QuickReadabilitySheet(
            preferences = preferences,
            onSetReadingMode = onSetReadingMode,
            onSetThemeMode = onSetThemeMode,
            onSetArabicFont = onSetArabicFont,
            onSetArabicSize = onSetArabicSize,
            onSetTranslationSize = onSetTranslationSize,
            onDismiss = { showReadabilitySheet = false }
        )
    }

    val sheetItem = activeVerseForSheet
    if (sheetItem != null) {
        VerseActionsSheet(
            item = sheetItem,
            collections = collections,
            onPlayFromHere = {
                onPlayFromVerse(sheetItem.ayah.surahNumber, sheetItem.ayah.ayahNumber, null, null)
            },
            onSaveToCollection = { colId -> onToggleBookmark(sheetItem, colId) },
            onSaveNote = { text -> onSaveNote(sheetItem, text) },
            onReflectInJournal = { onReflectInJournal(sheetItem.ayah.surahNumber, sheetItem.ayah.ayahNumber) },
            onShare = {
                onShareVerse(
                    ShareVersePayload(
                        arabicText = sheetItem.ayah.arabicUthmani,
                        translationText = sheetItem.translations.firstOrNull()?.second ?: "",
                        surahNameEnglish = sheetItem.surahNameEnglish,
                        surahNameArabic = sheetItem.surahNameArabic,
                        surahNumber = sheetItem.ayah.surahNumber,
                        ayahNumber = sheetItem.ayah.ayahNumber
                    )
                )
            },
            onCopy = {
                val copyText = buildString {
                    append(sheetItem.ayah.arabicUthmani)
                    val tr = sheetItem.translations.firstOrNull()?.second
                    if (!tr.isNullOrBlank()) {
                        append("\n\n")
                        append(tr)
                    }
                    append("\n— ${sheetItem.surahNameEnglish} ${sheetItem.ayah.surahNumber}:${sheetItem.ayah.ayahNumber}")
                }
                clipboard.setText(AnnotatedString(copyText))
                onShowToast(strings.copiedToast)
            },
            onDismiss = { activeVerseForSheet = null }
        )
    }
}

@Composable
private fun SurahHeaderPlaque(
    surah: SurahEntity,
    bismillahText: String,
    arabicFont: QuranArabicFont,
    isPlayingThisSurah: Boolean,
    isDownloaded: Boolean,
    downloadProgress: SurahDownloadProgress?,
    onPlaySurah: () -> Unit,
    onDownloadSurah: () -> Unit,
    onLogRead: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.nameArabic,
                    fontFamily = arabicFont.toFontFamily(),
                    fontSize = 30.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = surah.nameEnglish,
                style = MaterialTheme.typography.headlineSmall
            )
            val revLabel = if (surah.revelationType.equals("Meccan", ignoreCase = true)) {
                strings.meccan
            } else {
                strings.medinan
            }
            Text(
                text = "${surah.englishMeaning} • $revLabel • ${surah.ayahCount} ${strings.versesLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Traditional Bismillah header for Surahs 2..114 except Surah 9 (At-Tawbah), loaded verbatim from verified Room dataset
            if (surah.number != 1 && surah.number != 9 && bismillahText.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(
                    modifier = Modifier.width(88.dp),
                    color = noorColors.goldAccent.copy(alpha = 0.45f)
                )
                Spacer(Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = arabicFont.formatQuranText(bismillahText),
                        fontFamily = arabicFont.toFontFamily(),
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Button(
                    onClick = onPlaySurah,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("play_surah_button")
                ) {
                    Icon(
                        imageVector = if (isPlayingThisSurah) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlayingThisSurah) strings.pause else strings.play)
                }

                FilledTonalButton(
                    onClick = onDownloadSurah,
                    enabled = !isDownloaded && downloadProgress == null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            downloadProgress != null -> "${downloadProgress.downloaded}/${downloadProgress.total}"
                            isDownloaded -> strings.installed
                            else -> strings.downloadSurah
                        },
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onLogRead,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(strings.markPageRead, maxLines = 1)
                }
            }
        }
    }
}
