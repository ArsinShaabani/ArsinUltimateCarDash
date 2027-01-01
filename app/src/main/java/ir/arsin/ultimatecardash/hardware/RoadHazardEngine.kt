package ir.arsin.ultimatecardash.hardware

import ir.arsin.ultimatecardash.core.RoadHazard
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * OpenStreetMap Road Safety & Speed-Limit Engine (v3.3.0):
 * - Fetches live speed cameras (`highway=speed_camera`), speed bumps (`traffic_calming`),
 *   toll booths (`barrier=toll_booth`), and nearest road `maxspeed` tags via Overpass API (zero API key!).
 * - Pure-Kotlin JSON parser (`parseOverpassJson`) and proximity evaluator (`evaluateSafety`) with full unit tests!
 */
object RoadHazardEngine {

    private const val USER_AGENT = "ArsinUltimateCarDash/3.3 (Automotive-OS)"
    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    data class SpeedSegment(
        val lat: Double,
        val lon: Double,
        val maxSpeedKmh: Int,
        val roadName: String
    )

    data class OverpassRoadSnapshot(
        val hazards: List<RoadHazard>,
        val speedSegments: List<SpeedSegment>
    )

    data class ProximityEvaluation(
        val roadSpeedLimitKmh: Int,
        val nearestHazard: RoadHazard?,
        val nearestHazardDistM: Int
    )

    /** Queries OSM Overpass API around `(lat, lon)` within `radiusMeters` (default 2800m). */
    fun fetchAround(lat: Double, lon: Double, radiusMeters: Int = 2800): OverpassRoadSnapshot? {
        val query = """
            [out:json][timeout:10];
            (
              node["highway"="speed_camera"](around:$radiusMeters,$lat,$lon);
              node["traffic_calming"~"bump|hump|table|rumble_strip"](around:$radiusMeters,$lat,$lon);
              node["barrier"="toll_booth"](around:$radiusMeters,$lat,$lon);
              way["highway"~"motorway|trunk|primary|secondary|tertiary|residential"]["maxspeed"](around:260,$lat,$lon);
            );
            out center qt 80;
        """.trimIndent()
        val encoded = "data=" + URLEncoder.encode(query, "UTF-8")

        for (endpoint in OVERPASS_ENDPOINTS) {
            val parsed = runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 7000
                    readTimeout = 9000
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                conn.outputStream.use { it.write(encoded.toByteArray(Charsets.UTF_8)) }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                conn.disconnect()
                parseOverpassJson(raw)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    /** Pure JSON parser for Overpass API responses (unit-tested!). */
    fun parseOverpassJson(rawJson: String): OverpassRoadSnapshot {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements") ?: return OverpassRoadSnapshot(emptyList(), emptyList())
        val hazards = mutableListOf<RoadHazard>()
        val speeds = mutableListOf<SpeedSegment>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val type = el.optString("type")
            val id = el.optLong("id", i.toLong())
            val tags = el.optJSONObject("tags") ?: continue

            val lat = if (el.has("lat")) el.optDouble("lat", 0.0)
            else el.optJSONObject("center")?.optDouble("lat", 0.0) ?: 0.0
            val lon = if (el.has("lon")) el.optDouble("lon", 0.0)
            else el.optJSONObject("center")?.optDouble("lon", 0.0) ?: 0.0
            if (lat == 0.0 && lon == 0.0) continue

            val parsedSpeed = parseMaxSpeedKmh(tags.optString("maxspeed", ""))

            when {
                tags.optString("highway") == "speed_camera" -> {
                    val label = if (parsedSpeed > 0) "دوربین کنترل سرعت ($parsedSpeed km/h)" else "دوربین کنترل سرعت"
                    hazards += RoadHazard(id, "camera", lat, lon, label, parsedSpeed)
                }
                tags.has("traffic_calming") -> {
                    hazards += RoadHazard(id, "bump", lat, lon, "سرعت‌گیر / دست‌انداز", 0)
                }
                tags.optString("barrier") == "toll_booth" -> {
                    hazards += RoadHazard(id, "toll", lat, lon, "ایستگاه عوارضی", 0)
                }
                type == "way" && parsedSpeed > 0 -> {
                    speeds += SpeedSegment(lat, lon, parsedSpeed, tags.optString("name", ""))
                }
            }
        }
        return OverpassRoadSnapshot(hazards, speeds)
    }

    /** Parses OSM `maxspeed` strings (including mph, km/h, and Iranian/European implicit zone defaults). */
    fun parseMaxSpeedKmh(raw: String): Int {
        val clean = raw.trim().lowercase()
        if (clean.isBlank()) return 0
        when {
            clean.endsWith(":urban") -> return 50
            clean.endsWith(":rural") -> return 95
            clean.endsWith(":motorway") -> return 120
            clean.endsWith(":trunk") -> return 110
            clean.endsWith(":living_street") -> return 20
        }
        val numMatch = Regex("""(\d{2,3})""").find(clean) ?: return 0
        val value = numMatch.groupValues[1].toIntOrNull() ?: return 0
        val kmh = if (clean.contains("mph")) (value * 1.60934).roundToInt() else value
        return kmh.coerceIn(15, 160)
    }

    /** Evaluates current road speed limit and nearest approaching hazard within `alertRadiusM`. */
    fun evaluateProximity(
        lat: Double,
        lon: Double,
        snapshot: OverpassRoadSnapshot,
        alertRadiusM: Double = 420.0
    ): ProximityEvaluation {
        var nearestHazard: RoadHazard? = null
        var bestHazardDist = Double.POSITIVE_INFINITY
        for (h in snapshot.hazards) {
            val d = NavigationMath.haversineMeters(lat, lon, h.lat, h.lon)
            val threshold = when (h.type) {
                "camera" -> alertRadiusM
                "toll" -> alertRadiusM * 1.3
                else -> 190.0 // Speed bump warning within 190m
            }
            if (d <= threshold && d < bestHazardDist) {
                bestHazardDist = d
                nearestHazard = h
            }
        }

        var bestLimit = 0
        var bestSegDist = 220.0
        for (seg in snapshot.speedSegments) {
            val d = NavigationMath.haversineMeters(lat, lon, seg.lat, seg.lon)
            if (d < bestSegDist) {
                bestSegDist = d
                bestLimit = seg.maxSpeedKmh
            }
        }
        if (bestLimit == 0 && nearestHazard != null && nearestHazard.maxSpeedKmh > 0) {
            bestLimit = nearestHazard.maxSpeedKmh
        }

        return ProximityEvaluation(
            roadSpeedLimitKmh = bestLimit,
            nearestHazard = nearestHazard,
            nearestHazardDistM = if (nearestHazard != null) bestHazardDist.roundToInt() else 0
        )
    }
}
