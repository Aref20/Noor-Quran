package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ArabicNormalizer
import com.example.data.local.BookmarkCollectionEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.SurahEntity
import com.example.data.local.VerseNoteEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    surahs: List<SurahEntity>,
    collections: List<BookmarkCollectionEntity>,
    bookmarks: List<BookmarkEntity>,
    notes: List<VerseNoteEntity>,
    journalEntries: List<JournalEntryEntity>,
    prefillJournalVerse: Pair<Int, Int>?,
    onPrefillHandled: () -> Unit,
    onOpenVerse: (Int, Int) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSaveJournalEntry: (String?, String, String, String, Int, Int) -> Unit,
    onDeleteJournalEntry: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Bookmarks, 1=Notes, 2=Journal
    var selectedCollectionId by remember { mutableStateOf<String?>(null) }
    var notesFilterQuery by remember { mutableStateOf("") }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var showJournalDialog by remember { mutableStateOf(false) }
    var journalInitialVerse by remember { mutableStateOf("") }

    LaunchedEffect(prefillJournalVerse) {
        if (prefillJournalVerse != null) {
            selectedTab = 2
            journalInitialVerse = "${prefillJournalVerse.first}:${prefillJournalVerse.second}"
            showJournalDialog = true
            onPrefillHandled()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(strings.tabLibrary, style = MaterialTheme.typography.headlineMedium)
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.bookmarksTab) },
                    modifier = Modifier.testTag("library_tab_bookmarks")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.notesTab) },
                    modifier = Modifier.testTag("library_tab_notes")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.journalTab) },
                    modifier = Modifier.testTag("library_tab_journal")
                )
            }

            when (selectedTab) {
                0 -> {
                    // Bookmarks & Named Collections
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedCollectionId == null,
                                        onClick = { selectedCollectionId = null },
                                        label = { Text("${strings.allBookmarks} (${bookmarks.size})") }
                                    )
                                }
                                items(collections, key = { it.id }) { col ->
                                    val count = bookmarks.count { it.collectionId == col.id }
                                    FilterChip(
                                        selected = selectedCollectionId == col.id,
                                        onClick = { selectedCollectionId = col.id },
                                        label = { Text("${col.name} ($count)") }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { showNewCollectionDialog = true },
                                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(strings.newCollection) },
                                        modifier = Modifier.testTag("new_collection_chip")
                                    )
                                }
                            }
                        }

                        val filteredBookmarks = if (selectedCollectionId == null) {
                            bookmarks
                        } else {
                            bookmarks.filter { it.collectionId == selectedCollectionId }
                        }

                        if (filteredBookmarks.isEmpty()) {
                            item {
                                EmptyLibraryCard(
                                    icon = Icons.Rounded.Bookmark,
                                    title = strings.bookmarksTab,
                                    body = "Tap the bookmark icon on any verse in the reader to save it into your collections."
                                )
                            }
                        } else {
                            items(filteredBookmarks, key = { it.id }) { bm ->
                                val surah = surahMap[bm.surahNumber]
                                val colName = collections.firstOrNull { it.id == bm.collectionId }?.name ?: "Favorites"
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenVerse(bm.surahNumber, bm.ayahNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, noorColors.cardBorder),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${surah?.let { if (strings.isArabic) it.nameArabic else it.nameEnglish } ?: "${bm.surahNumber}"} ${bm.surahNumber}:${bm.ayahNumber}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "$colName • ${dateFormat.format(Date(bm.createdAtMillis))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }

                1 -> {
                    // Private Searchable Notes
                    val filteredNotes = remember(notes, notesFilterQuery) {
                        val q = notesFilterQuery.trim().lowercase()
                        if (q.isEmpty()) notes
                        else notes.filter { it.content.lowercase().contains(q) }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = notesFilterQuery,
                                onValueChange = { notesFilterQuery = it },
                                placeholder = { Text(strings.searchNotes) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (filteredNotes.isEmpty()) {
                            item {
                                EmptyLibraryCard(
                                    icon = Icons.Rounded.EditNote,
                                    title = strings.notesTab,
                                    body = if (strings.isArabic) {
                                        "ملاحظاتك الخاصة محفوظة بسرية على جهازك وقابلة للبحث. اضغط على خيارات أي آية لإضافة ملاحظة."
                                    } else {
                                        "Your personal study notes are private on this device and fully searchable. Tap the menu on any verse to add a note."
                                    }
                                )
                            }
                        } else {
                            items(filteredNotes, key = { it.id }) { note ->
                                val surah = surahMap[note.surahNumber]
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenVerse(note.surahNumber, note.ayahNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, noorColors.cardBorder),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "${surah?.let { if (strings.isArabic) it.nameArabic else it.nameEnglish } ?: "${note.surahNumber}"} ${note.surahNumber}:${note.ayahNumber}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = dateFormat.format(Date(note.updatedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }

                2 -> {
                    // Reflection Journal
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (journalEntries.isEmpty()) {
                            item {
                                EmptyLibraryCard(
                                    icon = Icons.Rounded.AutoStories,
                                    title = strings.journalTab,
                                    body = if (strings.isArabic) {
                                        "دوّن خواطرك وتدبراتك الروحانية المؤرخة، مع إمكانية ربطها بأي آية من القرآن الكريم."
                                    } else {
                                        "Capture dated spiritual thoughts, gratitude, and quiet reflections — optionally linked to verses in the Quran."
                                    }
                                )
                            }
                        } else {
                            items(journalEntries, key = { it.id }) { entry ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, noorColors.cardBorder)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(dateFormat.format(Date(entry.updatedAtMillis)))
                                                        if (entry.moodTag.isNotBlank()) append(" • ${entry.moodTag}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteJournalEntry(entry.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(entry.body, style = MaterialTheme.typography.bodyMedium)
                                        if (entry.linkedSurah in 1..114 && entry.linkedAyah > 0) {
                                            val linkedName = surahMap[entry.linkedSurah]?.let {
                                                if (strings.isArabic) it.nameArabic else it.nameEnglish
                                            } ?: "${entry.linkedSurah}"
                                            Spacer(Modifier.height(10.dp))
                                            FilterChip(
                                                selected = true,
                                                onClick = { onOpenVerse(entry.linkedSurah, entry.linkedAyah) },
                                                label = { Text("$linkedName ${entry.linkedSurah}:${entry.linkedAyah}") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(92.dp)) }
                    }
                }
            }
        }

        if (selectedTab == 2) {
            FloatingActionButton(
                onClick = {
                    journalInitialVerse = ""
                    showJournalDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .testTag("new_reflection_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newReflection)
            }
        }
    }

    if (showNewCollectionDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            title = { Text(strings.newCollection) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(strings.collectionNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateCollection(name, "#144D3D")
                        showNewCollectionDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showJournalDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Gratitude") }
        var verseRef by remember(journalInitialVerse) { mutableStateOf(journalInitialVerse) }

        AlertDialog(
            onDismissRequest = { showJournalDialog = false },
            title = { Text(strings.newReflection) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text(strings.reflectionTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Gratitude", "Patience", "Peace", "Hope", "Dua")) { tag ->
                            FilterChip(
                                selected = mood == tag,
                                onClick = { mood = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        placeholder = { Text(strings.reflectionBodyHint) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = verseRef,
                        onValueChange = { verseRef = it },
                        placeholder = { Text(strings.linkVerseOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        val parsed = ArabicNormalizer.parseVerseReference(verseRef)
                        onSaveJournalEntry(
                            null,
                            title,
                            body,
                            mood,
                            parsed?.first ?: 0,
                            parsed?.second ?: 0
                        )
                        showJournalDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showJournalDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
