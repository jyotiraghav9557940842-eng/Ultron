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
        // 1. Ultron Blue (original signature theme)
        UltronThemePreset.ULTRON_BLUE -> UltronPalette(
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
        // 2. Iron Man Red Gold
        UltronThemePreset.IRON_MAN_RED_GOLD -> UltronPalette(
            background = Color(0xFF0C0405),
            surface = Color(0xFF1F0A0C),
            surfaceGlass = Color(0xCC240D0E),
            primaryAccent = Color(0xFFFFD54F),
            secondaryAccent = Color(0xFFFF2A3C),
            iceAccent = Color(0xFFFFF5D6),
            textPrimary = Color(0xFFFFF8E7),
            textSecondary = Color(0xFFC9A69A),
            borderSubtle = Color(0x44FFD54F)
        )
        // 3. Hulk Green
        UltronThemePreset.HULK_GREEN -> UltronPalette(
            background = Color(0xFF040A05),
            surface = Color(0xFF0B1C0E),
            surfaceGlass = Color(0xCC0E2212),
            primaryAccent = Color(0xFF39FF14),
            secondaryAccent = Color(0xFF9C4DFF),
            iceAccent = Color(0xFFE9FFE5),
            textPrimary = Color(0xFFF2FFF0),
            textSecondary = Color(0xFF96BA9B),
            borderSubtle = Color(0x4039FF14)
        )
        // 4. Thanos Purple
        UltronThemePreset.THANOS_PURPLE -> UltronPalette(
            background = Color(0xFF08040E),
            surface = Color(0xFF160B28),
            surfaceGlass = Color(0xCC1C0F33),
            primaryAccent = Color(0xFFB44CFF),
            secondaryAccent = Color(0xFFF5C542),
            iceAccent = Color(0xFFF6ECFF),
            textPrimary = Color(0xFFF7F0FF),
            textSecondary = Color(0xFFB09DC7),
            borderSubtle = Color(0x44B44CFF)
        )
        // 5. Captain America Blue Red
        UltronThemePreset.CAPTAIN_AMERICA_BLUE_RED -> UltronPalette(
            background = Color(0xFF040812),
            surface = Color(0xFF0B172E),
            surfaceGlass = Color(0xCC0F1E3A),
            primaryAccent = Color(0xFF2E9BFF),
            secondaryAccent = Color(0xFFFF3B47),
            iceAccent = Color(0xFFEEF5FF),
            textPrimary = Color(0xFFF2F7FF),
            textSecondary = Color(0xFF96ACC9),
            borderSubtle = Color(0x402E9BFF)
        )
        // 6. Thor Lightning
        UltronThemePreset.THOR_LIGHTNING -> UltronPalette(
            background = Color(0xFF040914),
            surface = Color(0xFF0B1830),
            surfaceGlass = Color(0xCC0F203D),
            primaryAccent = Color(0xFF7DF9FF),
            secondaryAccent = Color(0xFF3B82F6),
            iceAccent = Color(0xFFF0FCFF),
            textPrimary = Color(0xFFF4FCFF),
            textSecondary = Color(0xFF93B2CC),
            borderSubtle = Color(0x427DF9FF)
        )
        // 7. Black Panther Violet
        UltronThemePreset.BLACK_PANTHER_VIOLET -> UltronPalette(
            background = Color(0xFF05040A),
            surface = Color(0xFF120C21),
            surfaceGlass = Color(0xCC170F2B),
            primaryAccent = Color(0xFFA052FF),
            secondaryAccent = Color(0xFFC4B5FD),
            iceAccent = Color(0xFFF3EEFF),
            textPrimary = Color(0xFFF5F1FF),
            textSecondary = Color(0xFFA196BF),
            borderSubtle = Color(0x40A052FF)
        )
        // 8. Spider-Man Red Blue
        UltronThemePreset.SPIDER_MAN_RED_BLUE -> UltronPalette(
            background = Color(0xFF07050E),
            surface = Color(0xFF140D24),
            surfaceGlass = Color(0xCC1A112E),
            primaryAccent = Color(0xFFFF2E4D),
            secondaryAccent = Color(0xFF1E90FF),
            iceAccent = Color(0xFFFFEEF1),
            textPrimary = Color(0xFFFFF4F6),
            textSecondary = Color(0xFFB5A1B8),
            borderSubtle = Color(0x42FF2E4D)
        )
        // 9. Doctor Strange Orange
        UltronThemePreset.DOCTOR_STRANGE_ORANGE -> UltronPalette(
            background = Color(0xFF0B0503),
            surface = Color(0xFF1F1007),
            surfaceGlass = Color(0xCC26140A),
            primaryAccent = Color(0xFFFF8C1A),
            secondaryAccent = Color(0xFFFFD166),
            iceAccent = Color(0xFFFFF4E3),
            textPrimary = Color(0xFFFFF7EB),
            textSecondary = Color(0xFFC7AA93),
            borderSubtle = Color(0x44FF8C1A)
        )
        // 10. Loki Emerald
        UltronThemePreset.LOKI_EMERALD -> UltronPalette(
            background = Color(0xFF030A07),
            surface = Color(0xFF081C14),
            surfaceGlass = Color(0xCC0B241A),
            primaryAccent = Color(0xFF10E88A),
            secondaryAccent = Color(0xFFD4AF37),
            iceAccent = Color(0xFFE6FFF4),
            textPrimary = Color(0xFFEEFFF7),
            textSecondary = Color(0xFF8EB8A6),
            borderSubtle = Color(0x4210E88A)
        )
        // 11. Cyberpunk Pink
        UltronThemePreset.CYBERPUNK_PINK -> UltronPalette(
            background = Color(0xFF0A0412),
            surface = Color(0xFF1B092B),
            surfaceGlass = Color(0xCC210C33),
            primaryAccent = Color(0xFFFF2D95),
            secondaryAccent = Color(0xFF00F0FF),
            iceAccent = Color(0xFFFFEBF6),
            textPrimary = Color(0xFFFFF2FA),
            textSecondary = Color(0xFFBD9AC2),
            borderSubtle = Color(0x44FF2D95)
        )
        // 12. Matrix Green
        UltronThemePreset.MATRIX_GREEN -> UltronPalette(
            background = Color(0xFF020703),
            surface = Color(0xFF06160B),
            surfaceGlass = Color(0xCC081D0F),
            primaryAccent = Color(0xFF00FF66),
            secondaryAccent = Color(0xFF00B84C),
            iceAccent = Color(0xFFE3FFEF),
            textPrimary = Color(0xFFECFFF4),
            textSecondary = Color(0xFF7FB395),
            borderSubtle = Color(0x4200FF66)
        )
        // 13. Lava Fire
        UltronThemePreset.LAVA_FIRE -> UltronPalette(
            background = Color(0xFF0D0402),
            surface = Color(0xFF210B05),
            surfaceGlass = Color(0xCC290E07),
            primaryAccent = Color(0xFFFF5722),
            secondaryAccent = Color(0xFFFFB300),
            iceAccent = Color(0xFFFFEFE6),
            textPrimary = Color(0xFFFFF4ED),
            textSecondary = Color(0xFFC99D8E),
            borderSubtle = Color(0x44FF5722)
        )
        // 14. Ice Frost
        UltronThemePreset.ICE_FROST -> UltronPalette(
            background = Color(0xFF050A10),
            surface = Color(0xFF0C1824),
            surfaceGlass = Color(0xCC102030),
            primaryAccent = Color(0xFFBAEFFF),
            secondaryAccent = Color(0xFF38BDF8),
            iceAccent = Color(0xFFFFFFFF),
            textPrimary = Color(0xFFF8FCFF),
            textSecondary = Color(0xFF94ADC2),
            borderSubtle = Color(0x40BAEFFF)
        )
        // 15. Pure Gold
        UltronThemePreset.PURE_GOLD -> UltronPalette(
            background = Color(0xFF0A0803),
            surface = Color(0xFF1B1506),
            surfaceGlass = Color(0xCC211A08),
            primaryAccent = Color(0xFFFFD700),
            secondaryAccent = Color(0xFFFFB347),
            iceAccent = Color(0xFFFFF9DC),
            textPrimary = Color(0xFFFFFBE8),
            textSecondary = Color(0xFFC2B38A),
            borderSubtle = Color(0x46FFD700)
        )
    }
}
