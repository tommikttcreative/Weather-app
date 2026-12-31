package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.GeocodingResult
import com.example.domain.model.RadarLayer
import com.example.domain.model.RadarUiDataState
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AetherChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocationSearch
import com.example.ui.components.RadarMapCanvas
import com.example.ui.components.StatusPill
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber
import com.example.ui.theme.RadarHeavyGold
import com.example.ui.theme.RadarLightBlue
import com.example.ui.theme.RadarModerateBlue
import com.example.ui.viewmodel.RadarViewModel
import kotlin.math.roundToInt

/**
 * Fullscreen interactive radar experience supporting map zoom z = 4..14 (down to village/town level)
 * while honestly labeling RainViewer's native z = 7 radar resolution.
 */
@Composable
fun FullscreenRadar(
    radarViewModel: RadarViewModel,
    weatherUiState: WeatherUiState,
    settings: UserSettings,
    searchQuery: String,
    searchResults: List<GeocodingResult>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isEn = settings.language == AppLanguage.EN
    val snapshot = (weatherUiState as? WeatherUiState.Success)?.snapshot
    val userLat = snapshot?.latitude ?: 50.0755
    val userLon = snapshot?.longitude ?: 14.4378

    val radarState by radarViewModel.radarState.collectAsStateWithLifecycle()
    val frameIndex by radarViewModel.selectedFrameIndex.collectAsStateWithLifecycle()
    val isPlaying by radarViewModel.isPlaying.collectAsStateWithLifecycle()
    val selectedLayer by radarViewModel.selectedLayer.collectAsStateWithLifecycle()
    val tileBitmaps by radarViewModel.tileBitmaps.collectAsStateWithLifecycle()
    val isLoadingTiles by radarViewModel.isLoadingTiles.collectAsStateWithLifecycle()

    var centerLat by remember { mutableDoubleStateOf(userLat) }
    var centerLon by remember { mutableDoubleStateOf(userLon) }
    var mapZoom by remember { mutableIntStateOf(7) }
    var showSearch by remember { mutableStateOf(false) }
    var showLayers by remember { mutableStateOf(false) }
    var searchedPin by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val prefetchLimit = settings.powerMode.radarPrefetchFrames
    val timeline = (radarState as? RadarUiDataState.Available)?.timeline
    val activeFrame = timeline?.allFrames?.getOrNull(frameIndex)

    LaunchedEffect(userLat, userLon) {
        radarViewModel.loadTimeline(userLat, userLon, prefetchLimit)
    }

    DisposableEffect(Unit) {
        onDispose { radarViewModel.pause() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF060E1B), Color(0xFF030710))))
    ) {
        // Full-bleed interactive map canvas (supports village-level zoom z=4..14)
        RadarMapCanvas(
            centerLat = centerLat,
            centerLon = centerLon,
            userLat = userLat,
            userLon = userLon,
            mapZoom = mapZoom,
            radarNativeMaxZoom = radarViewModel.maxSupportedZoom,
            frameEpoch = if (selectedLayer == RadarLayer.RAIN) activeFrame?.epochSeconds else null,
            tileBitmaps = tileBitmaps,
            interactive = true,
            searchedMarker = searchedPin,
            onPanAndZoom = { dLat, dLon, zDelta ->
                if (dLat.isFinite() && dLon.isFinite()) {
                    centerLat = (centerLat + dLat).coerceIn(40.0, 60.0)
                    centerLon = (centerLon + dLon).coerceIn(2.0, 30.0)
                }
                val nextZ = (mapZoom + zDelta).coerceIn(4, 14)
                if (nextZ != mapZoom) mapZoom = nextZ
                radarViewModel.requestVisibleTiles(centerLat, centerLon, mapZoom, prefetchLimit)
            }
        )

        // Top Floating Glass Controls + Honest Resolution Badge + Search
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RadarGlassCircle(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDesc = if (isEn) "Back" else "Zpět",
                    onClick = onBack,
                    testTag = "fullscreen_radar_back"
                )

                // Live/Forecast + Honest native z7 badge
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (activeFrame != null) {
                        StatusPill(
                            text = if (activeFrame.isForecast) (if (isEn) "FORECAST" else "PŘEDPOVĚĎ")
                            else (if (isEn) "ACTUAL RADAR" else "AKTUÁLNÍ RADAR"),
                            tint = if (activeFrame.isForecast) AetherWarningAmber else AetherCyan,
                            backgroundColor = Color(0xDC050A14)
                        )
                    }
                    if (mapZoom > radarViewModel.maxSupportedZoom) {
                        StatusPill(
                            text = if (isEn) "Radar z7 (regional)" else "Radar z7 · orientační",
                            tint = AetherWarningAmber,
                            backgroundColor = Color(0xDC050A14)
                        )
                    }
                }

                RadarGlassCircle(
                    icon = Icons.Rounded.Search,
                    contentDesc = if (isEn) "Search town" else "Hledat obec",
                    onClick = { showSearch = !showSearch },
                    testTag = "fullscreen_radar_search_button"
                )
            }

            AnimatedVisibility(visible = showSearch) {
                LocationSearch(
                    query = searchQuery,
                    results = searchResults,
                    isSearching = isSearching,
                    language = settings.language,
                    onQueryChange = onSearchQueryChange,
                    onResultSelected = { res ->
                        centerLat = res.latitude
                        centerLon = res.longitude
                        searchedPin = res.latitude to res.longitude
                        mapZoom = 10
                        radarViewModel.requestVisibleTiles(centerLat, centerLon, mapZoom, prefetchLimit)
                        showSearch = false
                        onSearchQueryChange("")
                    },
                    onClose = {
                        showSearch = false
                        onSearchQueryChange("")
                    }
                )
            }

            // Plain-language movement insight
            (radarState as? RadarUiDataState.Available)?.currentInsight?.let { insight ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    tintAlpha = 0.16f
                ) {
                    Text(
                        text = if (isEn) insight.approachTrendEn else insight.approachTrendCs,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextPrimary
                    )
                }
            }
        }

        // Right-side Zoom (+ / -), Recenter, Layers
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadarGlassCircle(
                icon = Icons.Rounded.Add,
                contentDesc = if (isEn) "Zoom in" else "Přiblížit",
                enabled = mapZoom < 14,
                onClick = {
                    mapZoom = (mapZoom + 1).coerceAtMost(14)
                    radarViewModel.requestVisibleTiles(centerLat, centerLon, mapZoom, prefetchLimit)
                },
                testTag = "fullscreen_radar_zoom_in"
            )
            RadarGlassCircle(
                icon = Icons.Rounded.Remove,
                contentDesc = if (isEn) "Zoom out" else "Oddálit",
                enabled = mapZoom > 4,
                onClick = {
                    mapZoom = (mapZoom - 1).coerceAtLeast(4)
                    radarViewModel.requestVisibleTiles(centerLat, centerLon, mapZoom, prefetchLimit)
                },
                testTag = "fullscreen_radar_zoom_out"
            )
            RadarGlassCircle(
                icon = Icons.Rounded.MyLocation,
                contentDesc = if (isEn) "My location" else "Moje poloha",
                onClick = {
                    centerLat = userLat
                    centerLon = userLon
                    searchedPin = null
                    radarViewModel.requestVisibleTiles(centerLat, centerLon, mapZoom, prefetchLimit)
                }
            )
            RadarGlassCircle(
                icon = Icons.Rounded.Layers,
                contentDesc = if (isEn) "Layers" else "Vrstvy",
                onClick = { showLayers = !showLayers }
            )
        }

        if (isLoadingTiles) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center).size(30.dp),
                color = AetherCyan,
                strokeWidth = 2.5.dp
            )
        }

        // Bottom Controls: Legend + Layer drawer + Timeline scrubber
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = showLayers) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(14.dp),
                    tintAlpha = 0.16f
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RadarLayer.entries.forEach { layer ->
                            AetherChip(
                                text = if (isEn) layer.labelEn else layer.labelCs,
                                selected = selectedLayer == layer,
                                onClick = { radarViewModel.selectLayer(layer) }
                            )
                        }
                    }
                    if (!selectedLayer.isSupportedByRainViewer) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isEn) {
                                "Public RainViewer API provides precipitation reflectivity only (no separate snow/storm layer)."
                            } else {
                                "Veřejné API RainViewer neposkytuje oddělenou vrstvu pro ${selectedLayer.labelCs.lowercase()}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherWarningAmber
                        )
                    }
                }
            }

            // Legend Pill (colorblind-friendly symbols + text)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xDC050A14))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarLegendDot(RadarLightBlue, "◔", if (isEn) "Light" else "Slabý")
                RadarLegendDot(RadarModerateBlue, "◑", if (isEn) "Moderate" else "Střední")
                RadarLegendDot(RadarHeavyGold, "●", if (isEn) "Heavy" else "Silný")
                Text("z$mapZoom", style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
            }

            // Timeline Control Card
            if (timeline != null && timeline.allFrames.isNotEmpty()) {
                val frames = timeline.allFrames
                val latestPastIndex = (timeline.pastFrames.size - 1).coerceAtLeast(0)
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    tintAlpha = 0.18f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { radarViewModel.togglePlayback(centerLat, centerLon, mapZoom, prefetchLimit) },
                            shape = CircleShape,
                            color = AetherCyan.copy(alpha = 0.24f),
                            modifier = Modifier.size(48.dp).testTag("fullscreen_radar_play")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = AetherCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeFrame?.let { WeatherFormatter.formatEpochTime(it.epochSeconds, settings) } ?: "--:--",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "RainViewer · -${timeline.ageMinutes()} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherTextMuted
                                )
                            }
                            val maxFrameFloat = (frames.size - 1).coerceAtLeast(1).toFloat()
                            Slider(
                                value = frameIndex.toFloat().coerceIn(0f, maxFrameFloat),
                                onValueChange = { v ->
                                    radarViewModel.pause()
                                    radarViewModel.selectFrame(v.roundToInt(), centerLat, centerLon, mapZoom, prefetchLimit)
                                },
                                valueRange = 0f..maxFrameFloat,
                                colors = SliderDefaults.colors(
                                    thumbColor = AetherCyan,
                                    activeTrackColor = AetherCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }

                    if (frameIndex != latestPastIndex) {
                        TextButton(
                            onClick = { radarViewModel.jumpToLatestActual(centerLat, centerLon, mapZoom, prefetchLimit) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "BACK TO LATEST" else "ZPĚT NA AKTUÁLNÍ ČAS")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarGlassCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color(0xDC050A14),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.22f else 0.08f), CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (enabled) AetherTextPrimary else AetherTextMuted,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun RadarLegendDot(color: Color, symbol: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(symbol, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(label, color = AetherTextPrimary, style = MaterialTheme.typography.labelSmall)
    }
}
