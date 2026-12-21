package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ArabicNormalizer
import com.example.data.local.NoorDatabase
import com.example.data.local.QuranDatasetSeeder
import com.example.data.local.SeedState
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
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `offline quran dataset seeds all 114 surahs and 6236 ayahs cleanly`() = runBlocking {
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

            val kursii = dao.getAyah(2, 255)
            assertNotNull("Expected Ayat al-Kursi (2:255)", kursii)
            assertTrue(kursii!!.arabicUthmani.isNotBlank())

            val enTrans = dao.getTranslationForAyah(kursii.globalNumber, "en.sahih")
            assertNotNull("Expected English translation for 2:255", enTrans)
            assertTrue(enTrans!!.text.isNotBlank())

            val daily = DailyVerseCatalog.loadTodayVerse(dao)
            assertNotNull("Expected daily verse to resolve offline", daily)

            val searchHits = dao.searchArabicAyahs(ArabicNormalizer.normalize("الحمد لله"))
            assertTrue("Expected diacritic-insensitive Arabic search hits", searchHits.isNotEmpty())
        } finally {
            db.close()
        }
    }
}
