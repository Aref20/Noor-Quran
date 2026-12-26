package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioController
import com.example.data.local.ArabicNormalizer
import com.example.data.local.MushafLine
import com.example.data.local.MushafPageLayoutStore
import com.example.data.local.NoorDatabase
import com.example.data.local.QuranArabicFont
import com.example.data.local.QuranDatasetSeeder
import com.example.data.local.ReadingMode
import com.example.data.local.SeedState
import com.example.data.local.UserPreferences
import com.example.data.remote.AlQuranApi
import com.example.data.remote.ReciterCatalog
import com.example.ui.theme.formatQuranText
import com.example.widget.DailyVerseCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `defaults use Arabic UI, Full Page Mushaf mode, and direct launch to last read`() {
        val defaults = UserPreferences()
        assertEquals("ar", defaults.uiLanguage)
        assertEquals(ReadingMode.MUSHAF_PAGE, defaults.readingMode)
        assertEquals(QuranArabicFont.KFGQPC_HAFS, defaults.arabicFont)
        assertTrue(defaults.openDirectToLastRead)
        assertEquals(1, defaults.resumePage)

        val pinned = defaults.copy(
            lastPage = 293,
            savedBookmarkPage = 24,
            savedBookmarkSurah = 2,
            savedBookmarkAyah = 154
        )
        assertTrue(pinned.hasSavedRibbon)
        assertEquals(24, pinned.resumePage)
        assertEquals(2, pinned.resumeSurah)
    }

    @Test
    fun `offline quran dataset seeds all 114 surahs, 604 pages, and bundled reciters`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NoorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val seeder = QuranDatasetSeeder(context, db)
            seeder.ensureSeeded()

            assertEquals(SeedState.Ready, seeder.seedState.value)
            val dao = db.quranDao()
            assertEquals(114, dao.getSurahCount())
            assertEquals(6236, dao.getAyahCount())

            // Verify Full Page Mushaf pages 1 and 604 load cleanly
            val page1 = dao.getAyahsByPageOnce(1)
            val page604 = dao.getAyahsByPageOnce(604)
            assertEquals(7, page1.size) // Al-Fatihah
            assertTrue("Expected Page 604 to include Surahs 112-114", page604.size >= 15)

            // Verify Ayat al-Kursi & Daily Verse
            val kursii = dao.getAyah(2, 255)
            assertNotNull("Expected Ayat al-Kursi (2:255)", kursii)
            assertTrue(kursii!!.arabicUthmani.isNotBlank())
            assertNotNull(DailyVerseCatalog.loadTodayVerse(dao))

            // Verify clean KFGQPC text (no BOM on 1:1, no duplicated Bismillah baked into 2:1)
            val fatiha1 = dao.getAyah(1, 1)!!
            assertTrue("Expected no BOM in 1:1", !fatiha1.arabicUthmani.contains('\ufeff'))
            val baqarah1 = dao.getAyah(2, 1)!!
            assertTrue("Expected 2:1 without duplicated Bismillah", !baqarah1.arabicUthmani.startsWith("بِسْمِ"))
            val baqarah5 = dao.getAyah(2, 5)!!
            val formatted5 = QuranArabicFont.KFGQPC_HAFS.formatQuranText(baqarah5.arabicUthmani)
            assertTrue("Expected no U+06DF stub mark in KFGQPC display text", !formatted5.contains('\u06DF'))
            assertTrue("Expected KFGQPC head-of-khah jazm in display text", formatted5.contains('\u06E1'))

            // Verify 604-page Madani Mushaf line layout loads cleanly (8 lines on p1-2, 15 lines on p3-604)
            val allLayouts = MushafPageLayoutStore.loadAll(context)
            assertEquals(604, allLayouts.size)
            assertEquals(8, allLayouts[1]?.size)
            assertEquals(8, allLayouts[2]?.size)
            assertEquals(15, allLayouts[15]?.size)
            assertEquals(15, allLayouts[604]?.size)
            assertTrue(allLayouts[1]?.first() is MushafLine.SurahHeader)
            assertTrue(allLayouts[2]?.get(1) is MushafLine.Bismillah)

            // Verify diacritic-insensitive Arabic search
            val searchHits = dao.searchArabicAyahs(ArabicNormalizer.normalize("الحمد لله"))
            assertTrue("Expected diacritic-insensitive Arabic search hits", searchHits.isNotEmpty())

            // Verify ALL 6 reciters have pre-installed offline audio bundled in APK assets
            val audioController = QuranAudioController(context, dao, AlQuranApi.createOkHttpClient())
            for (reciter in ReciterCatalog.allReciters) {
                assertTrue(
                    "Expected ${reciter.id} to have bundled offline audio",
                    audioController.bundledAyahCount(reciter.id) >= 40
                )
                assertTrue(
                    "Expected Al-Fatihah pre-installed offline for ${reciter.id}",
                    audioController.isSurahBundledOffline(reciter.id, 1, 7)
                )
                assertTrue(
                    "Expected Ayat al-Kursi pre-installed offline for ${reciter.id}",
                    audioController.isAyahBundledOffline(reciter.id, 2, 255)
                )
            }
        } finally {
            db.close()
        }
    }
}
