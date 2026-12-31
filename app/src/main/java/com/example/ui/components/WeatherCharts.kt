package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.HourlyForecast
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.domain.model.WindUnit
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive smooth cubic Bezier temperature curve supporting finger scrubbing & tapping.
 * Shows live cursor hairline, highlighted point, haptic tick per hour, and floating glass tooltip.
 */
@Composable
fun TemperatureCurveChart(
    hourly: List<HourlyForecast>,
    unit: TemperatureUnit,
    timeFormat: TimeFormat,
    language: AppLanguage = AppLanguage.CS,
    windUnit: WindUnit = WindUnit.KMH,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val points = hourly.take(12)
    if (points.size < 2) return

    val isEn = language == AppLanguage.EN
    val haptic = LocalHapticFeedback.current
    var selectedIdx by remember(points) { mutableIntStateOf(-1) }

    val temps = remember(points, unit) {
        points.map {
            val v = WeatherFormatter.convertTemperature(it.temperatureC, unit)
            if (v.isFinite()) v else 0.0
        }
    }
    val minT = (temps.minOrNull() ?: 0.0) - 1.5
    val maxT = (temps.maxOrNull() ?: 10.0) + 1.5
    val span = (maxT - minT).coerceAtLeast(1.0)
    val keyIndices = remember(points.size) {
        listOf(0, 3, 6, 9, points.lastIndex)
            .filter { it in points.indices }
            .distinct()
    }

    fun indexFromX(x: Float, width: Float): Int {
        if (!width.isFinite() || width <= 0f || !x.isFinite()) return 0
        val frac = (x / width).coerceIn(0f, 1f)
        return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Live scrubbed hour readout (or subtle hint when idle)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val activePoint = points.getOrNull(selectedIdx)
            if (activePoint != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("chart_scrub_tooltip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherGlyph(
                            category = activePoint.condition.category,
                            isDay = activePoint.isDay,
                            size = 22.dp
                        )
                        Column {
                            Text(
                                text = "${
                                    if (selectedIdx == 0) (if (isEn) "Now" else "Teď")
                                    else WeatherFormatter.formatIsoHour(activePoint.timeIso, timeFormat)
                                } · ${WeatherFormatter.formatTemperature(activePoint.temperatureC, unit, true)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AetherTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activePoint.condition.label(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${activePoint.precipitationProbPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Air, contentDescription = null, tint = AetherTextSecondary, modifier = Modifier.size(13.dp))
                            Text(
                                text = WeatherFormatter.formatWind(activePoint.windSpeedKmh, windUnit),
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextSecondary
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    keyIndices.forEach { idx ->
                        Text(
                            text = WeatherFormatter.formatTemperature(points[idx].temperatureC, unit),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Scrubbable temperature canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val next = indexFromX(offset.x, size.width.toFloat())
                        if (next != selectedIdx) {
                            selectedIdx = next
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            selectedIdx = -1
                        }
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val next = indexFromX(offset.x, size.width.toFloat())
                            if (next != selectedIdx) {
                                selectedIdx = next
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = indexFromX(change.position.x, size.width.toFloat())
                            if (next != selectedIdx) {
                                selectedIdx = next
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
                .testTag("temperature_curve_chart")
        ) {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f || temps.size < 2) return@Canvas
            val padY = 14f.coerceAtMost(h / 4f)
            val chartH = (h - padY * 2f).coerceAtLeast(1f)

            val coords = temps.mapIndexed { i, t ->
                val x = (i.toFloat() / (temps.size - 1)) * w
                val norm = ((t - minT) / span).toFloat().coerceIn(0f, 1f)
                val y = padY + chartH * (1f - norm)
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

            // Key hour dots when idle
            keyIndices.forEach { idx ->
                val pt = coords.getOrNull(idx) ?: return@forEach
                drawCircle(color = Color(0xFF070D1B), radius = 6.5f, center = pt)
                drawCircle(color = accent.copy(alpha = if (selectedIdx == -1) 1f else 0.45f), radius = 4f, center = pt)
            }

            // Active scrubbed cursor hairline + luminous dot
            if (selectedIdx in coords.indices) {
                val activePt = coords[selectedIdx]
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(activePt.x, 0f),
                    end = Offset(activePt.x, h),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                        center = activePt,
                        radius = 22f
                    ),
                    radius = 22f,
                    center = activePt
                )
                drawCircle(color = Color(0xFF060E1C), radius = 9f, center = activePt)
                drawCircle(color = Color.White, radius = 5.5f, center = activePt)
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            keyIndices.forEach { idx ->
                val isSelected = idx == selectedIdx
                Text(
                    text = if (idx == 0) (if (isEn) "Now" else "Teď")
                    else WeatherFormatter.formatIsoHour(points[idx].timeIso, timeFormat),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) accent else AetherTextMuted,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        AnimatedVisibility(
            visible = selectedIdx == -1,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = if (isEn) "Slide your finger across the chart for details" else "Přejížděj prstem po grafu pro detail každé hodiny",
                style = MaterialTheme.typography.labelSmall,
                color = AetherTextMuted.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 4.dp)
            )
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

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(left, 0f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )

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
            listOf(0, 3, 6, 9, points.lastIndex)
                .filter { it in points.indices }
                .distinct()
                .forEach { idx ->
                    val pt = points[idx]
                    Text(
                        text = "${pt.precipitationProbPercent}% · ${
                            WeatherFormatter.formatIsoHour(pt.timeIso, timeFormat)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherTextSecondary
                    )
                }
        }
    }
}

/**
 * Minimalist Wind Compass Rose.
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
    val safeWeekMin = if (weekMin.isFinite()) weekMin else 0.0
    val safeWeekMax = if (weekMax.isFinite()) weekMax else safeWeekMin + 10.0
    val safeDayMin = if (dayMin.isFinite()) dayMin else safeWeekMin
    val safeDayMax = if (dayMax.isFinite()) dayMax else safeDayMin
    val span = (safeWeekMax - safeWeekMin).coerceAtLeast(1.0)
    val startFrac = ((safeDayMin - safeWeekMin) / span).toFloat().coerceIn(0f, 1f)
    val endFrac = ((safeDayMax - safeWeekMin) / span).toFloat().coerceIn(startFrac, 1f)

    Canvas(modifier = modifier.height(6.dp)) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f) return@Canvas
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
        val minBarW = (h * 1.4f).coerceAtMost(w)
        val rawStart = w * startFrac
        val rawWidth = (w * (endFrac - startFrac)).coerceAtLeast(minBarW)
        val barStart = rawStart.coerceIn(0f, (w - minBarW).coerceAtLeast(0f))
        val barWidth = rawWidth.coerceIn(0f, (w - barStart).coerceAtLeast(0f))
        if (barWidth > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFFF5B955)),
                    startX = barStart,
                    endX = barStart + barWidth
                ),
                topLeft = Offset(barStart, 0f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
        }
    }
}
