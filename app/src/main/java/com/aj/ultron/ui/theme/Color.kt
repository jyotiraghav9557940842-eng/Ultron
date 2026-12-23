package com.aj.ultron.ui.theme

import androidx.compose.ui.graphics.Color
import com.aj.ultron.data.UltronThemePreset

val UltronVoidBlack = Color(0xFF05070B)
val UltronDeepNavy = Color(0xFF0A1220)
val UltronCardSurface = Color(0xFF0D1628)
val UltronCardSurfaceElevated = Color(0xFF111D34)

val ElectricCyan = Color(0xFF00E5FF)
val Ultraviolet = Color(0xFF8055FF)
val IceWhite = Color(0xFFEAFBFF)
val CoolGray = Color(0xFF94A3B8)
val DimSlate = Color(0xFF56657F)

val OnlineEmerald = Color(0xFF00E676)
val WarningAmber = Color(0xFFFFB74D)
val ErrorCrimson = Color(0xFFFF3B5C)

data class UltronPalette(
    val background: Color,
    val surface: Color,
    val surfaceGlass: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val iceAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color
)

fun paletteForPreset(preset: UltronThemePreset): UltronPalette {
    return when (preset) {
        UltronThemePreset.CYBER_CYAN -> UltronPalette(
            background = UltronVoidBlack,
            surface = UltronDeepNavy,
            surfaceGlass = Color(0xCC0D1628),
            primaryAccent = ElectricCyan,
            secondaryAccent = Ultraviolet,
            iceAccent = IceWhite,
            textPrimary = Color(0xFFF3FBFF),
            textSecondary = CoolGray,
            borderSubtle = Color(0x3800E5FF)
        )
        UltronThemePreset.ULTRAVIOLET_MATRIX -> UltronPalette(
            background = Color(0xFF06040C),
            surface = Color(0xFF110A24),
            surfaceGlass = Color(0xCC160F2E),
            primaryAccent = Color(0xFF9D73FF),
            secondaryAccent = Color(0xFF00D8FF),
            iceAccent = Color(0xFFF2EEFF),
            textPrimary = Color(0xFFF5F2FF),
            textSecondary = Color(0xFFA79CC7),
            borderSubtle = Color(0x409D73FF)
        )
        UltronThemePreset.ICE_STEALTH -> UltronPalette(
            background = Color(0xFF05080D),
            surface = Color(0xFF0C141D),
            surfaceGlass = Color(0xCC0F1A26),
            primaryAccent = Color(0xFFBAEFFF),
            secondaryAccent = Color(0xFF38BDF8),
            iceAccent = Color(0xFFFFFFFF),
            textPrimary = Color(0xFFF8FCFF),
            textSecondary = Color(0xFF91A4B8),
            borderSubtle = Color(0x38BAEFFF)
        )
    }
}
