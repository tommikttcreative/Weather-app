package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.RadarLayer
import com.example.domain.model.RadarUiDataState
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.viewmodel.RadarViewModel

@Composable
fun RadarPreview(
    radarViewModel: RadarViewModel,
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    onOpenFullscreenRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val radarState by radarViewModel.radarState.collectAsStateWithLifecycle()
    val frameIndex by radarViewModel.selectedFrameIndex.collectAsStateWithLifecycle()
    val isPlaying by radarViewModel.isPlaying.collectAsStateWithLifecycle()
    val selectedLayer by radarViewModel.selectedLayer.collectAsStateWithLifecycle()
    val tileBitmaps by radarViewModel.tileBitmaps.collectAsStateWithLifecycle()

    LaunchedEffect(snapshot.latitude, snapshot.longitude) {
        radarViewModel.loadTimeline(snapshot.latitude, snapshot.longitude, settings.powerMode.radarPrefetchFrames)
    }

    DisposableEffect(Unit) {
        onDispose { radarViewModel.pause() }
    }

    val timeline = (radarState as? RadarUiDataState.Available)?.timeline
    val activeFrame = timeline?.allFrames?.getOrNull(frameIndex)

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        SectionHeader(
            title = if (isEn) "Precipitation radar" else "Srážkový radar",
            icon = Icons.Rounded.Radar,
            trailing = {
                TextButton(
                    onClick = onOpenFullscreenRadar,
                    modifier = Modifier.testTag("radar_preview_open_fullscreen")
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(" " + if (isEn) "Full map" else "Celý radar", style = MaterialTheme.typography.labelLarge)
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        // Compact interactive preview window
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF07101E), Color(0xFF040912))))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenFullscreenRadar)
                .testTag("radar_preview_canvas")
        ) {
            RadarMapCanvas(
                centerLat = snapshot.latitude,
                centerLon = snapshot.longitude,
                userLat = snapshot.latitude,
                userLon = snapshot.longitude,
                mapZoom = 6,
                radarNativeMaxZoom = radarViewModel.maxSupportedZoom,
                frameEpoch = if (selectedLayer == RadarLayer.RAIN) activeFrame?.epochSeconds else null,
                tileBitmaps = tileBitmaps,
                interactive = false
            )

            // Current frame timestamp pill
            if (activeFrame != null) {
                StatusPill(
                    text = "${WeatherFormatter.formatEpochTime(activeFrame.epochSeconds, settings)} · ${
                        if (activeFrame.isForecast) (if (isEn) "FORECAST" else "PŘEDPOVĚĎ")
                        else (if (isEn) "ACTUAL" else "RADAR")
                    }",
                    tint = AetherCyan,
                    backgroundColor = Color(0xD8050A14),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                )
            } else if (radarState is RadarUiDataState.Unavailable) {
                Text(
                    text = if (isEn) "Radar unavailable offline" else "Radar momentálně není dostupný",
                    style = MaterialTheme.typography.labelMedium,
                    color = AetherTextSecondary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Play / Pause + Layer Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = {
                        radarViewModel.togglePlayback(
                            snapshot.latitude,
                            snapshot.longitude,
                            6,
                            settings.powerMode.radarPrefetchFrames
                        )
                    },
                    shape = CircleShape,
                    color = AetherCyan.copy(alpha = 0.22f),
                    modifier = Modifier.size(48.dp).testTag("radar_preview_play")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = AetherCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                RadarLayer.entries.forEach { layer ->
                    AetherChip(
                        text = if (isEn) layer.labelEn else layer.labelCs,
                        selected = selectedLayer == layer,
                        onClick = { radarViewModel.selectLayer(layer) }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = (radarState as? RadarUiDataState.Available)?.currentInsight?.let {
                if (isEn) it.approachTrendEn else it.approachTrendCs
            } ?: if (isEn) {
                "Tap the map to zoom down to town level (RainViewer native radar z7)."
            } else {
                "Klepnutím na mapu otevřeš celý radar s přiblížením až na úroveň obce."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AetherTextMuted
        )
    }
}
