package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.Minutely15Forecast
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun HourlyForecastSection(
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val next24 = snapshot.hourly.take(24)
    val nowcast = snapshot.minutely15.take(12)
    val firstWetMinutely = nowcast.firstOrNull { it.precipitationMm >= 0.08 }
    val firstWetHourly = next24.firstOrNull { it.precipitationProbPercent >= 40 || it.precipitationMm >= 0.2 }

    val rainMessage = when {
        firstWetMinutely != null -> {
            val timeStr = WeatherFormatter.formatIsoHour(firstWetMinutely.timeIso, settings.timeFormat)
            if (isEn) "Light/moderate precipitation expected around $timeStr (15-min model)."
            else "Srážky mohou začít kolem $timeStr (15min nowcasting)."
        }
        firstWetHourly != null -> {
            val timeStr = WeatherFormatter.formatIsoHour(firstWetHourly.timeIso, settings.timeFormat)
            if (isEn) "${firstWetHourly.precipitationProbPercent}% chance of rain around $timeStr."
            else "Kolem $timeStr je ${firstWetHourly.precipitationProbPercent} % šance na srážky."
        }
        else -> {
            if (isEn) "No significant rain expected in the next few hours."
            else "V následujících hodinách se výraznější déšť neočekává."
        }
    }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        SectionHeader(
            title = if (isEn) "Hourly forecast" else "Nejbližší hodinová předpověď",
            icon = Icons.Rounded.Schedule,
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Plain-language rain-start summary strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (firstWetMinutely != null || firstWetHourly != null) AetherCyan.copy(alpha = 0.14f)
                    else Color.White.copy(alpha = 0.05f)
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (firstWetMinutely != null || firstWetHourly != null) Icons.Rounded.Umbrella else Icons.Rounded.WaterDrop,
                contentDescription = null,
                tint = if (firstWetMinutely != null || firstWetHourly != null) AetherCyan else AetherTextMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = rainMessage,
                style = MaterialTheme.typography.bodySmall,
                color = AetherTextPrimary
            )
        }

        Spacer(Modifier.height(12.dp))

        // Horizontal hourly cards
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(next24) { idx, hour ->
                val isNow = idx == 0
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isNow) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .padding(horizontal = 11.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isNow) (if (isEn) "Now" else "Teď")
                        else WeatherFormatter.formatIsoHour(hour.timeIso, settings.timeFormat),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNow) MaterialTheme.colorScheme.primary else AetherTextSecondary,
                        fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium
                    )
                    WeatherGlyph(category = hour.condition.category, isDay = hour.isDay, size = 26.dp)
                    Text(
                        text = WeatherFormatter.formatTemperature(hour.temperatureC, settings.temperatureUnit),
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherTextPrimary
                    )
                    Text(
                        text = "${hour.precipitationProbPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hour.precipitationProbPercent >= 35) AetherCyan else AetherTextMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Smooth interactive temperature curve
        TemperatureCurveChart(
            hourly = next24,
            unit = settings.temperatureUnit,
            timeFormat = settings.timeFormat,
            language = settings.language,
            windUnit = settings.windUnit,
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        // Optional 15-min precipitation nowcasting strip (only when real Open-Meteo data is present)
        if (nowcast.isNotEmpty() && nowcast.any { it.precipitationMm > 0.0 }) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 18.dp))
            Spacer(Modifier.height(10.dp))
            Nowcast15MinBars(
                points = nowcast,
                settings = settings,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }
    }
}

@Composable
private fun Nowcast15MinBars(
    points: List<Minutely15Forecast>,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val maxMm = (points.maxOfOrNull { it.precipitationMm } ?: 1.0).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (isEn) "15-min precipitation nowcast (next 3h)" else "Minutový nowcasting srážek (další 3 h · po 15 min)",
            style = MaterialTheme.typography.labelSmall,
            color = AetherCyan
        )
        Spacer(Modifier.height(8.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(38.dp)) {
            if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
                return@Canvas
            }
            val slotW = size.width / points.size
            val barW = (slotW * 0.6f).coerceAtLeast(5f)
            points.forEachIndexed { idx, pt ->
                val frac = (pt.precipitationMm / maxMm).toFloat().coerceIn(0f, 1f)
                val barH = (size.height * frac).coerceAtLeast(3f)
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(AetherCyan, Color(0xFF2563EB)), size.height - barH, size.height),
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(WeatherFormatter.formatIsoHour(points.first().timeIso, settings.timeFormat), style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
            Text(WeatherFormatter.formatIsoHour(points[points.size / 2].timeIso, settings.timeFormat), style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
            Text(WeatherFormatter.formatIsoHour(points.last().timeIso, settings.timeFormat), style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
        }
    }
}
