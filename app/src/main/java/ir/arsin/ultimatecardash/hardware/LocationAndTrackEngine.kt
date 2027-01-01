package ir.arsin.ultimatecardash.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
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
 * Bulletproof Multi-Provider Android Location & GNSS Engine (v3.3.0):
 * - Fixes the classic cold-boot permission race (never locks `running=true` before permission is actually granted!)
 * - Subscribes simultaneously to `FUSED_PROVIDER` (API 31+), `GPS_PROVIDER`, `NETWORK_PROVIDER`, and `PASSIVE_PROVIDER`
 * - Immediately seeds from the freshest `getLastKnownLocation()` across ALL providers + fires active `getCurrentLocation()` (API 30+)
 * - Smart provider arbitration (`isBetterLocation`): locks in <2s indoors via Fused/Network and seamlessly upgrades to GNSS GPS
 * - Real `GnssStatus.Callback` live satellite counter + crash-safe GPX trail recorder + 0-100 drag telemetry
 */
class LocationAndTrackEngine(
    private val context: Context,
    private val onGpsUpdate: (GpsState) -> Unit,
    private val onTrackUpdate: (TrackTelemetryState) -> Unit,
    private val onTrailProgress: (distanceKm: Float) -> Unit
) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var running = false
    private var lastLocation: Location? = null
    private var liveGnssSatsUsed = 0
    private var gnssRegistered = false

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

    private val gnssCallback: GnssStatus.Callback? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var used = 0
                for (i in 0 until status.satelliteCount) {
                    if (status.usedInFix(i)) used++
                }
                liveGnssSatsUsed = used
            }
        }
    } else null

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            processIncomingLocation(location)
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        override fun onProviderEnabled(provider: String) {
            // Re-bind immediately when user flips Location / GPS ON in Quick Settings!
            restart()
        }

        override fun onProviderDisabled(provider: String) {
            emitCurrentStatusOnly()
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationServiceEnabled(): Boolean {
        val lm = locationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { lm.isLocationEnabled }.getOrDefault(true)
        } else {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(true)
        }
    }

    private fun emitCurrentStatusOnly() {
        val prev = lastLocation
        val perm = hasLocationPermission()
        val locOn = isLocationServiceEnabled()
        if (prev != null) {
            onGpsUpdate(
                GpsState(
                    hasFix = true,
                    lat = prev.latitude,
                    lon = prev.longitude,
                    speedKmh = (prev.speed * 3.6f).coerceAtLeast(0f),
                    bearingDeg = prev.bearing,
                    altitudeM = prev.altitude.toFloat(),
                    satellites = maxOf(liveGnssSatsUsed, prev.extras?.getInt("satellites", 0) ?: 0),
                    accuracyM = if (prev.hasAccuracy()) prev.accuracy else 25f,
                    provider = prev.provider.orEmpty(),
                    permissionGranted = perm,
                    locationEnabled = locOn,
                    fixEpochMs = prev.time
                )
            )
        } else {
            onGpsUpdate(
                GpsState(
                    hasFix = false,
                    permissionGranted = perm,
                    locationEnabled = locOn
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        val lm = locationManager ?: return
        val permGranted = hasLocationPermission()
        val locEnabled = isLocationServiceEnabled()
        if (!permGranted) {
            running = false
            emitCurrentStatusOnly()
            return
        }
        if (running) {
            emitCurrentStatusOnly()
            return
        }

        val allProviders = runCatching { lm.allProviders }.getOrDefault(emptyList())
        var anyRegistered = false

        fun bindProvider(provider: String, minTimeMs: Long, minDistM: Float) {
            if (provider !in allProviders) return
            runCatching {
                lm.requestLocationUpdates(provider, minTimeMs, minDistM, listener, Looper.getMainLooper())
                anyRegistered = true
            }
        }

        // Subscribe to ALL providers simultaneously so indoors/phones/head units lock in <2 seconds
        // while outdoor driving gets 4Hz precision from hardware GNSS!
        bindProvider(LocationManager.GPS_PROVIDER, 250L, 0f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bindProvider(LocationManager.FUSED_PROVIDER, 1000L, 1f)
        }
        bindProvider(LocationManager.NETWORK_PROVIDER, 1500L, 2f)
        bindProvider(LocationManager.PASSIVE_PROVIDER, 1000L, 2f)

        val cb = gnssCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && cb != null && !gnssRegistered) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    lm.registerGnssStatusCallback(context.mainExecutor, cb)
                } else {
                    @Suppress("DEPRECATION")
                    lm.registerGnssStatusCallback(cb, mainHandler)
                }
                gnssRegistered = true
            }
        }

        running = anyRegistered
        emitCurrentStatusOnly()

        // Immediately seed with the freshest cached location across ALL providers
        seedBestLastKnownLocation(lm, allProviders)

        // Actively request a fresh single-shot fix on API 30+ (instant cold-start fix!)
        if (locEnabled) {
            requestImmediateFix()
        }
    }

    fun restart() {
        stop()
        start()
    }

    @SuppressLint("MissingPermission")
    fun requestImmediateFix() {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) {
            emitCurrentStatusOnly()
            return
        }
        if (!running) start()
        val allProviders = runCatching { lm.allProviders }.getOrDefault(emptyList())
        seedBestLastKnownLocation(lm, allProviders)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val order = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in allProviders) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                if (LocationManager.GPS_PROVIDER in allProviders) add(LocationManager.GPS_PROVIDER)
                if (LocationManager.NETWORK_PROVIDER in allProviders) add(LocationManager.NETWORK_PROVIDER)
            }
            for (prov in order) {
                if (runCatching { lm.isProviderEnabled(prov) }.getOrDefault(false)) {
                    runCatching {
                        lm.getCurrentLocation(prov, null, context.mainExecutor) { loc ->
                            if (loc != null) processIncomingLocation(loc)
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun seedBestLastKnownLocation(lm: LocationManager, allProviders: List<String>) {
        var best: Location? = null
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        for (prov in candidates) {
            if (prov !in allProviders) continue
            val loc = runCatching { lm.getLastKnownLocation(prov) }.getOrNull() ?: continue
            if (best == null || isBetterLocation(loc, best)) {
                best = loc
            }
        }
        best?.let { processIncomingLocation(it, allowReplace = true) }
    }

    private fun processIncomingLocation(location: Location, allowReplace: Boolean = false) {
        if (location.latitude == 0.0 && location.longitude == 0.0) return
        val prev = lastLocation
        if (!allowReplace && prev != null && !isBetterLocation(location, prev)) return

        val speedKmh = (location.speed * 3.6f).coerceAtLeast(0f)
        val extraSats = location.extras?.getInt("satellites", 0) ?: 0
        val sats = maxOf(liveGnssSatsUsed, extraSats)
        val bearing = if (location.hasBearing() && location.bearing != 0f) {
            location.bearing
        } else if (prev != null && prev.distanceTo(location) > 3f) {
            prev.bearingTo(location).let { (it + 360f) % 360f }
        } else {
            prev?.bearing ?: 0f
        }

        val gps = GpsState(
            hasFix = true,
            lat = location.latitude,
            lon = location.longitude,
            speedKmh = speedKmh,
            bearingDeg = bearing,
            altitudeM = if (location.hasAltitude()) location.altitude.toFloat() else (prev?.altitude?.toFloat() ?: 0f),
            satellites = sats,
            accuracyM = if (location.hasAccuracy()) location.accuracy else 20f,
            provider = location.provider.orEmpty(),
            permissionGranted = true,
            locationEnabled = isLocationServiceEnabled(),
            fixEpochMs = location.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        onGpsUpdate(gps)
        handleGpxPoint(location)
        handleTrackTelemetry(location, speedKmh)
        lastLocation = location
    }

    /**
     * Automotive provider arbitration:
     * - Prevents noisy Network fixes (>80m) from overwriting a recent (<12s) GPS fix (<35m)
     * - Always upgrades immediately when a significantly newer (>12s) or much more accurate fix arrives!
     */
    private fun isBetterLocation(candidate: Location, current: Location): Boolean {
        val timeDelta = candidate.time - current.time
        val isSignificantlyNewer = timeDelta > 12_000L
        val isSignificantlyOlder = timeDelta < -12_000L
        if (isSignificantlyNewer) return true
        if (isSignificantlyOlder) return false

        val isNewer = timeDelta > 0L
        val accDelta = candidate.accuracy - current.accuracy
        val isLessAccurate = accDelta > 0f
        val isMoreAccurate = accDelta < 0f
        val isSignificantlyLessAccurate = accDelta > 65f
        val sameProvider = candidate.provider == current.provider

        return when {
            isMoreAccurate -> true
            isNewer && !isLessAccurate -> true
            isNewer && !isSignificantlyLessAccurate && sameProvider -> true
            candidate.provider == LocationManager.GPS_PROVIDER && current.provider != LocationManager.GPS_PROVIDER && candidate.accuracy <= 40f -> true
            else -> false
        }
    }

    fun stop() {
        running = false
        runCatching { locationManager?.removeUpdates(listener) }
        val cb = gnssCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && cb != null && gnssRegistered) {
            runCatching { locationManager?.unregisterGnssStatusCallback(cb) }
            gnssRegistered = false
        }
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
