package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import ir.arsin.ultimatecardash.core.GpsState
import ir.arsin.ultimatecardash.core.GpxTrail
import ir.arsin.ultimatecardash.core.TrackTelemetryState
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Real Android LocationManager GPS provider + crash-safe GPX trail recorder +
 * GPS 0-60 mph / 0-100 km/h / 1/4-mile drag-strip telemetry engine.
 */
class LocationAndTrackEngine(
    private val context: Context,
    private val onGpsUpdate: (GpsState) -> Unit,
    private val onTrackUpdate: (TrackTelemetryState) -> Unit,
    private val onTrailProgress: (distanceKm: Float) -> Unit
) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private var running = false
    private var lastLocation: Location? = null

    // GPX incremental recording state (survives power cut / ACC off)
    private var recording = false
    private var gpxFile: File? = null
    private var recordedMeters = 0f
    private var recordedPoints = 0

    // Drag / Track telemetry
    private var trackState = TrackTelemetryState()
    private var runStartMs = 0L
    private var runDistanceM = 0f
    private var lastSpeedMs = 0f
    private var lastLocTimeMs = 0L

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val speedKmh = (location.speed * 3.6f).coerceAtLeast(0f)
            val sats = location.extras?.getInt("satellites", 0) ?: 0
            val gps = GpsState(
                hasFix = true,
                lat = location.latitude,
                lon = location.longitude,
                speedKmh = speedKmh,
                bearingDeg = location.bearing,
                altitudeM = location.altitude.toFloat(),
                satellites = sats
            )
            onGpsUpdate(gps)
            handleGpxPoint(location)
            handleTrackTelemetry(location, speedKmh)
            lastLocation = location
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (running) return
        val lm = locationManager ?: return
        running = true
        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 250L, 0f, listener, Looper.getMainLooper())
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 5f, listener, Looper.getMainLooper())
            }
            val last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            last?.let { listener.onLocationChanged(it) }
        }
    }

    fun stop() {
        if (!running) return
        running = false
        runCatching { locationManager?.removeUpdates(listener) }
    }

    fun armDragTimer(bestZeroToHundred: Float?) {
        runStartMs = 0L
        runDistanceM = 0f
        trackState = TrackTelemetryState(
            armed = true,
            running = false,
            bestZeroToHundredSec = bestZeroToHundred
        )
        onTrackUpdate(trackState)
    }

    fun resetDragTimer(bestZeroToHundred: Float?) {
        runStartMs = 0L
        runDistanceM = 0f
        trackState = TrackTelemetryState(bestZeroToHundredSec = bestZeroToHundred)
        onTrackUpdate(trackState)
    }

    private fun handleTrackTelemetry(loc: Location, speedKmh: Float) {
        val now = System.currentTimeMillis()
        val dtSec = if (lastLocTimeMs > 0L) ((now - lastLocTimeMs) / 1000f).coerceIn(0.05f, 3f) else 0.25f
        val gForce = abs(loc.speed - lastSpeedMs) / dtSec / 9.80665f
        lastSpeedMs = loc.speed
        lastLocTimeMs = now

        if (trackState.armed && !trackState.running && speedKmh >= 3.5f) {
            runStartMs = now
            runDistanceM = 0f
            trackState = trackState.copy(running = true, armed = false, speedHistory = listOf(speedKmh))
        }

        if (trackState.running) {
            val prev = lastLocation
            if (prev != null) runDistanceM += prev.distanceTo(loc)
            val elapsed = (now - runStartMs) / 1000f
            val z60 = trackState.zeroToSixtySec ?: if (speedKmh >= 96.56f) elapsed else null
            val z100 = trackState.zeroToHundredSec ?: if (speedKmh >= 100f) elapsed else null
            val qMile = trackState.quarterMileSec ?: if (runDistanceM >= 402.336f) elapsed else null
            val best = listOfNotNull(trackState.bestZeroToHundredSec, z100).minOrNull()
            val hist = (trackState.speedHistory + speedKmh).takeLast(60)
            val done = qMile != null || elapsed > 45f
            trackState = trackState.copy(
                running = !done,
                currentSpeedKmh = speedKmh,
                peakSpeedKmh = maxOf(trackState.peakSpeedKmh, speedKmh),
                currentG = gForce,
                peakG = maxOf(trackState.peakG, gForce),
                elapsedSec = elapsed,
                zeroToSixtySec = z60,
                zeroToHundredSec = z100,
                quarterMileSec = qMile,
                bestZeroToHundredSec = best,
                speedHistory = hist
            )
            onTrackUpdate(trackState)
        } else {
            trackState = trackState.copy(
                currentSpeedKmh = speedKmh,
                currentG = gForce
            )
            onTrackUpdate(trackState)
        }
    }

    fun startTrailRecording(): File {
        val dir = File(context.getExternalFilesDir(null), "trails").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "trail_$stamp.gpx")
        FileWriter(file, false).use { w ->
            w.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            w.write("<gpx version=\"1.1\" creator=\"ArsinUltimateCarDash\">\n")
            w.write("  <trk><name>Trail $stamp</name><trkseg>\n")
        }
        gpxFile = file
        recordedMeters = 0f
        recordedPoints = 0
        recording = true
        return file
    }

    fun stopTrailRecording(): GpxTrail? {
        if (!recording) return null
        recording = false
        val file = gpxFile ?: return null
        runCatching {
            FileWriter(file, true).use { w ->
                w.write("  </trkseg></trk>\n</gpx>\n")
            }
        }
        gpxFile = null
        return GpxTrail(
            id = file.nameWithoutExtension,
            name = file.nameWithoutExtension.replace("_", " "),
            distanceKm = recordedMeters / 1000f,
            pointsCount = recordedPoints,
            colorHex = 0x7BC96A,
            visible = true,
            filePath = file.absolutePath
        )
    }

    fun loadSavedTrails(): List<GpxTrail> {
        val dir = File(context.getExternalFilesDir(null), "trails")
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.extension.equals("gpx", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.mapIndexed { idx, file ->
                val text = runCatching { file.readText() }.getOrDefault("")
                val pts = Regex("<trkpt").findAll(text).count()
                val colors = listOf(0x7BC96A, 0x48E6FE, 0xFFC107, 0xFF5453)
                GpxTrail(
                    id = file.nameWithoutExtension,
                    name = file.nameWithoutExtension.replace("_", " "),
                    distanceKm = (pts * 0.012f),
                    pointsCount = pts,
                    colorHex = colors[idx % colors.size],
                    visible = true,
                    filePath = file.absolutePath
                )
            } ?: emptyList()
    }

    private fun handleGpxPoint(loc: Location) {
        if (!recording) return
        val file = gpxFile ?: return
        lastLocation?.let { prev ->
            val d = prev.distanceTo(loc)
            if (d in 1f..500f) recordedMeters += d
        }
        recordedPoints++
        runCatching {
            FileWriter(file, true).use { w ->
                w.write(
                    "    <trkpt lat=\"${loc.latitude}\" lon=\"${loc.longitude}\">" +
                        "<ele>${loc.altitude}</ele><time>${isoFormat.format(Date())}</time></trkpt>\n"
                )
            }
        }
        onTrailProgress(recordedMeters / 1000f)
    }
}
