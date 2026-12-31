package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.example.domain.model.AnimationQuality
import com.example.domain.model.WeatherCategory
import com.example.ui.theme.AtmosphericPalette
import kotlin.math.cos
import kotlin.math.sin

private data class Particle(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val drift: Float
)

/**
 * Battery-conscious adaptive atmospheric background Canvas.
 * - Pauses frame loop immediately when AnimationQuality == OFF, screen is inactive, or system animator scale == 0.
 * - Scales particle count cleanly between LOW and FULL.
 */
@Composable
fun AtmosphericBackground(
    palette: AtmosphericPalette,
    category: WeatherCategory,
    isDay: Boolean,
    animationQuality: AnimationQuality,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val systemAnimationsEnabled = remember {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    }
    val effectiveQuality = if (!isActive || !systemAnimationsEnabled) {
        AnimationQuality.OFF
    } else {
        animationQuality
    }

    var timeSeconds by remember { mutableFloatStateOf(0f) }

    val isFastParticleSky = category == WeatherCategory.RAIN ||
        category == WeatherCategory.DRIZZLE ||
        category == WeatherCategory.FREEZING_RAIN ||
        category == WeatherCategory.SNOW ||
        category == WeatherCategory.THUNDERSTORM

    LaunchedEffect(effectiveQuality, category) {
        if (effectiveQuality == AnimationQuality.OFF) return@LaunchedEffect
        var lastNanos = 0L
        val targetFrameIntervalNs = when {
            effectiveQuality == AnimationQuality.LOW -> 48_000_000L
            isFastParticleSky -> 16_000_000L // 60 fps for crisp falling rain/snow
            else -> 33_000_000L // 30 fps for slow clouds/fog/stars cuts GPU draw ~50%
        }
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                } else if (nanos - lastNanos >= targetFrameIntervalNs) {
                    val deltaSec = ((nanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.1f)
                    timeSeconds += deltaSec
                    lastNanos = nanos
                }
            }
        }
    }

    val particleCount = when (effectiveQuality) {
        AnimationQuality.OFF -> 0
        AnimationQuality.LOW -> 22
        AnimationQuality.FULL -> 48
    }

    val particles = remember(category, particleCount) {
        List(particleCount) { idx ->
            val seed = (idx * 73 + 19) % 997
            val fracX = (seed % 100) / 100f
            val fracY = ((seed * 37) % 100) / 100f
            val speed = 0.08f + ((idx * 13) % 10) * 0.025f
            val size = 1.5f + ((idx * 7) % 5) * 0.8f
            val alpha = 0.14f + ((idx * 11) % 6) * 0.055f
            val drift = (((idx * 29) % 11) - 5) * 0.008f
            Particle(fracX, fracY, speed, size, alpha, drift)
        }
    }

    val skyBrush = remember(palette) {
        Brush.verticalGradient(
            0.0f to palette.gradientTop,
            0.48f to palette.gradientMid,
            1.0f to palette.gradientBottom
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(skyBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft celestial ambient glow orb at top right
            val pulse = if (effectiveQuality == AnimationQuality.OFF) 0f else sin(timeSeconds * 0.4f) * 0.04f
            val glowCenter = Offset(w * 0.82f, h * 0.13f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.glow.copy(alpha = 0.34f + pulse),
                        palette.accent.copy(alpha = if (category == WeatherCategory.CLEAR && isDay) 0.14f else 0.06f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = w * 0.78f
                ),
                center = glowCenter,
                radius = w * 0.78f
            )

            // Secondary subtle horizon nebula
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.42f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.18f, h * 0.42f),
                radius = w * 0.55f
            )

            if (effectiveQuality == AnimationQuality.OFF) return@Canvas

            when (category) {
                WeatherCategory.RAIN, WeatherCategory.DRIZZLE, WeatherCategory.FREEZING_RAIN -> {
                    val streakLen = if (category == WeatherCategory.DRIZZLE) 18f else 34f
                    val speedMul = if (category == WeatherCategory.DRIZZLE) 1.5f else 2.6f
                    for (p in particles) {
                        val px = ((p.x + timeSeconds * 0.06f) % 1.1f) * w - w * 0.05f
                        val py = ((p.y + timeSeconds * p.speed * speedMul) % 1.1f) * h - h * 0.05f
                        drawLine(
                            color = Color(0xFF93C5FD).copy(alpha = p.alpha * 0.75f),
                            start = Offset(px, py),
                            end = Offset(px - 6f, py + streakLen),
                            strokeWidth = if (category == WeatherCategory.DRIZZLE) 1.4f else 2.1f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                WeatherCategory.SNOW -> {
                    for (p in particles) {
                        val sway = sin(timeSeconds * 1.1f + p.x * 12f) * 18f
                        val px = p.x * w + sway
                        val py = ((p.y + timeSeconds * p.speed * 0.42f) % 1.08f) * h - h * 0.04f
                        drawCircle(
                            color = Color(0xFFE0F2FE).copy(alpha = p.alpha * 1.1f),
                            radius = p.size * 1.15f,
                            center = Offset(px, py)
                        )
                    }
                }
                WeatherCategory.THUNDERSTORM -> {
                    // Subtle rainfall + occasional calm lightning flash envelope
                    for (p in particles) {
                        val px = ((p.x + timeSeconds * 0.09f) % 1.1f) * w - w * 0.05f
                        val py = ((p.y + timeSeconds * p.speed * 3.1f) % 1.1f) * h - h * 0.05f
                        drawLine(
                            color = Color(0xFFA5B4FC).copy(alpha = p.alpha * 0.7f),
                            start = Offset(px, py),
                            end = Offset(px - 8f, py + 38f),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                    val flashPhase = (timeSeconds % 9.5f)
                    if (flashPhase in 4.2f..4.42f) {
                        val flashAlpha = (1f - kotlin.math.abs(flashPhase - 4.31f) / 0.11f) * 0.14f
                        drawRect(color = Color(0xFFE0E7FF).copy(alpha = flashAlpha.coerceAtLeast(0f)))
                    }
                }
                WeatherCategory.CLOUDY, WeatherCategory.PARTLY_CLOUDY, WeatherCategory.FOG -> {
                    // Drifting soft mist bands
                    val bandCount = if (category == WeatherCategory.FOG) 4 else 3
                    for (i in 0 until bandCount) {
                        val bx = ((i * 0.38f + timeSeconds * (0.012f + i * 0.004f)) % 1.6f - 0.3f) * w
                        val by = h * (0.14f + i * 0.13f)
                        val radius = w * (0.48f + i * 0.08f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    palette.accent.copy(alpha = if (category == WeatherCategory.FOG) 0.10f else 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(bx, by),
                                radius = radius
                            ),
                            center = Offset(bx, by),
                            radius = radius
                        )
                    }
                }
                WeatherCategory.CLEAR -> {
                    if (!isDay) {
                        // Subtle twinkling night stars
                        for (p in particles.take(28)) {
                            val twinkle = (0.45f + 0.55f * sin(timeSeconds * (0.8f + p.speed * 3f) + p.x * 20f))
                            drawCircle(
                                color = Color(0xFFE2E8F0).copy(alpha = p.alpha * twinkle),
                                radius = p.size * 0.55f,
                                center = Offset(p.x * w, p.y * h * 0.55f)
                            )
                        }
                    } else {
                        // Gentle solar halo rays
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((i * 60.0) + timeSeconds * 4.0)
                            val end = Offset(
                                glowCenter.x + (cos(angle) * w * 0.42f).toFloat(),
                                glowCenter.y + (sin(angle) * w * 0.42f).toFloat()
                            )
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(palette.accent.copy(alpha = 0.08f), Color.Transparent),
                                    start = glowCenter,
                                    end = end
                                ),
                                start = glowCenter,
                                end = end,
                                strokeWidth = 28f
                            )
                        }
                    }
                }
            }
        }
    }
}
