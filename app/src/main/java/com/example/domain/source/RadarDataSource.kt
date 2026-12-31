package com.example.domain.source

import android.graphics.Bitmap
import com.example.domain.model.RadarFrame
import com.example.domain.model.RadarTimeline

interface RadarDataSource {
    val providerName: String
    val attributionText: String
    val maxSupportedZoom: Int

    suspend fun fetchTimeline(): Result<RadarTimeline>
    suspend fun fetchTileBitmap(
        host: String,
        frame: RadarFrame,
        z: Int,
        x: Int,
        y: Int,
        tileSize: Int = 512
    ): Result<Bitmap>
    fun clearExpiredTiles(maxAgeMs: Long = 3 * 60 * 60 * 1000L)
}
