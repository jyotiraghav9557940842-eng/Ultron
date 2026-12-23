package com.aj.ultron.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.aj.ultron.data.UltronThemePreset

private val LocalUltronPalette = staticCompositionLocalOf {
    paletteForPreset(UltronThemePreset.ULTRON_BLUE)
}

object UltronThemeTokens {
    val palette: UltronPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalUltronPalette.current
}

@Composable
fun UltronTheme(
    preset: UltronThemePreset = UltronThemePreset.ULTRON_BLUE,
    content: @Composable () -> Unit
) {
    val palette = paletteForPreset(preset)
    val colorScheme = darkColorScheme(
        primary = palette.primaryAccent,
        onPrimary = palette.background,
        secondary = palette.secondaryAccent,
        onSecondary = palette.textPrimary,
        tertiary = palette.iceAccent,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceGlass,
        onSurfaceVariant = palette.textSecondary,
        error = ErrorCrimson,
        onError = IceWhite,
        outline = palette.borderSubtle
    )

    CompositionLocalProvider(LocalUltronPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UltronTypography,
            content = content
        )
    }
}
