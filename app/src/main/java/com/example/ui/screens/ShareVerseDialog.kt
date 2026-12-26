package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.QuranArabicFont
import com.example.share.ShareCardStyle
import com.example.share.VerseShareHelper
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EditorialDisplayFontFamily
import com.example.ui.theme.KfgqpcHafsFontFamily
import com.example.ui.theme.formatQuranText

data class ShareVersePayload(
    val arabicText: String,
    val translationText: String,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val surahNumber: Int,
    val ayahNumber: Int
)

@Composable
fun ShareVerseDialog(
    payload: ShareVersePayload,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedStyle by remember { mutableStateOf(ShareCardStyle.ILLUMINATED_EMERALD) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.share,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancel
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Live visual preview of the styled card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 3.5f)
                        .clip(RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when (selectedStyle) {
                        ShareCardStyle.ILLUMINATED_EMERALD -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_share_card_bg_1797849305375),
                                contentDescription = "Illuminated verse card background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        ShareCardStyle.WARM_PARCHMENT -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFBF6EA), Color(0xFFEDE0C8))
                                        )
                                    )
                            )
                        }
                        ShareCardStyle.MIDNIGHT_GOLD -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0D2620), Color(0xFF071512))
                                        )
                                    )
                            )
                        }
                    }

                    val isLightCard = selectedStyle != ShareCardStyle.MIDNIGHT_GOLD
                    val textMain = if (isLightCard) Color(0xFF122B23) else Color(0xFFFAF6EE)
                    val textSub = if (isLightCard) Color(0xFF33443D) else Color(0xFFD4E2DC)
                    val accent = if (isLightCard) Color(0xFF9A6B2F) else Color(0xFFDFB96E)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 36.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${payload.surahNameArabic}  •  ${payload.surahNameEnglish} ${payload.surahNumber}:${payload.ayahNumber}",
                            fontFamily = EditorialDisplayFontFamily,
                            fontSize = 13.sp,
                            color = accent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(
                            modifier = Modifier.width(64.dp),
                            color = accent.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(16.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = QuranArabicFont.KFGQPC_HAFS.formatQuranText(payload.arabicText),
                                fontFamily = KfgqpcHafsFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 36.sp,
                                color = textMain,
                                textAlign = TextAlign.Center,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (payload.translationText.isNotBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = payload.translationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSub,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.shareCardStyle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareCardStyle.entries.forEach { style ->
                        val label = when (style) {
                            ShareCardStyle.ILLUMINATED_EMERALD -> "Illuminated"
                            ShareCardStyle.WARM_PARCHMENT -> "Parchment"
                            ShareCardStyle.MIDNIGHT_GOLD -> "Midnight"
                        }
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            VerseShareHelper.shareAsText(
                                context = context,
                                arabicText = payload.arabicText,
                                translationText = payload.translationText,
                                surahNameEnglish = payload.surahNameEnglish,
                                surahNameArabic = payload.surahNameArabic,
                                surahNumber = payload.surahNumber,
                                ayahNumber = payload.ayahNumber
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_as_text_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.shareAsText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = {
                            VerseShareHelper.shareAsImageCard(
                                context = context,
                                arabicText = payload.arabicText,
                                translationText = payload.translationText,
                                surahNameEnglish = payload.surahNameEnglish,
                                surahNameArabic = payload.surahNameArabic,
                                surahNumber = payload.surahNumber,
                                ayahNumber = payload.ayahNumber,
                                style = selectedStyle
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_as_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.shareAsImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
