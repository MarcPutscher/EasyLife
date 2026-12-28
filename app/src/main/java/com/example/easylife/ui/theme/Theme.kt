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
    darkTheme: Boolean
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
    val errorArgb = StylingProfileConverter.parseHexToArgb(
        overrides[StylingProfileConverter.KEY_HOME_DELETE_ACCENT]
    )

    val primaryColor = primaryArgb?.let { Color(it) } ?: baseScheme.primary
    val onPrimaryColor = primaryArgb?.let { Color(StylingProfileConverter.contrastingOnColorArgb(it)) }
        ?: baseScheme.onPrimary
    val primaryContainerColor = if (primaryArgb != null) {
        if (darkTheme) lerp(primaryColor, Color.Black, 0.55f) else lerp(primaryColor, Color.White, 0.80f)
    } else {
        baseScheme.primaryContainer
    }
    val onPrimaryContainerColor = if (primaryArgb != null) {
        if (darkTheme) Color.White else lerp(primaryColor, Color.Black, 0.45f)
    } else {
        baseScheme.onPrimaryContainer
    }

    val secondaryColor = secondaryArgb?.let { Color(it) } ?: baseScheme.secondary
    val onSecondaryColor = secondaryArgb?.let { Color(StylingProfileConverter.contrastingOnColorArgb(it)) }
        ?: baseScheme.onSecondary
    val secondaryContainerColor = if (secondaryArgb != null) {
        if (darkTheme) lerp(secondaryColor, Color.Black, 0.55f) else lerp(secondaryColor, Color.White, 0.82f)
    } else {
        baseScheme.secondaryContainer
    }
    val onSecondaryContainerColor = if (secondaryArgb != null) {
        if (darkTheme) Color.White else lerp(secondaryColor, Color.Black, 0.45f)
    } else {
        baseScheme.onSecondaryContainer
    }

    val tertiaryColor = tertiaryArgb?.let { Color(it) } ?: baseScheme.tertiary
    val onTertiaryColor = tertiaryArgb?.let { Color(StylingProfileConverter.contrastingOnColorArgb(it)) }
        ?: baseScheme.onTertiary

    val errorColor = errorArgb?.let { Color(it) } ?: baseScheme.error

    return baseScheme.copy(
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
        error = errorColor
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
