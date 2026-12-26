package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.local.ArabicNormalizer
import com.example.data.local.SurahEntity
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.formatAyahMarker
import com.example.ui.theme.formatQuranText
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.ReadingStats
import com.example.widget.DailyVerseData

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    surahs: List<SurahEntity>,
    dailyVerse: DailyVerseData?,
    playbackState: AudioPlaybackState,
    readingStats: ReadingStats,
    onContinueReading: () -> Unit,
    onOpenLastBrowsed: () -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenNavigator: (Int) -> Unit, // 0=Surah, 1=Juz, 2=Hizb, 3=Page
    onJumpReference: (String) -> Boolean,
    onPlayDailyVerse: () -> Unit,
    onTogglePause: () -> Unit,
    onShareVerse: (ShareVersePayload) -> Unit,
    onOpenPlans: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val resumeSurah = remember(surahs, preferences.resumeSurah) {
        surahs.firstOrNull { it.number == preferences.resumeSurah }
    }
    val lastBrowsedSurah = remember(surahs, preferences.lastSurah) {
        surahs.firstOrNull { it.number == preferences.lastSurah }
    }
    val showSeparateLastBrowsed = preferences.hasSavedRibbon && preferences.lastPage != preferences.savedBookmarkPage
    val khatmahProgress = (preferences.resumePage / 604f).coerceIn(0f, 1f)
    val khatmahPercent = ((preferences.resumePage * 100) / 604).coerceIn(0, 100)
    var quickRefInput by remember { mutableStateOf("") }
    var refError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Sanctuary Hero Banner + Continue Reading
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2F24)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val heroHeight = if (showSeparateLastBrowsed) 272.dp else 238.dp
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary_1797849304350),
                            contentDescription = "Noor Quran sanctuary archway illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heroHeight),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heroHeight)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE80C261D),
                                            Color(0xC20F2F24),
                                            Color(0x550F2F24)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heroHeight)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color(0x33D8B46A),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color(0x66D8B46A))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.OfflinePin,
                                            contentDescription = null,
                                            tint = Color(0xFFEBCE8B),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = strings.offlineReadyBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFAF6EE)
                                        )
                                    }
                                }
                            }

                            Column {
                                Text(
                                    text = strings.peaceGreeting,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFFFAF6EE)
                                )
                                Text(
                                    text = strings.calmSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD0E3DA)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onContinueReading() }
                                        .testTag("continue_reading_card"),
                                    color = Color(0x42FFFFFF),
                                    border = BorderStroke(
                                        1.dp,
                                        if (preferences.hasSavedRibbon) Color(0xB3EBCE8B) else Color(0x45FAF6EE)
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = if (preferences.hasSavedRibbon) Color(0xFFA62C2B) else Color(0x38EBCE8B),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, Color(0x88EBCE8B))
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (preferences.hasSavedRibbon) Icons.Rounded.Bookmark else Icons.AutoMirrored.Rounded.MenuBook,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFAF6EE),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(11.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (preferences.hasSavedRibbon) strings.savedRibbonBadge else strings.continueReading,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color(0xFFEBCE8B),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val resumeTitle = if (resumeSurah != null) {
                                                        val surahTitle = if (strings.isArabic) resumeSurah.nameArabic else resumeSurah.nameEnglish
                                                        val pageDisp = if (strings.isArabic) {
                                                            ArabicNormalizer.toArabicDigits(preferences.resumePage)
                                                        } else {
                                                            preferences.resumePage.toString()
                                                        }
                                                        "$surahTitle • ${strings.page} $pageDisp"
                                                    } else {
                                                        if (strings.isArabic) "الفاتحة • الصفحة ١" else "Al-Fatihah • Page 1"
                                                    }
                                                    Text(
                                                        text = resumeTitle,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color(0xFFFAF6EE),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = strings.continueReading,
                                                tint = Color(0xFFFAF6EE)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LinearProgressIndicator(
                                                progress = { khatmahProgress },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = Color(0xFFEBCE8B),
                                                trackColor = Color(0x33FFFFFF)
                                            )
                                            val progText = if (strings.isArabic) {
                                                "${ArabicNormalizer.toArabicDigits(preferences.resumePage)} / ٦٠٤ (${ArabicNormalizer.toArabicDigits(khatmahPercent)}٪)"
                                            } else {
                                                "${preferences.resumePage}/604 ($khatmahPercent%)"
                                            }
                                            Text(
                                                text = progText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFDCEBE4)
                                            )
                                        }
                                    }
                                }

                                if (showSeparateLastBrowsed) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenLastBrowsed() },
                                        color = Color(0x24FFFFFF),
                                        border = BorderStroke(0.8.dp, Color(0x33FAF6EE)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = Color(0xFFD0E3DA),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                val browsedSurahName = lastBrowsedSurah?.let {
                                                    if (strings.isArabic) it.nameArabic else it.nameEnglish
                                                } ?: ""
                                                val browsedPageStr = if (strings.isArabic) {
                                                    ArabicNormalizer.toArabicDigits(preferences.lastPage)
                                                } else {
                                                    preferences.lastPage.toString()
                                                }
                                                Text(
                                                    text = "${strings.lastBrowsedPage}: ${strings.page} $browsedPageStr" +
                                                        if (browsedSurahName.isNotBlank()) " • $browsedSurahName" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFE7F2EC),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = strings.lastBrowsedPage,
                                                tint = Color(0xFFD0E3DA),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Daily Verse Card with One-Tap Play & Share
            if (dailyVerse != null) {
                item {
                    val isPlayingDaily = playbackState.isPlaying &&
                        playbackState.currentGlobalNumber == dailyVerse.ayah.globalNumber

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_verse_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, noorColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(noorColors.goldAccent)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.dailyVerse,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = noorColors.goldAccent
                                    )
                                }
                                Text(
                                    text = "${if (strings.isArabic) dailyVerse.surah.nameArabic else dailyVerse.surah.nameEnglish} ${dailyVerse.ayah.surahNumber}:${dailyVerse.ayah.ayahNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "${preferences.arabicFont.formatQuranText(dailyVerse.ayah.arabicUthmani)} ${preferences.arabicFont.formatAyahMarker(dailyVerse.ayah.ayahNumber)}",
                                    fontFamily = preferences.arabicFont.toFontFamily(),
                                    fontSize = (preferences.arabicFontSizeSp - 2).coerceIn(22, 34).sp,
                                    lineHeight = ((preferences.arabicFontSizeSp - 2).coerceIn(22, 34) * 1.75f).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (dailyVerse.translation.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                val isRtlTrans = dailyVerse.translation.any { it in '\u0600'..'\u06FF' }
                                CompositionLocalProvider(
                                    LocalLayoutDirection provides if (isRtlTrans) LayoutDirection.Rtl else LayoutDirection.Ltr
                                ) {
                                    Text(
                                        text = dailyVerse.translation,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = preferences.translationFontSizeSp.sp,
                                            lineHeight = (preferences.translationFontSizeSp * 1.48f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (isPlayingDaily) onTogglePause() else onPlayDailyVerse()
                                        },
                                        modifier = Modifier.testTag("daily_verse_play_button"),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingDaily) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlayingDaily) strings.pause else strings.play,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isPlayingDaily) strings.pause else strings.play)
                                    }

                                    IconButton(
                                        onClick = {
                                            onShareVerse(
                                                ShareVersePayload(
                                                    arabicText = dailyVerse.ayah.arabicUthmani,
                                                    translationText = dailyVerse.translation,
                                                    surahNameEnglish = dailyVerse.surah.nameEnglish,
                                                    surahNameArabic = dailyVerse.surah.nameArabic,
                                                    surahNumber = dailyVerse.ayah.surahNumber,
                                                    ayahNumber = dailyVerse.ayah.ayahNumber
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("daily_verse_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = strings.share,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = { onOpenSurah(dailyVerse.ayah.surahNumber, dailyVerse.ayah.ayahNumber) }
                                ) {
                                    Text(strings.openInReader)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Quick Navigation (Surah / Juz / Hizb / Page + Direct Reference Jump)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.quickNavigate,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to strings.surahs,
                                1 to strings.juz,
                                2 to strings.hizb,
                                3 to strings.page
                            ).forEach { (tabIdx, label) ->
                                FilledTonalButton(
                                    onClick = { onOpenNavigator(tabIdx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_nav_$tabIdx"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickRefInput,
                                onValueChange = {
                                    quickRefInput = it
                                    refError = false
                                },
                                placeholder = { Text(strings.jumpPlaceholder, style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                isError = refError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        val ok = onJumpReference(quickRefInput)
                                        refError = !ok
                                        if (ok) quickRefInput = ""
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_jump_input")
                            )
                            Button(
                                onClick = {
                                    val ok = onJumpReference(quickRefInput)
                                    refError = !ok
                                    if (ok) quickRefInput = ""
                                },
                                modifier = Modifier.testTag("quick_jump_go_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.go)
                            }
                        }
                    }
                }
            }

            // 4. Gentle Reading Progress Summary Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlans() },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.completion,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${strings.streakDays}: ${readingStats.currentStreak}  •  ${(readingStats.completionPercent * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = strings.plansTitle,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { readingStats.completionPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // 5. Widget tip pill
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(strings.widgetTipTitle, style = MaterialTheme.typography.labelLarge)
                            Text(
                                strings.widgetTipBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 6. All 114 Surahs Directory
            item {
                Text(
                    text = "${strings.surahs} (114)",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(surahs, key = { it.number }) { surah ->
                SurahListRow(
                    surah = surah,
                    arabicFontFamily = preferences.arabicFont.toFontFamily(),
                    onClick = { onOpenSurah(surah.number, 1) }
                )
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun SurahListRow(
    surah: SurahEntity,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("surah_row_${surah.number}"),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, noorColors.cardBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = surah.number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.nameEnglish,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = surah.nameArabic,
                        fontFamily = arabicFontFamily,
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${strings.page} ${surah.startPage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
