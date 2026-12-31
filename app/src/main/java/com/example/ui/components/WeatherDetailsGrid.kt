package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AirQualitySnapshot
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber
import kotlin.math.abs

private data class CompactMetric(
    val label: String,
    val value: String,
    val hint: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Compact 2-column (4-row) liquid glass grid showing all 8 key atmospheric metrics with
 * everyday, layman-friendly sub-hints, plus a dedicated plain-language Air Quality card
 * and optional forecast confidence / model breakdown.
 */
@Composable
fun WeatherDetailsGrid(
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val cur = snapshot.current
    var showPollutantDetails by remember { mutableStateOf(false) }

    val feelsDiff = cur.feelsLikeC - cur.temperatureC
    val feelsHint = when {
        abs(feelsDiff) < 1.5 -> if (isEn) "Like real temp" else "Jako skutečná"
        feelsDiff < 0 -> if (isEn) "Feels cooler" else "Chladněji (vítr)"
        else -> if (isEn) "Feels warmer" else "Tepleji než číslo"
    }

    val metrics = listOf(
        CompactMetric(
            label = if (isEn) "Humidity" else "Vlhkost",
            value = "${cur.humidityPercent} %",
            hint = WeatherFormatter.humidityHint(cur.humidityPercent, settings.language),
            icon = Icons.Rounded.WaterDrop,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Wind" else "Vítr",
            value = "${WeatherFormatter.formatWind(cur.windSpeedKmh, settings.windUnit)} ${WeatherFormatter.windCompassLabel(cur.windDirectionDeg, settings.language)}",
            hint = WeatherFormatter.windHint(cur.windSpeedKmh, settings.language),
            icon = Icons.Rounded.Air,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Wind gusts" else "Nárazy větru",
            value = WeatherFormatter.formatWind(cur.windGustsKmh, settings.windUnit),
            hint = WeatherFormatter.windHint(cur.windGustsKmh, settings.language),
            icon = Icons.Rounded.Air,
            accent = MaterialTheme.colorScheme.primary
        ),
        CompactMetric(
            label = "UV index",
            value = "${String.format(java.util.Locale.US, "%.1f", cur.uvIndex)} · ${WeatherFormatter.uvCategoryLabel(cur.uvIndex, settings.language)}",
            hint = WeatherFormatter.uvAdviceShort(cur.uvIndex, settings.language),
            icon = Icons.Rounded.WbSunny,
            accent = AetherSolarAmber
        ),
        CompactMetric(
            label = if (isEn) "Pressure" else "Tlak",
            value = WeatherFormatter.formatPressure(cur.seaLevelPressureHpa, settings.pressureUnit),
            hint = WeatherFormatter.pressureHint(cur.seaLevelPressureHpa, settings.language),
            icon = Icons.Rounded.Compress,
            accent = MaterialTheme.colorScheme.secondary
        ),
        CompactMetric(
            label = if (isEn) "Dew point" else "Rosný bod",
            value = WeatherFormatter.formatTemperature(cur.dewPointC, settings.temperatureUnit, true),
            hint = WeatherFormatter.dewPointHint(cur.dewPointC, settings.language),
            icon = Icons.Rounded.Thermostat,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Visibility" else "Viditelnost",
            value = WeatherFormatter.formatVisibility(cur.visibilityMeters, settings.language),
            hint = WeatherFormatter.visibilityHint(cur.visibilityMeters, settings.language),
            icon = Icons.Rounded.Visibility,
            accent = AetherTextSecondary
        ),
        CompactMetric(
            label = if (isEn) "Feels like" else "Pocitově",
            value = WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit, true),
            hint = feelsHint,
            icon = Icons.Rounded.Thermostat,
            accent = AetherSolarAmber
        )
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        metrics.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { metric ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        tintAlpha = 0.065f
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = metric.icon,
                                contentDescription = metric.label,
                                tint = metric.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = metric.value,
                            style = MaterialTheme.typography.titleMedium,
                            color = AetherTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = metric.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherTextSecondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Plain-language Air Quality Card (immediately understandable without jargon)
        snapshot.airQuality?.let { aq ->
            AirQualityLaymanCard(
                aq = aq,
                snapshot = snapshot,
                settings = settings,
                expanded = showPollutantDetails,
                onToggleExpanded = { showPollutantDetails = !showPollutantDetails }
            )
        }
    }
}

@Composable
private fun AirQualityLaymanCard(
    aq: AirQualitySnapshot,
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    val isEn = settings.language == AppLanguage.EN
    val statusColor = when {
        aq.europeanAqi <= 20 -> AetherEmerald
        aq.europeanAqi <= 40 -> Color(0xFF84CC16)
        aq.europeanAqi <= 60 -> AetherWarningAmber
        aq.europeanAqi <= 80 -> Color(0xFFF97316)
        else -> Color(0xFFFB7185)
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("air_quality_card"),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        tintAlpha = 0.07f,
        highlightColor = statusColor,
        onClick = onToggleExpanded
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Spa, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isEn) "Air quality" else "Kvalita ovzduší",
                    style = MaterialTheme.typography.titleSmall,
                    color = AetherTextPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = WeatherFormatter.aqiCategoryLabel(aq.europeanAqi, settings.language),
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = AetherTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Everyday human advice
        Text(
            text = WeatherFormatter.aqiAdvice(aq.europeanAqi, settings.language),
            style = MaterialTheme.typography.bodySmall,
            color = AetherTextSecondary
        )

        Spacer(Modifier.height(10.dp))

        // Intuitive colored scale bar (0 = best -> 100+ = worst)
        val frac = (aq.europeanAqi / 100f).coerceIn(0.03f, 1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        ) {
            if (!size.width.isFinite() || !size.height.isFinite() || size.width <= size.height || size.height <= 0f) {
                return@Canvas
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(AetherEmerald, Color(0xFF84CC16), AetherWarningAmber, Color(0xFFF97316), Color(0xFFFB7185))
                ),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                alpha = 0.35f
            )
            val markerX = (size.width * frac).coerceIn(size.height / 2f, size.width - size.height / 2f)
            drawRoundRect(
                color = statusColor,
                size = Size(markerX, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            drawCircle(
                color = Color.White,
                radius = size.height * 0.65f,
                center = Offset(markerX, size.height / 2f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isEn) "Clean" else "Čistý", style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
            Text(if (isEn) "Index ${aq.europeanAqi}" else "Index ${aq.europeanAqi}", style = MaterialTheme.typography.labelSmall, color = AetherTextSecondary)
            Text(if (isEn) "Poor" else "Špatný", style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
        }

        // Expandable plain-language breakdown of pollutants & forecast confidence
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                PollutantRow(
                    title = if (isEn) "Fine dust (PM2.5)" else "Jemný prach (PM2.5)",
                    subtitle = if (isEn) "Smoke & exhaust particles" else "Drobné částice z dopravy a topení",
                    rating = WeatherFormatter.pollutantRating(aq.pm25, 10.0, 25.0, settings.language),
                    value = "${String.format(java.util.Locale.US, "%.1f", aq.pm25)} µg/m³",
                    isGood = aq.pm25 <= 10.0
                )
                PollutantRow(
                    title = if (isEn) "Coarse dust (PM10)" else "Polétavý prach (PM10)",
                    subtitle = if (isEn) "Road dust & allergens" else "Běžný prach z cest a okolí",
                    rating = WeatherFormatter.pollutantRating(aq.pm10, 20.0, 50.0, settings.language),
                    value = "${String.format(java.util.Locale.US, "%.1f", aq.pm10)} µg/m³",
                    isGood = aq.pm10 <= 20.0
                )
                PollutantRow(
                    title = if (isEn) "Ozone (O₃)" else "Přízemní ozón (O₃)",
                    subtitle = if (isEn) "Can irritate eyes on sunny days" else "Vzniká za slunečného počasí",
                    rating = WeatherFormatter.pollutantRating(aq.ozone, 60.0, 100.0, settings.language),
                    value = "${String.format(java.util.Locale.US, "%.0f", aq.ozone)} µg/m³",
                    isGood = aq.ozone <= 60.0
                )

                if (snapshot.modelComparison.size >= 2) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(top = 2.dp))
                    val maxSpread = snapshot.modelComparison.maxOf { it.next24hMaxC } -
                        snapshot.modelComparison.minOf { it.next24hMaxC }
                    val confidenceText = when {
                        maxSpread <= 1.5 -> if (isEn) "High confidence – forecast models agree closely." else "Vysoká jistota – meteorologické modely se shodují."
                        maxSpread <= 3.0 -> if (isEn) "Good confidence – minor temperature differences possible." else "Dobrá jistota – teplota se může lišit o 2–3 °C."
                        else -> if (isEn) "Lower confidence – models disagree, watch updates." else "Nižší jistota – modely se rozcházejí, sleduj aktualizace."
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (isEn) "Forecast reliability" else "Spolehlivost předpovědi",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherTextPrimary
                        )
                    }
                    Text(
                        text = confidenceText,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary
                    )
                    snapshot.modelComparison.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.modelName, style = MaterialTheme.typography.labelSmall, color = AetherTextPrimary)
                            Text(
                                "${WeatherFormatter.formatTemperature(m.next24hMinC, settings.temperatureUnit)} / ${WeatherFormatter.formatTemperature(m.next24hMaxC, settings.temperatureUnit)} · ${String.format(java.util.Locale.US, "%.1f", m.next24hPrecipMm)} mm",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PollutantRow(
    title: String,
    subtitle: String,
    rating: String,
    value: String,
    isGood: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = AetherTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = rating,
                style = MaterialTheme.typography.labelLarge,
                color = if (isGood) AetherEmerald else AetherWarningAmber,
                fontWeight = FontWeight.SemiBold
            )
            Text(value, style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
        }
    }
}
