package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.WeatherCategory

// Deep Celestial Dark Premium Core Palette
val AetherVoid = Color(0xFF050811)
val AetherDeepNavy = Color(0xFF090F1E)
val AetherSurface = Color(0xFF0E1729)
val AetherSurfaceElevated = Color(0xFF142038)
val AetherGlassFill = Color(0x16FFFFFF)
val AetherGlassBorder = Color(0x26FFFFFF)
val AetherGlassHighlight = Color(0x38FFFFFF)

// Typography & Ink
val AetherTextPrimary = Color(0xFFF3F6FC)
val AetherTextSecondary = Color(0xFF9EB0CC)
val AetherTextMuted = Color(0xFF6B7F9E)

// Semantic Accents
val AetherCyan = Color(0xFF38BDF8)
val AetherSkyBlue = Color(0xFF5FA8FF)
val AetherSolarAmber = Color(0xFFF5B955)
val AetherGoldGlow = Color(0xFFFFCF75)
val AetherStormViolet = Color(0xFFA78BFA)
val AetherFrostIce = Color(0xFFBAE6FD)
val AetherEmerald = Color(0xFF34D399)
val AetherWarningAmber = Color(0xFFFBBF24)
val AetherDangerCoral = Color(0xFFFB7185)
val AetherMistSlate = Color(0xFF94A3B8)

// Colorblind-safe Radar Precipitation Scale (Universal Blue compatible + distinct luminance)
val RadarLightBlue = Color(0xFF7DD3FC)
val RadarModerateBlue = Color(0xFF2563EB)
val RadarHeavyGold = Color(0xFFF59E0B)
val RadarExtremeMagenta = Color(0xFFE11D48)

@Immutable
data class AtmosphericPalette(
    val gradientTop: Color,
    val gradientMid: Color,
    val gradientBottom: Color,
    val accent: Color,
    val glow: Color
)

fun atmosphericPaletteFor(category: WeatherCategory, isDay: Boolean, adaptive: Boolean): AtmosphericPalette {
    if (!adaptive) {
        return AtmosphericPalette(
            gradientTop = Color(0xFF0A1428),
            gradientMid = Color(0xFF070D1B),
            gradientBottom = AetherVoid,
            accent = AetherCyan,
            glow = Color(0xFF1D4ED8)
        )
    }
    return when (category) {
        WeatherCategory.CLEAR -> if (isDay) {
            AtmosphericPalette(
                gradientTop = Color(0xFF0F2747),
                gradientMid = Color(0xFF091529),
                gradientBottom = AetherVoid,
                accent = AetherSolarAmber,
                glow = Color(0xFF2B6CB0)
            )
        } else {
            AtmosphericPalette(
                gradientTop = Color(0xFF0A132B),
                gradientMid = Color(0xFF060B18),
                gradientBottom = AetherVoid,
                accent = AetherSkyBlue,
                glow = Color(0xFF312E81)
            )
        }
        WeatherCategory.PARTLY_CLOUDY -> AtmosphericPalette(
            gradientTop = if (isDay) Color(0xFF13243E) else Color(0xFF0C1528),
            gradientMid = Color(0xFF081020),
            gradientBottom = AetherVoid,
            accent = if (isDay) Color(0xFF6BB5FF) else Color(0xFF94B4E0),
            glow = Color(0xFF2B4C7E)
        )
        WeatherCategory.CLOUDY -> AtmosphericPalette(
            gradientTop = Color(0xFF141D2E),
            gradientMid = Color(0xFF0B111E),
            gradientBottom = AetherVoid,
            accent = Color(0xFF9BB0CE),
            glow = Color(0xFF334155)
        )
        WeatherCategory.FOG -> AtmosphericPalette(
            gradientTop = Color(0xFF18222F),
            gradientMid = Color(0xFF0D141F),
            gradientBottom = AetherVoid,
            accent = AetherMistSlate,
            glow = Color(0xFF475569)
        )
        WeatherCategory.DRIZZLE, WeatherCategory.RAIN, WeatherCategory.FREEZING_RAIN -> AtmosphericPalette(
            gradientTop = Color(0xFF0B2038),
            gradientMid = Color(0xFF071324),
            gradientBottom = AetherVoid,
            accent = AetherCyan,
            glow = Color(0xFF0284C7)
        )
        WeatherCategory.SNOW -> AtmosphericPalette(
            gradientTop = Color(0xFF16273B),
            gradientMid = Color(0xFF0C1726),
            gradientBottom = AetherVoid,
            accent = AetherFrostIce,
            glow = Color(0xFF38BDF8)
        )
        WeatherCategory.THUNDERSTORM -> AtmosphericPalette(
            gradientTop = Color(0xFF161533),
            gradientMid = Color(0xFF0B0E20),
            gradientBottom = AetherVoid,
            accent = AetherStormViolet,
            glow = Color(0xFF4F46E5)
        )
    }
}
