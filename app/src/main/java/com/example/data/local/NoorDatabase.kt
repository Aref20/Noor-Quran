package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        TranslationEditionEntity::class,
        AyahTranslationEntity::class,
        BookmarkCollectionEntity::class,
        BookmarkEntity::class,
        VerseNoteEntity::class,
        JournalEntryEntity::class,
        ReadingPlanEntity::class,
        ReadingLogEntity::class,
        AudioDownloadEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_quran_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
