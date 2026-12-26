package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.audio.PackDownloadProgress
import com.example.audio.SleepTimerOption
import com.example.audio.SurahDownloadProgress
import com.example.data.local.AppThemeMode
import com.example.data.local.AyahDisplayItem
import com.example.data.local.BookmarkCollectionEntity
import com.example.data.local.QuranArabicFont
import com.example.data.local.ReadingMode
import com.example.data.local.SurahEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.ReciterCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.toFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranNavigatorSheet(
    initialTab: Int,
    surahs: List<SurahEntity>,
    arabicFont: QuranArabicFont,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onSelectHizb: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onJumpReference: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var surahFilter by remember { mutableStateOf("") }
    var refInput by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(strings.quickNavigate, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))

            // Quick Surah:Ayah Jump
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = refInput,
                    onValueChange = { refInput = it },
                    placeholder = { Text(strings.jumpPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (onJumpReference(refInput)) onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) { Text(strings.go) }
            }

            Spacer(Modifier.height(12.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.surahs) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.juz) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.hizb) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(strings.page) })
            }
            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    OutlinedTextField(
                        value = surahFilter,
                        onValueChange = { surahFilter = it },
                        placeholder = { Text(strings.searchSurahs) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    val filtered = remember(surahs, surahFilter) {
                        val q = surahFilter.trim().lowercase()
                        if (q.isEmpty()) surahs
                        else surahs.filter {
                            it.nameEnglish.lowercase().contains(q) ||
                                it.englishMeaning.lowercase().contains(q) ||
                                it.nameArabic.contains(q) ||
                                it.number.toString() == q
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.number }) { surah ->
                            SurahListRow(
                                surah = surah,
                                arabicFontFamily = arabicFont.toFontFamily(),
                                onClick = {
                                    onSelectSurah(surah.number)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
                1 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.heightIn(max = 360.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..30).toList()) { juz ->
                            OutlinedButton(
                                onClick = {
                                    onSelectJuz(juz)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("${strings.juz} $juz")
                            }
                        }
                    }
                }
                2 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.heightIn(max = 360.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..60).toList()) { hizb ->
                            OutlinedButton(
                                onClick = {
                                    onSelectHizb(hizb)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Text("${strings.hizb} $hizb", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                3 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                            placeholder = { Text("1 – 604") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val p = pageInput.toIntOrNull()
                                if (p != null && p in 1..604) {
                                    onSelectPage(p)
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(strings.go) }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.heightIn(max = 300.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..604 step 10).toList()) { page ->
                            OutlinedButton(
                                onClick = {
                                    onSelectPage(page)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text("p.$page", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseActionsSheet(
    item: AyahDisplayItem,
    collections: List<BookmarkCollectionEntity>,
    onPlayFromHere: () -> Unit,
    onSaveToCollection: (String) -> Unit,
    onSaveNote: (String) -> Unit,
    onReflectInJournal: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var noteText by remember(item.ayah.globalNumber) { mutableStateOf(item.noteContent ?: "") }
    var editingNote by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${item.surahNameEnglish} ${item.ayah.surahNumber}:${item.ayah.ayahNumber}",
                style = MaterialTheme.typography.headlineSmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onPlayFromHere(); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.playFromHere, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onShare(); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.share)
                }
            }

            // Bookmark Collections
            Text(strings.collections, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(collections, key = { it.id }) { col ->
                    FilterChip(
                        selected = item.bookmarked && col.id == "col_favorites",
                        onClick = { onSaveToCollection(col.id); onDismiss() },
                        leadingIcon = {
                            Icon(
                                imageVector = if (item.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(col.name) }
                    )
                }
            }

            HorizontalDivider()

            // Private Personal Note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.noteContent.isNullOrBlank()) strings.addNote else strings.editNote,
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedButton(onClick = { editingNote = !editingNote }) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (editingNote) strings.cancel else strings.editNote)
                }
            }

            if (editingNote) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Private reflection or study note...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveNote(noteText); onDismiss() },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(strings.save)
                }
            } else if (!item.noteContent.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = item.noteContent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onReflectInJournal(); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.reflectInJournal, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopy(); onDismiss() }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.copyVerse)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioControlsSheet(
    surah: SurahEntity?,
    playbackState: AudioPlaybackState,
    selectedReciterId: String,
    isCurrentSurahBundled: Boolean,
    isCurrentSurahDownloaded: Boolean,
    downloadProgress: SurahDownloadProgress?,
    activePackDownload: PackDownloadProgress?,
    bundledAyahCount: (String) -> Int,
    onSelectReciter: (String) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetRepeatCount: (Int) -> Unit,
    onPlayRange: (Int, Int) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onDownloadSurah: () -> Unit,
    onDownloadJuzAmmaPack: () -> Unit,
    onDownloadFullQuranPack: () -> Unit,
    onCancelPackDownload: () -> Unit,
    onDeleteSurahAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val maxAyah = surah?.ayahCount ?: 7
    var startRangeText by remember(surah?.number) { mutableStateOf("1") }
    var endRangeText by remember(surah?.number) { mutableStateOf(minOf(maxAyah, 7).toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(strings.audioControls, style = MaterialTheme.typography.headlineSmall)

            // Offline Download for current Surah
            if (surah != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (strings.isArabic) surah.nameArabic else surah.nameEnglish} (${surah.ayahCount} ${strings.versesLabel})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = when {
                                        downloadProgress != null -> "${strings.downloading} ${downloadProgress.downloaded}/${downloadProgress.total}"
                                        isCurrentSurahBundled -> strings.preinstalledOffline
                                        isCurrentSurahDownloaded -> strings.downloadedOffline
                                        else -> strings.downloadSurah
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCurrentSurahDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isCurrentSurahDownloaded) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = strings.downloadedOffline,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    if (!isCurrentSurahBundled) {
                                        IconButton(onClick = onDeleteSurahAudio) {
                                            Icon(Icons.Rounded.Delete, contentDescription = strings.deleteAudio)
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onDownloadSurah,
                                    enabled = downloadProgress == null,
                                    modifier = Modifier.testTag("download_surah_audio_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.download)
                                }
                            }
                        }
                        if (downloadProgress != null && downloadProgress.total > 0) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { downloadProgress.downloaded.toFloat() / downloadProgress.total.toFloat() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Reciter Selector (all 6 include built-in offline audio)
            Text(strings.reciter, style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReciterCatalog.allReciters.forEach { reciter ->
                    val selected = reciter.id == selectedReciterId
                    val bundledCount = bundledAyahCount(reciter.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectReciter(reciter.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isArabic) reciter.nameArabic else reciter.nameEnglish,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${if (strings.isArabic) reciter.nameEnglish else reciter.nameArabic} • ${strings.preinstalledOffline} ($bundledCount)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // One-tap Offline Audio Packs for the selected reciter
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activePackDownload != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activePackDownload.label}: ${activePackDownload.completedSurahs}/${activePackDownload.totalSurahs}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(onClick = onCancelPackDownload) {
                                Text(strings.cancelDownload)
                            }
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (activePackDownload.totalSurahs > 0) {
                                    activePackDownload.completedSurahs.toFloat() / activePackDownload.totalSurahs.toFloat()
                                } else 0f
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onDownloadJuzAmmaPack,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.downloadJuzAmma, style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = onDownloadFullQuranPack,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.downloadFullQuran, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Playback Speed
            Text(strings.speed, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                    FilterChip(
                        selected = playbackState.playbackSpeed == speed,
                        onClick = { onSetSpeed(speed) },
                        label = { Text("${speed}x") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Repeat Single Verse
            Text(strings.repeatVerse, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "1x", 2 to "2x", 3 to "3x", 5 to "5x", -1 to "∞").forEach { (count, label) ->
                    FilterChip(
                        selected = playbackState.repeatAyahCount == count,
                        onClick = { onSetRepeatCount(count) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Repeat Range of Verses (Hifz Loop)
            Text(strings.repeatRange, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = startRangeText,
                    onValueChange = { startRangeText = it.filter(Char::isDigit).take(3) },
                    label = { Text("From") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endRangeText,
                    onValueChange = { endRangeText = it.filter(Char::isDigit).take(3) },
                    label = { Text("To") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val s = (startRangeText.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
                        val e = (endRangeText.toIntOrNull() ?: maxAyah).coerceIn(1, maxAyah)
                        onPlayRange(minOf(s, e), maxOf(s, e))
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.play)
                }
            }

            // Sleep Timer
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(strings.sleepTimer, style = MaterialTheme.typography.titleSmall)
                if (playbackState.sleepRemainingSeconds > 0L) {
                    Spacer(Modifier.width(8.dp))
                    val m = playbackState.sleepRemainingSeconds / 60
                    val s = playbackState.sleepRemainingSeconds % 60
                    Text(
                        text = String.format("%02d:%02d", m, s),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SleepTimerOption.entries) { option ->
                    val label = when (option) {
                        SleepTimerOption.OFF -> strings.off
                        SleepTimerOption.END_OF_SURAH -> strings.endOfSurah
                        else -> "${option.minutes}m"
                    }
                    FilterChip(
                        selected = playbackState.sleepTimerOption == option,
                        onClick = { onSetSleepTimer(option) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickReadabilitySheet(
    preferences: UserPreferences,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetArabicFont: (QuranArabicFont) -> Unit,
    onSetArabicSize: (Int) -> Unit,
    onSetTranslationSize: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.readabilityTitle, style = MaterialTheme.typography.headlineSmall)

            Text(strings.readingModeTitle, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ReadingMode.MUSHAF_PAGE to strings.modeMushafPage,
                    ReadingMode.VERSE_CARDS to strings.modeVerseCards,
                    ReadingMode.CONTINUOUS_FLOW to strings.modeContinuousFlow
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = preferences.readingMode == mode,
                        onClick = { onSetReadingMode(mode) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(strings.themeTitle, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AppThemeMode.LIGHT to strings.themeLight,
                    AppThemeMode.SEPIA to strings.themeSepia,
                    AppThemeMode.DARK to strings.themeDark,
                    AppThemeMode.SYSTEM to strings.themeSystem
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onSetThemeMode(mode) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(strings.arabicFontTitle, style = MaterialTheme.typography.titleSmall)
            val fontOptions = listOf(
                QuranArabicFont.KFGQPC_HAFS to if (strings.isArabic) "مصحف المدينة" else "Madani Hafs",
                QuranArabicFont.AMIRI_QURAN to if (strings.isArabic) "الأميري" else "Amiri Quran",
                QuranArabicFont.SCHEHERAZADE to if (strings.isArabic) "شهرزاد" else "Scheherazade",
                QuranArabicFont.NOTO_NASKH to if (strings.isArabic) "نسخ نوتو" else "Noto Naskh"
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                fontOptions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (font, label) ->
                            FilterChip(
                                selected = preferences.arabicFont == font,
                                onClick = { onSetArabicFont(font) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Text("${strings.arabicSizeTitle}: ${preferences.arabicFontSizeSp}sp", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = preferences.arabicFontSizeSp.toFloat(),
                onValueChange = { onSetArabicSize(it.toInt()) },
                valueRange = 20f..44f
            )

            Text("${strings.translationSizeTitle}: ${preferences.translationFontSizeSp}sp", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = preferences.translationFontSizeSp.toFloat(),
                onValueChange = { onSetTranslationSize(it.toInt()) },
                valueRange = 12f..24f
            )
        }
    }
}
