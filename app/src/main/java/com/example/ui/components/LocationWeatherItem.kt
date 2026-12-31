package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherCondition
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun LocationWeatherItem(
    location: SavedLocation,
    isActive: Boolean,
    showEditControls: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    settings: UserSettings,
    onSelect: () -> Unit,
    onSetDefault: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val condition = location.cachedWmoCode?.let { WeatherCondition.fromWmoCode(it, location.cachedIsDay) }
    val shape = RoundedCornerShape(18.dp)

    val startTint by animateColorAsState(
        targetValue = if (isActive) Color(0xFF1D6FE8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.045f),
        animationSpec = tween(260),
        label = "loc_bg_start"
    )
    val endTint by animateColorAsState(
        targetValue = if (isActive) Color(0xFF0E7490).copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(260),
        label = "loc_bg_end"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) Color(0xFF38BDF8).copy(alpha = 0.34f) else Color.White.copy(alpha = 0.055f),
        animationSpec = tween(260),
        label = "loc_border"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(startTint, endTint)))
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("drawer_location_${location.locationKey}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (condition != null) {
                WeatherGlyph(category = condition.category, isDay = location.cachedIsDay, size = 30.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = if (isActive) AetherCyan else AetherTextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (location.isCurrentAuto) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = AetherCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherTextPrimary,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (location.isDefault) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = if (isEn) "Default" else "Výchozí",
                            tint = AetherSolarAmber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = condition?.label(settings.language)
                            ?: if (location.isCurrentAuto) (if (isEn) "Auto location" else "Automatická poloha")
                            else listOf(location.region, location.country).filter { it.isNotBlank() }.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (location.cachedPrecipProb != null && location.cachedPrecipProb >= 20) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(11.dp))
                            Text(
                                text = "${location.cachedPrecipProb}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherCyan
                            )
                        }
                    }
                }
            }

            Text(
                text = location.cachedTempC?.let { WeatherFormatter.formatTemperature(it, settings.temperatureUnit) } ?: "—",
                style = MaterialTheme.typography.headlineMedium,
                color = AetherTextPrimary
            )
        }

        if (showEditControls) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSetDefault) {
                    Icon(
                        imageVector = if (location.isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (isEn) "Set default" else "Nastavit jako výchozí",
                        tint = if (location.isDefault) AetherSolarAmber else AetherTextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (!location.isCurrentAuto) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = if (isEn) "Move up" else "Posunout výš",
                            tint = if (canMoveUp) AetherTextPrimary else AetherTextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = if (isEn) "Move down" else "Posunout níž",
                            tint = if (canMoveDown) AetherTextPrimary else AetherTextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isEn) "Delete" else "Smazat",
                            tint = Color(0xFFFB7185),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
