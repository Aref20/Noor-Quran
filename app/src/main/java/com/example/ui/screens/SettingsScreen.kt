package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.audio.PackDownloadProgress
import com.example.data.cloud.GoogleAuthHelper
import com.example.data.local.AccentPalette
import com.example.data.local.AppThemeMode
import com.example.data.local.AudioDownloadEntity
import com.example.data.local.QuranArabicFont
import com.example.data.local.ReadingMode
import com.example.data.local.TranslationEditionEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.ReciterCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.accentSwatchColor
import com.example.ui.viewmodel.CloudSyncUiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    translationEditions: List<TranslationEditionEntity>,
    downloadingEditions: Set<String>,
    audioDownloads: List<AudioDownloadEntity>,
    activePackDownload: PackDownloadProgress?,
    bundledAyahCount: (String) -> Int,
    currentUser: FirebaseUser?,
    cloudSyncState: CloudSyncUiState,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetOpenDirectToLastRead: (Boolean) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onSetArabicFont: (QuranArabicFont) -> Unit,
    onSetArabicSize: (Int) -> Unit,
    onSetTranslationSize: (Int) -> Unit,
    onSetUiLanguage: (String) -> Unit,
    onSelectReciter: (String) -> Unit,
    onDownloadJuzAmmaPack: (String) -> Unit,
    onDownloadFullQuranPack: (String) -> Unit,
    onCancelPackDownload: () -> Unit,
    onToggleTranslationEdition: (String, Boolean) -> Unit,
    onDownloadTranslationEdition: (TranslationEditionEntity) -> Unit,
    onDeleteTranslationEdition: (TranslationEditionEntity) -> Unit,
    onBackupToCloud: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(strings.tabSettings, style = MaterialTheme.typography.headlineMedium)
            }

            // 1. Privacy & No-Ads Assurance
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(strings.privacyTitle, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                strings.privacyBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Bilingual Interface Language Switch (English / Arabic RTL)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = preferences.uiLanguage == "ar",
                                onClick = { onSetUiLanguage("ar") },
                                label = { Text("العربية") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lang_ar_chip")
                            )
                            FilterChip(
                                selected = preferences.uiLanguage == "en",
                                onClick = { onSetUiLanguage("en") },
                                label = { Text("English") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lang_en_chip")
                            )
                        }
                    }
                }
            }

            // 3. Readability, Themes, Accent Colors & Fonts
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(strings.readabilityTitle, style = MaterialTheme.typography.titleMedium)

                        // Reading Mode Preference
                        Text(strings.readingModeTitle, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

                        // Open directly to last read page on launch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = strings.openDirectTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = strings.openDirectSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.openDirectToLastRead,
                                onCheckedChange = onSetOpenDirectToLastRead,
                                modifier = Modifier.testTag("switch_open_direct_last_read")
                            )
                        }

                        HorizontalDivider()

                        // Theme Mode
                        Text(strings.themeTitle, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                AppThemeMode.SYSTEM to strings.themeSystem,
                                AppThemeMode.LIGHT to strings.themeLight,
                                AppThemeMode.SEPIA to strings.themeSepia,
                                AppThemeMode.DARK to strings.themeDark
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Accent Color Swatches (48dp touch targets)
                        Text(strings.accentColorTitle, style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AccentPalette.entries.forEach { palette ->
                                val selected = preferences.accentPalette == palette
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(accentSwatchColor(palette))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onSetAccentPalette(palette) }
                                        .testTag("accent_${palette.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = palette.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // Quranic Script Font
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

            // 4. Offline Translations Manager
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.translationsTitle, style = MaterialTheme.typography.titleMedium)
                        translationEditions.forEach { edition ->
                            val isBusy = edition.id in downloadingEditions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(edition.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${edition.languageName} • ${edition.author}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (edition.downloaded) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = edition.enabled,
                                            onCheckedChange = { onToggleTranslationEdition(edition.id, it) }
                                        )
                                        if (edition.id != "en.sahih") {
                                            IconButton(onClick = { onDeleteTranslationEdition(edition) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onDownloadTranslationEdition(edition) },
                                        enabled = !isBusy
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.download)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }

            // 5. Offline Reciters & Audio Packs Manager
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.offlineRecitersTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.offlineRecitersSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        ReciterCatalog.allReciters.forEach { reciter ->
                            val selected = preferences.selectedReciterId == reciter.id
                            val bundled = bundledAyahCount(reciter.id)
                            val downloadedSurahs = audioDownloads.count { it.reciterId == reciter.id && it.completed }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectReciter(reciter.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else noorColors.cardBorder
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
                                            text = buildString {
                                                append(strings.preinstalledOffline)
                                                append(" ($bundled)")
                                                if (downloadedSurahs > 0) {
                                                    append(" • +$downloadedSurahs ${strings.surahs}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (activePackDownload != null) {
                            Spacer(Modifier.height(4.dp))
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
                                    onClick = { onDownloadJuzAmmaPack(preferences.selectedReciterId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.downloadJuzAmma, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { onDownloadFullQuranPack(preferences.selectedReciterId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.downloadFullQuran, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Optional Cloud Backup & Sync (Google Sign-In via Credential Manager)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(strings.cloudSyncTitle, style = MaterialTheme.typography.titleMedium)
                        }

                        Text(
                            text = strings.cloudSyncSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (currentUser == null) {
                            Button(
                                onClick = {
                                    isSigningIn = true
                                    GoogleAuthHelper.signInWithGoogleInteractive(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onShowToast("Signed in for optional cloud backup")
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            onShowToast(msg)
                                        },
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        },
                                        scope = scope
                                    )
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(strings.signInWithGoogle)
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.signedInAs,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = currentUser.displayName ?: currentUser.email ?: "Google Account",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            GoogleAuthHelper.signOut(credentialManager, scope) {
                                                onShowToast("Signed out — all local data remains offline")
                                            }
                                        },
                                        modifier = Modifier.testTag("google_sign_out_button")
                                    ) {
                                        Icon(Icons.Rounded.Logout, contentDescription = strings.signOut)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onBackupToCloud,
                                    enabled = !cloudSyncState.isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cloud_backup_now_button")
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.backupNow, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onRestoreFromCloud,
                                    enabled = !cloudSyncState.isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cloud_restore_button")
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.restoreFromCloud, maxLines = 1)
                                }
                            }

                            if (cloudSyncState.isBusy) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Syncing...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (!cloudSyncState.statusMessage.isNullOrBlank()) {
                                Text(
                                    text = cloudSyncState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (!cloudSyncState.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = cloudSyncState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}
