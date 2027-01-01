package ir.arsin.ultimatecardash.hardware

import ir.arsin.ultimatecardash.core.NavPlaceResult
import ir.arsin.ultimatecardash.core.NavRouterProvider
import ir.arsin.ultimatecardash.core.RouteAlternative
import ir.arsin.ultimatecardash.core.RouteStep
import ir.arsin.ultimatecardash.core.RouteSummary
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin Automotive Navigation & Map-Matching Math Engine:
 * - Orthogonal road-segment snapping (`snapToRoute`) so the car chevron glides cleanly inside road lanes
 * - Accurate geodesic distance, segment tangent bearing, remaining distance, step progression & off-route detection
 * - Interpolated road-following point evaluation (`samplePointAlongRoute`) for smooth live route preview
 */
object NavigationMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    data class SnapResult(
        val snappedLat: Double,
        val snappedLon: Double,
        val segmentIndex: Int,
        val bearingDeg: Float,
        val offRouteMeters: Float,
        val distanceTraveledMeters: Float,
        val remainingMeters: Float,
        val progressFraction: Float
    )

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    /**
     * Offsets a GPS point forward along `bearingDeg` by `distanceMeters`.
     * Used by the 3D Chase-Cam so the car sits in the lower third and 70% of the viewport shows upcoming streets & 3D buildings!
     */
    fun offsetCoordinate(lat: Double, lon: Double, bearingDeg: Float, distanceMeters: Double): Pair<Double, Double> {
        val angDist = distanceMeters / EARTH_RADIUS_M
        val brg = Math.toRadians(bearingDeg.toDouble())
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = kotlin.math.asin(sin(lat1) * cos(angDist) + cos(lat1) * sin(angDist) * cos(brg))
        val lon2 = lon1 + atan2(
            sin(brg) * sin(angDist) * cos(lat1),
            cos(angDist) - sin(lat1) * sin(lat2)
        )
        return Math.toDegrees(lat2) to Math.toDegrees(lon2)
    }

    /**
     * Projects raw GPS (lat, lon) onto the nearest segment of the OSRM road polyline.
     * Returns snapped coordinates inside the road, exact tangent heading, off-route distance,
     * and remaining route distance.
     */
    fun snapToRoute(
        lat: Double,
        lon: Double,
        polyline: List<Pair<Double, Double>>
    ): SnapResult {
        if (polyline.size < 2) {
            val p0 = polyline.firstOrNull() ?: (lat to lon)
            return SnapResult(p0.first, p0.second, 0, 0f, 0f, 0f, 0f, 0f)
        }

        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.05)
        val mPerDegLat = 111_132.0
        val mPerDegLon = 111_320.0 * cosLat

        // Precompute cumulative distances along polyline
        val segLens = DoubleArray(polyline.size - 1)
        var totalLen = 0.0
        for (i in 0 until polyline.size - 1) {
            segLens[i] = haversineMeters(
                polyline[i].first, polyline[i].second,
                polyline[i + 1].first, polyline[i + 1].second
            )
            totalLen += segLens[i]
        }

        var bestDistM = Double.POSITIVE_INFINITY
        var bestSeg = 0
        var bestT = 0.0
        var bestLat = polyline.first().first
        var bestLon = polyline.first().second

        for (i in 0 until polyline.size - 1) {
            val (aLat, aLon) = polyline[i]
            val (bLat, bLon) = polyline[i + 1]
            val ax = (aLon - lon) * mPerDegLon
            val ay = (aLat - lat) * mPerDegLat
            val bx = (bLon - lon) * mPerDegLon
            val by = (bLat - lat) * mPerDegLat
            val dx = bx - ax
            val dy = by - ay
            val lenSq = dx * dx + dy * dy
            val t = if (lenSq < 1e-6) 0.0 else (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
            val px = ax + t * dx
            val py = ay + t * dy
            val d = hypot(px, py)
            if (d < bestDistM) {
                bestDistM = d
                bestSeg = i
                bestT = t
                bestLat = aLat + t * (bLat - aLat)
                bestLon = aLon + t * (bLon - aLon)
            }
        }

        var traveled = 0.0
        for (i in 0 until bestSeg) traveled += segLens[i]
        traveled += segLens[bestSeg] * bestT
        val remaining = (totalLen - traveled).coerceAtLeast(0.0)
        val bearing = bearingDegrees(
            polyline[bestSeg].first, polyline[bestSeg].second,
            polyline[bestSeg + 1].first, polyline[bestSeg + 1].second
        )
        val frac = if (totalLen > 1.0) (traveled / totalLen).toFloat().coerceIn(0f, 1f) else 1f

        return SnapResult(
            snappedLat = bestLat,
            snappedLon = bestLon,
            segmentIndex = bestSeg,
            bearingDeg = bearing,
            offRouteMeters = bestDistM.toFloat(),
            distanceTraveledMeters = traveled.toFloat(),
            remainingMeters = remaining.toFloat(),
            progressFraction = frac
        )
    }

    /** Evaluates an exact coordinate + heading at `distanceMeters` along the polyline (for smooth route preview). */
    fun samplePointAlongRoute(
        polyline: List<Pair<Double, Double>>,
        distanceMeters: Double
    ): Triple<Double, Double, Float> {
        if (polyline.isEmpty()) return Triple(35.6892, 51.3890, 0f)
        if (polyline.size == 1) return Triple(polyline[0].first, polyline[0].second, 0f)
        var acc = 0.0
        for (i in 0 until polyline.size - 1) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val len = haversineMeters(a.first, a.second, b.first, b.second)
            if (acc + len >= distanceMeters || i == polyline.size - 2) {
                val t = if (len > 0.01) ((distanceMeters - acc) / len).coerceIn(0.0, 1.0) else 0.0
                val lat = a.first + t * (b.first - a.first)
                val lon = a.second + t * (b.second - a.second)
                val brg = bearingDegrees(a.first, a.second, b.first, b.second)
                return Triple(lat, lon, brg)
            }
            acc += len
        }
        val last = polyline.last()
        val prev = polyline[polyline.size - 2]
        return Triple(last.first, last.second, bearingDegrees(prev.first, prev.second, last.first, last.second))
    }

    /** Determines active turn step & exact meters to the upcoming turn maneuver. */
    fun resolveActiveStep(
        snappedLat: Double,
        snappedLon: Double,
        route: RouteSummary
    ): Pair<Int, Int> {
        if (route.steps.isEmpty()) return 0 to (route.remainingDistanceKm * 1000f).roundToInt()
        var idx = route.currentStepIndex.coerceIn(0, route.steps.lastIndex)
        while (idx < route.steps.lastIndex) {
            val step = route.steps[idx]
            val distToTurn = haversineMeters(snappedLat, snappedLon, step.lat, step.lon)
            if (distToTurn < 28.0) {
                idx++
            } else {
                return idx to distToTurn.roundToInt()
            }
        }
        val last = route.steps.last()
        val distLast = haversineMeters(snappedLat, snappedLon, last.lat, last.lon).roundToInt()
        return idx to distLast
    }

    fun formatManeuverFa(type: String, modifier: String, street: String, exitNum: Int = 0): String {
        val roadSuffix = if (street.isNotBlank()) " به $street" else ""
        return when (type.lowercase()) {
            "arrive" -> "به مقصد رسیدید"
            "depart" -> if (street.isNotBlank()) "حرکت در $street" else "حرکت به سمت مسیر"
            "roundabout", "rotary" -> {
                val ex = if (exitNum > 0) "خروجی $exitNum" else "خروجی میدان"
                "در میدان از $ex خارج شوید$roadSuffix"
            }
            "merge" -> "وارد مسیر اصلی شوید$roadSuffix"
            "off ramp", "on ramp" -> "وارد خروجی بزرگراه شوید$roadSuffix"
            "fork" -> if (modifier.contains("left")) "در دوراهی به چپ بروید$roadSuffix" else "در دوراهی به راست بروید$roadSuffix"
            else -> when (modifier.lowercase()) {
                "right" -> "به راست بپیچید$roadSuffix"
                "slight right" -> "کمی به راست بروید$roadSuffix"
                "sharp right" -> "پیچ تند به راست$roadSuffix"
                "left" -> "به چپ بپیچید$roadSuffix"
                "slight left" -> "کمی به چپ بروید$roadSuffix"
                "sharp left" -> "پیچ تند به چپ$roadSuffix"
                "uturn" -> "دور بزنید$roadSuffix"
                else -> if (street.isNotBlank()) "مستقیم در $street ادامه دهید" else "مستقیم ادامه دهید"
            }
        }
    }

    fun formatManeuverEn(type: String, modifier: String, street: String, exitNum: Int = 0): String {
        val roadSuffix = if (street.isNotBlank()) " onto $street" else ""
        return when (type.lowercase()) {
            "arrive" -> "You have arrived"
            "depart" -> if (street.isNotBlank()) "Head along $street" else "Depart along route"
            "roundabout", "rotary" -> "Take exit ${if (exitNum > 0) exitNum else 1} at roundabout$roadSuffix"
            "merge" -> "Merge$roadSuffix"
            "fork" -> if (modifier.contains("left")) "Keep left at fork$roadSuffix" else "Keep right at fork$roadSuffix"
            else -> when (modifier.lowercase()) {
                "right" -> "Turn right$roadSuffix"
                "slight right" -> "Keep right$roadSuffix"
                "sharp right" -> "Sharp right$roadSuffix"
                "left" -> "Turn left$roadSuffix"
                "slight left" -> "Keep left$roadSuffix"
                "sharp left" -> "Sharp left$roadSuffix"
                "uturn" -> "Make a U-turn$roadSuffix"
                else -> if (street.isNotBlank()) "Continue on $street" else "Continue straight"
            }
        }
    }

    /** Builds a clean MapLibre GeoJSON FeatureCollection LineString string from (lat, lon) pairs. */
    fun buildLineGeoJson(coords: List<Pair<Double, Double>>): String {
        if (coords.size < 2) return """{"type":"FeatureCollection","features":[]}"""
        val sb = StringBuilder(coords.size * 24 + 96)
        sb.append("""{"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"LineString","coordinates":[""")
        coords.forEachIndexed { idx, (lat, lon) ->
            if (idx > 0) sb.append(',')
            sb.append('[').append(lon).append(',').append(lat).append(']')
        }
        sb.append("""]},"properties":{}}]}""")
        return sb.toString()
    }

    fun buildPointGeoJson(lat: Double, lon: Double, bearingDeg: Float = 0f): String =
        """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"Point","coordinates":[$lon,$lat]},"properties":{"bearing":$bearingDeg}}]}"""
}

/**
 * Multi-Provider Real Automotive Routing & POI Search Engine:
 * - Road Routing: OSRM primary (`router.project-osrm.org`) + OSM Germany Car Router mirror (`routing.openstreetmap.de/routed-car`)
 * - Place & POI Search: Local Photon (offline) -> Photon Komoot (fast bilingual Persian/English) -> OSM Nominatim
 */
object NavigationRemoteApi {
    private const val USER_AGENT = "ArsinUltimateCarDash/3.0 (Automotive-OS)"

    fun searchPlaces(query: String, nearLat: Double, nearLon: Double): List<NavPlaceResult> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val enc = URLEncoder.encode(q, "UTF-8")

        // 1. Offline local Photon server (if running on head unit / Termux)
        fetchPhoton("http://127.0.0.1:2322/api?q=$enc&lat=$nearLat&lon=$nearLon&limit=8", nearLat, nearLon, 500)
            ?.takeIf { it.isNotEmpty() }?.let { return it }

        // 2. Combine Photon Komoot + GPS-biased Nominatim (fa,en) for superior Iranian/Persian & global place recall!
        val merged = mutableListOf<NavPlaceResult>()
        fetchPhoton("https://photon.komoot.io/api/?q=$enc&lat=$nearLat&lon=$nearLon&limit=8", nearLat, nearLon, 4000)
            ?.let { merged.addAll(it) }
        if (merged.size < 4) {
            fetchNominatim(enc, nearLat, nearLon)?.let { merged.addAll(it) }
        }
        if (merged.isEmpty()) return emptyList()

        // Deduplicate places within ~120 meters of each other and rank nearby matches first
        val unique = mutableListOf<NavPlaceResult>()
        for (cand in merged.sortedBy { it.distanceKm }) {
            val dup = unique.any { NavigationMath.haversineMeters(it.lat, it.lon, cand.lat, cand.lon) < 120.0 }
            if (!dup) unique += cand
        }
        return unique.take(8)
    }

    /** Searches nearby automotive POI categories (fuel, CNG, parking, mechanic, hospital, pharmacy, cafe) via Nominatim bounded box! */
    fun searchNearbyCategory(categoryQuery: String, nearLat: Double, nearLon: Double): List<NavPlaceResult> {
        val dLon = 0.09
        val dLat = 0.07
        val viewbox = "${nearLon - dLon},${nearLat + dLat},${nearLon + dLon},${nearLat - dLat}"
        val enc = URLEncoder.encode(categoryQuery, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=json&limit=8&bounded=1&accept-language=fa,en&viewbox=$viewbox&q=$enc"
        val res = runCatching {
            val raw = httpGet(url, 5000)
            parseNominatimArray(raw, nearLat, nearLon)
        }.getOrNull()
        if (!res.isNullOrEmpty()) return res.sortedBy { it.distanceKm }
        return searchPlaces(categoryQuery, nearLat, nearLon)
    }

    /**
     * Fetches real road-following turn-by-turn route across up to 5 INDEPENDENT routing engines!
     * Solves Iranian ISP throttling / OSRM demo server outages cleanly:
     *   1. Neshan Iran API (if user added a free Neshan developer key — traffic-aware & unfiltered in Iran)
     *   2. Valhalla OSM (`valhalla1.openstreetmap.de/route`, Polyline6 + rich maneuvers)
     *   3. BRouter Fast Car (`brouter.de/brouter`, independent German GeoJSON car router)
     *   4. OSRM Primary (`router.project-osrm.org`, up to 3 alternatives)
     *   5. OSM Germany Car Router (`routing.openstreetmap.de/routed-car`)
     * Returns `Pair(RouteSummary, providerName)` or `null` if offline.
     */
    fun fetchRoadRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        destName: String,
        preferredProvider: NavRouterProvider = NavRouterProvider.AUTO_MULTI,
        neshanApiKey: String = ""
    ): Pair<RouteSummary, String>? {
        val order: List<() -> Pair<RouteSummary, String>?> = when (preferredProvider) {
            NavRouterProvider.NESHAN -> listOf(
                { fetchNeshanRoute(startLat, startLon, destLat, destLon, destName, neshanApiKey) },
                { fetchValhallaRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchBRouterRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchOsrmRoute(startLat, startLon, destLat, destLon, destName) }
            )
            NavRouterProvider.VALHALLA -> listOf(
                { fetchValhallaRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchBRouterRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchOsrmRoute(startLat, startLon, destLat, destLon, destName) }
            )
            NavRouterProvider.BROUTER -> listOf(
                { fetchBRouterRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchValhallaRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchOsrmRoute(startLat, startLon, destLat, destLon, destName) }
            )
            NavRouterProvider.OSRM -> listOf(
                { fetchOsrmRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchValhallaRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchBRouterRoute(startLat, startLon, destLat, destLon, destName) }
            )
            NavRouterProvider.AUTO_MULTI -> listOf(
                { if (neshanApiKey.isNotBlank()) fetchNeshanRoute(startLat, startLon, destLat, destLon, destName, neshanApiKey) else null },
                { fetchValhallaRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchOsrmRoute(startLat, startLon, destLat, destLon, destName) },
                { fetchBRouterRoute(startLat, startLon, destLat, destLon, destName) }
            )
        }
        for (attempt in order) {
            val res = runCatching { attempt() }.getOrNull()
            if (res != null && res.first.coordinates.size >= 2) return res
        }
        return null
    }

    private fun fetchOsrmRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        destName: String
    ): Pair<RouteSummary, String>? {
        val urls = listOf(
            "OSRM" to "https://router.project-osrm.org/route/v1/driving/$startLon,$startLat;$destLon,$destLat?overview=full&geometries=geojson&steps=true&alternatives=3",
            "OSM-DE" to "https://routing.openstreetmap.de/routed-car/route/v1/driving/$startLon,$startLat;$destLon,$destLat?overview=full&geometries=geojson&steps=true&alternatives=true"
        )
        for ((tag, url) in urls) {
            val parsed = runCatching {
                val raw = httpGet(url, 9500)
                parseOsrmRouteJson(raw, destName)
            }.getOrNull()
            if (parsed != null && parsed.coordinates.size >= 2) return parsed to tag
        }
        return null
    }

    private fun fetchValhallaRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        destName: String
    ): Pair<RouteSummary, String>? {
        val body = """{"locations":[{"lat":$startLat,"lon":$startLon},{"lat":$destLat,"lon":$destLon}],"costing":"auto","alternates":2,"directions_options":{"units":"kilometers","language":"fa-IR"}}"""
        val raw = httpPostJson("https://valhalla1.openstreetmap.de/route", body, 10_000)
        val parsed = parseValhallaRouteJson(raw, destName) ?: return null
        return parsed to "Valhalla OSM"
    }

    private fun fetchBRouterRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        destName: String
    ): Pair<RouteSummary, String>? {
        val url = "https://brouter.de/brouter?lonlats=$startLon,$startLat|$destLon,$destLat&profile=car-fast&alternativeidx=0&format=geojson"
        val raw = httpGet(url, 10_000)
        val parsed = parseBRouterGeoJson(raw, destName) ?: return null
        return parsed to "BRouter"
    }

    private fun fetchNeshanRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        destName: String,
        apiKey: String
    ): Pair<RouteSummary, String>? {
        if (apiKey.isBlank()) return null
        val url = "https://api.neshan.org/v4/direction?type=car&origin=$startLat,$startLon&destination=$destLat,$destLon&alternative=true"
        val raw = httpGet(url, 9000, extraHeaders = mapOf("Api-Key" to apiKey.trim()))
        val parsed = parseNeshanRouteJson(raw, destName) ?: return null
        return parsed to "نشان ایران"
    }

    /** Pure JSON parser for Valhalla OSM routing responses with Polyline-6 decoding (unit-tested!). */
    fun parseValhallaRouteJson(rawJson: String, destName: String): RouteSummary? {
        val root = JSONObject(rawJson)
        val alts = mutableListOf<RouteAlternative>()
        fun parseTrip(trip: JSONObject, idx: Int) {
            val summary = trip.optJSONObject("summary") ?: return
            val legs = trip.optJSONArray("legs") ?: return
            if (legs.length() == 0) return
            val leg = legs.getJSONObject(0)
            val coords = decodeEncodedPolyline(leg.optString("shape", ""), precision = 1e6)
            if (coords.size < 2) return
            val distKm = summary.optDouble("length", 0.0).toFloat()
            val etaMin = (summary.optDouble("time", 60.0) / 60.0).roundToInt().coerceAtLeast(1)
            val steps = mutableListOf<RouteStep>()
            val mans = leg.optJSONArray("maneuvers")
            if (mans != null) {
                for (i in 0 until mans.length()) {
                    val m = mans.getJSONObject(i)
                    val vType = m.optInt("type", 8)
                    val (oType, oMod) = mapValhallaManeuverType(vType)
                    val streetArr = m.optJSONArray("street_names")
                    val street = if (streetArr != null && streetArr.length() > 0) streetArr.optString(0, "") else ""
                    val shapeIdx = m.optInt("begin_shape_index", 0).coerceIn(0, coords.lastIndex)
                    val pt = coords[shapeIdx]
                    val distM = (m.optDouble("length", 0.0) * 1000.0).roundToInt()
                    val durS = m.optDouble("time", 0.0).roundToInt()
                    steps += RouteStep(
                        instructionEn = m.optString("instruction", NavigationMath.formatManeuverEn(oType, oMod, street)),
                        instructionFa = NavigationMath.formatManeuverFa(oType, oMod, street, m.optInt("roundabout_exit_count", 0)),
                        streetName = street.ifBlank { destName },
                        maneuverType = oType,
                        maneuverModifier = oMod,
                        distanceMeters = distM,
                        durationSec = durS,
                        lat = pt.first,
                        lon = pt.second
                    )
                }
            }
            val label = if (idx == 0) "سریع‌ترین (Valhalla)" else "مسیر جایگزین ${idx + 1}"
            alts += RouteAlternative(idx, label, distKm, etaMin, coords, steps)
        }

        root.optJSONObject("trip")?.let { parseTrip(it, 0) }
        root.optJSONArray("alternates")?.let { arr ->
            for (i in 0 until minOf(arr.length(), 2)) {
                arr.optJSONObject(i)?.optJSONObject("trip")?.let { parseTrip(it, i + 1) }
            }
        }
        if (alts.isEmpty()) return null
        return buildSummaryForAlternative(destName, alts, 0)
    }

    /** Pure JSON parser for BRouter GeoJSON responses (independent German OSM car router, unit-tested!). */
    fun parseBRouterGeoJson(rawJson: String, destName: String): RouteSummary? {
        val root = JSONObject(rawJson)
        val feats = root.optJSONArray("features") ?: return null
        if (feats.length() == 0) return null
        val f0 = feats.getJSONObject(0)
        val props = f0.optJSONObject("properties") ?: JSONObject()
        val coordsArr = f0.getJSONObject("geometry").getJSONArray("coordinates")
        val coords = parseGeoJsonCoords(coordsArr)
        if (coords.size < 2) return null
        val distM = props.optString("track-length", "0").toDoubleOrNull() ?: 0.0
        val totalSec = props.optString("total-time", "60").toDoubleOrNull() ?: 60.0
        val distKm = (distM / 1000.0).toFloat().coerceAtLeast(0.1f)
        val etaMin = (totalSec / 60.0).roundToInt().coerceAtLeast(1)
        val steps = synthesizeTurnsFromPolyline(coords, destName)
        val alt = RouteAlternative(0, "سریع‌ترین (BRouter)", distKm, etaMin, coords, steps)
        return buildSummaryForAlternative(destName, listOf(alt), 0)
    }

    /** Pure JSON parser for Neshan Iran v4 Direction API (Polyline-5 + native Persian steps!). */
    fun parseNeshanRouteJson(rawJson: String, destName: String): RouteSummary? {
        val root = JSONObject(rawJson)
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null
        val alts = mutableListOf<RouteAlternative>()
        for (i in 0 until minOf(routes.length(), 3)) {
            val r = routes.getJSONObject(i)
            val poly = r.optJSONObject("overview_polyline")?.optString("points", "").orEmpty()
            val coords = decodeEncodedPolyline(poly, precision = 1e5)
            if (coords.size < 2) continue
            val legs = r.optJSONArray("legs") ?: continue
            if (legs.length() == 0) continue
            val leg = legs.getJSONObject(0)
            val distKm = (leg.optJSONObject("distance")?.optDouble("value", 0.0)?.div(1000.0) ?: 0.0).toFloat()
            val etaMin = ((leg.optJSONObject("duration")?.optDouble("value", 60.0) ?: 60.0) / 60.0).roundToInt().coerceAtLeast(1)
            val steps = mutableListOf<RouteStep>()
            val sArr = leg.optJSONArray("steps")
            if (sArr != null) {
                for (si in 0 until sArr.length()) {
                    val st = sArr.getJSONObject(si)
                    val sloc = st.optJSONArray("start_location")
                    val sLon = sloc?.optDouble(0, coords.first().second) ?: coords.first().second
                    val sLat = sloc?.optDouble(1, coords.first().first) ?: coords.first().first
                    val instrFa = st.optString("instruction", "").ifBlank { "مسیر را ادامه دهید" }
                    val mod = st.optString("modifier", "straight")
                    val type = st.optString("type", "turn")
                    steps += RouteStep(
                        instructionEn = NavigationMath.formatManeuverEn(type, mod, st.optString("name", "")),
                        instructionFa = instrFa,
                        streetName = st.optString("name", "").ifBlank { destName },
                        maneuverType = type,
                        maneuverModifier = mod,
                        distanceMeters = st.optJSONObject("distance")?.optInt("value", 0) ?: 0,
                        durationSec = st.optJSONObject("duration")?.optInt("value", 0) ?: 0,
                        lat = sLat,
                        lon = sLon
                    )
                }
            }
            val label = if (i == 0) "سریع‌ترین (نشان)" else "مسیر ${i + 1} (نشان)"
            alts += RouteAlternative(i, label, distKm, etaMin, coords, steps)
        }
        if (alts.isEmpty()) return null
        return buildSummaryForAlternative(destName, alts, 0)
    }

    /** Decodes Google/Neshan (1e5) or Valhalla (1e6) Encoded Polylines cleanly with zero external dependency. */
    fun decodeEncodedPolyline(encoded: String, precision: Double = 1e6): List<Pair<Double, Double>> {
        val poly = ArrayList<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0
        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dlat

            shift = 0
            result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dlng

            poly += (lat / precision) to (lng / precision)
        }
        return poly
    }

    private fun mapValhallaManeuverType(vType: Int): Pair<String, String> = when (vType) {
        1, 2, 3 -> "depart" to "straight"
        4, 5, 6 -> "arrive" to "straight"
        9 -> "turn" to "slight right"
        10 -> "turn" to "right"
        11 -> "turn" to "sharp right"
        12, 13 -> "turn" to "uturn"
        14 -> "turn" to "sharp left"
        15 -> "turn" to "left"
        16 -> "turn" to "slight left"
        18, 20 -> "off ramp" to "right"
        19, 21 -> "off ramp" to "left"
        25 -> "merge" to "straight"
        26, 27 -> "roundabout" to "right"
        else -> "continue" to "straight"
    }

    private fun synthesizeTurnsFromPolyline(coords: List<Pair<Double, Double>>, destName: String): List<RouteStep> {
        val steps = mutableListOf<RouteStep>()
        if (coords.size < 2) return steps
        steps += RouteStep(
            instructionEn = "Start along route",
            instructionFa = "حرکت در مسیر انتخابی",
            streetName = destName,
            maneuverType = "depart",
            maneuverModifier = "straight",
            distanceMeters = 0,
            durationSec = 0,
            lat = coords.first().first,
            lon = coords.first().second
        )
        var accDist = 0.0
        var prevBrg = NavigationMath.bearingDegrees(coords[0].first, coords[0].second, coords[1].first, coords[1].second)
        for (i in 1 until coords.lastIndex) {
            val segLen = NavigationMath.haversineMeters(coords[i - 1].first, coords[i - 1].second, coords[i].first, coords[i].second)
            accDist += segLen
            val nextBrg = NavigationMath.bearingDegrees(coords[i].first, coords[i].second, coords[i + 1].first, coords[i + 1].second)
            val delta = ((nextBrg - prevBrg + 540f) % 360f) - 180f
            if (kotlin.math.abs(delta) >= 38f && accDist >= 70.0) {
                val mod = when {
                    delta > 125f || delta < -125f -> "uturn"
                    delta >= 55f -> "right"
                    delta >= 35f -> "slight right"
                    delta <= -55f -> "left"
                    else -> "slight left"
                }
                steps += RouteStep(
                    instructionEn = NavigationMath.formatManeuverEn("turn", mod, ""),
                    instructionFa = NavigationMath.formatManeuverFa("turn", mod, ""),
                    streetName = destName,
                    maneuverType = "turn",
                    maneuverModifier = mod,
                    distanceMeters = accDist.roundToInt(),
                    durationSec = (accDist / 12.0).roundToInt(),
                    lat = coords[i].first,
                    lon = coords[i].second
                )
                accDist = 0.0
            }
            prevBrg = nextBrg
        }
        steps += RouteStep(
            instructionEn = "You have arrived",
            instructionFa = "به مقصد رسیدید",
            streetName = destName,
            maneuverType = "arrive",
            maneuverModifier = "straight",
            distanceMeters = accDist.roundToInt(),
            durationSec = (accDist / 12.0).roundToInt(),
            lat = coords.last().first,
            lon = coords.last().second
        )
        return steps
    }

    /** Pure JSON parser for OSRM multi-alternative route responses (unit-tested!). */
    fun parseOsrmRouteJson(rawJson: String, destName: String): RouteSummary? {
        val root = JSONObject(rawJson)
        if (root.optString("code") != "Ok") return null
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null

        val alts = mutableListOf<RouteAlternative>()
        for (rIdx in 0 until minOf(routes.length(), 3)) {
            val rObj = routes.getJSONObject(rIdx)
            val distKm = (rObj.optDouble("distance", 0.0) / 1000.0).toFloat()
            val etaMin = (rObj.optDouble("duration", 60.0) / 60.0).roundToInt().coerceAtLeast(1)
            val coords = parseGeoJsonCoords(rObj.getJSONObject("geometry").getJSONArray("coordinates"))
            val steps = parseOsrmSteps(rObj, destName)
            val legs = rObj.optJSONArray("legs")
            val legSummary = if (legs != null && legs.length() > 0) {
                legs.getJSONObject(0).optString("summary", "").trim()
            } else ""
            val label = when {
                rIdx == 0 && legSummary.isNotBlank() -> "سریع‌ترین · $legSummary"
                rIdx == 0 -> "مسیر سریع‌ترین"
                legSummary.isNotBlank() -> "مسیر ${rIdx + 1} · $legSummary"
                else -> "مسیر جایگزین ${rIdx + 1}"
            }
            if (coords.size >= 2) {
                alts += RouteAlternative(
                    index = rIdx,
                    summaryLabel = label,
                    distanceKm = distKm,
                    etaMinutes = etaMin,
                    coordinates = coords,
                    steps = steps
                )
            }
        }
        if (alts.isEmpty()) return null
        return buildSummaryForAlternative(destName, alts, 0)
    }

    fun buildSummaryForAlternative(
        destName: String,
        alternatives: List<RouteAlternative>,
        selectedIndex: Int
    ): RouteSummary {
        val idx = selectedIndex.coerceIn(0, alternatives.lastIndex)
        val chosen = alternatives[idx]
        val altCoords = alternatives.firstOrNull { it.index != chosen.index }?.coordinates.orEmpty()
        val steps = chosen.steps
        val nextIdx = if (steps.size > 1) 1 else 0
        val nextStep = steps.getOrNull(nextIdx)
        val thenStep = steps.getOrNull(nextIdx + 1)
        val firstPt = chosen.coordinates.firstOrNull() ?: (0.0 to 0.0)
        val initBrg = if (chosen.coordinates.size >= 2) {
            NavigationMath.bearingDegrees(
                chosen.coordinates[0].first, chosen.coordinates[0].second,
                chosen.coordinates[1].first, chosen.coordinates[1].second
            )
        } else 0f

        return RouteSummary(
            destinationName = destName,
            distanceKm = chosen.distanceKm,
            etaMinutes = chosen.etaMinutes,
            nextManeuver = nextStep?.instructionEn ?: "Follow highlighted road",
            nextManeuverFa = nextStep?.instructionFa ?: "مسیر آبی‌رنگ را دنبال کنید",
            nextManeuverType = nextStep?.maneuverType ?: "continue",
            nextManeuverModifier = nextStep?.maneuverModifier ?: "straight",
            thenManeuverFa = thenStep?.instructionFa.orEmpty(),
            thenManeuverType = thenStep?.maneuverType.orEmpty(),
            thenManeuverModifier = thenStep?.maneuverModifier.orEmpty(),
            nextStreet = nextStep?.streetName ?: destName,
            nextDistMeters = steps.firstOrNull()?.distanceMeters ?: (chosen.distanceKm * 1000f).roundToInt(),
            coordinates = chosen.coordinates,
            altCoordinates = altCoords,
            alternatives = alternatives,
            selectedAlternativeIndex = idx,
            steps = steps,
            currentStepIndex = nextIdx,
            remainingDistanceKm = chosen.distanceKm,
            remainingEtaMinutes = chosen.etaMinutes,
            snappedLat = firstPt.first,
            snappedLon = firstPt.second,
            snappedBearingDeg = initBrg,
            isRealRoadRoute = true
        )
    }

    private fun parseOsrmSteps(routeObj: JSONObject, destName: String): List<RouteStep> {
        val steps = mutableListOf<RouteStep>()
        val legs = routeObj.optJSONArray("legs") ?: return steps
        if (legs.length() == 0) return steps
        val stepsArr = legs.getJSONObject(0).optJSONArray("steps") ?: return steps
        for (i in 0 until stepsArr.length()) {
            val s = stepsArr.getJSONObject(i)
            val man = s.getJSONObject("maneuver")
            val type = man.optString("type", "continue")
            val mod = man.optString("modifier", "straight")
            val exit = man.optInt("exit", 0)
            val loc = man.getJSONArray("location")
            val sLon = loc.getDouble(0)
            val sLat = loc.getDouble(1)
            val street = s.optString("name", "").ifBlank { s.optString("ref", "") }
            steps += RouteStep(
                instructionEn = NavigationMath.formatManeuverEn(type, mod, street, exit),
                instructionFa = NavigationMath.formatManeuverFa(type, mod, street, exit),
                streetName = street.ifBlank { destName },
                maneuverType = type,
                maneuverModifier = mod,
                distanceMeters = s.optDouble("distance", 0.0).roundToInt(),
                durationSec = s.optDouble("duration", 0.0).roundToInt(),
                lat = sLat,
                lon = sLon
            )
        }
        return steps
    }

    private fun parseGeoJsonCoords(arr: JSONArray): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>(arr.length())
        for (i in 0 until arr.length()) {
            val pair = arr.getJSONArray(i)
            out += (pair.getDouble(1) to pair.getDouble(0)) // lat to lon
        }
        return out
    }

    private fun fetchPhoton(url: String, nearLat: Double, nearLon: Double, timeoutMs: Int): List<NavPlaceResult>? =
        runCatching {
            val raw = httpGet(url, timeoutMs)
            val feats = JSONObject(raw).getJSONArray("features")
            val out = mutableListOf<NavPlaceResult>()
            for (i in 0 until feats.length()) {
                val f = feats.getJSONObject(i)
                val c = f.getJSONObject("geometry").getJSONArray("coordinates")
                val props = f.getJSONObject("properties")
                val pLon = c.getDouble(0)
                val pLat = c.getDouble(1)
                val name = props.optString("name", "").ifBlank { props.optString("street", "") }
                if (name.isBlank()) continue
                val sub = listOf(
                    props.optString("street"),
                    props.optString("district"),
                    props.optString("city"),
                    props.optString("state")
                ).filter { it.isNotBlank() && it != name }.distinct().take(2).joinToString("، ")
                out += NavPlaceResult(
                    name = name,
                    subtitle = sub.ifBlank { props.optString("country", "") },
                    lat = pLat,
                    lon = pLon,
                    distanceKm = (NavigationMath.haversineMeters(nearLat, nearLon, pLat, pLon) / 1000.0).toFloat()
                )
            }
            out.sortedBy { it.distanceKm }
        }.getOrNull()

    private fun fetchNominatim(encodedQuery: String, nearLat: Double, nearLon: Double): List<NavPlaceResult>? =
        runCatching {
            val dLon = 0.65
            val dLat = 0.45
            val viewbox = "${nearLon - dLon},${nearLat + dLat},${nearLon + dLon},${nearLat - dLat}"
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=8&accept-language=fa,en&viewbox=$viewbox&q=$encodedQuery"
            val raw = httpGet(url, 5500)
            parseNominatimArray(raw, nearLat, nearLon)
        }.getOrNull()

    private fun parseNominatimArray(raw: String, nearLat: Double, nearLon: Double): List<NavPlaceResult> {
        val arr = JSONArray(raw)
        val out = mutableListOf<NavPlaceResult>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pLat = o.getDouble("lat")
            val pLon = o.getDouble("lon")
            val parts = o.optString("display_name", "").split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.isEmpty()) continue
            out += NavPlaceResult(
                name = parts.first(),
                subtitle = parts.drop(1).take(2).joinToString("، "),
                lat = pLat,
                lon = pLon,
                distanceKm = (NavigationMath.haversineMeters(nearLat, nearLon, pLat, pLon) / 1000.0).toFloat()
            )
        }
        return out
    }

    private fun httpGet(urlStr: String, timeoutMs: Int, extraHeaders: Map<String, String> = emptyMap()): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun httpPostJson(urlStr: String, jsonBody: String, timeoutMs: Int): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
        return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
    }
}
