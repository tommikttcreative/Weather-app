package com.example.ui.components

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.AetherCyan
import com.example.ui.viewmodel.RadarTileKey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private data class RefCity(val name: String, val lat: Double, val lon: Double, val minZoom: Int, val major: Boolean = false)

private val CENTRAL_EU_CITIES = listOf(
    RefCity("Praha", 50.0755, 14.4378, 4, true),
    RefCity("Brno", 49.1951, 16.6068, 4, true),
    RefCity("Vídeň", 48.2082, 16.3738, 4, true),
    RefCity("Berlín", 52.5200, 13.4050, 4, true),
    RefCity("Mnichov", 48.1351, 11.5820, 4, true),
    RefCity("Varšava", 52.2297, 21.0122, 4, true),
    RefCity("Ostrava", 49.8209, 18.2625, 5, true),
    RefCity("Plzeň", 49.7384, 13.3736, 5),
    RefCity("Bratislava", 48.1486, 17.1077, 5, true),
    RefCity("Drážďany", 51.0504, 13.7373, 5),
    RefCity("Krakov", 50.0647, 19.9450, 5),
    RefCity("Liberec", 50.7663, 15.0543, 6),
    RefCity("Olomouc", 49.5938, 17.2509, 6),
    RefCity("Č. Budějovice", 48.9745, 14.4743, 6),
    RefCity("Hr. Králové", 50.2092, 15.8328, 6),
    RefCity("Ústí n. Labem", 50.6611, 14.0531, 6),
    RefCity("Pardubice", 50.0343, 15.7812, 7),
    RefCity("Zlín", 49.2244, 17.6628, 7),
    RefCity("Karlovy Vary", 50.2319, 12.8712, 7),
    RefCity("Jihlava", 49.3961, 15.5912, 7),
    RefCity("Kladno", 50.1473, 14.1029, 8),
    RefCity("Most", 50.5030, 13.6362, 8),
    RefCity("Opava", 49.9387, 17.9026, 8),
    RefCity("Tábor", 49.4144, 14.6578, 8),
    RefCity("Příbram", 49.6899, 14.0104, 8),
    RefCity("Mladá Boleslav", 50.4114, 14.9032, 8),
    RefCity("Kolín", 50.0281, 15.2006, 8),
    RefCity("Cheb", 50.0796, 12.3739, 8),
    RefCity("Šumperk", 49.9653, 16.9706, 9),
    RefCity("Trutnov", 50.5610, 15.9127, 9),
    RefCity("Písek", 49.3088, 14.1475, 9),
    RefCity("Třebíč", 49.2149, 15.8817, 9),
    RefCity("Znojmo", 48.8555, 16.0488, 9),
    RefCity("Kroměříž", 49.2979, 17.3931, 9),
    RefCity("Břeclav", 48.7590, 16.8820, 9),
    RefCity("Beroun", 49.9638, 14.0720, 10),
    RefCity("Benešov", 49.7816, 14.6870, 10),
    RefCity("Říčany", 49.9917, 14.6543, 10),
    RefCity("Brandýs n. L.", 50.1872, 14.6633, 10)
)

private val CZECHIA_OUTLINE = listOf(
    50.25 to 12.10, 50.45 to 12.85, 50.75 to 13.65, 51.05 to 14.32, 50.85 to 15.10,
    50.72 to 15.80, 50.48 to 16.45, 50.25 to 17.05, 50.05 to 17.75, 49.90 to 18.40,
    49.52 to 18.85, 49.18 to 18.25, 48.85 to 17.65, 48.62 to 16.95, 48.72 to 16.05,
    48.58 to 15.05, 48.62 to 14.15, 48.98 to 13.45, 49.45 to 12.70, 49.85 to 12.40,
    50.25 to 12.10
)

// Simplified Czech motorway network corridors for orientation at higher zooms
private val MOTORWAYS = listOf(
    // D1 Praha -> Brno -> Ostrava
    listOf(50.08 to 14.44, 49.78 to 14.69, 49.40 to 15.59, 49.20 to 16.61, 49.30 to 17.39, 49.59 to 17.25, 49.82 to 18.26),
    // D5 Praha -> Plzeň -> Rozvadov
    listOf(50.08 to 14.44, 49.96 to 14.07, 49.74 to 13.37, 49.65 to 12.60),
    // D8 Praha -> Ústí -> Drážďany
    listOf(50.08 to 14.44, 50.42 to 14.10, 50.66 to 14.05, 51.05 to 13.74),
    // D10 Praha -> Ml. Boleslav -> Liberec
    listOf(50.08 to 14.44, 50.41 to 14.90, 50.77 to 15.05),
    // D11 Praha -> Hradec Králové
    listOf(50.08 to 14.44, 50.14 to 15.12, 50.21 to 15.83),
    // D3 Praha -> Tábor -> Č. Budějovice
    listOf(50.08 to 14.44, 49.41 to 14.66, 48.97 to 14.47),
    // D2 Brno -> Bratislava
    listOf(49.20 to 16.61, 48.76 to 16.88, 48.15 to 17.11)
)

/**
 * Shared dark-premium Mercator map surface supporting village-level zoom (z = 4..14)
 * while honestly rendering native z <= 7 RainViewer radar tiles (cropped & softly interpolated above z7).
 */
@Composable
fun RadarMapCanvas(
    centerLat: Double,
    centerLon: Double,
    userLat: Double,
    userLon: Double,
    mapZoom: Int,
    radarNativeMaxZoom: Int = 7,
    frameEpoch: Long?,
    tileBitmaps: Map<RadarTileKey, android.graphics.Bitmap>,
    interactive: Boolean,
    searchedMarker: Pair<Double, Double>? = null,
    onPanAndZoom: (dLat: Double, dLon: Double, zoomDelta: Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 226, 232, 240)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }
    val majorLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(248, 248, 250, 252)
            textSize = 29f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    // Cache ImageBitmap wrappers once per map snapshot instead of allocating every draw frame
    val imageBitmaps = remember(tileBitmaps) {
        buildMap(tileBitmaps.size) {
            tileBitmaps.forEach { (key, bmp) ->
                if (!bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                    put(key, bmp to bmp.asImageBitmap())
                }
            }
        }
    }

    val currentLatState by rememberUpdatedState(centerLat)
    val currentOnPanAndZoom by rememberUpdatedState(onPanAndZoom)

    val gestureModifier = if (interactive) {
        Modifier.pointerInput(mapZoom) {
            var cumulativeZoom = 1f
            detectTransformGestures { _, pan, gestureZoom, _ ->
                if (!pan.x.isFinite() || !pan.y.isFinite() || !gestureZoom.isFinite() || gestureZoom <= 0f) {
                    return@detectTransformGestures
                }
                val worldPx = 512.0 * 2.0.pow(mapZoom)
                val dLon = (-pan.x / worldPx) * 360.0
                val dLat = (pan.y / worldPx) * (360.0 * cos(Math.toRadians(currentLatState.coerceIn(-85.0, 85.0))))
                cumulativeZoom = (cumulativeZoom * gestureZoom).coerceIn(0.25f, 4f)
                var zDelta = 0
                if (cumulativeZoom >= 1.38f) {
                    zDelta = 1
                    cumulativeZoom = 1f
                } else if (cumulativeZoom <= 0.72f) {
                    zDelta = -1
                    cumulativeZoom = 1f
                }
                if (dLat.isFinite() && dLon.isFinite()) {
                    currentOnPanAndZoom(dLat, dLon, zDelta)
                }
            }
        }
    } else Modifier

    Canvas(modifier = modifier.fillMaxSize().then(gestureModifier)) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f) return@Canvas
        if (!centerLat.isFinite() || !centerLon.isFinite()) return@Canvas

        val tilePx = 512.0
        val n = 2.0.pow(mapZoom)

        fun worldX(lon: Double): Double = (lon + 180.0) / 360.0 * n * tilePx
        fun worldY(lat: Double): Double {
            val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
            return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n * tilePx
        }

        val originX = worldX(centerLon) - w / 2.0
        val originY = worldY(centerLat) - h / 2.0

        // Subtle graticule lines for spatial orientation
        val gridStep = if (mapZoom >= 10) 0.5 else if (mapZoom >= 8) 1.0 else 2.0
        val startLon = (centerLon - 20.0).coerceAtLeast(-10.0)
        val endLon = (centerLon + 20.0).coerceAtMost(35.0)
        var lon = (startLon / gridStep).toInt() * gridStep
        while (lon <= endLon) {
            val sx = (worldX(lon) - originX).toFloat()
            if (sx in -10f..w + 10f) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
            }
            lon += gridStep
        }
        val startLat = (centerLat - 12.0).coerceAtLeast(38.0)
        val endLat = (centerLat + 12.0).coerceAtMost(62.0)
        var lat = (startLat / gridStep).toInt() * gridStep
        while (lat <= endLat) {
            val sy = (worldY(lat) - originY).toFloat()
            if (sy in -10f..h + 10f) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
            }
            lat += gridStep
        }

        // Czechia landmass outline
        val czPath = Path()
        CZECHIA_OUTLINE.forEachIndexed { idx, (cLat, cLon) ->
            val sx = (worldX(cLon) - originX).toFloat()
            val sy = (worldY(cLat) - originY).toFloat()
            if (idx == 0) czPath.moveTo(sx, sy) else czPath.lineTo(sx, sy)
        }
        czPath.close()
        drawPath(czPath, color = Color(0xFF0E2036).copy(alpha = 0.72f))
        drawPath(czPath, color = Color(0xFF47698F).copy(alpha = 0.70f), style = Stroke(width = 2.2f))

        // Major Czech motorway corridors (visible nicely when zoomed in)
        val roadAlpha = if (mapZoom >= 8) 0.48f else 0.28f
        val roadWidth = if (mapZoom >= 10) 3.4f else 2.0f
        MOTORWAYS.forEach { line ->
            val rp = Path()
            line.forEachIndexed { idx, (rLat, rLon) ->
                val sx = (worldX(rLon) - originX).toFloat()
                val sy = (worldY(rLat) - originY).toFloat()
                if (idx == 0) rp.moveTo(sx, sy) else rp.lineTo(sx, sy)
            }
            drawPath(rp, color = Color(0xFF56769B).copy(alpha = roadAlpha), style = Stroke(width = roadWidth, cap = StrokeCap.Round))
        }

        // REAL RainViewer radar tiles (honestly clamped to native radar zoom <= 7!)
        if (frameEpoch != null) {
            val radarZ = mapZoom.coerceIn(3, radarNativeMaxZoom)
            val scaleFactor = 2.0.pow(mapZoom - radarZ) // e.g. 1.0 at z<=7, 2.0 at z8, 4.0 at z9 ...
            val radarTileScreenSize = tilePx * scaleFactor
            val maxIdx = (1 shl radarZ) - 1

            val minTx = (originX / radarTileScreenSize).toInt() - 1
            val maxTx = ((originX + w) / radarTileScreenSize).toInt() + 1
            val minTy = (originY / radarTileScreenSize).toInt() - 1
            val maxTy = ((originY + h) / radarTileScreenSize).toInt() + 1

            // Soften alpha slightly when upscaled past native z7 so we never imply fake street-level precision
            val radarAlpha = if (mapZoom > radarNativeMaxZoom) 0.62f else 0.84f

            for (tx in minTx..maxTx) {
                val safeX = ((tx % (maxIdx + 1)) + (maxIdx + 1)) % (maxIdx + 1)
                for (ty in minTy..maxTy) {
                    if (ty !in 0..maxIdx) continue
                    val entry = imageBitmaps[RadarTileKey(frameEpoch, radarZ, safeX, ty)] ?: continue
                    val (bmp, imageBitmap) = entry
                    if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) continue

                    // Crop tile to visible viewport so high zooms (e.g. z14 = 65536px tile) never
                    // pass oversized destination rects into HWUI/Skia.
                    val tileLeft = tx * radarTileScreenSize - originX
                    val tileTop = ty * radarTileScreenSize - originY
                    val tileRight = tileLeft + radarTileScreenSize
                    val tileBottom = tileTop + radarTileScreenSize

                    val clipLeft = tileLeft.coerceAtLeast(0.0)
                    val clipTop = tileTop.coerceAtLeast(0.0)
                    val clipRight = tileRight.coerceAtMost(w.toDouble())
                    val clipBottom = tileBottom.coerceAtMost(h.toDouble())
                    if (clipRight <= clipLeft || clipBottom <= clipTop) continue

                    val srcLeft = (((clipLeft - tileLeft) / radarTileScreenSize) * bmp.width)
                        .toInt().coerceIn(0, bmp.width - 1)
                    val srcTop = (((clipTop - tileTop) / radarTileScreenSize) * bmp.height)
                        .toInt().coerceIn(0, bmp.height - 1)
                    val srcRight = kotlin.math.ceil(((clipRight - tileLeft) / radarTileScreenSize) * bmp.width)
                        .toInt().coerceIn(srcLeft + 1, bmp.width)
                    val srcBottom = kotlin.math.ceil(((clipBottom - tileTop) / radarTileScreenSize) * bmp.height)
                        .toInt().coerceIn(srcTop + 1, bmp.height)

                    val dstW = (clipRight - clipLeft).roundToInt() + 1
                    val dstH = (clipBottom - clipTop).roundToInt() + 1
                    if (dstW <= 0 || dstH <= 0) continue

                    drawImage(
                        image = imageBitmap,
                        srcOffset = IntOffset(srcLeft, srcTop),
                        srcSize = IntSize(srcRight - srcLeft, srcBottom - srcTop),
                        dstOffset = IntOffset(clipLeft.roundToInt(), clipTop.roundToInt()),
                        dstSize = IntSize(dstW, dstH),
                        alpha = radarAlpha,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }

        // Progressive city & town labels
        CENTRAL_EU_CITIES.filter { mapZoom >= it.minZoom }.forEach { city ->
            val sx = (worldX(city.lon) - originX).toFloat()
            val sy = (worldY(city.lat) - originY).toFloat()
            if (sx in -80f..w + 80f && sy in -30f..h + 30f) {
                drawCircle(
                    color = if (city.major) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.58f),
                    radius = if (city.major) 4.5f else 3f,
                    center = Offset(sx, sy)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    city.name,
                    sx + 9f,
                    sy + 7f,
                    if (city.major) majorLabelPaint else labelPaint
                )
            }
        }

        // Optional searched place marker
        searchedMarker?.let { (sLat, sLon) ->
            val sx = (worldX(sLon) - originX).toFloat()
            val sy = (worldY(sLat) - originY).toFloat()
            if (sx in -40f..w + 40f && sy in -40f..h + 40f) {
                drawCircle(color = Color(0xFFF5B955).copy(alpha = 0.30f), radius = 22f, center = Offset(sx, sy))
                drawCircle(color = Color(0xFFF5B955), radius = 7f, center = Offset(sx, sy))
            }
        }

        // User location beacon
        if (userLat.isFinite() && userLon.isFinite()) {
            val ux = (worldX(userLon) - originX).toFloat()
            val uy = (worldY(userLat) - originY).toFloat()
            if (ux in -40f..w + 40f && uy in -40f..h + 40f) {
                drawCircle(color = AetherCyan.copy(alpha = 0.25f), radius = 26f, center = Offset(ux, uy))
                drawCircle(color = Color.White, radius = 9.5f, center = Offset(ux, uy))
                drawCircle(color = AetherCyan, radius = 6f, center = Offset(ux, uy))
            }
        }
    }
}
