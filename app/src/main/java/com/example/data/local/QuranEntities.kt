package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val englishMeaning: String,
    val revelationType: String,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int
)

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["surahNumber", "ayahNumber"]),
        Index(value = ["juz"]),
        Index(value = ["hizbQuarter"]),
        Index(value = ["page"]),
        Index(value = ["arabicNormalized"])
    ]
)
data class AyahEntity(
    @PrimaryKey val globalNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val arabicUthmani: String,
    val arabicNormalized: String,
    val juz: Int,
    val hizbQuarter: Int,
    val page: Int,
    val ruku: Int,
    val hasSajda: Boolean
)

@Entity(tableName = "translation_editions")
data class TranslationEditionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val languageCode: String,
    val languageName: String,
    val author: String,
    val downloaded: Boolean,
    val enabled: Boolean
)

@Entity(
    tableName = "ayah_translations",
    primaryKeys = ["editionId", "globalNumber"],
    indices = [Index(value = ["globalNumber"]), Index(value = ["editionId"])]
)
data class AyahTranslationEntity(
    val editionId: String,
    val globalNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String
)

@Entity(tableName = "bookmark_collections")
data class BookmarkCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["globalNumber"]), Index(value = ["collectionId"])]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalNumber: Int,
    val collectionId: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "verse_notes",
    indices = [Index(value = ["globalNumber"], unique = true)]
)
data class VerseNoteEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalNumber: Int,
    val content: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val moodTag: String,
    val dateEpochDay: Long,
    val linkedSurah: Int,
    val linkedAyah: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "reading_plans")
data class ReadingPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val planType: String,
    val dailyTarget: Int,
    val totalTarget: Int,
    val completedAmount: Int,
    val active: Boolean,
    val startEpochDay: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "reading_logs")
data class ReadingLogEntity(
    @PrimaryKey val dateEpochDay: Long,
    val pagesRead: Int,
    val versesRead: Int,
    val minutesRead: Int,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "audio_downloads",
    primaryKeys = ["reciterId", "surahNumber"]
)
data class AudioDownloadEntity(
    val reciterId: String,
    val surahNumber: Int,
    val downloadedAyahs: Int,
    val totalAyahs: Int,
    val completed: Boolean,
    val sizeBytes: Long,
    val updatedAtMillis: Long
)

data class AyahDisplayItem(
    val ayah: AyahEntity,
    val surahNameArabic: String,
    val surahNameEnglish: String,
    val translations: List<Pair<String, String>>, // (editionName, text)
    val bookmarked: Boolean,
    val noteContent: String?
)

data class SearchMatchWithContext(
    val ayah: AyahEntity,
    val surah: SurahEntity,
    val translationText: String,
    val previousAyah: AyahEntity?,
    val nextAyah: AyahEntity?,
    val matchedNote: String? = null
)
