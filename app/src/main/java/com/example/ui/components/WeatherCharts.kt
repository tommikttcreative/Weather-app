package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.HourlyForecast
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextSecondary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth cubic Bezier temperature curve with gradient fill beneath.
 */
@Composable
fun TemperatureCurveChart(
    hourly: List<HourlyForecast>,
    unit: TemperatureUnit,
    timeFormat: TimeFormat,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val points = hourly.take(12)
    if (points.size < 2) return

    val temps = points.map { WeatherFormatter.convertTemperature(it.temperatureC, unit) }
    val minT = (temps.minOrNull() ?: 0.0) - 1.5
    val maxT = (temps.maxOrNull() ?: 10.0) + 1.5
    val span = (maxT - minT).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 3, 6, 9, points.lastIndex).distinct().forEach { idx ->
                Text(
                    text = WeatherFormatter.formatTemperature(points[idx].temperatureC, unit),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 12f
            val chartH = h - padY * 2f

            val coords = temps.mapIndexed { i, t ->
                val x = (i.toFloat() / (temps.size - 1)) * w
                val y = padY + chartH * (1f - ((t - minT) / span).toFloat())
                Offset(x, y)
            }

            // Faint horizontal guide lines
            for (g in 0..2) {
                val gy = padY + chartH * (g / 2f)
                drawLine(
                    color = Color.White.copy(alpha = 0.07f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = accent,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )

            // Subtle nodes on key hours
            listOf(0, 3, 6, 9, coords.lastIndex).distinct().forEach { idx ->
                val pt = coords[idx]
                drawCircle(color = Color(0xFF070D1B), radius = 7f, center = pt)
                drawCircle(color = accent, radius = 4.5f, center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 3, 6, 9, points.lastIndex).distinct().forEach { idx ->
                Text(
                    text = if (idx == 0) "Teď" else WeatherFormatter.formatIsoHour(points[idx].timeIso, timeFormat),
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherTextMuted
                )
            }
        }
    }
}

/**
 * Precipitation probability & volume bar chart (clearly communicates probability != certainty).
 */
@Composable
fun PrecipitationBarsChart(
    hourly: List<HourlyForecast>,
    timeFormat: TimeFormat,
    modifier: Modifier = Modifier
) {
    val points = hourly.take(12)
    if (points.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / points.size
            val barW = (slotW * 0.56f).coerceAtLeast(6f)

            points.forEachIndexed { idx, item ->
                val probFrac = (item.precipitationProbPercent / 100f).coerceIn(0f, 1f)
                val barH = (h * probFrac).coerceAtLeast(if (item.precipitationMm > 0.0) 8f else 3f)
                val left = idx * slotW + (slotW - barW) / 2f

                // Track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(left, 0f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )

                // Probability fill
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(AetherCyan, Color(0xFF2563EB)),
                        startY = h - barH,
                        endY = h
                    ),
                    topLeft = Offset(left, h - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 3, 6, 9, points.lastIndex).distinct().forEach { idx ->
                Text(
                    text = "${points[idx].precipitationProbPercent}% · ${
                        WeatherFormatter.formatIsoHour(points[idx].timeIso, timeFormat)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherTextSecondary
                )
            }
        }
    }
}

/**
 * Minimalist Wind Compass Rose for Details screen.
 */
@Composable
fun WindCompassGauge(
    directionDeg: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.minDimension / 2f) - 10f

        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )
        // Cardinal ticks
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0 - 90.0)
            val inner = if (i % 2 == 0) radius - 14f else radius - 8f
            drawLine(
                color = if (i == 0) Color(0xFFFB7185) else Color.White.copy(alpha = 0.35f),
                start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                end = Offset(cx + (cos(angle) * radius).toFloat(), cy + (sin(angle) * radius).toFloat()),
                strokeWidth = if (i % 2 == 0) 3.5f else 2f,
                cap = StrokeCap.Round
            )
        }
        // Wind direction pointer
        val windAngle = Math.toRadians(directionDeg.toDouble() - 90.0)
        val tip = Offset(
            cx + (cos(windAngle) * (radius - 16f)).toFloat(),
            cy + (sin(windAngle) * (radius - 16f)).toFloat()
        )
        val tail = Offset(
            cx - (cos(windAngle) * (radius * 0.45f)).toFloat(),
            cy - (sin(windAngle) * (radius * 0.45f)).toFloat()
        )
        drawLine(
            color = AetherCyan,
            start = tail,
            end = tip,
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawCircle(color = AetherCyan, radius = 6f, center = tip)
        drawCircle(color = Color.White, radius = 4f, center = Offset(cx, cy))
    }
}

/**
 * Thermal range bar for daily forecast list showing relative min/max position across the full week.
 */
@Composable
fun ThermalRangeBar(
    dayMin: Double,
    dayMax: Double,
    weekMin: Double,
    weekMax: Double,
    modifier: Modifier = Modifier
) {
    val span = (weekMax - weekMin).coerceAtLeast(1.0)
    val startFrac = ((dayMin - weekMin) / span).toFloat().coerceIn(0f, 1f)
    val endFrac = ((dayMax - weekMin) / span).toFloat().coerceIn(startFrac + 0.06f, 1f)

    Canvas(modifier = modifier.height(6.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
        val barStart = w * startFrac
        val barWidth = (w * (endFrac - startFrac)).coerceAtLeast(h * 1.4f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF38BDF8), Color(0xFFF5B955)),
                startX = barStart,
                endX = barStart + barWidth
            ),
            topLeft = Offset(barStart, 0f),
            size = Size(barWidth.coerceAtMost(w - barStart), h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
    }
}
