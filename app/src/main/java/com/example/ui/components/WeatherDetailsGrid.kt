package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CompareArrows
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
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

private data class CompactMetric(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Compact 2-column (4-row) liquid glass grid showing all 8 key atmospheric metrics,
 * plus an optional expandable Air Quality & Model Comparison strip so advanced data stays reachable.
 */
@Composable
fun WeatherDetailsGrid(
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val cur = snapshot.current
    var showAdvanced by remember { mutableStateOf(false) }

    val metrics = listOf(
        CompactMetric(
            label = if (isEn) "Humidity" else "Vlhkost",
            value = "${cur.humidityPercent} %",
            icon = Icons.Rounded.WaterDrop,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Wind" else "Vítr",
            value = "${WeatherFormatter.formatWind(cur.windSpeedKmh, settings.windUnit)} ${WeatherFormatter.windCompassLabel(cur.windDirectionDeg, settings.language)}",
            icon = Icons.Rounded.Air,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Wind gusts" else "Nárazy větru",
            value = WeatherFormatter.formatWind(cur.windGustsKmh, settings.windUnit),
            icon = Icons.Rounded.Air,
            accent = MaterialTheme.colorScheme.primary
        ),
        CompactMetric(
            label = "UV index",
            value = "${String.format(java.util.Locale.US, "%.1f", cur.uvIndex)} · ${WeatherFormatter.uvCategoryLabel(cur.uvIndex, settings.language)}",
            icon = Icons.Rounded.WbSunny,
            accent = AetherSolarAmber
        ),
        CompactMetric(
            label = if (isEn) "Pressure" else "Tlak",
            value = WeatherFormatter.formatPressure(cur.seaLevelPressureHpa, settings.pressureUnit),
            icon = Icons.Rounded.Compress,
            accent = MaterialTheme.colorScheme.secondary
        ),
        CompactMetric(
            label = if (isEn) "Dew point" else "Rosný bod",
            value = WeatherFormatter.formatTemperature(cur.dewPointC, settings.temperatureUnit, true),
            icon = Icons.Rounded.Thermostat,
            accent = AetherCyan
        ),
        CompactMetric(
            label = if (isEn) "Visibility" else "Viditelnost",
            value = WeatherFormatter.formatVisibility(cur.visibilityMeters, settings.language),
            icon = Icons.Rounded.Visibility,
            accent = AetherTextSecondary
        ),
        CompactMetric(
            label = if (isEn) "Feels like" else "Pocitově",
            value = WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit, true),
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
                    }
                }
            }
        }

        // Compact expandable AQI & Forecast Model Comparison strip
        val hasAdvanced = snapshot.airQuality != null || snapshot.modelComparison.isNotEmpty()
        if (hasAdvanced) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                tintAlpha = 0.055f,
                onClick = { showAdvanced = !showAdvanced }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Spa, contentDescription = null, tint = AetherEmerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = snapshot.airQuality?.let {
                                if (isEn) "Air quality EAQI ${it.europeanAqi} · Model comparison"
                                else "Ovzduší EAQI ${it.europeanAqi} · Porovnání modelů"
                            } ?: if (isEn) "Forecast model comparison" else "Porovnání předpovědních modelů",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherTextSecondary
                        )
                    }
                    Icon(
                        imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = AetherTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snapshot.airQuality?.let { aq ->
                            val tint = when {
                                aq.europeanAqi <= 40 -> AetherEmerald
                                aq.europeanAqi <= 60 -> AetherWarningAmber
                                else -> Color(0xFFFB7185)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${WeatherFormatter.aqiCategoryLabel(aq.europeanAqi, settings.language)} (CAMS)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tint
                                )
                                Text(
                                    text = "PM2.5 ${String.format(java.util.Locale.US, "%.1f", aq.pm25)} · PM10 ${String.format(java.util.Locale.US, "%.1f", aq.pm10)} · O₃ ${String.format(java.util.Locale.US, "%.0f", aq.ozone)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherTextMuted
                                )
                            }
                        }

                        if (snapshot.modelComparison.isNotEmpty()) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (isEn) "24h model spread" else "Porovnání modelů (24 h)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AetherTextSecondary
                                )
                            }
                            snapshot.modelComparison.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(m.modelName, style = MaterialTheme.typography.bodySmall, color = AetherTextPrimary)
                                    Text(
                                        "${WeatherFormatter.formatTemperature(m.next24hMinC, settings.temperatureUnit)} / ${WeatherFormatter.formatTemperature(m.next24hMaxC, settings.temperatureUnit)} · ${String.format(java.util.Locale.US, "%.1f", m.next24hPrecipMm)} mm",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AetherTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
