package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.data.local.AyahEntity
import com.example.data.local.QuranDao
import com.example.data.local.SurahEntity
import java.util.Calendar

data class DailyVerseData(
    val surah: SurahEntity,
    val ayah: AyahEntity,
    val translation: String
)

/**
 * Curated Surah:Ayah coordinates of calming, inspiring Quranic verses.
 * IMPORTANT: Never hardcodes Quran text; coordinates are resolved strictly
 * from the verified local Tanzil/AlQuran Room database.
 */
object DailyVerseCatalog {
    private val curatedCoordinates: List<Pair<Int, Int>> = listOf(
        2 to 286,  // Allah does not burden a soul beyond that it can bear
        94 to 5,   // For indeed, with hardship will be ease
        94 to 6,   // Indeed, with hardship will be ease
        13 to 28,  // Unquestionably, by the remembrance of Allah hearts are assured
        2 to 152,  // So remember Me; I will remember you
        2 to 186,  // Indeed I am near
        3 to 139,  // Do not weaken and do not grieve
        39 to 53,  // Do not despair of the mercy of Allah
        65 to 3,   // Whoever relies upon Allah - then He is sufficient for him
        93 to 3,   // Your Lord has not taken leave of you
        93 to 5,   // And your Lord is going to give you, and you will be satisfied
        2 to 255,  // Ayat al-Kursi
        55 to 13,  // So which of the favors of your Lord would you deny?
        24 to 35,  // Allah is the Light of the heavens and the earth
        14 to 7,   // If you are grateful, I will surely increase you
        16 to 97,  // Whoever does righteousness... We will surely cause him to live a good life
        29 to 69,  // Those who strive for Us - We will surely guide them
        40 to 60,  // Call upon Me; I will respond to you
        3 to 159,  // When you have decided, then rely upon Allah
        8 to 46,   // Indeed, Allah is with the patient
        2 to 45,   // Seek help through patience and prayer
        21 to 87,  // There is no deity except You; exalted are You
        25 to 63,  // Servants of the Most Merciful walk upon the earth easily
        31 to 17,  // Be patient over what befalls you
        49 to 13,  // Indeed, the most noble of you in the sight of Allah is the most righteous
        59 to 22,  // He is Allah, other than whom there is no deity
        67 to 2,   // He who created death and life to test you
        73 to 8,   // Remember the name of your Lord and devote yourself to Him
        103 to 2,  // Al-Asr
        112 to 1   // Al-Ikhlas
    )

    fun todayDayIndex(): Long {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR).toLong()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).toLong()
        return year * 366L + dayOfYear
    }

    fun todayCoordinate(): Pair<Int, Int> {
        val idx = (todayDayIndex() % curatedCoordinates.size).toInt().coerceIn(0, curatedCoordinates.lastIndex)
        return curatedCoordinates[idx]
    }

    suspend fun loadTodayVerse(dao: QuranDao): DailyVerseData? {
        val (surahNum, ayahNum) = todayCoordinate()
        val surah = dao.getSurah(surahNum) ?: return null
        val ayah = dao.getAyah(surahNum, ayahNum) ?: return null
        val translation = dao.getPrimaryTranslationForAyah(ayah.globalNumber)?.text
            ?: dao.getTranslationForAyah(ayah.globalNumber, "en.sahih")?.text
            ?: ""
        return DailyVerseData(surah = surah, ayah = ayah, translation = translation)
    }

    private const val PREFS_NAME = "noor_widget_cache"
    private const val KEY_ARABIC = "daily_arabic"
    private const val KEY_TRANSLATION = "daily_translation"
    private const val KEY_REF = "daily_ref"
    private const val KEY_SURAH = "daily_surah"
    private const val KEY_AYAH = "daily_ayah"

    fun cacheAndRefreshWidgets(context: Context, data: DailyVerseData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ARABIC, data.ayah.arabicUthmani)
            .putString(KEY_TRANSLATION, data.translation)
            .putString(KEY_REF, "${data.surah.nameEnglish} ${data.ayah.surahNumber}:${data.ayah.ayahNumber}")
            .putInt(KEY_SURAH, data.ayah.surahNumber)
            .putInt(KEY_AYAH, data.ayah.ayahNumber)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, DailyVerseWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isNotEmpty()) {
            DailyVerseWidgetProvider.updateWidgets(context, manager, ids)
        }
    }

    data class CachedWidgetVerse(
        val arabic: String,
        val translation: String,
        val reference: String,
        val surah: Int,
        val ayah: Int
    )

    fun readCachedWidgetVerse(context: Context): CachedWidgetVerse? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arabic = prefs.getString(KEY_ARABIC, null) ?: return null
        val translation = prefs.getString(KEY_TRANSLATION, "") ?: ""
        val ref = prefs.getString(KEY_REF, "") ?: ""
        val surah = prefs.getInt(KEY_SURAH, 1)
        val ayah = prefs.getInt(KEY_AYAH, 1)
        return CachedWidgetVerse(arabic, translation, ref, surah, ayah)
    }
}
