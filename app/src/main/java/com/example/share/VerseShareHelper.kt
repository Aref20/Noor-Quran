package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.QuranArabicFont
import com.example.ui.theme.formatQuranText
import java.io.File
import java.io.FileOutputStream

enum class ShareCardStyle {
    ILLUMINATED_EMERALD,
    WARM_PARCHMENT,
    MIDNIGHT_GOLD
}

object VerseShareHelper {

    fun shareAsText(
        context: Context,
        arabicText: String,
        translationText: String,
        surahNameEnglish: String,
        surahNameArabic: String,
        surahNumber: Int,
        ayahNumber: Int
    ) {
        val text = buildString {
            append(arabicText)
            append("\n\n")
            if (translationText.isNotBlank()) {
                append("\"")
                append(translationText)
                append("\"\n\n")
            }
            append("— $surahNameEnglish ($surahNameArabic) $surahNumber:$ayahNumber")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Verse"))
    }

    fun renderVerseCardBitmap(
        context: Context,
        arabicText: String,
        translationText: String,
        surahNameEnglish: String,
        surahNameArabic: String,
        surahNumber: Int,
        ayahNumber: Int,
        style: ShareCardStyle
    ): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val arabicTypeface = ResourcesCompat.getFont(context, R.font.kfgqpc_uthmanic_hafs)
            ?: ResourcesCompat.getFont(context, R.font.amiri_quran)
            ?: Typeface.SERIF
        val displayTypeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
        val bodyTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

        when (style) {
            ShareCardStyle.ILLUMINATED_EMERALD -> {
                val bg = BitmapFactory.decodeResource(context.resources, R.drawable.img_share_card_bg_1797849305375)
                if (bg != null) {
                    canvas.drawBitmap(bg, null, Rect(0, 0, width, height), null)
                    bg.recycle()
                } else {
                    canvas.drawColor(Color.parseColor("#FAF6EE"))
                }
            }
            ShareCardStyle.WARM_PARCHMENT -> {
                val grad = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    Color.parseColor("#FBF6EA"), Color.parseColor("#EDE0C8"), Shader.TileMode.CLAMP
                )
                val bgPaint = Paint().apply { shader = grad }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
                drawOrnamentalFrame(canvas, width, height, Color.parseColor("#B88A3E"))
            }
            ShareCardStyle.MIDNIGHT_GOLD -> {
                val grad = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    Color.parseColor("#0D2620"), Color.parseColor("#071512"), Shader.TileMode.CLAMP
                )
                val bgPaint = Paint().apply { shader = grad }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
                drawOrnamentalFrame(canvas, width, height, Color.parseColor("#DFB96E"))
            }
        }

        val isDarkText = style != ShareCardStyle.MIDNIGHT_GOLD
        val arabicColor = if (isDarkText) Color.parseColor("#122B23") else Color.parseColor("#FAF6EE")
        val translationColor = if (isDarkText) Color.parseColor("#33443D") else Color.parseColor("#D4E2DC")
        val accentColor = if (isDarkText) Color.parseColor("#9A6B2F") else Color.parseColor("#DFB96E")

        val contentWidth = width - 260

        // Header reference pill text
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 34f
            typeface = displayTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "$surahNameArabic  •  $surahNameEnglish $surahNumber:$ayahNumber",
            width / 2f,
            275f,
            headerPaint
        )

        // Subtle gold divider
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 2.5f
            alpha = 160
        }
        canvas.drawLine(width / 2f - 110f, 305f, width / 2f + 110f, 305f, linePaint)

        // Dynamic Arabic size based on verse length so long verses fit gracefully
        val arabicSize = when {
            arabicText.length > 260 -> 42f
            arabicText.length > 150 -> 50f
            else -> 60f
        }
        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = arabicColor
            textSize = arabicSize
            typeface = arabicTypeface
        }
        val displayArabic = QuranArabicFont.KFGQPC_HAFS.formatQuranText(arabicText)
        val arabicLayout = StaticLayout.Builder
            .obtain(displayArabic, 0, displayArabic.length, arabicPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.35f)
            .build()

        val translationSize = when {
            translationText.length > 320 -> 28f
            translationText.length > 180 -> 32f
            else -> 36f
        }
        val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = translationColor
            textSize = translationSize
            typeface = bodyTypeface
        }
        val translationLayout = if (translationText.isNotBlank()) {
            StaticLayout.Builder
                .obtain(translationText, 0, translationText.length, translationPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.3f)
                .build()
        } else null

        val gap = if (translationLayout != null) 56f else 0f
        val totalBlockHeight = arabicLayout.height + gap + (translationLayout?.height ?: 0)
        val availableTop = 340f
        val availableBottom = 1140f
        val startY = (availableTop + ((availableBottom - availableTop) - totalBlockHeight) / 2f)
            .coerceAtLeast(availableTop)

        canvas.save()
        canvas.translate(130f, startY)
        arabicLayout.draw(canvas)
        if (translationLayout != null) {
            canvas.translate(0f, arabicLayout.height + gap)
            translationLayout.draw(canvas)
        }
        canvas.restore()

        // Calm footer branding
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = displayTypeface
            textAlign = Paint.Align.CENTER
            alpha = 210
        }
        canvas.drawText("NOOR QURAN", width / 2f, 1215f, footerPaint)

        return bitmap
    }

    private fun drawOrnamentalFrame(canvas: Canvas, width: Int, height: Int, strokeColor: Int) {
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            alpha = 150
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 28f, 28f, outer)
        canvas.drawRoundRect(RectF(74f, 74f, width - 74f, height - 74f), 20f, 20f, inner)
    }

    fun shareAsImageCard(
        context: Context,
        arabicText: String,
        translationText: String,
        surahNameEnglish: String,
        surahNameArabic: String,
        surahNumber: Int,
        ayahNumber: Int,
        style: ShareCardStyle
    ) {
        val bitmap = renderVerseCardBitmap(
            context = context,
            arabicText = arabicText,
            translationText = translationText,
            surahNameEnglish = surahNameEnglish,
            surahNameArabic = surahNameArabic,
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            style = style
        )
        val dir = File(context.cacheDir, "shared_verses").apply { mkdirs() }
        val file = File(dir, "noor_verse_${surahNumber}_${ayahNumber}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$surahNameEnglish $surahNumber:$ayahNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Verse Card"))
    }
}
