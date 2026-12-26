package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.data.local.ArabicNormalizer
import com.example.data.local.AyahDisplayItem
import com.example.data.local.MushafLine
import com.example.data.local.MushafPageLayoutStore
import com.example.data.local.QuranArabicFont
import com.example.data.local.ReadingMode
import com.example.data.local.SurahEntity
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.formatAyahMarker
import com.example.ui.theme.formatQuranText
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val NoUnderlineLinkStyles = TextLinkStyles(
    style = SpanStyle(textDecoration = TextDecoration.None),
    pressedStyle = SpanStyle(textDecoration = TextDecoration.None)
)

@Composable
fun ReadingModeSwitcherBar(
    selectedMode: ReadingMode,
    onSelectMode: (ReadingMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val modes = listOf(
        Triple(ReadingMode.MUSHAF_PAGE, strings.modeMushafPage, Icons.AutoMirrored.Rounded.MenuBook),
        Triple(ReadingMode.VERSE_CARDS, strings.modeVerseCards, Icons.Rounded.ViewAgenda),
        Triple(ReadingMode.CONTINUOUS_FLOW, strings.modeContinuousFlow, Icons.AutoMirrored.Rounded.Subject)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            modes.forEach { (mode, label, icon) ->
                val selected = mode == selectedMode
                ModeSegmentButton(
                    label = label,
                    icon = icon,
                    selected = selected,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reading_mode_${mode.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Authentic 604-page Madani Mushaf full-page reader with RTL page flipping,
 * illuminated Surah headers, continuous justified Uthmani script, audio verse highlighting,
 * and tap-to-inspect verse quick bar.
 */
@Composable
fun FullPageMushafPager(
    initialPage: Int,
    requestToken: Long,
    bismillahText: String,
    surahs: List<SurahEntity>,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    refreshKey: Int,
    loadPageItems: suspend (Int) -> List<AyahDisplayItem>,
    resolvePageForGlobalAyah: suspend (Int) -> Int?,
    onPageChanged: (page: Int, firstSurah: Int, firstAyah: Int) -> Unit,
    onPlayFromVerse: (Int, Int) -> Unit,
    onTogglePause: () -> Unit,
    onToggleBookmark: (AyahDisplayItem, String) -> Unit,
    onOpenVerseSheet: (AyahDisplayItem) -> Unit,
    onLogPageRead: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val scope = rememberCoroutineScope()
    val safeInitial = (initialPage.coerceIn(1, 604) - 1)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { 604 })
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    var selectedVerse by remember { mutableStateOf<AyahDisplayItem?>(null) }

    // Jump pager when navigation request arrives from Surah/Juz/Hizb/Page/Search
    LaunchedEffect(requestToken, initialPage) {
        val targetIndex = (initialPage.coerceIn(1, 604) - 1)
        if (pagerState.currentPage != targetIndex) {
            pagerState.scrollToPage(targetIndex)
        }
        selectedVerse = null
    }

    // Automatically flip Mushaf page when audio advances to a verse on another page
    LaunchedEffect(playbackState.currentGlobalNumber) {
        val g = playbackState.currentGlobalNumber
        if (g > 0 && (playbackState.isPlaying || playbackState.isBuffering)) {
            val audioPage = resolvePageForGlobalAyah(g)
            if (audioPage != null) {
                val targetIndex = (audioPage.coerceIn(1, 604) - 1)
                if (pagerState.currentPage != targetIndex) {
                    pagerState.animateScrollToPage(targetIndex)
                }
            }
        }
    }

    // Persist last-read ONLY when a page actually settles after swiping/jumping
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settledIdx ->
                val settledPageNum = settledIdx + 1
                val items = loadPageItems(settledPageNum)
                val first = items.firstOrNull()?.ayah
                if (first != null) {
                    onPageChanged(settledPageNum, first.surahNumber, first.ayahNumber)
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // RTL HorizontalPager so swiping right-to-left turns to the next Mushaf page (1 -> 2 -> 604)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("mushaf_full_page_pager")
            ) { pageIndex ->
                val pageNumber = pageIndex + 1
                val pageItems by produceState<List<AyahDisplayItem>?>(
                    initialValue = null,
                    key1 = pageNumber,
                    key2 = refreshKey
                ) {
                    value = loadPageItems(pageNumber)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    MushafPageSheet(
                        pageNumber = pageNumber,
                        items = pageItems,
                        surahMap = surahMap,
                        bismillahText = bismillahText,
                        preferences = preferences,
                        playbackState = playbackState,
                        selectedGlobalNumber = selectedVerse?.ayah?.globalNumber,
                        isSavedRibbonPage = preferences.hasSavedRibbon && preferences.savedBookmarkPage == pageNumber,
                        onSelectVerse = { item ->
                            selectedVerse = if (selectedVerse?.ayah?.globalNumber == item.ayah.globalNumber) null else item
                        }
                    )
                }
            }
        }

        // Selected Verse Quick Action Bar (with optional translation preview)
        AnimatedVisibility(
            visible = selectedVerse != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val active = selectedVerse
            if (active != null) {
                val isPlayingSelected = playbackState.isPlaying &&
                    playbackState.currentGlobalNumber == active.ayah.globalNumber
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.6f)),
                    tonalElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (strings.isArabic) active.surahNameArabic else active.surahNameEnglish} • ${active.ayah.surahNumber}:${active.ayah.ayahNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (isPlayingSelected) onTogglePause()
                                        else onPlayFromVerse(active.ayah.surahNumber, active.ayah.ayahNumber)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingSelected) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = strings.playFromHere,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onToggleBookmark(active, "col_favorites") }) {
                                    Icon(
                                        imageVector = if (active.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = strings.bookmark,
                                        tint = if (active.bookmarked) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onOpenVerseSheet(active) }) {
                                    Icon(Icons.Rounded.MoreHoriz, contentDescription = strings.share)
                                }
                                IconButton(onClick = { selectedVerse = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                                }
                            }
                        }
                        if (preferences.showTranslation && active.translations.isNotEmpty()) {
                            val transText = active.translations.first().second
                            val isRtlTrans = transText.any { it in '\u0600'..'\u06FF' }
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isRtlTrans) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = transText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = preferences.translationFontSizeSp.sp,
                                        lineHeight = (preferences.translationFontSizeSp * 1.45f).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Mushaf Page Navigation Footer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            val currentPageNum = pagerState.currentPage + 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.testTag("mushaf_prev_page_button")
                ) {
                    Icon(
                        imageVector = if (strings.isArabic) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                        contentDescription = strings.page
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isCurrentSaved = preferences.hasSavedRibbon && preferences.savedBookmarkPage == currentPageNum
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isCurrentSaved) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = strings.savedHereLabel,
                                tint = noorColors.goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "${strings.page} ${ArabicNormalizer.toArabicDigits(currentPageNum)} ${strings.pageOf604}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrentSaved) noorColors.goldAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = onLogPageRead,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(strings.markPageRead, style = MaterialTheme.typography.labelSmall)
                    }
                }

                IconButton(
                    onClick = {
                        if (pagerState.currentPage < 603) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < 603,
                    modifier = Modifier.testTag("mushaf_next_page_button")
                ) {
                    Icon(
                        imageVector = if (strings.isArabic) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                        contentDescription = strings.page
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafPageSheet(
    pageNumber: Int,
    items: List<AyahDisplayItem>?,
    surahMap: Map<Int, SurahEntity>,
    bismillahText: String,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    selectedGlobalNumber: Int?,
    isSavedRibbonPage: Boolean = false,
    onSelectVerse: (AyahDisplayItem) -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current
    val arabicFamily = preferences.arabicFont.toFontFamily()
    val pageLines by produceState<List<MushafLine>?>(
        initialValue = null,
        key1 = pageNumber
    ) {
        value = runCatching { MushafPageLayoutStore.getPageLines(context, pageNumber) }.getOrNull()
    }

    // Outer ornamental Mushaf frame with optional Silk Bookmark Ribbon flag
    Box(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mushaf_page_sheet"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (isSavedRibbonPage) 1.75.dp else 1.5.dp,
                color = noorColors.goldAccent.copy(alpha = if (isSavedRibbonPage) 0.85f else 0.55f)
            )
        ) {
            if (items == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
                return@Card
            }

            val firstAyah = items.firstOrNull()?.ayah
            val firstSurah = firstAyah?.let { surahMap[it.surahNumber] }
            val hizbNum = firstAyah?.let { ((it.hizbQuarter - 1) / 4) + 1 } ?: 1
            val itemByGlobal = remember(items) { items.associateBy { it.ayah.globalNumber } }
            val activePlayingGlobal = if (playbackState.isPlaying || playbackState.isBuffering) {
                playbackState.currentGlobalNumber
            } else -1
            val selectedGlobal = selectedGlobalNumber ?: -1

            // Inner delicate frame
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, noorColors.goldAccent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    // Mushaf Running Header (Surah name + Juz/Hizb)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = if (isSavedRibbonPage) 28.dp else 0.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = firstSurah?.nameArabic ?: "",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "الجزء ${ArabicNormalizer.toArabicDigits(firstAyah?.juz ?: 1)} • الحزب ${ArabicNormalizer.toArabicDigits(hizbNum)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldAccent
                        )
                    }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.35f))
                Spacer(Modifier.height(2.dp))

                // Authentic 15-line Madani Mushaf Page Canvas (KFGQPC / Quran.com v4 line breaks)
                val resolvedLines = pageLines
                if (!resolvedLines.isNullOrEmpty()) {
                    MushafExactLinesCanvas(
                        pageNumber = pageNumber,
                        lines = resolvedLines,
                        itemByGlobal = itemByGlobal,
                        surahMap = surahMap,
                        bismillahText = bismillahText,
                        arabicFont = preferences.arabicFont,
                        arabicFamily = arabicFamily,
                        activePlayingGlobal = activePlayingGlobal,
                        selectedGlobal = selectedGlobal,
                        activeHighlightBg = noorColors.activeVerseBg,
                        selectedHighlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        goldColor = noorColors.goldAccent,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        primaryColor = MaterialTheme.colorScheme.primary,
                        onSelectVerse = onSelectVerse,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowingQuranParagraph(
                            items = items,
                            arabicFont = preferences.arabicFont,
                            arabicFamily = arabicFamily,
                            fontSizeSp = preferences.arabicFontSizeSp,
                            activePlayingGlobal = activePlayingGlobal,
                            selectedGlobal = selectedGlobal,
                            activeHighlightBg = noorColors.activeVerseBg,
                            selectedHighlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            goldColor = noorColors.goldAccent,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            centerAlign = pageNumber <= 2,
                            onVerseTap = onSelectVerse
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.25f))
                Spacer(Modifier.height(1.dp))

                    // Centered Traditional Mushaf Page Number Medallion (always AmiriQuran so digits stay clean)
                    Text(
                        text = "﴿ ${ArabicNormalizer.toArabicDigits(pageNumber)} ﴾",
                        style = TextStyle(
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 13.sp,
                            color = noorColors.goldAccent,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Authentic Silk Mushaf Bookmark Ribbon draping from top corner when this page is pinned
        AnimatedVisibility(
            visible = isSavedRibbonPage,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp)
        ) {
            MushafSilkRibbonFlag(
                ribbonColor = Color(0xFFA62C2B),
                goldTrim = noorColors.goldAccent
            )
        }
    }
}

@Composable
private fun MushafSilkRibbonFlag(
    ribbonColor: Color,
    goldTrim: Color
) {
    Canvas(
        modifier = Modifier
            .width(22.dp)
            .height(38.dp)
            .testTag("mushaf_silk_ribbon_flag")
    ) {
        val w = size.width
        val h = size.height
        val notch = h * 0.24f
        val body = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w / 2f, h - notch)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = body,
            brush = Brush.verticalGradient(
                listOf(ribbonColor, ribbonColor.copy(alpha = 0.88f))
            )
        )
        val trimInset = 3.dp.toPx()
        val trim = Path().apply {
            moveTo(trimInset, 0f)
            lineTo(trimInset, h - notch * 0.7f)
            lineTo(w / 2f, h - notch - trimInset * 0.9f)
            lineTo(w - trimInset, h - notch * 0.7f)
            lineTo(w - trimInset, 0f)
        }
        drawPath(
            path = trim,
            color = goldTrim.copy(alpha = 0.85f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Renders the exact 15-line Madani Mushaf page (or centered 8-line opening frame for Pages 1–2)
 * using verified KFGQPC Uthmani text and official Quran.com v4 line boundaries.
 * Each line auto-fits its width so lines never clip or break the 15-line Mushaf grid.
 */
@Composable
private fun MushafExactLinesCanvas(
    pageNumber: Int,
    lines: List<MushafLine>,
    itemByGlobal: Map<Int, AyahDisplayItem>,
    surahMap: Map<Int, SurahEntity>,
    bismillahText: String,
    arabicFont: QuranArabicFont,
    arabicFamily: FontFamily,
    activePlayingGlobal: Int,
    selectedGlobal: Int,
    activeHighlightBg: Color,
    selectedHighlightBg: Color,
    goldColor: Color,
    textColor: Color,
    primaryColor: Color,
    onSelectVerse: (AyahDisplayItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val fallbackBismillah = bismillahText.ifBlank { "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ" }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val isOpeningSpread = pageNumber <= 2
        val availableWidthPx = with(density) { (maxWidth - 4.dp).toPx() }.coerceAtLeast(1f)
        val lineSlots = if (isOpeningSpread) lines.size.coerceAtLeast(8) else 15
        val rawRowHeight = maxHeight / lineSlots.toFloat()
        val needsScroll = !isOpeningSpread && rawRowHeight < 21.dp
        val rowHeight = when {
            isOpeningSpread -> (maxHeight / 10.5f).coerceIn(36.dp, 54.dp)
            needsScroll -> 28.dp
            else -> rawRowHeight
        }
        val baseFontSizeSp = if (isOpeningSpread) {
            minOf(maxWidth.value / 13.0f, rowHeight.value * 0.56f).coerceIn(17f, 27f)
        } else {
            minOf(maxWidth.value / 14.2f, rowHeight.value * 0.62f).coerceIn(13.5f, 24f)
        }

        val containerModifier = if (needsScroll) {
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxSize()
        }

        Column(
            modifier = containerModifier,
            verticalArrangement = if (isOpeningSpread) {
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
            } else {
                Arrangement.SpaceEvenly
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            lines.forEach { line ->
                when (line) {
                    is MushafLine.SurahHeader -> {
                        val surahName = arabicFont.formatQuranText(surahMap[line.surahNumber]?.nameArabic ?: "سُورَة")
                        val bannerHeight = if (isOpeningSpread) rowHeight.coerceAtLeast(46.dp) else rowHeight
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(bannerHeight)
                                .padding(vertical = 2.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(0.9.dp, goldColor.copy(alpha = 0.65f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                goldColor.copy(alpha = 0.14f),
                                                Color.Transparent,
                                                goldColor.copy(alpha = 0.14f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = surahName,
                                    style = TextStyle(
                                        fontFamily = arabicFamily,
                                        fontSize = (baseFontSizeSp * 0.88f).coerceIn(14f, 22f).sp,
                                        color = primaryColor,
                                        textAlign = TextAlign.Center,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    MushafLine.Bismillah -> {
                        val displayBismillah = arabicFont.formatQuranText(fallbackBismillah)
                        val bismFontSp = remember(displayBismillah, availableWidthPx, baseFontSizeSp, arabicFamily) {
                            val probe = textMeasurer.measure(
                                text = displayBismillah,
                                style = TextStyle(fontFamily = arabicFamily, fontSize = baseFontSizeSp.sp),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (probe.size.width > availableWidthPx) {
                                (baseFontSizeSp * (availableWidthPx / probe.size.width) * 0.96f).coerceAtLeast(12f)
                            } else {
                                baseFontSizeSp
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = displayBismillah,
                                    style = TextStyle(
                                        fontFamily = arabicFamily,
                                        fontSize = bismFontSp.sp,
                                        color = textColor,
                                        textAlign = TextAlign.Center,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    is MushafLine.AyahText -> {
                        val annotated = remember(
                            line,
                            arabicFont,
                            activePlayingGlobal,
                            selectedGlobal,
                            activeHighlightBg,
                            selectedHighlightBg,
                            goldColor,
                            textColor,
                            primaryColor,
                            itemByGlobal
                        ) {
                            buildAnnotatedString {
                                line.segments.forEachIndexed { idx, seg ->
                                    val isPlaying = seg.globalNumber == activePlayingGlobal
                                    val isSelected = seg.globalNumber == selectedGlobal
                                    val bg = when {
                                        isPlaying -> activeHighlightBg
                                        isSelected -> selectedHighlightBg
                                        else -> Color.Transparent
                                    }
                                    val fg = if (isPlaying) primaryColor else textColor
                                    val linkedItem = itemByGlobal[seg.globalNumber]

                                    withLink(
                                        LinkAnnotation.Clickable(
                                            tag = "mushaf_ayah_${seg.globalNumber}",
                                            styles = NoUnderlineLinkStyles,
                                            linkInteractionListener = {
                                                if (linkedItem != null) onSelectVerse(linkedItem)
                                            }
                                        )
                                    ) {
                                        if (seg.text.isNotEmpty()) {
                                            withStyle(SpanStyle(color = fg, background = bg)) {
                                                append(arabicFont.formatQuranText(seg.text))
                                            }
                                        }
                                        if (seg.endsAyah) {
                                            val prefixSpace = if (seg.text.isNotEmpty()) " " else ""
                                            withStyle(
                                                SpanStyle(
                                                    color = goldColor,
                                                    background = bg
                                                )
                                            ) {
                                                append(prefixSpace + arabicFont.formatAyahMarker(seg.ayahNumber))
                                            }
                                        }
                                    }
                                    if (idx < line.segments.lastIndex) {
                                        append(" ")
                                    }
                                }
                            }
                        }

                        val fittedSizeSp = remember(annotated, availableWidthPx, baseFontSizeSp, arabicFamily) {
                            val measuredWidth = textMeasurer.measure(
                                text = annotated,
                                style = TextStyle(fontFamily = arabicFamily, fontSize = baseFontSizeSp.sp),
                                maxLines = 1,
                                softWrap = false
                            ).size.width
                            if (measuredWidth > availableWidthPx) {
                                (baseFontSizeSp * (availableWidthPx / measuredWidth) * 0.975f).coerceAtLeast(10.5f)
                            } else {
                                baseFontSizeSp
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = arabicFamily,
                                        fontSize = fittedSizeSp.sp,
                                        lineHeight = rowHeight.value.sp,
                                        textAlign = TextAlign.Center,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafOrnamentalSurahBanner(
    surah: SurahEntity,
    bismillahText: String,
    arabicFont: QuranArabicFont,
    arabicFamily: FontFamily
) {
    val noorColors = LocalNoorColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                noorColors.goldAccent.copy(alpha = 0.12f),
                                Color.Transparent,
                                noorColors.goldAccent.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = surah.nameArabic,
                    fontFamily = arabicFamily,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (surah.number != 1 && surah.number != 9 && bismillahText.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = arabicFont.formatQuranText(bismillahText),
                fontFamily = arabicFamily,
                fontSize = 21.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Continuous flowing Uthmani Arabic text block where every individual verse is tappable,
 * supports live audio recitation highlighting, and ends with an ornamental golden medallion.
 */
@Composable
fun FlowingQuranParagraph(
    items: List<AyahDisplayItem>,
    arabicFont: QuranArabicFont,
    arabicFamily: FontFamily,
    fontSizeSp: Int,
    activePlayingGlobal: Int,
    selectedGlobal: Int,
    activeHighlightBg: Color,
    selectedHighlightBg: Color,
    goldColor: Color,
    textColor: Color,
    primaryColor: Color,
    centerAlign: Boolean = false,
    onVerseTap: (AyahDisplayItem) -> Unit
) {
    val annotated = remember(
        items,
        arabicFont,
        activePlayingGlobal,
        selectedGlobal,
        activeHighlightBg,
        selectedHighlightBg,
        goldColor,
        textColor,
        primaryColor,
        fontSizeSp
    ) {
        buildAnnotatedString {
            items.forEachIndexed { idx, item ->
                val isPlaying = item.ayah.globalNumber == activePlayingGlobal
                val isSelected = item.ayah.globalNumber == selectedGlobal
                val bg = when {
                    isPlaying -> activeHighlightBg
                    isSelected -> selectedHighlightBg
                    else -> Color.Transparent
                }
                val fg = if (isPlaying) primaryColor else textColor
                val markerFontSize = if (arabicFont == QuranArabicFont.KFGQPC_HAFS) {
                    fontSizeSp.sp
                } else {
                    (fontSizeSp * 0.84f).sp
                }

                withLink(
                    LinkAnnotation.Clickable(
                        tag = "ayah_${item.ayah.globalNumber}",
                        styles = NoUnderlineLinkStyles,
                        linkInteractionListener = { onVerseTap(item) }
                    )
                ) {
                    withStyle(SpanStyle(color = fg, background = bg)) {
                        append(arabicFont.formatQuranText(item.ayah.arabicUthmani))
                    }
                    withStyle(
                        SpanStyle(
                            color = goldColor,
                            background = bg,
                            fontSize = markerFontSize
                        )
                    ) {
                        append(" ${arabicFont.formatAyahMarker(item.ayah.ayahNumber)}")
                    }
                }
                if (idx < items.lastIndex) {
                    append(" ")
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = annotated,
            style = TextStyle(
                fontFamily = arabicFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.92f).sp,
                textAlign = if (centerAlign) TextAlign.Center else TextAlign.Justify
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Mode 3: Distraction-free Continuous Surah Flow reading mode.
 * Displays the entire Surah as calm flowing Arabic Mushaf paragraphs with optional
 * tap-to-view translation & verse actions.
 */
@Composable
fun ContinuousFlowSurahView(
    surah: SurahEntity?,
    bismillahText: String,
    ayahItems: List<AyahDisplayItem>,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    onSelectSurah: (Int, Int) -> Unit,
    onPlayFromVerse: (Int, Int) -> Unit,
    onTogglePause: () -> Unit,
    onToggleBookmark: (AyahDisplayItem, String) -> Unit,
    onOpenVerseSheet: (AyahDisplayItem) -> Unit,
    onLogSurahRead: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val arabicFamily = preferences.arabicFont.toFontFamily()
    val scrollState = rememberScrollState()
    var selectedVerse by remember(surah?.number) { mutableStateOf<AyahDisplayItem?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (surah != null) {
                    MushafOrnamentalSurahBanner(
                        surah = surah,
                        bismillahText = bismillahText,
                        arabicFont = preferences.arabicFont,
                        arabicFamily = arabicFamily
                    )
                }

                // Chunk long surahs by pages so even Al-Baqarah renders smoothly and fast
                val pageChunks = remember(ayahItems) {
                    ayahItems.groupBy { it.ayah.page }.toSortedMap()
                }

                pageChunks.forEach { (pageNum, pageAyahs) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, noorColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            FlowingQuranParagraph(
                                items = pageAyahs,
                                arabicFont = preferences.arabicFont,
                                arabicFamily = arabicFamily,
                                fontSizeSp = preferences.arabicFontSizeSp,
                                activePlayingGlobal = if (playbackState.isPlaying || playbackState.isBuffering) {
                                    playbackState.currentGlobalNumber
                                } else -1,
                                selectedGlobal = selectedVerse?.ayah?.globalNumber ?: -1,
                                activeHighlightBg = noorColors.activeVerseBg,
                                selectedHighlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                goldColor = noorColors.goldAccent,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                primaryColor = MaterialTheme.colorScheme.primary,
                                onVerseTap = { tapped ->
                                    selectedVerse = if (selectedVerse?.ayah?.globalNumber == tapped.ayah.globalNumber) null else tapped
                                }
                            )

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "— ${strings.page} ${ArabicNormalizer.toArabicDigits(pageNum)} —",
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.goldAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (surah != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 84.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (surah.number > 1) {
                            OutlinedButton(onClick = { onSelectSurah(surah.number - 1, 1) }) {
                                Text(if (strings.isArabic) "السورة السابقة" else "Prev Surah")
                            }
                        } else Spacer(Modifier.width(8.dp))

                        OutlinedButton(onClick = onLogSurahRead) {
                            Text(strings.markPageRead)
                        }

                        if (surah.number < 114) {
                            Button(onClick = { onSelectSurah(surah.number + 1, 1) }) {
                                Text(if (strings.isArabic) "السورة التالية" else "Next Surah")
                            }
                        }
                    }
                }
            }

            // Tap-to-peek selected verse bar in Continuous Flow mode
            val active = selectedVerse
            if (active != null) {
                val isPlayingSelected = playbackState.isPlaying &&
                    playbackState.currentGlobalNumber == active.ayah.globalNumber
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (strings.isArabic) active.surahNameArabic else active.surahNameEnglish} • ${active.ayah.surahNumber}:${active.ayah.ayahNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (isPlayingSelected) onTogglePause()
                                    else onPlayFromVerse(active.ayah.surahNumber, active.ayah.ayahNumber)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isPlayingSelected) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = strings.playFromHere,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onToggleBookmark(active, "col_favorites") }) {
                                Icon(
                                    imageVector = if (active.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = strings.bookmark,
                                    tint = if (active.bookmarked) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onOpenVerseSheet(active) }) {
                                Icon(Icons.Rounded.MoreHoriz, contentDescription = strings.share)
                            }
                            IconButton(onClick = { selectedVerse = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                            }
                        }
                        if (preferences.showTranslation && active.translations.isNotEmpty()) {
                            val transText = active.translations.first().second
                            val isRtlTrans = transText.any { it in '\u0600'..'\u06FF' }
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isRtlTrans) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = transText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = preferences.translationFontSizeSp.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
