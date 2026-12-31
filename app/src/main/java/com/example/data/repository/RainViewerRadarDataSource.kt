package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.core.network.RainViewerApi
import com.example.domain.model.RadarFrame
import com.example.domain.model.RadarTimeline
import com.example.domain.source.RadarDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * RainViewer public Weather Maps API implementation.
 * Respects post-2025 public API rules:
 * - Only past radar frames (~2h, 10-min intervals); no discontinued nowcast/satellite calls
 * - Color scheme 2 (Universal Blue)
 * - Max supported zoom 7
 * - Disk + memory caching with bounded TTL to avoid redundant downloads
 */
class RainViewerRadarDataSource(
    context: Context,
    private val api: RainViewerApi,
    private val okHttpClient: OkHttpClient
) : RadarDataSource {

    override val providerName: String = "RainViewer"
    override val attributionText: String = "Radarová data: RainViewer.com (max zoom 7, past ~2 h)"
    override val maxSupportedZoom: Int = 7

    private val tileCacheDir = File(context.cacheDir, "rainviewer_tiles").apply { mkdirs() }
    // Byte-sized LruCache capped at 20 MB (measured in KB) so 512x512 ARGB_8888 tiles never cause OOM
    private val memoryCache = object : android.util.LruCache<String, Bitmap>(20 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    override suspend fun fetchTimeline(): Result<RadarTimeline> = runCatching {
        val response = api.getWeatherMaps()
        val pastFrames = response.radar?.past.orEmpty().map {
            RadarFrame(epochSeconds = it.time, path = it.path, isForecast = false)
        }
        val forecastFrames = response.radar?.nowcast.orEmpty().map {
            RadarFrame(epochSeconds = it.time, path = it.path, isForecast = true)
        }
        if (pastFrames.isEmpty()) error("RainViewer vrátil prázdnou časovou osu")
        RadarTimeline(
            host = response.host.ifBlank { "https://tilecache.rainviewer.com" },
            generatedEpochSeconds = response.generated,
            pastFrames = pastFrames,
            forecastFrames = forecastFrames,
            attribution = "RainViewer API",
            fetchedAtEpochMs = System.currentTimeMillis()
        )
    }

    override suspend fun fetchTileBitmap(
        host: String,
        frame: RadarFrame,
        z: Int,
        x: Int,
        y: Int,
        tileSize: Int
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val safeZ = z.coerceIn(0, maxSupportedZoom)
            val maxTileIndex = (1 shl safeZ) - 1
            val safeX = ((x % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
            val safeY = y.coerceIn(0, maxTileIndex)
            val size = if (tileSize >= 512) 512 else 256
            val cacheKey = "${frame.epochSeconds}_${size}_${safeZ}_${safeX}_${safeY}"

            memoryCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@runCatching cached
                memoryCache.remove(cacheKey)
            }

            val diskFile = File(tileCacheDir, "$cacheKey.png")
            if (diskFile.exists() && diskFile.length() > 0L) {
                val decoded = try {
                    BitmapFactory.decodeFile(diskFile.absolutePath)
                } catch (_: OutOfMemoryError) {
                    memoryCache.evictAll()
                    null
                }
                if (decoded != null && !decoded.isRecycled) {
                    memoryCache.put(cacheKey, decoded)
                    return@runCatching decoded
                } else {
                    diskFile.delete()
                }
            }

            // RainViewer tile URL: {host}{path}/{size}/{z}/{x}/{y}/2/1_1.png (color=2 Universal Blue, smooth=1, snow=1)
            val url = "$host${frame.path}/$size/$safeZ/$safeX/$safeY/2/1_1.png"
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val bytes = resp.body?.bytes() ?: error("Empty tile body")
                val bitmap = try {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (oom: OutOfMemoryError) {
                    memoryCache.evictAll()
                    throw oom
                } ?: error("Failed to decode radar tile PNG")
                // Atomic write so concurrent readers or cancelled coroutines never see truncated PNGs
                val tmpFile = File(tileCacheDir, "$cacheKey.tmp")
                runCatching {
                    FileOutputStream(tmpFile).use { it.write(bytes) }
                    if (!tmpFile.renameTo(diskFile)) {
                        tmpFile.copyTo(diskFile, overwrite = true)
                        tmpFile.delete()
                    }
                }.onFailure { tmpFile.delete() }
                memoryCache.put(cacheKey, bitmap)
                bitmap
            }
        }
    }

    override fun clearExpiredTiles(maxAgeMs: Long) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        tileCacheDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }
}
