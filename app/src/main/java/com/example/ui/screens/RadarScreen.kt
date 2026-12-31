package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.RadarLayer
import com.example.domain.model.RadarTimeline
import com.example.domain.model.RadarUiDataState
import com.example.domain.model.RainIntensity
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AetherChip
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber
import com.example.ui.theme.RadarHeavyGold
import com.example.ui.theme.RadarLightBlue
import com.example.ui.theme.RadarModerateBlue
import com.example.ui.viewmodel.RadarTileKey
import com.example.ui.viewmodel.RadarViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private data class MapCity(val name: String, val lat: Double, val lon: Double, val major: Boolean = false)

private val REFERENCE_CITIES = listOf(
    MapCity("Praha", 50.0755, 14.4378, true),
    MapCity("Brno", 49.1951, 16.6068, true),
    MapCity("Ostrava", 49.8209, 18.2625, false),
    MapCity("Plzeň", 49.7384, 13.3736, false),
    MapCity("Liberec", 50.7663, 15.0543, false),
    MapCity("Olomouc", 49.5938, 17.2509, false),
    MapCity("Č. Budějovice", 48.9745, 14.4743, false),
    MapCity("Hr. Králové", 50.2092, 15.8328, false),
    MapCity("Vídeň", 48.2082, 16.3738, true),
    MapCity("Bratislava", 48.1486, 17.1077, false),
    MapCity("Drážďany", 51.0504, 13.7373, false),
    MapCity("Mnichov", 48.1351, 11.5820, true),
    MapCity("Berlín", 52.5200, 13.4050, true),
    MapCity("Krakov", 50.0647, 19.9450, false),
    MapCity("Varšava", 52.2297, 21.0122, true)
)

// Simplified real geographic outline of Czech Republic (lat, lon) for dark orientation context
private val CZECHIA_BORDER = listOf(
    50.25 to 12.10, 50.45 to 12.85, 50.75 to 13.65, 51.05 to 14.32, 50.85 to 15.10,
    50.72 to 15.80, 50.48 to 16.45, 50.25 to 17.05, 50.05 to 17.75, 49.90 to 18.40,
    49.52 to 18.85, 49.18 to 18.25, 48.85 to 17.65, 48.62 to 16.95, 48.72 to 16.05,
    48.58 to 15.05, 48.62 to 14.15, 48.98 to 13.45, 49.45 to 12.70, 49.85 to 12.40,
    50.25 to 12.10
)

@Composable
fun RadarScreen(
    radarViewModel: RadarViewModel,
    weatherUiState: WeatherUiState,
    settings: UserSettings,
    onOpenLocations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val snapshot = (weatherUiState as? WeatherUiState.Success)?.snapshot
    val userLat = snapshot?.latitude ?: 50.0755
    val userLon = snapshot?.longitude ?: 14.4378
    val locationName = snapshot?.locationName ?: "Praha"

    val radarState by radarViewModel.radarState.collectAsStateWithLifecycle()
    val frameIndex by radarViewModel.selectedFrameIndex.collectAsStateWithLifecycle()
    val isPlaying by radarViewModel.isPlaying.collectAsStateWithLifecycle()
    val selectedLayer by radarViewModel.selectedLayer.collectAsStateWithLifecycle()
    val tileBitmaps by radarViewModel.tileBitmaps.collectAsStateWithLifecycle()
    val isLoadingTiles by radarViewModel.isLoadingTiles.collectAsStateWithLifecycle()

    var centerLat by remember { mutableDoubleStateOf(userLat) }
    var centerLon by remember { mutableDoubleStateOf(userLon) }
    var zoom by remember { mutableIntStateOf(6) }
    var showLayersPanel by remember { mutableStateOf(false) }

    val prefetchLimit = settings.powerMode.radarPrefetchFrames

    LaunchedEffect(userLat, userLon) {
        centerLat = userLat
        centerLon = userLon
        radarViewModel.loadTimeline(userLat, userLon, prefetchLimit = prefetchLimit)
    }

    // Stop playback immediately when leaving the screen to conserve battery
    DisposableEffect(Unit) {
        onDispose { radarViewModel.pause() }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isEn) "Rain Radar" else "Srážkový radar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AetherTextPrimary
                )
                Text(
                    text = locationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextSecondary
                )
            }
            Row {
                IconButton(
                    onClick = onOpenLocations,
                    modifier = Modifier.testTag("radar_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = if (isEn) "Search city" else "Vyhledat místo", tint = AetherTextSecondary)
                }
                IconButton(
                    onClick = { radarViewModel.loadTimeline(centerLat, centerLon, prefetchLimit, forceRefresh = true) },
                    modifier = Modifier.testTag("radar_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = if (isEn) "Refresh radar" else "Obnovit radar", tint = AetherTextSecondary)
                }
            }
        }

        // Dynamic Plain-Language Radar Summary ("Where is it raining? Where is it going?")
        when (val state = radarState) {
            is RadarUiDataState.Available -> {
                val insight = state.currentInsight
                val summaryText = if (insight != null) {
                    if (isEn) insight.approachTrendEn else insight.approachTrendCs
                } else {
                    if (isEn) "Checking precipitation around your location…" else "Analyzuji srážky v okolí tvé polohy…"
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    contentPadding = PaddingValues(14.dp),
                    borderColor = if (insight?.isRainingNow == true) AetherCyan.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AetherCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (insight?.isRainingNow == true) Icons.Rounded.Umbrella else Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = AetherCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.titleSmall,
                                color = AetherTextPrimary
                            )
                            if (insight != null) {
                                Text(
                                    text = if (isEn) insight.confidenceLabelEn else insight.confidenceLabelCs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherTextMuted
                                )
                            }
                        }
                    }
                }
            }
            is RadarUiDataState.Unavailable -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    borderColor = AetherWarningAmber.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = AetherWarningAmber, modifier = Modifier.size(26.dp))
                        Text(
                            text = if (isEn) state.reasonEn else state.reasonCs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherTextPrimary
                        )
                    }
                }
            }
            RadarUiDataState.Loading -> Unit
        }

        // Interactive Radar Map Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(360.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF07101E), Color(0xFF050A14)))
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                .testTag("radar_map_canvas")
        ) {
            when (val state = radarState) {
                RadarUiDataState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = AetherCyan)
                            Text(
                                text = if (isEn) "Loading live radar frames…" else "Načítám radarové snímky…",
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextSecondary
                            )
                        }
                    }
                }
                is RadarUiDataState.Unavailable -> {
                    RadarMapSurface(
                        centerLat = centerLat,
                        centerLon = centerLon,
                        userLat = userLat,
                        userLon = userLon,
                        zoom = zoom,
                        frameEpoch = null,
                        tileBitmaps = emptyMap(),
                        onPan = { dLat, dLon ->
                            centerLat = (centerLat + dLat).coerceIn(38.0, 62.0)
                            centerLon = (centerLon + dLon).coerceIn(0.0, 32.0)
                        }
                    )
                    Surface(
                        color = Color(0xCC07101E),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.align(Alignment.Center).padding(20.dp)
                    ) {
                        Text(
                            text = if (isEn) "Radar overlay unavailable" else "Radarová vrstva není dostupná",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherWarningAmber,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                is RadarUiDataState.Available -> {
                    val activeFrame = state.timeline.allFrames.getOrNull(frameIndex)
                    RadarMapSurface(
                        centerLat = centerLat,
                        centerLon = centerLon,
                        userLat = userLat,
                        userLon = userLon,
                        zoom = zoom,
                        frameEpoch = if (selectedLayer == RadarLayer.RAIN) activeFrame?.epochSeconds else null,
                        tileBitmaps = tileBitmaps,
                        onPan = { dLat, dLon ->
                            centerLat = (centerLat + dLat).coerceIn(38.0, 62.0)
                            centerLon = (centerLon + dLon).coerceIn(0.0, 32.0)
                            radarViewModel.requestVisibleTiles(centerLat, centerLon, zoom, prefetchLimit)
                        }
                    )

                    // Top-left Live/Actual vs Forecast Badge + Age
                    if (activeFrame != null) {
                        val ageMin = state.timeline.ageMinutes()
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = if (activeFrame.isForecast) {
                                    if (isEn) "FORECAST" else "PŘEDPOVĚĎ"
                                } else {
                                    if (isEn) "ACTUAL RADAR" else "AKTUÁLNÍ RADAR"
                                },
                                tint = if (activeFrame.isForecast) AetherWarningAmber else AetherCyan,
                                backgroundColor = Color(0xCC050A14)
                            )
                            if (ageMin >= 20) {
                                StatusPill(
                                    text = if (isEn) "Stale · ${ageMin}m" else "Starší · $ageMin min",
                                    tint = AetherWarningAmber,
                                    backgroundColor = Color(0xCC050A14)
                                )
                            }
                        }
                    }

                    if (isLoadingTiles) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp).size(18.dp),
                            strokeWidth = 2.dp,
                            color = AetherCyan
                        )
                    }
                }
            }

            // Right-side Simple Map Controls (Zoom +, Zoom -, My Location, Layers)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapControlCircle(
                    icon = Icons.Rounded.Add,
                    contentDesc = if (isEn) "Zoom in" else "Přiblížit",
                    enabled = zoom < radarViewModel.maxSupportedZoom,
                    onClick = {
                        zoom = (zoom + 1).coerceAtMost(radarViewModel.maxSupportedZoom)
                        radarViewModel.requestVisibleTiles(centerLat, centerLon, zoom, prefetchLimit)
                    }
                )
                MapControlCircle(
                    icon = Icons.Rounded.Remove,
                    contentDesc = if (isEn) "Zoom out" else "Oddálit",
                    enabled = zoom > 4,
                    onClick = {
                        zoom = (zoom - 1).coerceAtLeast(4)
                        radarViewModel.requestVisibleTiles(centerLat, centerLon, zoom, prefetchLimit)
                    }
                )
                MapControlCircle(
                    icon = Icons.Rounded.MyLocation,
                    contentDesc = if (isEn) "Center on my location" else "Zpět na mou polohu",
                    onClick = {
                        centerLat = userLat
                        centerLon = userLon
                        radarViewModel.requestVisibleTiles(centerLat, centerLon, zoom, prefetchLimit)
                    }
                )
                MapControlCircle(
                    icon = Icons.Rounded.Layers,
                    contentDesc = if (isEn) "Radar layers" else "Vrstvy radaru",
                    onClick = { showLayersPanel = !showLayersPanel }
                )
            }

            // Always-visible Colorblind-Safe Legend Overlay (bottom-left)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xD8050A14))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = RadarLightBlue, symbol = "◔", label = if (isEn) "Light" else "Slabý")
                LegendItem(color = RadarModerateBlue, symbol = "◑", label = if (isEn) "Moderate" else "Střední")
                LegendItem(color = RadarHeavyGold, symbol = "●", label = if (isEn) "Heavy" else "Silný")
            }
        }

        // Expandable Simple Layer Switcher (honest about RainViewer limitations)
        AnimatedVisibility(visible = showLayersPanel) {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp), contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = if (isEn) "Precipitation layers" else "Vrstvy radaru",
                    style = MaterialTheme.typography.titleSmall,
                    color = AetherTextPrimary
                )
                Spacer(Modifier.height(8.dp))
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
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isEn) {
                            "Public RainViewer API does not provide separate snow or lightning radar layers."
                        } else {
                            "Veřejné API RainViewer neposkytuje samostatnou vrstvu pro ${selectedLayer.labelCs.lowercase()}. Použij vrstvu Déšť."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherWarningAmber
                    )
                }
            }
        }

        // Bottom Timeline Control Card
        val availableTimeline = (radarState as? RadarUiDataState.Available)?.timeline
        if (availableTimeline != null && availableTimeline.allFrames.isNotEmpty()) {
            val frames = availableTimeline.allFrames
            val activeFrame = frames.getOrNull(frameIndex) ?: frames.last()
            val latestPastIndex = (availableTimeline.pastFrames.size - 1).coerceAtLeast(0)

            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { radarViewModel.togglePlayback(centerLat, centerLon, zoom, prefetchLimit) },
                        shape = CircleShape,
                        color = AetherCyan.copy(alpha = 0.22f),
                        modifier = Modifier.size(48.dp).testTag("radar_play_pause_button")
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = WeatherFormatter.formatEpochTime(activeFrame.epochSeconds, settings),
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (activeFrame.isForecast) {
                                    if (isEn) "FORECAST" else "PŘEDPOVĚĎ"
                                } else if (frameIndex == latestPastIndex) {
                                    if (isEn) "Latest actual" else "Nejnovější snímek"
                                } else {
                                    if (isEn) "Past frame" else "Starší snímek"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeFrame.isForecast) AetherWarningAmber else AetherCyan
                            )
                        }
                        Slider(
                            value = frameIndex.toFloat(),
                            onValueChange = { newVal ->
                                radarViewModel.pause()
                                radarViewModel.selectFrame(
                                    newVal.roundToInt(),
                                    centerLat,
                                    centerLon,
                                    zoom,
                                    prefetchLimit
                                )
                            },
                            valueRange = 0f..((frames.size - 1).coerceAtLeast(1).toFloat()),
                            colors = SliderDefaults.colors(
                                thumbColor = AetherCyan,
                                activeTrackColor = AetherCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("radar_timeline_slider")
                        )
                    }
                }

                if (frameIndex != latestPastIndex) {
                    TextButton(
                        onClick = { radarViewModel.jumpToLatestActual(centerLat, centerLon, zoom, prefetchLimit) },
                        modifier = Modifier.align(Alignment.End).testTag("radar_back_to_now_button")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "BACK TO LATEST" else "ZPĚT NA AKTUÁLNÍ ČAS")
                    }
                }
            }
        }

        // "When will it rain at my location?" Card (honest ETA or hourly forecast fallback)
        WhenWillItRainCard(
            radarState = radarState,
            snapshot = snapshot,
            settings = settings,
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
        )

        // Transparent Data Source & Attribution Footer
        val timelineInfo = availableTimeline?.let {
            val ageMin = it.ageMinutes()
            if (isEn) {
                "Radar: RainViewer API (past ~2h, max zoom 7) · updated ${ageMin}m ago"
            } else {
                "Radar: RainViewer API (poslední ~2 h, max zoom 7) · aktualizováno před $ageMin min"
            }
        } ?: if (isEn) "Radar source: RainViewer API" else "Zdroj radaru: RainViewer API"

        Text(
            text = timelineInfo,
            style = MaterialTheme.typography.labelSmall,
            color = AetherTextMuted
        )
    }
}

@Composable
private fun WhenWillItRainCard(
    radarState: RadarUiDataState,
    snapshot: WeatherSnapshot?,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val insight = (radarState as? RadarUiDataState.Available)?.currentInsight
    val nextWetHour = snapshot?.hourly?.firstOrNull { it.precipitationProbPercent >= 40 || it.precipitationMm >= 0.2 }

    GlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = if (isEn) "When will it rain near me?" else "Kdy začne pršet u mě?",
            style = MaterialTheme.typography.titleMedium,
            color = AetherTextPrimary
        )
        Spacer(Modifier.height(6.dp))
        when {
            insight?.isRainingNow == true -> {
                Text(
                    text = if (isEn) {
                        "Precipitation (${insight.nearestIntensity.labelEn.lowercase()}) is currently detected in your area."
                    } else {
                        "Podle posledního snímku u tebe právě prší (${insight.nearestIntensity.labelCs.lowercase()})."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherCyan
                )
            }
            insight?.etaMinutesEstimate != null && insight.etaMinutesEstimate > 0 -> {
                Text(
                    text = if (isEn) {
                        "Rain may arrive in roughly ${insight.etaMinutesEstimate} minutes (${insight.nearestIntensity.labelEn.lowercase()})."
                    } else {
                        "Déšť může dorazit přibližně za ${insight.etaMinutesEstimate} minut (${insight.nearestIntensity.labelCs.lowercase()})."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherCyan
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isEn) insight.confidenceLabelEn else insight.confidenceLabelCs,
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherTextMuted
                )
            }
            nextWetHour != null -> {
                val timeStr = WeatherFormatter.formatIsoHour(nextWetHour.timeIso, settings.timeFormat)
                Text(
                    text = if (isEn) {
                        "HOURLY FORECAST: ${nextWetHour.precipitationProbPercent}% chance of rain around $timeStr (${String.format(java.util.Locale.US, "%.1f", nextWetHour.precipitationMm)} mm)."
                    } else {
                        "HODINOVÁ PŘEDPOVĚĎ: kolem $timeStr je ${nextWetHour.precipitationProbPercent} % šance na srážky (${String.format(java.util.Locale.US, "%.1f", nextWetHour.precipitationMm)} mm)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherTextSecondary
                )
            }
            else -> {
                Text(
                    text = if (isEn) {
                        "No significant rain is expected in the near-term hourly forecast."
                    } else {
                        "V nejbližších hodinách se neočekávají výraznější srážky."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherTextSecondary
                )
            }
        }
    }
}

@Composable
private fun RadarMapSurface(
    centerLat: Double,
    centerLon: Double,
    userLat: Double,
    userLon: Double,
    zoom: Int,
    frameEpoch: Long?,
    tileBitmaps: Map<RadarTileKey, android.graphics.Bitmap>,
    onPan: (dLat: Double, dLon: Double) -> Unit
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 226, 232, 240)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }
    val majorLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(245, 248, 250, 252)
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(zoom) {
                detectTransformGestures { _, pan, _, _ ->
                    // Convert screen pan delta to approximate lat/lon shift at current zoom
                    val worldPx = 512.0 * 2.0.pow(zoom)
                    val dLon = (-pan.x / worldPx) * 360.0
                    val dLat = (pan.y / worldPx) * 230.0
                    onPan(dLat, dLon)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val tilePx = 512.0
        val n = 2.0.pow(zoom)

        fun worldX(lon: Double): Double = (lon + 180.0) / 360.0 * n * tilePx
        fun worldY(lat: Double): Double {
            val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
            return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n * tilePx
        }

        val cx = worldX(centerLon)
        val cy = worldY(centerLat)
        val originX = cx - w / 2.0
        val originY = cy - h / 2.0

        // Subtle lat/lon graticule lines for spatial scale
        for (lonLine in -10..35 step 2) {
            val sx = (worldX(lonLine.toDouble()) - originX).toFloat()
            if (sx in -20f..w + 20f) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
            }
        }
        for (latLine in 40..62 step 2) {
            val sy = (worldY(latLine.toDouble()) - originY).toFloat()
            if (sy in -20f..h + 20f) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
            }
        }

        // Czech Republic reference polygon
        val czPath = Path()
        CZECHIA_BORDER.forEachIndexed { idx, (lat, lon) ->
            val sx = (worldX(lon) - originX).toFloat()
            val sy = (worldY(lat) - originY).toFloat()
            if (idx == 0) czPath.moveTo(sx, sy) else czPath.lineTo(sx, sy)
        }
        czPath.close()
        drawPath(czPath, color = Color(0xFF102238).copy(alpha = 0.65f))
        drawPath(czPath, color = Color(0xFF47698F).copy(alpha = 0.72f), style = Stroke(width = 2.4f))

        // Overlay REAL RainViewer PNG radar tiles at exact Mercator offsets
        if (frameEpoch != null) {
            val minTx = (originX / tilePx).toInt() - 1
            val maxTx = ((originX + w) / tilePx).toInt() + 1
            val minTy = (originY / tilePx).toInt() - 1
            val maxTy = ((originY + h) / tilePx).toInt() + 1
            val maxIdx = (1 shl zoom) - 1

            for (tx in minTx..maxTx) {
                val safeX = ((tx % (maxIdx + 1)) + (maxIdx + 1)) % (maxIdx + 1)
                for (ty in minTy..maxTy) {
                    if (ty !in 0..maxIdx) continue
                    val bmp = tileBitmaps[RadarTileKey(frameEpoch, zoom, safeX, ty)] ?: continue
                    val dstX = (tx * tilePx - originX).roundToInt()
                    val dstY = (ty * tilePx - originY).roundToInt()
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1),
                        alpha = 0.82f
                    )
                }
            }
        }

        // City markers & legible labels
        REFERENCE_CITIES.forEach { city ->
            val sx = (worldX(city.lon) - originX).toFloat()
            val sy = (worldY(city.lat) - originY).toFloat()
            if (sx in -60f..w + 60f && sy in -30f..h + 30f) {
                drawCircle(
                    color = if (city.major) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.55f),
                    radius = if (city.major) 4.5f else 3f,
                    center = Offset(sx, sy)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    city.name,
                    sx + 10f,
                    sy + 8f,
                    if (city.major) majorLabelPaint else labelPaint
                )
            }
        }

        // User location beacon
        val ux = (worldX(userLon) - originX).toFloat()
        val uy = (worldY(userLat) - originY).toFloat()
        if (ux in -40f..w + 40f && uy in -40f..h + 40f) {
            drawCircle(color = AetherCyan.copy(alpha = 0.25f), radius = 28f, center = Offset(ux, uy))
            drawCircle(color = Color.White, radius = 10f, center = Offset(ux, uy))
            drawCircle(color = AetherCyan, radius = 6.5f, center = Offset(ux, uy))
        }
    }
}

@Composable
private fun MapControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color(0xCC060C18),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.18f else 0.06f), CircleShape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (enabled) AetherTextPrimary else AetherTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, symbol: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = symbol, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(text = label, color = AetherTextPrimary, style = MaterialTheme.typography.labelSmall)
    }
}
