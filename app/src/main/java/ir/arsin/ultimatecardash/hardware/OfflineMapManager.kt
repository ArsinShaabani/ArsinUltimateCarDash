package ir.arsin.ultimatecardash.hardware

import android.content.Context
import ir.arsin.ultimatecardash.core.OfflineMapState
import ir.arsin.ultimatecardash.core.OfflineRegionPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.modules.SqlTileWriter
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.MapTileIndex
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/**
 * Real Offline Iran & Regional Map Tile Pack Downloader (v3.3.0):
 * Downloads OSMDroid Mapnik Persian street tiles directly into OSMDroid's SQLite offline cache (`SqlTileWriter`),
 * so 2D Persian Night / Offline Maps work with 0% internet in tunnels, mountain roads, and highways!
 */
object OfflineTileMath {
    data class TileBounds(val minX: Int, val maxX: Int, val minY: Int, val maxY: Int)

    fun latLonToTile(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
        val n = 1 shl zoom
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val x = floor((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
        val latRad = Math.toRadians(clampedLat)
        val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
        return x to y
    }

    fun boundsFor(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, zoom: Int): TileBounds {
        val (x1, y1) = latLonToTile(maxLat, minLon, zoom)
        val (x2, y2) = latLonToTile(minLat, maxLon, zoom)
        return TileBounds(minOf(x1, x2), maxOf(x1, x2), minOf(y1, y2), maxOf(y1, y2))
    }

    fun countTiles(preset: OfflineRegionPreset): Int {
        var total = 0
        for (z in preset.minZoom..preset.maxZoom) {
            val b = boundsFor(preset.minLat, preset.maxLat, preset.minLon, preset.maxLon, z)
            total += (b.maxX - b.minX + 1) * (b.maxY - b.minY + 1)
        }
        return total
    }

    fun defaultIranPresets(): List<OfflineRegionPreset> = listOf(
        OfflineRegionPreset("tehran_karaj", "تهران و کرج (کامل)", "Tehran & Karaj", 35.58, 35.83, 50.94, 51.58, 10, 14, 18),
        OfflineRegionPreset("mashhad", "مشهد مقدس", "Mashhad", 36.20, 36.38, 59.46, 59.70, 10, 14, 9),
        OfflineRegionPreset("isfahan", "اصفهان", "Isfahan", 32.58, 32.76, 51.58, 51.78, 10, 14, 8),
        OfflineRegionPreset("shiraz", "شیراز", "Shiraz", 29.54, 29.70, 52.44, 52.62, 10, 14, 7),
        OfflineRegionPreset("tabriz", "تبریز", "Tabriz", 38.01, 38.14, 46.20, 46.38, 10, 14, 6),
        OfflineRegionPreset("north_roads", "شمال و جاده چالوس/هراز", "North Iran & Mazandaran", 36.15, 37.30, 49.50, 53.10, 9, 12, 12)
    )

    fun buildCurrentAreaPreset(lat: Double, lon: Double): OfflineRegionPreset =
        OfflineRegionPreset(
            id = "current_gps",
            nameFa = "اطراف موقعیت فعلی GPS (زوم ۱۱ تا ۱۵)",
            nameEn = "Around Current GPS (z11-15)",
            minLat = lat - 0.08,
            maxLat = lat + 0.08,
            minLon = lon - 0.10,
            maxLon = lon + 0.10,
            minZoom = 11,
            maxZoom = 15,
            approxSizeMb = 10
        )
}

class OfflineMapManager(
    private val context: Context,
    private val scope: CoroutineScope,
    initialDownloadedIds: Set<String>,
    private val onStateUpdate: (OfflineMapState) -> Unit,
    private val onDownloadedRegionsChanged: (Set<String>) -> Unit
) {
    private var state = OfflineMapState(
        cacheSizeMb = computeCacheSizeMb(),
        downloadedRegionIds = initialDownloadedIds
    )
    private var downloadJob: Job? = null

    fun currentState(): OfflineMapState = state

    fun refreshCacheSize() {
        state = state.copy(cacheSizeMb = computeCacheSizeMb())
        onStateUpdate(state)
    }

    fun startDownloadRegion(preset: OfflineRegionPreset) {
        cancelDownload()
        val total = OfflineTileMath.countTiles(preset).coerceAtLeast(1)
        state = state.copy(
            downloading = true,
            activeRegionId = preset.id,
            activeRegionName = preset.nameFa,
            downloadedTiles = 0,
            totalTiles = total,
            statusText = "در حال دانلود نقشه آفلاین ${preset.nameFa} (0/$total کاشی)..."
        )
        onStateUpdate(state)

        downloadJob = scope.launch(Dispatchers.IO) {
            val tileSource = TileSourceFactory.MAPNIK
            val writer = runCatching { SqlTileWriter() }.getOrNull()
            var done = 0
            var failed = 0
            var lastEmitMs = 0L

            try {
                outer@ for (z in preset.minZoom..preset.maxZoom) {
                    val b = OfflineTileMath.boundsFor(preset.minLat, preset.maxLat, preset.minLon, preset.maxLon, z)
                    for (x in b.minX..b.maxX) {
                        for (y in b.minY..b.maxY) {
                            if (!isActive) break@outer
                            val tileIdx = MapTileIndex.getTileIndex(z, x, y)
                            val alreadyCached = writer?.exists(tileSource, tileIdx) == true
                            if (!alreadyCached) {
                                val tileUrl = tileSource.getTileURLString(tileIdx)
                                val ok = downloadAndStoreTile(tileUrl, tileSource, tileIdx, writer)
                                if (!ok) failed++
                            }
                            done++
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs > 280L || done == total) {
                                lastEmitMs = now
                                state = state.copy(
                                    downloadedTiles = done,
                                    cacheSizeMb = computeCacheSizeMb(),
                                    statusText = "دانلود ${preset.nameFa}: $done / $total کاشی (${(done * 100 / total)}%)"
                                )
                                onStateUpdate(state)
                            }
                        }
                    }
                }
                if (isActive) {
                    val updatedRegions = if (done > failed) state.downloadedRegionIds + preset.id else state.downloadedRegionIds
                    onDownloadedRegionsChanged(updatedRegions)
                    state = state.copy(
                        downloading = false,
                        downloadedTiles = done,
                        cacheSizeMb = computeCacheSizeMb(),
                        downloadedRegionIds = updatedRegions,
                        statusText = "نقشه آفلاین ${preset.nameFa} آماده استفاده بدون اینترنت است ✓ ($done کاشی)"
                    )
                    onStateUpdate(state)
                }
            } finally {
                runCatching { writer?.onDetach() }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        if (state.downloading) {
            state = state.copy(
                downloading = false,
                cacheSizeMb = computeCacheSizeMb(),
                statusText = "دانلود نقشه آفلاین متوقف شد (کاشی‌های دانلودشده حفظ شدند)"
            )
            onStateUpdate(state)
        }
    }

    fun clearOfflineCache() {
        cancelDownload()
        scope.launch(Dispatchers.IO) {
            runCatching {
                val writer = SqlTileWriter()
                writer.purgeCache()
                writer.onDetach()
            }
            onDownloadedRegionsChanged(emptySet())
            state = state.copy(
                downloading = false,
                downloadedTiles = 0,
                totalTiles = 0,
                cacheSizeMb = computeCacheSizeMb(),
                downloadedRegionIds = emptySet(),
                statusText = "کش نقشه آفلاین پاکسازی شد ✓"
            )
            onStateUpdate(state)
        }
    }

    private fun downloadAndStoreTile(
        tileUrl: String,
        tileSource: org.osmdroid.tileprovider.tilesource.ITileSource,
        tileIdx: Long,
        writer: SqlTileWriter?
    ): Boolean = runCatching {
        val conn = (URL(tileUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 6000
            setRequestProperty("User-Agent", "ArsinUltimateCarDash/3.3 (OfflineMapCache)")
        }
        val code = conn.responseCode
        if (code == 200) {
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            if (bytes.size > 150) {
                writer?.saveFile(tileSource, tileIdx, ByteArrayInputStream(bytes), null)
                true
            } else false
        } else {
            conn.disconnect()
            false
        }
    }.getOrDefault(false)

    private fun computeCacheSizeMb(): Float = runCatching {
        val cacheDir: File = Configuration.getInstance().osmdroidTileCache ?: File(context.cacheDir, "osmdroid/tiles")
        val bytes = dirSizeBytes(cacheDir)
        bytes / (1024f * 1024f)
    }.getOrDefault(0f)

    private fun dirSizeBytes(f: File): Long {
        if (!f.exists()) return 0L
        if (f.isFile) return f.length()
        return f.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }
}
