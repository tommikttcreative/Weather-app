package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.WeatherCategory
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherFrostIce
import com.example.ui.theme.AetherGoldGlow
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherStormViolet
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom crisp geometric weather glyph rendered on Canvas for cohesive premium identity.
 */
@Composable
fun WeatherGlyph(
    category: WeatherCategory,
    isDay: Boolean = true,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        fun drawSun(cx: Float, cy: Float, r: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AetherGoldGlow, AetherSolarAmber),
                    center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                val inner = r * 1.35f
                val outer = r * 1.72f
                drawLine(
                    color = AetherSolarAmber.copy(alpha = 0.85f),
                    start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                    end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                    strokeWidth = w * 0.065f,
                    cap = StrokeCap.Round
                )
            }
        }

        fun drawMoon(cx: Float, cy: Float, r: Float) {
            val moonPath = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
            }
            drawPath(
                path = moonPath,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFE2E8F0), Color(0xFF93C5FD)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            )
            drawCircle(
                color = Color(0xFF0A1428),
                radius = r * 0.82f,
                center = Offset(cx + r * 0.42f, cy - r * 0.25f)
            )
        }

        fun drawCloud(left: Float, top: Float, width: Float, tintTop: Color, tintBottom: Color) {
            val ch = width * 0.56f
            drawCircle(
                brush = Brush.verticalGradient(listOf(tintTop, tintBottom), top, top + ch),
                radius = width * 0.26f,
                center = Offset(left + width * 0.36f, top + ch * 0.42f)
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(tintTop, tintBottom), top, top + ch),
                radius = width * 0.21f,
                center = Offset(left + width * 0.64f, top + ch * 0.48f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(tintTop, tintBottom), top + ch * 0.2f, top + ch),
                topLeft = Offset(left + width * 0.08f, top + ch * 0.42f),
                size = Size(width * 0.84f, ch * 0.48f),
                cornerRadius = CornerRadius(ch * 0.24f, ch * 0.24f)
            )
        }

        when (category) {
            WeatherCategory.CLEAR -> {
                if (isDay) drawSun(w * 0.5f, h * 0.5f, w * 0.22f)
                else drawMoon(w * 0.5f, h * 0.5f, w * 0.28f)
            }
            WeatherCategory.PARTLY_CLOUDY -> {
                if (isDay) drawSun(w * 0.62f, h * 0.33f, w * 0.16f)
                else drawMoon(w * 0.64f, h * 0.31f, w * 0.18f)
                drawCloud(w * 0.08f, h * 0.34f, w * 0.72f, Color(0xFFF1F5F9), Color(0xFF94A3B8))
            }
            WeatherCategory.CLOUDY -> {
                drawCloud(w * 0.18f, h * 0.22f, w * 0.62f, Color(0xFFCBD5E1), Color(0xFF64748B))
                drawCloud(w * 0.08f, h * 0.36f, w * 0.76f, Color(0xFFE2E8F0), Color(0xFF7B8FA8))
            }
            WeatherCategory.FOG -> {
                drawCloud(w * 0.12f, h * 0.18f, w * 0.74f, Color(0xFFCBD5E1), Color(0xFF64748B))
                for (i in 0..2) {
                    val y = h * (0.64f + i * 0.13f)
                    val startX = w * (0.14f + if (i == 1) 0.08f else 0f)
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.8f - i * 0.15f),
                        start = Offset(startX, y),
                        end = Offset(w * 0.86f - (if (i == 2) w * 0.1f else 0f), y),
                        strokeWidth = h * 0.065f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCategory.DRIZZLE -> {
                drawCloud(w * 0.12f, h * 0.16f, w * 0.76f, Color(0xFFCBD5E1), Color(0xFF64748B))
                for (i in 0..2) {
                    val x = w * (0.30f + i * 0.20f)
                    drawCircle(
                        color = AetherCyan,
                        radius = w * 0.045f,
                        center = Offset(x, h * (0.72f + (i % 2) * 0.10f))
                    )
                }
            }
            WeatherCategory.RAIN, WeatherCategory.FREEZING_RAIN -> {
                drawCloud(w * 0.10f, h * 0.14f, w * 0.80f, Color(0xFF94A3B8), Color(0xFF475569))
                val dropColor = if (category == WeatherCategory.FREEZING_RAIN) AetherFrostIce else AetherCyan
                for (i in 0..2) {
                    val x = w * (0.28f + i * 0.22f)
                    val topY = h * (0.64f + (i % 2) * 0.08f)
                    drawLine(
                        color = dropColor,
                        start = Offset(x, topY),
                        end = Offset(x - w * 0.06f, topY + h * 0.18f),
                        strokeWidth = w * 0.07f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCategory.SNOW -> {
                drawCloud(w * 0.10f, h * 0.15f, w * 0.80f, Color(0xFFE2E8F0), Color(0xFF94A3B8))
                for (i in 0..2) {
                    val x = w * (0.28f + i * 0.22f)
                    val cy = h * (0.72f + (i % 2) * 0.11f)
                    drawCircle(color = AetherFrostIce, radius = w * 0.055f, center = Offset(x, cy))
                }
            }
            WeatherCategory.THUNDERSTORM -> {
                drawCloud(w * 0.10f, h * 0.13f, w * 0.80f, Color(0xFF64748B), Color(0xFF334155))
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.72f)
                    lineTo(w * 0.52f, h * 0.72f)
                    lineTo(w * 0.44f, h * 0.92f)
                }
                drawPath(
                    path = bolt,
                    color = AetherSolarAmber,
                    style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
                )
                drawCircle(color = AetherStormViolet.copy(alpha = 0.7f), radius = w * 0.04f, center = Offset(w * 0.28f, h * 0.74f))
                drawCircle(color = AetherStormViolet.copy(alpha = 0.7f), radius = w * 0.04f, center = Offset(w * 0.72f, h * 0.76f))
            }
        }
    }
}
