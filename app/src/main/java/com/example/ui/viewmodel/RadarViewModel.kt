package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AetherApplication
import com.example.domain.logic.RadarAnalyzer
import com.example.domain.logic.RadarSampleCell
import com.example.domain.model.RadarFrame
import com.example.domain.model.RadarLayer
import com.example.domain.model.RadarLocalInsight
import com.example.domain.model.RadarTimeline
import com.example.domain.model.RadarUiDataState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

data class RadarTileKey(
    val epochSeconds: Long,
    val z: Int,
    val x: Int,
    val y: Int
)

class RadarViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AetherApplication).container

    private val _radarState = MutableStateFlow<RadarUiDataState>(RadarUiDataState.Loading)
    val radarState: StateFlow<RadarUiDataState> = _radarState.asStateFlow()

    private val _selectedFrameIndex = MutableStateFlow(0)
    val selectedFrameIndex: StateFlow<Int> = _selectedFrameIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedLayer = MutableStateFlow(RadarLayer.RAIN)
    val selectedLayer: StateFlow<RadarLayer> = _selectedLayer.asStateFlow()

    private val _tileBitmaps = MutableStateFlow<Map<RadarTileKey, Bitmap>>(emptyMap())
    val tileBitmaps: StateFlow<Map<RadarTileKey, Bitmap>> = _tileBitmaps.asStateFlow()

    private val _isLoadingTiles = MutableStateFlow(false)
    val isLoadingTiles: StateFlow<Boolean> = _isLoadingTiles.asStateFlow()

    private var playJob: Job? = null
    private var prefetchJob: Job? = null
    private var tileRequestJob: Job? = null
    private var currentTimeline: RadarTimeline? = null
    private var lastAnalyzedEpoch: Long = -1L

    val maxSupportedZoom: Int
        get() = container.radarDataSource.maxSupportedZoom

    fun loadTimeline(
        userLat: Double,
        userLon: Double,
        prefetchLimit: Int = 3,
        forceRefresh: Boolean = false
    ) {
        if (!forceRefresh && currentTimeline != null && currentTimeline!!.ageMinutes() < 8) {
            return
        }
        viewModelScope.launch {
            if (currentTimeline == null) {
                _radarState.value = RadarUiDataState.Loading
            }
            val result = container.radarDataSource.fetchTimeline()
            result.onSuccess { timeline ->
                currentTimeline = timeline
                val validEpochs = timeline.allFrames.map { it.epochSeconds }.toSet()
                val retained = _tileBitmaps.value.filterKeys { it.epochSeconds in validEpochs }
                if (retained.size != _tileBitmaps.value.size) {
                    _tileBitmaps.value = retained
                }
                val latestPastIndex = (timeline.pastFrames.size - 1).coerceAtLeast(0)
                _selectedFrameIndex.value = latestPastIndex
                _radarState.value = RadarUiDataState.Available(timeline = timeline)

                // Immediately fetch tiles for current frame + analyze real pixels around user location
                loadTilesAround(timeline, latestPastIndex, userLat, userLon, zoom = 6, prefetchLimit = prefetchLimit)
                analyzeLocalPrecipitation(timeline, userLat, userLon)
            }.onFailure {
                if (currentTimeline == null) {
                    _radarState.value = RadarUiDataState.Unavailable(
                        reasonCs = "Radarová data RainViewer nejsou momentálně dostupná. Použij prosím hodinovou předpověď níže.",
                        reasonEn = "RainViewer radar data is currently unavailable. Please check the hourly forecast below."
                    )
                }
            }
        }
    }

    fun selectFrame(
        index: Int,
        userLat: Double,
        userLon: Double,
        zoom: Int,
        prefetchLimit: Int
    ) {
        val timeline = currentTimeline ?: return
        val clamped = index.coerceIn(0, (timeline.allFrames.size - 1).coerceAtLeast(0))
        _selectedFrameIndex.value = clamped
        loadTilesAround(timeline, clamped, userLat, userLon, zoom.coerceIn(3, maxSupportedZoom), prefetchLimit)
    }

    fun jumpToLatestActual(userLat: Double, userLon: Double, zoom: Int, prefetchLimit: Int) {
        val timeline = currentTimeline ?: return
        pause()
        val latestIndex = (timeline.pastFrames.size - 1).coerceAtLeast(0)
        selectFrame(latestIndex, userLat, userLon, zoom.coerceIn(3, maxSupportedZoom), prefetchLimit)
    }

    fun togglePlayback(userLat: Double, userLon: Double, zoom: Int, prefetchLimit: Int) {
        if (_isPlaying.value) {
            pause()
        } else {
            val timeline = currentTimeline ?: return
            if (timeline.allFrames.size < 2) return
            _isPlaying.value = true
            playJob?.cancel()
            playJob = viewModelScope.launch {
                while (isActive && _isPlaying.value) {
                    delay(700L)
                    val next = (_selectedFrameIndex.value + 1) % timeline.allFrames.size
                    selectFrame(next, userLat, userLon, zoom.coerceIn(3, maxSupportedZoom), prefetchLimit)
                }
            }
        }
    }

    fun pause() {
        _isPlaying.value = false
        playJob?.cancel()
        playJob = null
    }

    fun selectLayer(layer: RadarLayer) {
        _selectedLayer.value = layer
    }

    fun requestVisibleTiles(
        centerLat: Double,
        centerLon: Double,
        zoom: Int,
        prefetchLimit: Int
    ) {
        val timeline = currentTimeline ?: return
        if (_selectedLayer.value != RadarLayer.RAIN) return
        tileRequestJob?.cancel()
        tileRequestJob = viewModelScope.launch {
            delay(140L) // debounce rapid pan/pinch bursts before hitting RainViewer
            loadTilesAround(timeline, _selectedFrameIndex.value, centerLat, centerLon, zoom.coerceIn(3, maxSupportedZoom), prefetchLimit)
        }
    }

    private fun loadTilesAround(
        timeline: RadarTimeline,
        frameIndex: Int,
        lat: Double,
        lon: Double,
        zoom: Int,
        prefetchLimit: Int
    ) {
        if (_selectedLayer.value != RadarLayer.RAIN) return
        val frames = timeline.allFrames
        if (frames.isEmpty() || !lat.isFinite() || !lon.isFinite()) return
        val safeZ = zoom.coerceIn(3, maxSupportedZoom)
        val centerTile = latLonToTile(lat, lon, safeZ)

        // Load only 3x3 viewport neighborhood + bounded prefetch frames to save battery & bandwidth
        val coords = mutableListOf<Pair<Int, Int>>()
        val maxIdx = (1 shl safeZ) - 1
        for (dx in -1..1) {
            for (dy in -1..1) {
                val tx = ((centerTile.first + dx) % (maxIdx + 1) + (maxIdx + 1)) % (maxIdx + 1)
                val ty = (centerTile.second + dy).coerceIn(0, maxIdx)
                coords.add(tx to ty)
            }
        }

        val frameIndicesToLoad = mutableListOf(frameIndex)
        for (step in 1..prefetchLimit.coerceIn(0, 5)) {
            val nextIdx = (frameIndex + step) % frames.size
            if (nextIdx !in frameIndicesToLoad) frameIndicesToLoad.add(nextIdx)
        }

        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            _isLoadingTiles.value = true
            val currentMap = _tileBitmaps.value.toMutableMap()
            var changed = false

            val safeFrameIdx = frameIndex.coerceIn(0, frames.lastIndex)
            val validIndices = frameIndicesToLoad.map { it.coerceIn(0, frames.lastIndex) }.distinct()
            for ((fIdxPos, fIdx) in validIndices.withIndex()) {
                val frame = frames.getOrNull(fIdx) ?: continue
                for ((tx, ty) in coords) {
                    val key = RadarTileKey(frame.epochSeconds, safeZ, tx, ty)
                    val existing = currentMap[key]
                    if (existing != null && !existing.isRecycled) continue
                    val res = container.radarDataSource.fetchTileBitmap(
                        host = timeline.host,
                        frame = frame,
                        z = safeZ,
                        x = tx,
                        y = ty,
                        tileSize = 512
                    )
                    res.onSuccess { bmp ->
                        if (!bmp.isRecycled) {
                            currentMap[key] = bmp
                            changed = true
                        }
                    }
                }
                if (fIdxPos == 0 && changed) {
                    val trimmedNow = if (currentMap.size > 36) {
                        currentMap.entries.toList().takeLast(36).associate { it.key to it.value }
                    } else currentMap.toMap()
                    _tileBitmaps.value = trimmedNow
                    _isLoadingTiles.value = false
                }
            }
            if (changed) {
                // Bound in-memory bitmap map tightly so GPU/native memory stays lean across long sessions
                val trimmed = if (currentMap.size > 36) {
                    currentMap.entries.toList().takeLast(36).associate { it.key to it.value }
                } else currentMap.toMap()
                _tileBitmaps.value = trimmed
            }
            _isLoadingTiles.value = false
            // Suppress unused warning if safeFrameIdx is kept for clarity
            @Suppress("UNUSED_EXPRESSION")
            safeFrameIdx
        }
    }

    /**
     * Real radar analysis: samples actual RainViewer PNG tile pixels around the user coordinate
     * across the latest two past frames to derive honest Czech/English movement commentary.
     */
    private fun analyzeLocalPrecipitation(
        timeline: RadarTimeline,
        userLat: Double,
        userLon: Double
    ) {
        val past = timeline.pastFrames
        if (past.isEmpty()) return
        val latest = past.last()
        if (latest.epochSeconds == lastAnalyzedEpoch) return
        lastAnalyzedEpoch = latest.epochSeconds
        val previous = past.getOrNull(past.size - 2) ?: latest

        viewModelScope.launch(Dispatchers.IO) {
            val z = 6
            val latestSamples = sampleFrameAround(timeline.host, latest, userLat, userLon, z)
            val prevSamples = if (previous.epochSeconds != latest.epochSeconds) {
                sampleFrameAround(timeline.host, previous, userLat, userLon, z)
            } else {
                emptyList()
            }
            val intervalMin = ((latest.epochSeconds - previous.epochSeconds) / 60L).toInt().coerceAtLeast(10)
            val insight: RadarLocalInsight? = if (latestSamples != null) {
                RadarAnalyzer.analyzeSamples(
                    latestSamples = latestSamples,
                    previousSamples = prevSamples.orEmpty(),
                    intervalMinutes = intervalMin
                )
            } else null

            withContext(Dispatchers.Main) {
                val cur = _radarState.value
                if (cur is RadarUiDataState.Available) {
                    _radarState.value = cur.copy(currentInsight = insight)
                }
            }
        }
    }

    private suspend fun sampleFrameAround(
        host: String,
        frame: RadarFrame,
        userLat: Double,
        userLon: Double,
        z: Int
    ): List<RadarSampleCell>? {
        if (!userLat.isFinite() || !userLon.isFinite()) return null
        val (tileX, tileY, px, py) = latLonToTilePixel(userLat, userLon, z, 512)
        val bmp = container.radarDataSource.fetchTileBitmap(host, frame, z, tileX, tileY, 512).getOrNull()
            ?: return null
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return null
        // Km per pixel at zoom z and latitude userLat
        val metersPerPixel = 156543.03392 * cos(Math.toRadians(userLat.coerceIn(-85.0, 85.0))) / (2.0.pow(z) * 2.0) // 512px tile
        val kmPerPixel = metersPerPixel / 1000.0
        val cells = mutableListOf<RadarSampleCell>()
        val step = 12
        val radiusPx = 90
        var dy = -radiusPx
        while (dy <= radiusPx) {
            var dx = -radiusPx
            while (dx <= radiusPx) {
                val sx = px + dx
                val sy = py + dy
                if (!bmp.isRecycled && sx in 0 until bmp.width && sy in 0 until bmp.height) {
                    val color = runCatching { bmp.getPixel(sx, sy) }.getOrNull() ?: 0
                    val intensity = RadarAnalyzer.classifyUniversalBluePixel(color)
                    cells.add(RadarSampleCell(dx * kmPerPixel, dy * kmPerPixel, intensity))
                }
                dx += step
            }
            dy += step
        }
        return cells
    }

    override fun onCleared() {
        super.onCleared()
        pause()
        prefetchJob?.cancel()
        tileRequestJob?.cancel()
    }

    companion object {
        fun latLonToTile(lat: Double, lon: Double, z: Int): Pair<Int, Int> {
            val safeLat = if (lat.isFinite()) lat.coerceIn(-85.0511, 85.0511) else 50.0755
            val safeLon = if (lon.isFinite()) lon.coerceIn(-180.0, 180.0) else 14.4378
            val safeZ = z.coerceIn(0, 20)
            val maxIdx = (1 shl safeZ) - 1
            val n = (1 shl safeZ).toDouble()
            val x = ((safeLon + 180.0) / 360.0 * n).toInt().coerceIn(0, maxIdx)
            val latRad = Math.toRadians(safeLat)
            val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, maxIdx)
            return x to y
        }

        private data class TilePixel(val tx: Int, val ty: Int, val px: Int, val py: Int)

        private fun latLonToTilePixel(lat: Double, lon: Double, z: Int, tileSize: Int): TilePixel {
            val safeLat = if (lat.isFinite()) lat.coerceIn(-85.0511, 85.0511) else 50.0755
            val safeLon = if (lon.isFinite()) lon.coerceIn(-180.0, 180.0) else 14.4378
            val safeZ = z.coerceIn(0, 20)
            val maxIdx = (1 shl safeZ) - 1
            val n = (1 shl safeZ).toDouble()
            val fx = ((safeLon + 180.0) / 360.0 * n).coerceIn(0.0, maxIdx + 0.9999)
            val latRad = Math.toRadians(safeLat)
            val fy = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).coerceIn(0.0, maxIdx + 0.9999)
            val tx = fx.toInt().coerceIn(0, maxIdx)
            val ty = fy.toInt().coerceIn(0, maxIdx)
            val px = ((fx - tx) * tileSize).toInt().coerceIn(0, tileSize - 1)
            val py = ((fy - ty) * tileSize).toInt().coerceIn(0, tileSize - 1)
            return TilePixel(tx, ty, px, py)
        }
    }
}
