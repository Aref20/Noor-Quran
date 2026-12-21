package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioController
import com.example.data.local.ArabicNormalizer
import com.example.data.local.NoorDatabase
import com.example.data.local.QuranDatasetSeeder
import com.example.data.local.ReadingMode
import com.example.data.local.SeedState
import com.example.data.local.UserPreferences
import com.example.data.remote.AlQuranApi
import com.example.data.remote.ReciterCatalog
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
    fun `defaults use Arabic UI and Full Page Mushaf mode`() {
        val defaults = UserPreferences()
        assertEquals("ar", defaults.uiLanguage)
        assertEquals(ReadingMode.MUSHAF_PAGE, defaults.readingMode)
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
