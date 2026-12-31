package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AetherLogoMark
import com.example.ui.components.DailyForecastExpandable
import com.example.ui.components.DashboardShimmerSkeleton
import com.example.ui.components.HourlyForecastSection
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.RadarPreview
import com.example.ui.components.WeatherDetailsGrid
import com.example.ui.components.WeatherHero
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber
import com.example.ui.viewmodel.RadarViewModel

/**
 * Single primary scrollable weather dashboard in the exact AETHER hierarchy:
 * A. Header (AETHER logo, menu button, active location, refresh status)
 * B. Main weather hero
 * C. Compact 8-metric weather details grid
 * D. Hourly forecast + 15-min nowcasting + rain-start insight
 * E. Expandable 7-day (+16) daily forecast
 * F. Interactive radar preview
 */
@Composable
fun WeatherDashboard(
    uiState: WeatherUiState,
    settings: UserSettings,
    recentAlert: AlertHistoryItem?,
    radarViewModel: RadarViewModel,
    listState: LazyListState,
    isAppResumed: Boolean,
    isDrawerOpen: Boolean,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFullscreenRadar: () -> Unit,
    onOpenAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val isActive = isAppResumed && !isDrawerOpen
    val animateUi = isActive && settings.effectiveAnimationQuality != AnimationQuality.OFF

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (uiState) {
            is WeatherUiState.Loading -> {
                DashboardHeader(
                    locationName = if (isEn) "Loading…" else "Načítám…",
                    regionLabel = null,
                    statusLabel = if (isEn) "Syncing" else "Aktualizace",
                    isRefreshing = true,
                    hasWarning = false,
                    animateDot = animateUi,
                    language = settings.language,
                    onOpenDrawer = onOpenDrawer,
                    onRefresh = onRefresh,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
                DashboardShimmerSkeleton(
                    animate = animateUi,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }

            is WeatherUiState.Error -> {
                DashboardHeader(
                    locationName = "AETHER",
                    regionLabel = null,
                    statusLabel = if (isEn) "Offline" else "Bez spojení",
                    isRefreshing = false,
                    hasWarning = true,
                    animateDot = false,
                    language = settings.language,
                    onOpenDrawer = onOpenDrawer,
                    onRefresh = onRefresh,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = AetherWarningAmber,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (isEn) "Weather data unavailable" else "Data nejsou dostupná",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AetherTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("dashboard_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  " + if (isEn) "Retry" else "Zkusit znovu")
                            }
                        }
                    }
                }
            }

            is WeatherUiState.Success -> {
                val snapshot = uiState.snapshot
                val ageMin = snapshot.ageMinutes()
                val statusLabel = when {
                    uiState.isRefreshing -> if (isEn) "Updating…" else "Aktualizuji…"
                    uiState.networkWarning != null -> if (isEn) "Offline · cache" else "Offline · cache"
                    else -> WeatherFormatter.formatAgeLabel(ageMin, settings.language)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("weather_dashboard_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // A. Header
                    item(key = "header", contentType = "header") {
                        DashboardHeader(
                            locationName = snapshot.locationName,
                            regionLabel = snapshot.regionName.ifBlank { null },
                            statusLabel = statusLabel,
                            isRefreshing = uiState.isRefreshing,
                            hasWarning = uiState.networkWarning != null,
                            animateDot = animateUi,
                            language = settings.language,
                            onOpenDrawer = onOpenDrawer,
                            onRefresh = onRefresh,
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }

                    // Network warning banner when offline/stale
                    if (uiState.networkWarning != null) {
                        item(key = "network_warning", contentType = "banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AetherWarningAmber.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = AetherWarningAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = uiState.networkWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AetherTextPrimary
                                )
                            }
                        }
                    }

                    // B. Main weather hero
                    item(key = "hero", contentType = "hero") {
                        WeatherHero(
                            snapshot = snapshot,
                            settings = settings,
                            isActive = isActive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 4.dp)
                        )
                    }

                    // Optional compact alert banner when a user rule recently triggered
                    if (recentAlert != null) {
                        item(key = "recent_alert", contentType = "banner") {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .testTag("dashboard_alert_banner"),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                tintAlpha = 0.10f,
                                highlightColor = AetherWarningAmber,
                                onClick = onOpenAlerts
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = AetherWarningAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = recentAlert.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AetherTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = recentAlert.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AetherTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // C. Quick 8-metric details grid (+ plain-language air quality card)
                    item(key = "details_grid", contentType = "details") {
                        WeatherDetailsGrid(
                            snapshot = snapshot,
                            settings = settings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }

                    // D. Hourly forecast + scrubbable curve + 15-min nowcasting + rain-start insight
                    item(key = "hourly", contentType = "hourly") {
                        HourlyForecastSection(
                            snapshot = snapshot,
                            settings = settings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }

                    // E. Expandable daily forecast (7 days, toggle up to 16)
                    item(key = "daily", contentType = "daily") {
                        DailyForecastExpandable(
                            snapshot = snapshot,
                            settings = settings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }

                    // F. Interactive radar preview placed below daily forecast
                    item(key = "radar_preview", contentType = "radar") {
                        RadarPreview(
                            radarViewModel = radarViewModel,
                            snapshot = snapshot,
                            settings = settings,
                            onOpenFullscreenRadar = onOpenFullscreenRadar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }

                    // Attribution footer
                    item(key = "attribution", contentType = "footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .navigationBarsPadding()
                                .padding(top = 4.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Open-Meteo.com (CC BY 4.0) & CAMS · RainViewer API",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextMuted,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isEn) {
                                    "Weather forecasts are not official government warnings."
                                } else {
                                    "Předpovědi nejsou oficiální výstrahy ČHMÚ."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextMuted.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    locationName: String,
    regionLabel: String?,
    statusLabel: String,
    isRefreshing: Boolean,
    hasWarning: Boolean,
    animateDot: Boolean,
    language: AppLanguage,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = language == AppLanguage.EN
    val dotAlpha = if (animateDot) {
        val transition = rememberInfiniteTransition(label = "status_pulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "dot_alpha"
        )
        a
    } else {
        0.9f
    }
    val dotColor = when {
        hasWarning -> AetherWarningAmber
        isRefreshing -> AetherCyan
        else -> AetherEmerald
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("dashboard_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = if (isEn) "Open menu" else "Otevřít boční menu",
                    tint = AetherTextPrimary
                )
            }

            AetherLogoMark(iconSize = 20.dp, showWordmark = true)

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("dashboard_refresh_button")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = AetherCyan
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = if (isEn) "Refresh weather" else "Aktualizovat počasí",
                        tint = AetherTextSecondary
                    )
                }
            }
        }

        // Active location + refresh status pill (tappable to open place menu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDrawer)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = AetherCyan,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.titleLarge,
                        color = AetherTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (regionLabel != null) {
                        Text(
                            text = regionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                AnimatedVisibility(visible = statusLabel.isNotBlank()) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
