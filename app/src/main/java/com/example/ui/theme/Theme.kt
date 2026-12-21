package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.local.AccentPalette
import com.example.data.local.AppThemeMode

data class NoorExtendedColors(
    val goldAccent: Color,
    val activeVerseBg: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalNoorColors = staticCompositionLocalOf {
    NoorExtendedColors(
        goldAccent = GoldAccentLight,
        activeVerseBg = EmeraldLightContainer.copy(alpha = 0.55f),
        cardBorder = LightOutline.copy(alpha = 0.5f),
        isDark = false
    )
}

fun accentSwatchColor(palette: AccentPalette): Color = when (palette) {
    AccentPalette.EMERALD -> EmeraldLightPrimary
    AccentPalette.SAPPHIRE -> SapphireLightPrimary
    AccentPalette.GOLD -> GoldLightPrimary
    AccentPalette.TERRACOTTA -> TerracottaLightPrimary
    AccentPalette.PLUM -> PlumLightPrimary
}

private fun buildColorScheme(
    mode: AppThemeMode,
    palette: AccentPalette,
    systemDark: Boolean
): Pair<ColorScheme, NoorExtendedColors> {
    val effectiveDark = when (mode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT, AppThemeMode.SEPIA -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val isSepia = mode == AppThemeMode.SEPIA

    val (primary, primaryContainer) = if (effectiveDark) {
        when (palette) {
            AccentPalette.EMERALD -> EmeraldDarkPrimary to EmeraldDarkContainer
            AccentPalette.SAPPHIRE -> SapphireDarkPrimary to SapphireDarkContainer
            AccentPalette.GOLD -> GoldDarkPrimary to GoldDarkContainer
            AccentPalette.TERRACOTTA -> TerracottaDarkPrimary to TerracottaDarkContainer
            AccentPalette.PLUM -> PlumDarkPrimary to PlumDarkContainer
        }
    } else {
        when (palette) {
            AccentPalette.EMERALD -> EmeraldLightPrimary to EmeraldLightContainer
            AccentPalette.SAPPHIRE -> SapphireLightPrimary to SapphireLightContainer
            AccentPalette.GOLD -> GoldLightPrimary to GoldLightContainer
            AccentPalette.TERRACOTTA -> TerracottaLightPrimary to TerracottaLightContainer
            AccentPalette.PLUM -> PlumLightPrimary to PlumLightContainer
        }
    }

    val colorScheme = when {
        effectiveDark -> darkColorScheme(
            primary = primary,
            onPrimary = DarkBackground,
            primaryContainer = primaryContainer,
            onPrimaryContainer = DarkOnBackground,
            secondary = GoldAccentDark,
            onSecondary = DarkBackground,
            secondaryContainer = Color(0xFF2E2618),
            onSecondaryContainer = Color(0xFFF3DEC0),
            tertiary = primary,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceContainerHigh = DarkSurfaceHigh,
            outline = DarkOutline,
            outlineVariant = DarkOutline.copy(alpha = 0.5f)
        )
        isSepia -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = SepiaOnBackground,
            secondary = GoldAccentLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE6D5B4),
            onSecondaryContainer = SepiaOnBackground,
            tertiary = primary,
            background = SepiaBackground,
            onBackground = SepiaOnBackground,
            surface = SepiaSurface,
            onSurface = SepiaOnSurface,
            surfaceVariant = SepiaSurfaceVariant,
            onSurfaceVariant = SepiaOnSurfaceVariant,
            surfaceContainerHigh = SepiaSurfaceHigh,
            outline = SepiaOutline,
            outlineVariant = SepiaOutline.copy(alpha = 0.55f)
        )
        else -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = LightOnBackground,
            secondary = GoldAccentLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF3E8D2),
            onSecondaryContainer = LightOnBackground,
            tertiary = primary,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceContainerHigh = LightSurfaceHigh,
            outline = LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.55f)
        )
    }

    val extended = NoorExtendedColors(
        goldAccent = if (effectiveDark) GoldAccentDark else GoldAccentLight,
        activeVerseBg = primaryContainer.copy(alpha = if (effectiveDark) 0.42f else 0.52f),
        cardBorder = colorScheme.outline.copy(alpha = if (effectiveDark) 0.45f else 0.5f),
        isDark = effectiveDark
    )
    return colorScheme to extended
}

@Composable
fun NoorQuranTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.EMERALD,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val (scheme, extended) = buildColorScheme(themeMode, accentPalette, systemDark)

    CompositionLocalProvider(LocalNoorColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = NoorTypography,
            content = content
        )
    }
}
