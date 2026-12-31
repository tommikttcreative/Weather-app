package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalAtmosphericPalette = staticCompositionLocalOf {
    AtmosphericPalette(
        gradientTop = Color(0xFF0A1428),
        gradientMid = Color(0xFF070D1B),
        gradientBottom = AetherVoid,
        accent = AetherCyan,
        glow = Color(0xFF1D4ED8)
    )
}

private val AetherShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AetherWeatherTheme(
    palette: AtmosphericPalette = LocalAtmosphericPalette.current,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = AetherVoid,
        primaryContainer = palette.accent.copy(alpha = 0.18f),
        onPrimaryContainer = AetherTextPrimary,
        secondary = AetherSkyBlue,
        onSecondary = AetherVoid,
        secondaryContainer = AetherSurfaceElevated,
        onSecondaryContainer = AetherTextPrimary,
        tertiary = AetherSolarAmber,
        background = AetherVoid,
        onBackground = AetherTextPrimary,
        surface = AetherSurface,
        onSurface = AetherTextPrimary,
        surfaceVariant = AetherSurfaceElevated,
        onSurfaceVariant = AetherTextSecondary,
        outline = AetherGlassBorder,
        outlineVariant = Color(0x14FFFFFF),
        error = AetherDangerCoral,
        onError = AetherVoid
    )

    CompositionLocalProvider(LocalAtmosphericPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AetherTypography,
            shapes = AetherShapes,
            content = content
        )
    }
}
