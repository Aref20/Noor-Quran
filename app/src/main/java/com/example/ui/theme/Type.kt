package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ArabicNormalizer
import com.example.data.local.QuranArabicFont

val KfgqpcHafsFontFamily = FontFamily(
    Font(R.font.kfgqpc_uthmanic_hafs, FontWeight.Normal)
)

val AmiriQuranFontFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal)
)

val ScheherazadeFontFamily = FontFamily(
    Font(R.font.scheherazade_new, FontWeight.Normal)
)

val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal)
)

val EditorialDisplayFontFamily = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Normal),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond, FontWeight.Bold)
)

val BodySansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

fun QuranArabicFont.toFontFamily(): FontFamily = when (this) {
    QuranArabicFont.KFGQPC_HAFS -> KfgqpcHafsFontFamily
    QuranArabicFont.AMIRI_QURAN -> AmiriQuranFontFamily
    QuranArabicFont.SCHEHERAZADE -> ScheherazadeFontFamily
    QuranArabicFont.NOTO_NASKH -> NotoNaskhFontFamily
}

/**
 * Maps canonical Unicode Uthmani text to King Fahd Complex v18's native OpenType mark slots
 * when rendering with [QuranArabicFont.KFGQPC_HAFS] (`UthmanicHafs1Ver18.ttf`), preventing
 * dotted-circle stubs and rendering authentic Quranic head-of-khah Jazm and rounded-zero marks.
 * For standard Unicode fonts (Amiri Quran, Scheherazade, Noto Naskh), text is returned unchanged.
 */
fun QuranArabicFont.formatQuranText(text: String): String {
    if (this != QuranArabicFont.KFGQPC_HAFS) return text
    return buildString(text.length) {
        for (ch in text) {
            append(
                when (ch) {
                    '\u0652' -> '\u06E1' // Sukun -> KFGQPC head-of-khah Jazm
                    '\u06DF' -> '\u0652' // Small high rounded zero -> KFGQPC zero-width rounded zero
                    '\u06EB' -> '\u06EC' // Ishmam (12:11) -> KFGQPC native high stop
                    '\u06E3' -> '\u06DC' // Small low seen (52:37) -> KFGQPC native small seen
                    else -> ch
                }
            )
        }
    }
}

/**
 * Formats an end-of-ayah marker matching the selected Quranic font.
 * King Fahd Complex's Uthmanic Hafs font renders plain Arabic-Indic digits inside ornate
 * Madani Mushaf ayah rosettes via built-in OpenType ligatures.
 */
fun QuranArabicFont.formatAyahMarker(ayahNumber: Int): String {
    val digits = ArabicNormalizer.toArabicDigits(ayahNumber)
    return when (this) {
        QuranArabicFont.KFGQPC_HAFS -> digits
        else -> "﴿$digits﴾"
    }
}

val NoorTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = EditorialDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = EditorialDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = EditorialDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodySansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
