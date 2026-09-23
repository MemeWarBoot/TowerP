package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.MapLayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

/**
 * Manages fetching, caching, and slippy-map geographic projection of map tiles
 * for OpenStreetMap, Satellite imagery (ESRI), and Topographical layers.
 */
object MapTileManager {

  // Max 64 tiles cached in memory (~16MB RAM)
  private val cache = LruCache<String, ImageBitmap>(64)
  private val pendingRequests = mutableSetOf<String>()
  private val coroutineScope = CoroutineScope(Dispatchers.IO)

  // Slippy map coordinate math
  fun lonToTileX(lon: Double, zoom: Int): Int {
    val z = zoom.coerceIn(2, 19)
    return floor((lon + 180.0) / 360.0 * (1 shl z)).toInt()
  }

  fun latToTileY(lat: Double, zoom: Int): Int {
    val z = zoom.coerceIn(2, 19)
    val latClamped = lat.coerceIn(-85.05112878, 85.05112878)
    val latRad = Math.toRadians(latClamped)
    return floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * (1 shl z)).toInt()
  }

  fun tileXToLon(x: Int, zoom: Int): Double {
    return x.toDouble() / (1 shl zoom) * 360.0 - 180.0
  }

  fun tileYToLat(y: Int, zoom: Int): Double {
    val n = Math.PI - 2.0 * Math.PI * y.toDouble() / (1 shl zoom)
    return Math.toDegrees(atan(sinh(n)))
  }

  /**
   * Retrieves a tile from cache, or initiates background download.
   */
  fun getTile(
    layer: MapLayerType,
    zoom: Int,
    tileX: Int,
    tileY: Int,
    onTileLoaded: () -> Unit
  ): ImageBitmap? {
    val template = layer.tileUrlTemplate ?: return null
    val key = "${layer.id}_${zoom}_${tileX}_${tileY}"

    synchronized(cache) {
      val cached = cache.get(key)
      if (cached != null) return cached
    }

    synchronized(pendingRequests) {
      if (pendingRequests.contains(key)) return null
      pendingRequests.add(key)
    }

    val urlStr = template
      .replace("{z}", zoom.toString())
      .replace("{x}", tileX.toString())
      .replace("{y}", tileY.toString())

    coroutineScope.launch {
      var connection: HttpURLConnection? = null
      try {
        val url = URL(urlStr)
        connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 4000
        connection.readTimeout = 4000
        connection.setRequestProperty("User-Agent", "TowerPulse/1.0 (Android; open-source cell telemetry)")

        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
          connection.inputStream.use { stream ->
            val bitmap = BitmapFactory.decodeStream(stream)
            if (bitmap != null) {
              val imageBitmap = bitmap.asImageBitmap()
              synchronized(cache) {
                cache.put(key, imageBitmap)
              }
              launch(Dispatchers.Main) {
                onTileLoaded()
              }
            }
          }
        }
      } catch (_: Exception) {
        // Fallback gracefully without crash (e.g. offline)
      } finally {
        connection?.disconnect()
        synchronized(pendingRequests) {
          pendingRequests.remove(key)
        }
      }
    }

    return null
  }
}
