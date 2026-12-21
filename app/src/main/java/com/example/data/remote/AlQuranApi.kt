package com.example.data.remote

import com.example.data.local.TranslationEditionEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AlQuranResponse(
    val code: Int = 200,
    val status: String = "",
    val data: AlQuranData? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranData(
    val surahs: List<AlQuranSurahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahDto(
    val number: Int = 0,
    val ayahs: List<AlQuranAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
    val number: Int = 0,
    val numberInSurah: Int = 0,
    val text: String = ""
)

interface AlQuranApi {
    @GET("v1/quran/{edition}")
    suspend fun getQuranEdition(@Path("edition") edition: String): AlQuranResponse

    companion object {
        private const val BASE_URL = "https://api.alquran.cloud/"

        fun create(okHttpClient: OkHttpClient): AlQuranApi {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(AlQuranApi::class.java)
        }

        fun createOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }
}

data class ReciterInfo(
    val id: String,
    val nameEnglish: String,
    val nameArabic: String,
    val style: String,
    val bitrateLabel: String
) {
    fun ayahAudioUrl(surahNumber: Int, ayahNumber: Int): String {
        val s = String.format(Locale.US, "%03d", surahNumber)
        val a = String.format(Locale.US, "%03d", ayahNumber)
        return "https://everyayah.com/data/$id/$s$a.mp3"
    }
}

object ReciterCatalog {
    val allReciters: List<ReciterInfo> = listOf(
        ReciterInfo(
            id = "Alafasy_128kbps",
            nameEnglish = "Mishary Rashid Alafasy",
            nameArabic = "مشاري راشد العفاسي",
            style = "Murattal",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "Abdul_Basit_Murattal_192kbps",
            nameEnglish = "Abdul Basit Abdus Samad",
            nameArabic = "عبد الباسط عبد الصمد",
            style = "Murattal",
            bitrateLabel = "192 kbps"
        ),
        ReciterInfo(
            id = "Husary_128kbps",
            nameEnglish = "Mahmoud Khalil Al-Husary",
            nameArabic = "محمود خليل الحصري",
            style = "Murattal",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "Minshawy_Murattal_128kbps",
            nameEnglish = "Muhammad Siddiq Al-Minshawi",
            nameArabic = "محمد صديق المنشاوي",
            style = "Murattal",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "Abdurrahmaan_As-Sudais_192kbps",
            nameEnglish = "Abdur-Rahman As-Sudais",
            nameArabic = "عبد الرحمن السديس",
            style = "Murattal",
            bitrateLabel = "192 kbps"
        ),
        ReciterInfo(
            id = "MaherAlMuaiqly128kbps",
            nameEnglish = "Maher Al Muaiqly",
            nameArabic = "ماهر المعيقلي",
            style = "Murattal",
            bitrateLabel = "128 kbps"
        )
    )

    fun byId(id: String): ReciterInfo = allReciters.firstOrNull { it.id == id } ?: allReciters.first()
}

object TranslationCatalog {
    val defaultCatalog: List<TranslationEditionEntity> = listOf(
        TranslationEditionEntity(
            id = "en.sahih",
            name = "Sahih International",
            languageCode = "en",
            languageName = "English",
            author = "Saheeh International",
            downloaded = true,
            enabled = true
        ),
        TranslationEditionEntity(
            id = "en.yusufali",
            name = "Abdullah Yusuf Ali",
            languageCode = "en",
            languageName = "English",
            author = "Abdullah Yusuf Ali",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "en.asad",
            name = "Muhammad Asad",
            languageCode = "en",
            languageName = "English",
            author = "Muhammad Asad",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "fr.hamidullah",
            name = "Muhammad Hamidullah",
            languageCode = "fr",
            languageName = "Français",
            author = "Muhammad Hamidullah",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "ur.jalandhry",
            name = "Fateh Muhammad Jalandhry",
            languageCode = "ur",
            languageName = "اردو (Urdu)",
            author = "Fateh Muhammad Jalandhry",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "id.indonesian",
            name = "Bahasa Indonesia",
            languageCode = "id",
            languageName = "Indonesian",
            author = "Kementerian Agama RI",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "tr.diyanet",
            name = "Diyanet İşleri",
            languageCode = "tr",
            languageName = "Türkçe",
            author = "Diyanet İşleri Başkanlığı",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "es.cortes",
            name = "Julio Cortés",
            languageCode = "es",
            languageName = "Español",
            author = "Julio Cortés",
            downloaded = false,
            enabled = false
        ),
        TranslationEditionEntity(
            id = "de.bubenheim",
            name = "Bubenheim & Elyas",
            languageCode = "de",
            languageName = "Deutsch",
            author = "A. S. F. Bubenheim & N. Elyas",
            downloaded = false,
            enabled = false
        )
    )
}
