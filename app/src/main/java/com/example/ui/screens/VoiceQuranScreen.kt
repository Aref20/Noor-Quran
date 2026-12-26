package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.audio.PackDownloadProgress
import com.example.audio.SleepTimerOption
import com.example.audio.SurahDownloadProgress
import com.example.data.local.ArabicNormalizer
import com.example.data.local.AudioDownloadEntity
import com.example.data.local.SurahEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.ReciterCatalog
import com.example.data.remote.ReciterInfo
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalNoorColors

private enum class VoiceSurahFilter { ALL, OFFLINE, MECCAN, MEDINAN }

/**
 * Dedicated Voice Quran tab with a clear 2-step flow:
 * 1) Choose a Reciter (القارئ)
 * 2) Browse/search all 114 Surahs for that Reciter, play/pause, download offline, or follow in Mushaf.
 */
@Composable
fun VoiceQuranScreen(
    surahs: List<SurahEntity>,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    audioDownloads: List<AudioDownloadEntity>,
    activeAudioDownloads: Map<String, SurahDownloadProgress>,
    activePackDownload: PackDownloadProgress?,
    isSurahBundledOffline: (String, Int, Int) -> Boolean,
    bundledAyahCount: (String) -> Int,
    onSelectReciter: (String) -> Unit,
    onPlaySurah: (reciterId: String, surahNumber: Int) -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onDownloadSurah: (reciterId: String, surahNumber: Int) -> Unit,
    onDeleteSurah: (reciterId: String, surahNumber: Int) -> Unit,
    onDownloadJuzAmmaPack: (reciterId: String) -> Unit,
    onCancelPackDownload: () -> Unit,
    onOpenInMushaf: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    // Null = Step 1 (Choose Reciter); non-null reciterId = Step 2 (Choose Surah for that Reciter)
    var chosenReciterId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = chosenReciterId != null) {
        chosenReciterId = null
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = chosenReciterId,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "voice_quran_step",
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) { reciterId ->
            if (reciterId == null) {
                VoiceReciterPickerStep(
                    surahs = surahs,
                    preferences = preferences,
                    playbackState = playbackState,
                    audioDownloads = audioDownloads,
                    isSurahBundledOffline = isSurahBundledOffline,
                    bundledAyahCount = bundledAyahCount,
                    onChooseReciter = { chosen ->
                        onSelectReciter(chosen.id)
                        chosenReciterId = chosen.id
                    },
                    onTogglePause = onTogglePause,
                    onOpenPlayingReciter = { activeReciterId ->
                        chosenReciterId = activeReciterId
                    }
                )
            } else {
                val reciter = remember(reciterId) { ReciterCatalog.byId(reciterId) }
                VoiceSurahPickerStep(
                    reciter = reciter,
                    surahs = surahs,
                    preferences = preferences,
                    playbackState = playbackState,
                    audioDownloads = audioDownloads,
                    activeAudioDownloads = activeAudioDownloads,
                    activePackDownload = activePackDownload,
                    isSurahBundledOffline = isSurahBundledOffline,
                    onBackToReciters = { chosenReciterId = null },
                    onPlaySurah = { surahNum -> onPlaySurah(reciter.id, surahNum) },
                    onTogglePause = onTogglePause,
                    onSetSpeed = onSetSpeed,
                    onSetSleepTimer = onSetSleepTimer,
                    onDownloadSurah = { surahNum -> onDownloadSurah(reciter.id, surahNum) },
                    onDeleteSurah = { surahNum -> onDeleteSurah(reciter.id, surahNum) },
                    onDownloadJuzAmmaPack = { onDownloadJuzAmmaPack(reciter.id) },
                    onCancelPackDownload = onCancelPackDownload,
                    onOpenInMushaf = onOpenInMushaf
                )
            }
        }
    }
}

@Composable
private fun VoiceReciterPickerStep(
    surahs: List<SurahEntity>,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    audioDownloads: List<AudioDownloadEntity>,
    isSurahBundledOffline: (String, Int, Int) -> Boolean,
    bundledAyahCount: (String) -> Int,
    onChooseReciter: (ReciterInfo) -> Unit,
    onTogglePause: () -> Unit,
    onOpenPlayingReciter: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("voice_reciter_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    noorColors.goldAccent.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.voiceQuranTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.voiceChooseReciterSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Active Now-Playing shortcut card (if audio is running)
        if (playbackState.currentSurahNumber > 0) {
            item {
                val activeReciter = remember(playbackState.reciterId) { ReciterCatalog.byId(playbackState.reciterId) }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenPlayingReciter(activeReciter.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.voiceNowPlaying,
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = "${playbackState.currentSurahName} • ${if (strings.isArabic) activeReciter.nameArabic else activeReciter.nameEnglish}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalIconButton(onClick = onTogglePause) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) strings.pause else strings.play
                            )
                        }
                    }
                }
            }
        }

        // Step 1 Label
        item {
            Text(
                text = if (strings.isArabic) "١. اختر القارئ" else "1. Choose a Reciter",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // All Reciters
        items(ReciterCatalog.allReciters, key = { it.id }) { reciter ->
            val isSelected = preferences.selectedReciterId == reciter.id
            val isPlayingThis = playbackState.isPlaying && playbackState.reciterId == reciter.id
            val offlineSurahCount = remember(reciter.id, surahs, audioDownloads) {
                val downloadedSurahs = audioDownloads
                    .filter { it.reciterId == reciter.id && it.completed }
                    .map { it.surahNumber }
                    .toSet()
                surahs.count { s ->
                    s.number in downloadedSurahs || isSurahBundledOffline(reciter.id, s.number, s.ayahCount)
                }
            }
            val bundledAyahs = remember(reciter.id) { bundledAyahCount(reciter.id) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onChooseReciter(reciter) }
                    .testTag("voice_reciter_${reciter.id}"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPlayingThis) {
                        noorColors.activeVerseBg
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (isPlayingThis || isSelected) 1.5.dp else 1.dp,
                    color = when {
                        isPlayingThis -> MaterialTheme.colorScheme.primary
                        isSelected -> noorColors.goldAccent.copy(alpha = 0.7f)
                        else -> noorColors.cardBorder
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Ornamental Reciter Avatar
                    Surface(
                        shape = CircleShape,
                        color = if (isPlayingThis) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        },
                        border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Rounded.GraphicEq else Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = if (isPlayingThis) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isArabic) reciter.nameArabic else reciter.nameEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "${reciter.nameEnglish} • ${reciter.bitrateLabel}"
                            } else {
                                "${reciter.nameArabic} • ${reciter.style} • ${reciter.bitrateLabel}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    val countLabel = if (offlineSurahCount > 0) {
                                        val num = if (strings.isArabic) ArabicNormalizer.toArabicDigits(offlineSurahCount) else offlineSurahCount.toString()
                                        "$num ${strings.voiceOfflineReadyCount}"
                                    } else if (bundledAyahs > 0) {
                                        strings.preinstalledOffline
                                    } else {
                                        strings.voiceStreamingReady
                                    }
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            if (isPlayingThis) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = strings.voiceNowPlaying,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun VoiceSurahPickerStep(
    reciter: ReciterInfo,
    surahs: List<SurahEntity>,
    preferences: UserPreferences,
    playbackState: AudioPlaybackState,
    audioDownloads: List<AudioDownloadEntity>,
    activeAudioDownloads: Map<String, SurahDownloadProgress>,
    activePackDownload: PackDownloadProgress?,
    isSurahBundledOffline: (String, Int, Int) -> Boolean,
    onBackToReciters: () -> Unit,
    onPlaySurah: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onDeleteSurah: (Int) -> Unit,
    onDownloadJuzAmmaPack: () -> Unit,
    onCancelPackDownload: () -> Unit,
    onOpenInMushaf: (Int, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    var query by rememberSaveable(reciter.id) { mutableStateOf("") }
    var filter by rememberSaveable(reciter.id) { mutableStateOf(VoiceSurahFilter.ALL) }
    var showTimerRow by remember { mutableStateOf(false) }

    val downloadedSurahSet = remember(audioDownloads, reciter.id) {
        audioDownloads
            .filter { it.reciterId == reciter.id && it.completed }
            .map { it.surahNumber }
            .toSet()
    }

    val filteredSurahs = remember(surahs, query, filter, downloadedSurahSet, reciter.id) {
        val trimmed = query.trim()
        val normQuery = ArabicNormalizer.normalize(trimmed)
        val numQuery = trimmed.toIntOrNull()
        surahs.filter { surah ->
            val passesFilter = when (filter) {
                VoiceSurahFilter.ALL -> true
                VoiceSurahFilter.OFFLINE -> surah.number in downloadedSurahSet ||
                    isSurahBundledOffline(reciter.id, surah.number, surah.ayahCount)
                VoiceSurahFilter.MECCAN -> surah.revelationType.equals("Meccan", ignoreCase = true)
                VoiceSurahFilter.MEDINAN -> !surah.revelationType.equals("Meccan", ignoreCase = true)
            }
            if (!passesFilter) return@filter false
            if (trimmed.isEmpty()) return@filter true
            (numQuery != null && surah.number == numQuery) ||
                surah.nameEnglish.contains(trimmed, ignoreCase = true) ||
                surah.englishMeaning.contains(trimmed, ignoreCase = true) ||
                ArabicNormalizer.normalize(surah.nameArabic).contains(normQuery)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("voice_surah_list_container")
    ) {
        // Sticky Chosen Reciter Bar with Change Reciter button + quick audio tools
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackToReciters,
                        modifier = Modifier.testTag("voice_back_to_reciters")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.voiceChangeReciter
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isArabic) reciter.nameArabic else reciter.nameEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "٢. اختر السورة للاستماع • ${reciter.bitrateLabel}"
                            } else {
                                "2. Choose a Surah • ${reciter.bitrateLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldAccent
                        )
                    }

                    TextButton(onClick = onBackToReciters) {
                        Text(strings.voiceChangeReciter, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Quick Speed & Sleep Timer Controls Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(listOf(0.75f, 1.0f, 1.25f, 1.5f)) { speed ->
                        FilterChip(
                            selected = preferences.playbackSpeed == speed,
                            onClick = { onSetSpeed(speed) },
                            label = { Text("${speed}x", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = playbackState.sleepTimerOption != SleepTimerOption.OFF || showTimerRow,
                            onClick = { showTimerRow = !showTimerRow },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                val timerTxt = when {
                                    playbackState.sleepTimerOption == SleepTimerOption.END_OF_SURAH -> strings.endOfSurah
                                    playbackState.sleepTimerOption.minutes != null -> "${playbackState.sleepTimerOption.minutes}m"
                                    else -> strings.sleepTimer
                                }
                                Text(timerTxt, style = MaterialTheme.typography.labelSmall)
                            }
                        )
                    }
                    item {
                        if (activePackDownload != null && activePackDownload.reciterId == reciter.id) {
                            OutlinedButton(
                                onClick = onCancelPackDownload,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    "${strings.cancelDownload} (${activePackDownload.completedSurahs}/${activePackDownload.totalSurahs})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDownloadJuzAmmaPack,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.downloadJuzAmma, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (showTimerRow) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SleepTimerOption.entries) { opt ->
                            val label = when (opt) {
                                SleepTimerOption.OFF -> strings.off
                                SleepTimerOption.END_OF_SURAH -> strings.endOfSurah
                                else -> "${opt.minutes}m"
                            }
                            FilterChip(
                                selected = playbackState.sleepTimerOption == opt,
                                onClick = {
                                    onSetSleepTimer(opt)
                                    showTimerRow = false
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (activePackDownload != null && activePackDownload.reciterId == reciter.id) {
                    LinearProgressIndicator(
                        progress = {
                            if (activePackDownload.totalSurahs > 0) {
                                activePackDownload.completedSurahs.toFloat() / activePackDownload.totalSurahs.toFloat()
                            } else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                // Search Surah Box + Filter Chips
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.voiceSearchSurahHint, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val chips = listOf(
                        VoiceSurahFilter.ALL to "${strings.voiceFilterAll} (${surahs.size})",
                        VoiceSurahFilter.OFFLINE to strings.voiceFilterOffline,
                        VoiceSurahFilter.MECCAN to strings.meccan,
                        VoiceSurahFilter.MEDINAN to strings.medinan
                    )
                    items(chips) { (mode, label) ->
                        FilterChip(
                            selected = filter == mode,
                            onClick = { filter = mode },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // 114 Surahs List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("voice_surahs_lazy_column"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredSurahs, key = { it.number }) { surah ->
                val isPlayingThisSurah = playbackState.reciterId == reciter.id &&
                    playbackState.currentSurahNumber == surah.number &&
                    (playbackState.isPlaying || playbackState.isBuffering)
                val isActivePaused = playbackState.reciterId == reciter.id &&
                    playbackState.currentSurahNumber == surah.number &&
                    !playbackState.isPlaying && !playbackState.isBuffering
                val isBundled = remember(reciter.id, surah.number) {
                    isSurahBundledOffline(reciter.id, surah.number, surah.ayahCount)
                }
                val isDownloaded = surah.number in downloadedSurahSet
                val isOfflineReady = isBundled || isDownloaded
                val progress = activeAudioDownloads["${reciter.id}:${surah.number}"]

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (isPlayingThisSurah || isActivePaused) {
                                onTogglePause()
                            } else {
                                onPlaySurah(surah.number)
                            }
                        }
                        .testTag("voice_surah_${surah.number}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPlayingThisSurah || isActivePaused) {
                            noorColors.activeVerseBg
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isPlayingThisSurah || isActivePaused) 1.5.dp else 1.dp,
                        color = if (isPlayingThisSurah || isActivePaused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            noorColors.cardBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Surah Number Medallion
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPlayingThisSurah) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (strings.isArabic) {
                                        ArabicNormalizer.toArabicDigits(surah.number)
                                    } else {
                                        surah.number.toString()
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isPlayingThisSurah) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Surah Title & Metadata
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (strings.isArabic) surah.nameArabic else surah.nameEnglish,
                                    fontFamily = if (strings.isArabic) AmiriQuranFontFamily else null,
                                    fontSize = if (strings.isArabic) 19.sp else 16.sp,
                                    fontWeight = if (strings.isArabic) FontWeight.Normal else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isOfflineReady) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.downloadedOffline,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            val revLabel = if (surah.revelationType.equals("Meccan", ignoreCase = true)) {
                                strings.meccan
                            } else {
                                strings.medinan
                            }
                            val ayahCountDisp = if (strings.isArabic) {
                                ArabicNormalizer.toArabicDigits(surah.ayahCount)
                            } else {
                                surah.ayahCount.toString()
                            }
                            val subtitle = if (isPlayingThisSurah || isActivePaused) {
                                val currentAy = if (strings.isArabic) {
                                    "الآية ${ArabicNormalizer.toArabicDigits(playbackState.currentAyahNumber)} من $ayahCountDisp"
                                } else {
                                    "Ayah ${playbackState.currentAyahNumber} / $ayahCountDisp"
                                }
                                "$currentAy • $revLabel"
                            } else {
                                val secondaryName = if (strings.isArabic) surah.nameEnglish else surah.nameArabic
                                "$secondaryName • $ayahCountDisp ${strings.versesLabel} • $revLabel"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isPlayingThisSurah) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Action Icons: Follow in Mushaf (if active), Download/Delete, Play/Pause
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isPlayingThisSurah || isActivePaused) {
                                IconButton(
                                    onClick = {
                                        onOpenInMushaf(surah.number, playbackState.currentAyahNumber.coerceAtLeast(1))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = strings.voiceFollowInMushaf,
                                        tint = noorColors.goldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            when {
                                progress != null -> {
                                    Box(
                                        modifier = Modifier.size(38.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            progress = {
                                                if (progress.total > 0) progress.downloaded.toFloat() / progress.total else 0f
                                            },
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                }
                                isDownloaded && !isBundled -> {
                                    IconButton(onClick = { onDeleteSurah(surah.number) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = strings.deleteAudio,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                !isOfflineReady -> {
                                    IconButton(onClick = { onDownloadSurah(surah.number) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = strings.downloadSurah,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    if (isPlayingThisSurah || isActivePaused) {
                                        onTogglePause()
                                    } else {
                                        onPlaySurah(surah.number)
                                    }
                                }
                            ) {
                                if (isPlayingThisSurah && playbackState.isBuffering) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = if (isPlayingThisSurah) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlayingThisSurah) strings.pause else strings.play,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
