package com.example.easylife.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.example.easylife.data.repository.StylingThemeState
import com.example.easylife.data.util.StylingProfileConverter

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private fun applyStylingOverrides(
    baseScheme: ColorScheme,
    overrides: Map<String, String>,
    systemDarkTheme: Boolean
): ColorScheme {
    if (overrides.isEmpty()) return baseScheme

    val primaryArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_PRIMARY_ACCENT]
    )
    val secondaryArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_SECONDARY_ACCENT]
    )
    val tertiaryArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_SURFACE_ACCENT]
    )
    val backgroundArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_HOME_BACKGROUND]
    )
    val surfaceArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_HOME_CARD_BACKGROUND]
    )
    val errorArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_HOME_DELETE_ACCENT]
    )

    // Bestimme anhand des gewählten App-Hintergrunds, ob das Profil dunkel oder hell ist
    val isDarkProfile = backgroundArgb?.let { StylingProfileConverter.isDarkColor(it) } ?: systemDarkTheme
    val workingBase = if (isDarkProfile) DarkColorScheme else LightColorScheme

    val backgroundColor = backgroundArgb?.let { Color(it) } ?: workingBase.background
    val onBackgroundColor = Color(StylingProfileConverter.contrastingOnColorArgb(backgroundColor.toArgb()))

    val surfaceColor = surfaceArgb?.let { Color(it) } ?: if (isDarkProfile) {
        lerp(backgroundColor, Color.White, 0.06f)
    } else {
        Color.White
    }
    val onSurfaceColor = Color(StylingProfileConverter.contrastingOnColorArgb(surfaceColor.toArgb()))

    val surfaceVariantColor = if (isDarkProfile) {
        lerp(surfaceColor, Color.White, 0.10f)
    } else {
        lerp(backgroundColor, Color.Black, 0.06f)
    }
    val onSurfaceVariantColor = if (isDarkProfile) {
        Color(0xFFC8CDD6)
    } else {
        Color(0xFF434852)
    }

    val surfaceContainerLow = if (isDarkProfile) lerp(backgroundColor, Color.White, 0.05f) else lerp(surfaceColor, backgroundColor, 0.35f)
    val surfaceContainer = if (isDarkProfile) lerp(backgroundColor, Color.White, 0.08f) else lerp(surfaceColor, backgroundColor, 0.55f)
    val surfaceContainerHigh = if (isDarkProfile) lerp(backgroundColor, Color.White, 0.12f) else lerp(surfaceColor, backgroundColor, 0.75f)
    val surfaceContainerHighest = if (isDarkProfile) lerp(backgroundColor, Color.White, 0.16f) else lerp(backgroundColor, Color.Black, 0.08f)

    val primaryColor = primaryArgb?.let { Color(it) } ?: workingBase.primary
    val onPrimaryColor = Color(StylingProfileConverter.contrastingOnColorArgb(primaryColor.toArgb()))
    val primaryContainerColor = if (isDarkProfile) {
        lerp(primaryColor, surfaceColor, 0.70f)
    } else {
        lerp(primaryColor, Color.White, 0.84f)
    }
    val onPrimaryContainerColor = Color(StylingProfileConverter.contrastingOnColorArgb(primaryContainerColor.toArgb()))

    val secondaryColor = secondaryArgb?.let { Color(it) } ?: workingBase.secondary
    val onSecondaryColor = Color(StylingProfileConverter.contrastingOnColorArgb(secondaryColor.toArgb()))
    val secondaryContainerColor = if (isDarkProfile) {
        lerp(secondaryColor, surfaceColor, 0.72f)
    } else {
        lerp(secondaryColor, Color.White, 0.85f)
    }
    val onSecondaryContainerColor = Color(StylingProfileConverter.contrastingOnColorArgb(secondaryContainerColor.toArgb()))

    val tertiaryColor = tertiaryArgb?.let { Color(it) } ?: workingBase.tertiary
    val onTertiaryColor = Color(StylingProfileConverter.contrastingOnColorArgb(tertiaryColor.toArgb()))
    val tertiaryContainerColor = if (isDarkProfile) {
        lerp(tertiaryColor, surfaceColor, 0.55f)
    } else {
        lerp(tertiaryColor, Color.White, 0.85f)
    }
    val onTertiaryContainerColor = Color(StylingProfileConverter.contrastingOnColorArgb(tertiaryContainerColor.toArgb()))

    val outlineColor = if (isDarkProfile) Color(0xFF6B7280) else Color(0xFF7A828F)
    val outlineVariantColor = if (isDarkProfile) Color(0xFF323846) else Color(0xFFD5DCE6)

    val errorColor = errorArgb?.let { Color(it) } ?: workingBase.error
    val onErrorColor = Color(StylingProfileConverter.contrastingOnColorArgb(errorColor.toArgb()))

    return workingBase.copy(
        primary = primaryColor,
        onPrimary = onPrimaryColor,
        primaryContainer = primaryContainerColor,
        onPrimaryContainer = onPrimaryContainerColor,
        secondary = secondaryColor,
        onSecondary = onSecondaryColor,
        secondaryContainer = secondaryContainerColor,
        onSecondaryContainer = onSecondaryContainerColor,
        tertiary = tertiaryColor,
        onTertiary = onTertiaryColor,
        tertiaryContainer = tertiaryContainerColor,
        onTertiaryContainer = onTertiaryContainerColor,
        background = backgroundColor,
        onBackground = onBackgroundColor,
        surface = surfaceColor,
        onSurface = onSurfaceColor,
        surfaceVariant = surfaceVariantColor,
        onSurfaceVariant = onSurfaceVariantColor,
        surfaceContainerLowest = backgroundColor,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outlineColor,
        outlineVariant = outlineVariantColor,
        error = errorColor,
        onError = onErrorColor
    )
}

@Composable
fun EasyLifeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val activeStylingColors by StylingThemeState.activeColors.collectAsState()

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val colorScheme = applyStylingOverrides(baseScheme, activeStylingColors, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
