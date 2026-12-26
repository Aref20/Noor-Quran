package com.example.data.local

import android.content.Context
import android.util.JsonReader
import androidx.room.withTransaction
import com.example.R
import com.example.data.remote.TranslationCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

sealed interface SeedState {
    data class Loading(val progress: Float, val status: String) : SeedState
    data object Ready : SeedState
    data class Error(val message: String) : SeedState
}

class QuranDatasetSeeder(
    private val context: Context,
    private val database: NoorDatabase
) {
    private val _seedState = MutableStateFlow<SeedState>(SeedState.Loading(0f, "جاري تهيئة المصحف..."))
    val seedState: StateFlow<SeedState> = _seedState.asStateFlow()

    private val metaPrefs by lazy {
        context.applicationContext.getSharedPreferences("noor_dataset_meta", Context.MODE_PRIVATE)
    }

    companion object {
        // v2: Official KFGQPC Hafs Uthmani text via Quran.com API v4 (clean, no BOM, no duplicated Bismillah)
        private const val DATASET_VERSION = 2
        private const val KEY_DATASET_VERSION = "dataset_version"
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val dao = database.quranDao()
        val hasCompleteDb = dao.getSurahCount() == 114 && dao.getAyahCount() == 6236
        val installedVersion = metaPrefs.getInt(KEY_DATASET_VERSION, 1)
        if (hasCompleteDb && installedVersion >= DATASET_VERSION) {
            ensureDefaultCollections(dao)
            _seedState.value = SeedState.Ready
            return@withContext
        }

        try {
            _seedState.value = SeedState.Loading(0.15f, "جاري تحميل المصحف العثماني الموثّق...")
            val surahs = ArrayList<SurahEntity>(114)
            val ayahs = ArrayList<AyahEntity>(6236)
            val translations = ArrayList<AyahTranslationEntity>(6236)

            context.resources.openRawResource(R.raw.quran_verified_bundle).use { raw ->
                val buffered = BufferedInputStream(raw)
                buffered.mark(2)
                val b0 = buffered.read()
                val b1 = buffered.read()
                buffered.reset()
                val isGzip = (b0 == 0x1f && b1 == 0x8b)
                val jsonStream = if (isGzip) GZIPInputStream(buffered) else buffered
                jsonStream.use { stream ->
                    JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "surahs" -> {
                                    reader.beginArray()
                                    var parsedSurahs = 0
                                    while (reader.hasNext()) {
                                        parseSurahObject(reader, surahs, ayahs, translations)
                                        parsedSurahs++
                                        if (parsedSurahs % 15 == 0) {
                                            _seedState.value = SeedState.Loading(
                                                0.15f + (parsedSurahs / 114f) * 0.55f,
                                                "جاري فهرسة السورة $parsedSurahs من 114..."
                                            )
                                        }
                                    }
                                    reader.endArray()
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                    }
                }
            }

            _seedState.value = SeedState.Loading(0.75f, "جاري حفظ المصحف للعمل بدون إنترنت...")
            database.withTransaction {
                dao.insertSurahs(surahs)
                // Insert ayahs and translations in batches to keep memory pressure minimal
                ayahs.chunked(500).forEach { dao.insertAyahs(it) }
                if (!hasCompleteDb) {
                    dao.insertTranslationEditions(TranslationCatalog.defaultCatalog)
                    translations.chunked(500).forEach { dao.insertAyahTranslations(it) }
                }
                ensureDefaultCollections(dao)
            }
            metaPrefs.edit().putInt(KEY_DATASET_VERSION, DATASET_VERSION).apply()
            _seedState.value = SeedState.Ready
        } catch (e: Exception) {
            _seedState.value = SeedState.Error(e.localizedMessage ?: "تعذّر تهيئة المصحف")
        }
    }

    private suspend fun ensureDefaultCollections(dao: QuranDao) {
        if (dao.getCollectionsOnce().isEmpty()) {
            val now = System.currentTimeMillis()
            dao.insertCollections(
                listOf(
                    BookmarkCollectionEntity("col_favorites", "المفضلة", "#144D3D", now),
                    BookmarkCollectionEntity("col_patience", "الصبر", "#1D4E7A", now + 1),
                    BookmarkCollectionEntity("col_duas", "الأدعية", "#9A661F", now + 2)
                )
            )
        }
    }

    private fun parseSurahObject(
        reader: JsonReader,
        surahsOut: MutableList<SurahEntity>,
        ayahsOut: MutableList<AyahEntity>,
        translationsOut: MutableList<AyahTranslationEntity>
    ) {
        var number = 0
        var nameAr = ""
        var nameEn = ""
        var meaning = ""
        var revType = ""
        val localAyahs = ArrayList<AyahEntity>()
        val localTranslations = ArrayList<AyahTranslationEntity>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "n" -> number = reader.nextInt()
                "ar" -> nameAr = reader.nextString()
                "en" -> nameEn = reader.nextString()
                "tr" -> meaning = reader.nextString()
                "rev" -> revType = reader.nextString()
                "ayahs" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        var g = 0
                        var n = 0
                        var textAr = ""
                        var textEn = ""
                        var juz = 1
                        var hizbQ = 1
                        var page = 1
                        var ruku = 1
                        var sajda = false

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "g" -> g = reader.nextInt()
                                "n" -> n = reader.nextInt()
                                "t" -> textAr = reader.nextString()
                                "e" -> textEn = reader.nextString()
                                "j" -> juz = reader.nextInt()
                                "h" -> hizbQ = reader.nextInt()
                                "p" -> page = reader.nextInt()
                                "r" -> ruku = reader.nextInt()
                                "s" -> sajda = reader.nextBoolean()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        localAyahs.add(
                            AyahEntity(
                                globalNumber = g,
                                surahNumber = number,
                                ayahNumber = n,
                                arabicUthmani = textAr,
                                arabicNormalized = ArabicNormalizer.normalize(textAr),
                                juz = juz,
                                hizbQuarter = hizbQ,
                                page = page,
                                ruku = ruku,
                                hasSajda = sajda
                            )
                        )
                        localTranslations.add(
                            AyahTranslationEntity(
                                editionId = "en.sahih",
                                globalNumber = g,
                                surahNumber = number,
                                ayahNumber = n,
                                text = textEn
                            )
                        )
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val first = localAyahs.firstOrNull()
        surahsOut.add(
            SurahEntity(
                number = number,
                nameArabic = nameAr,
                nameEnglish = nameEn,
                englishMeaning = meaning,
                revelationType = revType,
                ayahCount = localAyahs.size,
                startPage = first?.page ?: 1,
                startJuz = first?.juz ?: 1
            )
        )
        ayahsOut.addAll(localAyahs)
        translationsOut.addAll(localTranslations)
    }
}
