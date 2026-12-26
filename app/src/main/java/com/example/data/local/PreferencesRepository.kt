package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_quran_prefs")

enum class AppThemeMode { SYSTEM, LIGHT, SEPIA, DARK }
enum class AccentPalette { EMERALD, SAPPHIRE, GOLD, TERRACOTTA, PLUM }
enum class QuranArabicFont { KFGQPC_HAFS, AMIRI_QURAN, SCHEHERAZADE, NOTO_NASKH }
enum class ReadingMode { MUSHAF_PAGE, VERSE_CARDS, CONTINUOUS_FLOW }

data class UserPreferences(
    val lastSurah: Int = 1,
    val lastAyah: Int = 1,
    val lastPage: Int = 1,
    val savedBookmarkPage: Int = 0, // 0 = not pinned yet; 1..604 = user's pinned Mushaf silk ribbon
    val savedBookmarkSurah: Int = 1,
    val savedBookmarkAyah: Int = 1,
    val openDirectToLastRead: Boolean = true,
    val readingMode: ReadingMode = ReadingMode.MUSHAF_PAGE,
    val showTranslation: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val arabicFont: QuranArabicFont = QuranArabicFont.KFGQPC_HAFS,
    val arabicFontSizeSp: Int = 28,
    val translationFontSizeSp: Int = 15,
    val uiLanguage: String = "ar",
    val selectedReciterId: String = "Alafasy_128kbps",
    val playbackSpeed: Float = 1.0f,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 30
) {
    val hasSavedRibbon: Boolean get() = savedBookmarkPage in 1..604
    val resumePage: Int get() = if (hasSavedRibbon) savedBookmarkPage else lastPage
    val resumeSurah: Int get() = if (hasSavedRibbon) savedBookmarkSurah else lastSurah
    val resumeAyah: Int get() = if (hasSavedRibbon) savedBookmarkAyah else lastAyah
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PAGE = intPreferencesKey("last_page")
        val SAVED_BOOKMARK_PAGE = intPreferencesKey("saved_bookmark_page")
        val SAVED_BOOKMARK_SURAH = intPreferencesKey("saved_bookmark_surah")
        val SAVED_BOOKMARK_AYAH = intPreferencesKey("saved_bookmark_ayah")
        val OPEN_DIRECT_TO_LAST_READ = booleanPreferencesKey("open_direct_to_last_read")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
        val ARABIC_FONT_SIZE = intPreferencesKey("arabic_font_size")
        val TRANSLATION_FONT_SIZE = intPreferencesKey("translation_font_size")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            lastSurah = (prefs[Keys.LAST_SURAH] ?: 1).coerceIn(1, 114),
            lastAyah = (prefs[Keys.LAST_AYAH] ?: 1).coerceIn(1, 286),
            lastPage = (prefs[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            savedBookmarkPage = (prefs[Keys.SAVED_BOOKMARK_PAGE] ?: 0).coerceIn(0, 604),
            savedBookmarkSurah = (prefs[Keys.SAVED_BOOKMARK_SURAH] ?: 1).coerceIn(1, 114),
            savedBookmarkAyah = (prefs[Keys.SAVED_BOOKMARK_AYAH] ?: 1).coerceIn(1, 286),
            openDirectToLastRead = prefs[Keys.OPEN_DIRECT_TO_LAST_READ] ?: true,
            readingMode = ReadingMode.entries.firstOrNull { it.name == prefs[Keys.READING_MODE] } ?: ReadingMode.MUSHAF_PAGE,
            showTranslation = prefs[Keys.SHOW_TRANSLATION] ?: true,
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.SYSTEM,
            accentPalette = AccentPalette.entries.firstOrNull { it.name == prefs[Keys.ACCENT_PALETTE] } ?: AccentPalette.EMERALD,
            arabicFont = QuranArabicFont.entries.firstOrNull { it.name == prefs[Keys.ARABIC_FONT] } ?: QuranArabicFont.KFGQPC_HAFS,
            arabicFontSizeSp = (prefs[Keys.ARABIC_FONT_SIZE] ?: 28).coerceIn(18, 48),
            translationFontSizeSp = (prefs[Keys.TRANSLATION_FONT_SIZE] ?: 15).coerceIn(12, 28),
            uiLanguage = if (prefs[Keys.UI_LANGUAGE] == "en") "en" else "ar",
            selectedReciterId = prefs[Keys.RECITER_ID] ?: "Alafasy_128kbps",
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 7).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 30).coerceIn(0, 59)
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun updateLastRead(surah: Int, ayah: Int, page: Int) {
        context.dataStore.edit {
            it[Keys.LAST_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_AYAH] = ayah.coerceIn(1, 286)
            it[Keys.LAST_PAGE] = page.coerceIn(1, 604)
        }
    }

    suspend fun saveReadingRibbon(surah: Int, ayah: Int, page: Int) {
        val safeSurah = surah.coerceIn(1, 114)
        val safeAyah = ayah.coerceIn(1, 286)
        val safePage = page.coerceIn(1, 604)
        context.dataStore.edit {
            it[Keys.SAVED_BOOKMARK_SURAH] = safeSurah
            it[Keys.SAVED_BOOKMARK_AYAH] = safeAyah
            it[Keys.SAVED_BOOKMARK_PAGE] = safePage
            it[Keys.LAST_SURAH] = safeSurah
            it[Keys.LAST_AYAH] = safeAyah
            it[Keys.LAST_PAGE] = safePage
        }
    }

    suspend fun clearReadingRibbon() {
        context.dataStore.edit {
            it[Keys.SAVED_BOOKMARK_PAGE] = 0
        }
    }

    suspend fun setOpenDirectToLastRead(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OPEN_DIRECT_TO_LAST_READ] = enabled }
    }

    suspend fun setReadingMode(mode: ReadingMode) {
        context.dataStore.edit { it[Keys.READING_MODE] = mode.name }
    }

    suspend fun setShowTranslation(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TRANSLATION] = show }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setArabicFont(font: QuranArabicFont) {
        context.dataStore.edit { it[Keys.ARABIC_FONT] = font.name }
    }

    suspend fun setArabicFontSize(sizeSp: Int) {
        context.dataStore.edit { it[Keys.ARABIC_FONT_SIZE] = sizeSp.coerceIn(18, 48) }
    }

    suspend fun setTranslationFontSize(sizeSp: Int) {
        context.dataStore.edit { it[Keys.TRANSLATION_FONT_SIZE] = sizeSp.coerceIn(12, 28) }
    }

    suspend fun setUiLanguage(lang: String) {
        context.dataStore.edit { it[Keys.UI_LANGUAGE] = if (lang == "en") "en" else "ar" }
    }

    suspend fun setReciterId(reciterId: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun applyRestoredPreferences(prefs: UserPreferences) {
        context.dataStore.edit {
            it[Keys.LAST_SURAH] = prefs.lastSurah.coerceIn(1, 114)
            it[Keys.LAST_AYAH] = prefs.lastAyah.coerceIn(1, 286)
            it[Keys.LAST_PAGE] = prefs.lastPage.coerceIn(1, 604)
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.ACCENT_PALETTE] = prefs.accentPalette.name
            it[Keys.ARABIC_FONT] = prefs.arabicFont.name
            it[Keys.ARABIC_FONT_SIZE] = prefs.arabicFontSizeSp.coerceIn(18, 48)
            it[Keys.TRANSLATION_FONT_SIZE] = prefs.translationFontSizeSp.coerceIn(12, 28)
            it[Keys.UI_LANGUAGE] = if (prefs.uiLanguage == "en") "en" else "ar"
            it[Keys.RECITER_ID] = prefs.selectedReciterId
        }
    }
}
