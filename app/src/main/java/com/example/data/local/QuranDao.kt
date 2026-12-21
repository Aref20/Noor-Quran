package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    // --- Surahs & Ayahs ---
    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    suspend fun getAllSurahsOnce(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurah(surahNumber: Int): SurahEntity?

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE juz = :juz ORDER BY globalNumber ASC")
    fun observeAyahsByJuz(juz: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE juz = :juz ORDER BY globalNumber ASC LIMIT 1")
    suspend fun getFirstAyahOfJuz(juz: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE hizbQuarter BETWEEN :startQuarter AND :endQuarter ORDER BY globalNumber ASC LIMIT 1")
    suspend fun getFirstAyahOfHizb(startQuarter: Int, endQuarter: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE page = :page ORDER BY globalNumber ASC")
    fun observeAyahsByPage(page: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE page = :page ORDER BY globalNumber ASC")
    suspend fun getAyahsByPageOnce(page: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE page = :page ORDER BY globalNumber ASC LIMIT 1")
    suspend fun getFirstAyahOfPage(page: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getAyah(surahNumber: Int, ayahNumber: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE globalNumber = :globalNumber LIMIT 1")
    suspend fun getAyahByGlobal(globalNumber: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE arabicNormalized LIKE '%' || :normalizedQuery || '%' ORDER BY globalNumber ASC LIMIT 80")
    suspend fun searchArabicAyahs(normalizedQuery: String): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE globalNumber IN (:globalNumbers) ORDER BY globalNumber ASC")
    suspend fun getAyahsByGlobalNumbers(globalNumbers: List<Int>): List<AyahEntity>

    // --- Translations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslationEditions(editions: List<TranslationEditionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslationEdition(edition: TranslationEditionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahTranslations(translations: List<AyahTranslationEntity>)

    @Query("SELECT * FROM translation_editions ORDER BY downloaded DESC, languageName ASC, name ASC")
    fun observeTranslationEditions(): Flow<List<TranslationEditionEntity>>

    @Query("SELECT * FROM translation_editions WHERE enabled = 1 AND downloaded = 1")
    fun observeEnabledTranslations(): Flow<List<TranslationEditionEntity>>

    @Query("UPDATE translation_editions SET enabled = :enabled WHERE id = :editionId")
    suspend fun setTranslationEnabled(editionId: String, enabled: Boolean)

    @Query("DELETE FROM ayah_translations WHERE editionId = :editionId")
    suspend fun deleteTranslationsForEdition(editionId: String)

    @Query("UPDATE translation_editions SET downloaded = 0, enabled = 0 WHERE id = :editionId")
    suspend fun markTranslationDeleted(editionId: String)

    @Query("SELECT * FROM ayah_translations WHERE surahNumber = :surahNumber AND editionId IN (SELECT id FROM translation_editions WHERE enabled = 1 AND downloaded = 1)")
    fun observeEnabledTranslationsForSurah(surahNumber: Int): Flow<List<AyahTranslationEntity>>

    @Query("SELECT * FROM ayah_translations WHERE globalNumber IN (:globalNumbers) AND editionId IN (SELECT id FROM translation_editions WHERE enabled = 1 AND downloaded = 1)")
    fun observeEnabledTranslationsForGlobals(globalNumbers: List<Int>): Flow<List<AyahTranslationEntity>>

    @Query("SELECT * FROM ayah_translations WHERE globalNumber IN (:globalNumbers) AND editionId IN (SELECT id FROM translation_editions WHERE enabled = 1 AND downloaded = 1)")
    suspend fun getEnabledTranslationsForGlobalsOnce(globalNumbers: List<Int>): List<AyahTranslationEntity>

    @Query("SELECT * FROM ayah_translations WHERE globalNumber = :globalNumber AND editionId = :editionId LIMIT 1")
    suspend fun getTranslationForAyah(globalNumber: Int, editionId: String): AyahTranslationEntity?

    @Query("SELECT * FROM ayah_translations WHERE globalNumber = :globalNumber AND editionId IN (SELECT id FROM translation_editions WHERE enabled = 1 AND downloaded = 1) LIMIT 1")
    suspend fun getPrimaryTranslationForAyah(globalNumber: Int): AyahTranslationEntity?

    @Query("SELECT * FROM ayah_translations WHERE text LIKE '%' || :query || '%' AND editionId IN (SELECT id FROM translation_editions WHERE downloaded = 1) ORDER BY globalNumber ASC LIMIT 80")
    suspend fun searchTranslations(query: String): List<AyahTranslationEntity>

    // --- Bookmark Collections & Bookmarks ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: BookmarkCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollections(collections: List<BookmarkCollectionEntity>)

    @Query("SELECT * FROM bookmark_collections ORDER BY createdAtMillis ASC")
    fun observeCollections(): Flow<List<BookmarkCollectionEntity>>

    @Query("SELECT * FROM bookmark_collections ORDER BY createdAtMillis ASC")
    suspend fun getCollectionsOnce(): List<BookmarkCollectionEntity>

    @Query("DELETE FROM bookmark_collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("SELECT * FROM bookmarks ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAtMillis DESC")
    suspend fun getBookmarksOnce(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE globalNumber = :globalNumber LIMIT 1")
    suspend fun getBookmarkByGlobal(globalNumber: Int): BookmarkEntity?

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: String)

    @Query("DELETE FROM bookmarks WHERE globalNumber = :globalNumber")
    suspend fun deleteBookmarkByGlobal(globalNumber: Int)

    // --- Verse Notes ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: VerseNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<VerseNoteEntity>)

    @Query("SELECT * FROM verse_notes ORDER BY updatedAtMillis DESC")
    fun observeNotes(): Flow<List<VerseNoteEntity>>

    @Query("SELECT * FROM verse_notes ORDER BY updatedAtMillis DESC")
    suspend fun getNotesOnce(): List<VerseNoteEntity>

    @Query("SELECT * FROM verse_notes WHERE globalNumber = :globalNumber LIMIT 1")
    suspend fun getNoteByGlobal(globalNumber: Int): VerseNoteEntity?

    @Query("SELECT * FROM verse_notes WHERE content LIKE '%' || :query || '%' ORDER BY updatedAtMillis DESC LIMIT 60")
    suspend fun searchNotes(query: String): List<VerseNoteEntity>

    @Query("DELETE FROM verse_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)

    // --- Reflection Journal ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(entries: List<JournalEntryEntity>)

    @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    suspend fun getJournalEntriesOnce(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries WHERE id = :entryId")
    suspend fun deleteJournalEntry(entryId: String)

    // --- Reading Plans & Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingPlan(plan: ReadingPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingPlans(plans: List<ReadingPlanEntity>)

    @Query("SELECT * FROM reading_plans ORDER BY active DESC, createdAtMillis DESC")
    fun observeReadingPlans(): Flow<List<ReadingPlanEntity>>

    @Query("SELECT * FROM reading_plans ORDER BY active DESC, createdAtMillis DESC")
    suspend fun getReadingPlansOnce(): List<ReadingPlanEntity>

    @Query("UPDATE reading_plans SET active = 0")
    suspend fun deactivateAllPlans()

    @Query("UPDATE reading_plans SET active = 1 WHERE id = :planId")
    suspend fun activatePlan(planId: String)

    @Query("DELETE FROM reading_plans WHERE id = :planId")
    suspend fun deleteReadingPlan(planId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingLog(log: ReadingLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingLogs(logs: List<ReadingLogEntity>)

    @Query("SELECT * FROM reading_logs ORDER BY dateEpochDay DESC")
    fun observeReadingLogs(): Flow<List<ReadingLogEntity>>

    @Query("SELECT * FROM reading_logs ORDER BY dateEpochDay DESC")
    suspend fun getReadingLogsOnce(): List<ReadingLogEntity>

    @Query("SELECT * FROM reading_logs WHERE dateEpochDay = :epochDay LIMIT 1")
    suspend fun getReadingLog(epochDay: Long): ReadingLogEntity?

    // --- Audio Downloads ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudioDownload(download: AudioDownloadEntity)

    @Query("SELECT * FROM audio_downloads WHERE reciterId = :reciterId")
    fun observeAudioDownloadsForReciter(reciterId: String): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM audio_downloads")
    fun observeAllAudioDownloads(): Flow<List<AudioDownloadEntity>>

    @Query("DELETE FROM audio_downloads WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
    suspend fun deleteAudioDownload(reciterId: String, surahNumber: Int)
}
