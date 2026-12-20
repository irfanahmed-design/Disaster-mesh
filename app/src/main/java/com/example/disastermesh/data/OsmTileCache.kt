package com.example.disastermesh.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

enum class MapStyle(val label: String, val folder: String) {
    STREET("Street", "street"),
    DARK_COMMAND("Dark", "dark"),
    SATELLITE("Satellite", "sat")
}

/**
 * Web Mercator projection helpers and disk-cached multi-provider Slippy Map tile loader.
 * Supports Street (Carto Voyager / OSM), Dark Command (Carto Dark), and Satellite (Esri World Imagery),
 * with local disk caching for 100% offline reuse.
 */
object OsmTileCache {

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private val failedTiles = ConcurrentHashMap<String, Long>()

    fun latToTileY(lat: Double, zoom: Int): Double {
        val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val n = 2.0.pow(zoom)
        return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    }

    fun lonToTileX(lon: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        return (lon + 180.0) / 360.0 * n
    }

    fun tileXToLon(x: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        return x / n * 360.0 - 180.0
    }

    fun tileYToLat(y: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
        return Math.toDegrees(latRad)
    }

    fun metersPerPixel(lat: Double, zoom: Int): Double {
        return 156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom)
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun bearingCompass(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        val deg = ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toInt()
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val dir = dirs[((deg + 22) / 45) % 8]
        return "$dir $deg°"
    }

    fun formatDistance(meters: Double): String = if (meters >= 1000.0) {
        String.format(java.util.Locale.US, "%.2f km", meters / 1000.0)
    } else {
        "${meters.toInt()} m"
    }

    fun getMemoryTile(style: MapStyle, z: Int, x: Int, y: Int): ImageBitmap? =
        memoryCache["${style.folder}/$z/$x/$y"]

    private fun buildTileUrls(style: MapStyle, z: Int, x: Int, y: Int): List<String> = when (style) {
        MapStyle.STREET -> listOf(
            "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png",
            "https://tile.openstreetmap.org/$z/$x/$y.png"
        )
        MapStyle.DARK_COMMAND -> listOf(
            "https://a.basemaps.cartocdn.com/dark_all/$z/$x/$y.png",
            "https://b.basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
        )
        MapStyle.SATELLITE -> listOf(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
        )
    }

    suspend fun loadOrFetchTile(
        context: Context,
        style: MapStyle,
        z: Int,
        x: Int,
        y: Int
    ): ImageBitmap? {
        val maxIdx = (1 shl z)
        if (y < 0 || y >= maxIdx) return null
        val wrappedX = ((x % maxIdx) + maxIdx) % maxIdx
        val key = "${style.folder}/$z/$wrappedX/$y"
        memoryCache[key]?.let { return it }

        val dir = File(context.cacheDir, "map_tiles/${style.folder}").apply { if (!exists()) mkdirs() }
        val file = File(dir, "${z}_${wrappedX}_$y.png")

        // 1. Load from local disk cache (100% offline)
        if (file.exists() && file.length() > 0L) {
            val bmp = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            }
            if (bmp != null) {
                memoryCache[key] = bmp
                return bmp
            }
        }

        // 2. Skip recently failed tiles for 20s when offline
        val lastFail = failedTiles[key]
        if (lastFail != null && System.currentTimeMillis() - lastFail < 20_000L) {
            return null
        }

        // 3. Fetch from map tile CDN when online
        return withContext(Dispatchers.IO) {
            for (urlStr in buildTileUrls(style, z, wrappedX, y)) {
                val bmp = runCatching {
                    val url = URL(urlStr)
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 6000
                        instanceFollowRedirects = true
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DisasterMesh/2.0"
                        )
                    }
                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        if (bytes.size > 100) {
                            file.writeBytes(bytes)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } else null
                    } else {
                        null
                    }
                }.getOrNull()

                if (bmp != null) {
                    memoryCache[key] = bmp
                    return@withContext bmp
                }
            }
            failedTiles[key] = System.currentTimeMillis()
            null
        }
    }

    suspend fun precacheRegion(
        context: Context,
        style: MapStyle,
        lat: Double,
        lon: Double,
        zoom: Int
    ): Int {
        var cachedCount = 0
        val cx = floor(lonToTileX(lon, zoom)).toInt()
        val cy = floor(latToTileY(lat, zoom)).toInt()
        for (dx in -2..2) {
            for (dy in -2..2) {
                if (loadOrFetchTile(context, style, zoom, cx + dx, cy + dy) != null) {
                    cachedCount++
                }
            }
        }
        return cachedCount
    }
}
