package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherCategory
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherFrostIce
import com.example.ui.theme.AetherGoldGlow
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherStormViolet
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherHero(
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val cur = snapshot.current
    val today = snapshot.daily.firstOrNull()
    val ageMin = snapshot.ageMinutes()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = WeatherFormatter.formatTemperature(cur.temperatureC, settings.temperatureUnit),
                    transitionSpec = {
                        fadeIn(tween(AetherMotion.QuickFadeMs)) togetherWith fadeOut(tween(AetherMotion.QuickFadeMs))
                    },
                    label = "hero_temp"
                ) { tempText ->
                    Text(
                        text = tempText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 90.sp,
                        lineHeight = 90.sp,
                        letterSpacing = (-4).sp,
                        color = AetherTextPrimary
                    )
                }
                Text(
                    text = cur.condition.label(settings.language),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            AnimatedWeatherHeroIllustration(
                category = cur.condition.category,
                isDay = cur.isDay,
                animationQuality = settings.effectiveAnimationQuality,
                isActive = isActive,
                modifier = Modifier.size(134.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = if (isEn) {
                    "Feels ${WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit)}"
                } else {
                    "Pocitově ${WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit)}"
                },
                icon = Icons.Rounded.Thermostat,
                tint = AetherTextPrimary
            )
            if (today != null) {
                StatusPill(
                    text = "Max ${WeatherFormatter.formatTemperature(today.tempMaxC, settings.temperatureUnit)}",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = AetherSolarAmber
                )
                StatusPill(
                    text = "Min ${WeatherFormatter.formatTemperature(today.tempMinC, settings.temperatureUnit)}",
                    icon = Icons.Rounded.ArrowDownward,
                    tint = AetherCyan
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isEn) {
                "Updated: ${WeatherFormatter.formatAgeLabel(ageMin, settings.language)} · ${WeatherFormatter.formatEpochTime(snapshot.fetchedAtEpochMs / 1000L, settings)}"
            } else {
                "Aktualizováno: ${WeatherFormatter.formatAgeLabel(ageMin, settings.language)} (${WeatherFormatter.formatEpochTime(snapshot.fetchedAtEpochMs / 1000L, settings)})"
            },
            style = MaterialTheme.typography.labelSmall,
            color = AetherTextMuted
        )
    }
}

@Composable
fun AnimatedWeatherHeroIllustration(
    category: WeatherCategory,
    isDay: Boolean,
    animationQuality: AnimationQuality,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val systemAnimEnabled = remember {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    }
    val shouldAnimate = isActive && systemAnimEnabled && animationQuality != AnimationQuality.OFF

    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimate, category, animationQuality) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNs = 0L
        val interval = if (animationQuality == AnimationQuality.LOW) 48_000_000L else 16_000_000L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs == 0L) lastNs = ns
                else if (ns - lastNs >= interval) {
                    t += ((ns - lastNs) / 1_000_000_000f).coerceAtMost(0.08f)
                    lastNs = ns
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val floatY = if (shouldAnimate) sin(t * 1.4f) * h * 0.025f else 0f

        fun drawHalo(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
            val pulse = if (shouldAnimate) sin(t * 1.2f) * r * 0.08f else 0f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r + pulse
                ),
                radius = r + pulse,
                center = Offset(cx, cy)
            )
        }

        fun drawSunOrb(cx: Float, cy: Float, r: Float) {
            drawHalo(cx, cy, r * 2.15f, AetherSolarAmber, 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF3C4), AetherGoldGlow, AetherSolarAmber),
                    center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                    radius = r * 1.3f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            val rayRot = if (shouldAnimate) t * 14f else 0f
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0 + rayRot)
                val inner = r * 1.32f
                val outer = r * (if (i % 2 == 0) 1.68f else 1.50f)
                drawLine(
                    color = AetherGoldGlow.copy(alpha = 0.72f),
                    start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                    end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                    strokeWidth = w * 0.026f,
                    cap = StrokeCap.Round
                )
            }
        }

        fun drawCrescentMoon(cx: Float, cy: Float, r: Float) {
            drawHalo(cx, cy, r * 2.1f, Color(0xFF60A5FA), 0.28f)
            val moonPath = Path().apply {
                addOval(Rect(cx - r, cy - r, cx + r, cy + r))
            }
            drawPath(
                path = moonPath,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF8FAFC), Color(0xFF93C5FD)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            )
            drawCircle(
                color = Color(0xFF0A1426),
                radius = r * 0.78f,
                center = Offset(cx + r * 0.36f, cy - r * 0.22f)
            )
            // Subtle accent stars
            val twinkle = if (shouldAnimate) (0.5f + 0.5f * sin(t * 2.4f)) else 0.85f
            drawCircle(Color(0xFFE0F2FE).copy(alpha = twinkle), w * 0.018f, Offset(w * 0.20f, h * 0.26f))
            drawCircle(Color(0xFFBAE6FD).copy(alpha = 0.7f), w * 0.013f, Offset(w * 0.80f, h * 0.24f))
        }

        fun drawLayeredCloud(left: Float, top: Float, width: Float, bright: Color, dark: Color) {
            val ch = width * 0.54f
            drawCircle(
                brush = Brush.verticalGradient(listOf(bright, dark), top, top + ch),
                radius = width * 0.25f,
                center = Offset(left + width * 0.34f, top + ch * 0.42f)
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(bright, dark), top, top + ch),
                radius = width * 0.20f,
                center = Offset(left + width * 0.62f, top + ch * 0.48f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(bright, dark), top + ch * 0.22f, top + ch),
                topLeft = Offset(left + width * 0.08f, top + ch * 0.42f),
                size = Size(width * 0.84f, ch * 0.46f),
                cornerRadius = CornerRadius(ch * 0.24f, ch * 0.24f)
            )
            // Subtle specular rim on top of cloud
            drawArc(
                color = Color.White.copy(alpha = 0.36f),
                startAngle = 200f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(left + width * 0.12f, top + ch * 0.18f),
                size = Size(width * 0.44f, ch * 0.44f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }

        when (category) {
            WeatherCategory.CLEAR -> {
                if (isDay) drawSunOrb(w * 0.52f, h * 0.48f + floatY, w * 0.20f)
                else drawCrescentMoon(w * 0.52f, h * 0.48f + floatY, w * 0.24f)
            }
            WeatherCategory.PARTLY_CLOUDY -> {
                if (isDay) drawSunOrb(w * 0.63f, h * 0.30f + floatY * 0.4f, w * 0.15f)
                else drawCrescentMoon(w * 0.64f, h * 0.29f + floatY * 0.4f, w * 0.16f)
                val drift = if (shouldAnimate) sin(t * 0.8f) * w * 0.025f else 0f
                drawLayeredCloud(w * 0.08f + drift, h * 0.36f + floatY, w * 0.74f, Color(0xFFF1F5F9), Color(0xFF94A3B8))
            }
            WeatherCategory.CLOUDY -> {
                val d1 = if (shouldAnimate) sin(t * 0.6f) * w * 0.02f else 0f
                val d2 = if (shouldAnimate) cos(t * 0.7f) * w * 0.025f else 0f
                drawHalo(w * 0.5f, h * 0.45f, w * 0.45f, Color(0xFF64748B), 0.22f)
                drawLayeredCloud(w * 0.20f + d1, h * 0.22f, w * 0.64f, Color(0xFFCBD5E1), Color(0xFF475569))
                drawLayeredCloud(w * 0.06f + d2, h * 0.38f + floatY, w * 0.80f, Color(0xFFE2E8F0), Color(0xFF64748B))
            }
            WeatherCategory.FOG -> {
                drawHalo(w * 0.5f, h * 0.45f, w * 0.48f, Color(0xFF94A3B8), 0.20f)
                drawLayeredCloud(w * 0.12f, h * 0.18f + floatY * 0.6f, w * 0.74f, Color(0xFFCBD5E1), Color(0xFF64748B))
                for (i in 0..2) {
                    val shift = if (shouldAnimate) sin(t * 0.9f + i * 1.4f) * w * 0.045f else 0f
                    val y = h * (0.64f + i * 0.11f)
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.65f - i * 0.14f),
                        start = Offset(w * 0.16f + shift, y),
                        end = Offset(w * 0.84f + shift, y),
                        strokeWidth = h * 0.045f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCategory.DRIZZLE, WeatherCategory.RAIN, WeatherCategory.FREEZING_RAIN -> {
                val dropColor = if (category == WeatherCategory.FREEZING_RAIN) AetherFrostIce else AetherCyan
                drawHalo(w * 0.5f, h * 0.45f, w * 0.46f, dropColor, 0.22f)
                drawLayeredCloud(w * 0.10f, h * 0.14f + floatY * 0.5f, w * 0.80f, Color(0xFFB4C5D8), Color(0xFF334155))
                val dropCount = if (category == WeatherCategory.DRIZZLE) 4 else 5
                for (i in 0 until dropCount) {
                    val baseX = w * (0.24f + i * (0.52f / (dropCount - 1)))
                    val phase = if (shouldAnimate) (t * 1.5f + i * 0.27f) % 1f else (i % 2) * 0.45f
                    val topY = h * (0.58f + phase * 0.24f)
                    val alpha = (1f - phase) * 0.95f
                    drawLine(
                        color = dropColor.copy(alpha = alpha),
                        start = Offset(baseX, topY),
                        end = Offset(baseX - w * 0.035f, topY + h * (if (category == WeatherCategory.DRIZZLE) 0.09f else 0.14f)),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCategory.SNOW -> {
                drawHalo(w * 0.5f, h * 0.45f, w * 0.48f, AetherFrostIce, 0.22f)
                drawLayeredCloud(w * 0.10f, h * 0.15f + floatY * 0.5f, w * 0.80f, Color(0xFFE2E8F0), Color(0xFF64748B))
                for (i in 0 until 6) {
                    val baseX = w * (0.22f + i * 0.11f)
                    val phase = if (shouldAnimate) (t * 0.48f + i * 0.21f) % 1f else (i % 3) * 0.3f
                    val sway = if (shouldAnimate) sin(t * 1.8f + i * 1.5f) * w * 0.03f else 0f
                    drawCircle(
                        color = AetherFrostIce.copy(alpha = (1f - phase * 0.65f)),
                        radius = w * (0.025f + (i % 2) * 0.01f),
                        center = Offset(baseX + sway, h * (0.60f + phase * 0.28f))
                    )
                }
            }
            WeatherCategory.THUNDERSTORM -> {
                val flash = if (shouldAnimate) {
                    val p = t % 4.5f
                    if (p in 2.0f..2.22f) (1f - abs(p - 2.11f) / 0.11f) else 0f
                } else 0.35f
                drawHalo(w * 0.5f, h * 0.5f, w * 0.48f, AetherStormViolet, 0.26f + flash * 0.25f)
                drawLayeredCloud(w * 0.10f, h * 0.14f + floatY * 0.5f, w * 0.80f, Color(0xFF94A3B8), Color(0xFF1E293B))
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.52f)
                    lineTo(w * 0.41f, h * 0.72f)
                    lineTo(w * 0.53f, h * 0.72f)
                    lineTo(w * 0.44f, h * 0.93f)
                }
                drawPath(
                    path = bolt,
                    color = AetherGoldGlow.copy(alpha = 0.75f + flash * 0.25f),
                    style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
                )
            }
        }
    }
}
