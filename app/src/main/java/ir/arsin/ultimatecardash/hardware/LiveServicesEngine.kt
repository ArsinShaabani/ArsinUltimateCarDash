package ir.arsin.ultimatecardash.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import ir.arsin.ultimatecardash.core.CallLogEntry
import ir.arsin.ultimatecardash.core.ContactEntry
import ir.arsin.ultimatecardash.core.DailyForecast
import ir.arsin.ultimatecardash.core.HourlyForecast
import ir.arsin.ultimatecardash.core.RadarTarget
import ir.arsin.ultimatecardash.core.WeatherState
import ir.arsin.ultimatecardash.core.defaultContacts
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Real Live GPS Weather Client powered by Open-Meteo (free, zero API key, global + full Iran coverage).
 */
object LiveWeatherClient {
    fun fetchForLocation(lat: Double, lon: Double): WeatherState {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${"%.4f".format(Locale.US, lat)}&longitude=${"%.4f".format(Locale.US, lon)}" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m" +
            "&hourly=temperature_2m,weather_code,precipitation_probability&forecast_hours=12" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,uv_index_max&forecast_days=5&timezone=auto"

        val raw = httpGet(url, 6000)
        return parseOpenMeteoJson(raw, lat, lon)
    }

    /** Pure JSON parser for Open-Meteo forecast payload (unit-tested!). */
    fun parseOpenMeteoJson(rawJson: String, lat: Double, lon: Double): WeatherState {
        val root = JSONObject(rawJson)
        val cur = root.getJSONObject("current")
        val temp = cur.optDouble("temperature_2m", 22.0).toFloat()
        val feels = cur.optDouble("apparent_temperature", temp.toDouble()).toFloat()
        val hum = cur.optInt("relative_humidity_2m", 35)
        val code = cur.optInt("weather_code", 0)
        val pressure = cur.optDouble("surface_pressure", 1013.0).roundToInt()
        val wind = cur.optDouble("wind_speed_10m", 0.0).toFloat()
        val windDir = cur.optInt("wind_direction_10m", 0)

        val hourlyList = mutableListOf<HourlyForecast>()
        root.optJSONObject("hourly")?.let { hObj ->
            val times = hObj.optJSONArray("time")
            val temps = hObj.optJSONArray("temperature_2m")
            val codes = hObj.optJSONArray("weather_code")
            val probs = hObj.optJSONArray("precipitation_probability")
            if (times != null && temps != null && codes != null) {
                val n = minOf(times.length(), 10)
                for (i in 0 until n) {
                    val tStr = times.optString(i, "")
                    val hh = tStr.substringAfter('T', tStr).take(5)
                    hourlyList += HourlyForecast(
                        hourLabel = hh,
                        tempC = temps.optDouble(i, temp.toDouble()).roundToInt(),
                        weatherCode = codes.optInt(i, code),
                        precipProbPct = probs?.optInt(i, 0) ?: 0
                    )
                }
            }
        }

        val dailyList = mutableListOf<DailyForecast>()
        var uvToday = 0f
        root.optJSONObject("daily")?.let { dObj ->
            val times = dObj.optJSONArray("time")
            val maxs = dObj.optJSONArray("temperature_2m_max")
            val mins = dObj.optJSONArray("temperature_2m_min")
            val codes = dObj.optJSONArray("weather_code")
            val uvs = dObj.optJSONArray("uv_index_max")
            if (uvs != null && uvs.length() > 0) uvToday = uvs.optDouble(0, 0.0).toFloat()
            if (times != null && maxs != null && mins != null && codes != null) {
                val n = minOf(times.length(), 5)
                for (i in 0 until n) {
                    val dateStr = times.optString(i, "")
                    dailyList += DailyForecast(
                        dayLabel = if (i == 0) "امروز" else dateStr.takeLast(5),
                        minC = mins.optDouble(i, 12.0).roundToInt(),
                        maxC = maxs.optDouble(i, 24.0).roundToInt(),
                        weatherCode = codes.optInt(i, code)
                    )
                }
            }
        }

        val (en, fa) = describeWmoCode(code)
        val updated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return WeatherState(
            loaded = true,
            loading = false,
            locationLabel = "${"%.2f".format(Locale.US, lat)}°, ${"%.2f".format(Locale.US, lon)}°",
            tempC = temp,
            feelsLikeC = feels,
            humidityPct = hum,
            windKmh = wind,
            windDirDeg = windDir,
            pressureHpa = pressure,
            uvIndex = uvToday,
            weatherCode = code,
            conditionEn = en,
            conditionFa = fa,
            hourly = hourlyList,
            daily = dailyList,
            lastUpdatedLabel = updated,
            error = ""
        )
    }

    fun describeWmoCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear Sky" to "آسمان صاف"
        1, 2 -> "Partly Cloudy" to "کمی تا قسمتی ابری"
        3 -> "Overcast" to "کاملاً ابری"
        45, 48 -> "Fog / Mist" to "مه‌آلود"
        51, 53, 55 -> "Light Drizzle" to "نم‌نم باران"
        61, 63, 65 -> "Rain" to "بارش باران"
        71, 73, 75, 77 -> "Snowfall" to "بارش برف"
        80, 81, 82 -> "Rain Showers" to "رگبار باران"
        95, 96, 99 -> "Thunderstorm" to "رعد و برق و طوفان"
        else -> "Variable Sky" to "متغیر"
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "ArsinUltimateCarDash/3.0")
        }
        return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
    }
}

/**
 * Real Live ADS-B Aircraft Radar Client powered by OpenSky Network (centered on user's live GPS).
 * Displays genuine aircraft overhead right now — never fabricates dummy planes.
 */
object LiveAircraftClient {
    fun fetchOverheadAircraft(lat: Double, lon: Double, radiusDeg: Double = 1.2): List<RadarTarget> {
        val url = "https://opensky-network.org/api/states/all" +
            "?lamin=${"%.3f".format(Locale.US, lat - radiusDeg)}" +
            "&lomin=${"%.3f".format(Locale.US, lon - radiusDeg)}" +
            "&lamax=${"%.3f".format(Locale.US, lat + radiusDeg)}" +
            "&lomax=${"%.3f".format(Locale.US, lon + radiusDeg)}"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 7000
            setRequestProperty("User-Agent", "ArsinUltimateCarDash/3.0")
        }
        val raw = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        val root = JSONObject(raw)
        val states = root.optJSONArray("states") ?: return emptyList()
        val out = mutableListOf<RadarTarget>()
        for (i in 0 until minOf(states.length(), 24)) {
            val row = states.optJSONArray(i) ?: continue
            val icao = row.optString(0, "").uppercase()
            val callsign = row.optString(1, "").trim().ifBlank { icao }
            val country = row.optString(2, "Live ADS-B")
            if (row.isNull(5) || row.isNull(6)) continue
            val pLon = row.optDouble(5)
            val pLat = row.optDouble(6)
            val altM = if (!row.isNull(7)) row.optDouble(7, 0.0) else row.optDouble(13, 0.0)
            val velMs = if (!row.isNull(9)) row.optDouble(9, 0.0) else 0.0
            val distNm = (NavigationMath.haversineMeters(lat, lon, pLat, pLon) / 1852.0).toFloat()
            val brg = NavigationMath.bearingDegrees(lat, lon, pLat, pLon)
            out += RadarTarget(
                id = icao,
                callsign = callsign,
                subtitle = "$country · ICAO $icao",
                altitudeFt = (altM * 3.28084).roundToInt(),
                speedKts = (velMs * 1.94384).roundToInt(),
                distanceNm = ((distNm * 10f).roundToInt() / 10f),
                bearingDeg = brg
            )
        }
        return out.sortedBy { it.distanceNm }
    }
}

/**
 * Loads real contacts & starred favorites from the user's Android phone / head unit ContactsContract,
 * merged with essential Iranian roadside assistance & emergency numbers.
 */
object DeviceContactsLoader {
    fun loadContacts(context: Context): Pair<List<ContactEntry>, Boolean> {
        val defaults = defaultContacts()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return defaults to false

        val loaded = mutableListOf<ContactEntry>()
        val seenNumbers = mutableSetOf<String>()
        runCatching {
            val cols = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.STARRED
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                cols,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val iName = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val iNum = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val iStar = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                while (cursor.moveToNext() && loaded.size < 250) {
                    val name = cursor.getString(iName)?.trim().orEmpty()
                    val num = cursor.getString(iNum)?.replace(Regex("[\\s-]"), "").orEmpty()
                    val fav = cursor.getInt(iStar) == 1
                    if (name.isNotBlank() && num.length >= 3 && seenNumbers.add(num)) {
                        loaded += ContactEntry(name, num, fav)
                    }
                }
            }
        }
        if (loaded.isEmpty()) return defaults to false
        return (loaded + defaults) to true
    }

    /** Loads real Android recent Call Log (incoming, outgoing, missed) when READ_CALL_LOG is granted. */
    fun loadRecentCallLog(context: Context): Pair<List<CallLogEntry>, Boolean> {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList<CallLogEntry>() to false

        val out = mutableListOf<CallLogEntry>()
        val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        runCatching {
            val cols = arrayOf(
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                cols,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { c ->
                val iName = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val iNum = c.getColumnIndex(CallLog.Calls.NUMBER)
                val iType = c.getColumnIndex(CallLog.Calls.TYPE)
                val iDate = c.getColumnIndex(CallLog.Calls.DATE)
                val iDur = c.getColumnIndex(CallLog.Calls.DURATION)
                while (c.moveToNext() && out.size < 40) {
                    val num = c.getString(iNum)?.trim().orEmpty()
                    if (num.isBlank()) continue
                    val name = c.getString(iName)?.trim()?.takeIf { it.isNotBlank() } ?: num
                    val type = c.getInt(iType)
                    val dateMs = c.getLong(iDate)
                    val dur = c.getInt(iDur)
                    out += CallLogEntry(
                        name = name,
                        number = num,
                        type = type,
                        timeLabel = fmt.format(Date(dateMs)),
                        durationSec = dur
                    )
                }
            }
        }
        return out to true
    }
}

/**
 * Real Hardware BLE TPMS Advertisement Decoder (supports standard 0x00AC / Jansite / Tomtop BLE TPMS sensors).
 * Never fakes bindings — decodes genuine pressure/temp/battery broadcasts when sensors are nearby.
 */
class BleTpmsScanner(
    private val context: Context,
    private val onSensorPacket: (wheelIndex: Int, psi: Float, tempC: Int, batteryPct: Int, mac: String) -> Unit,
    private val onScanStatus: (scanning: Boolean, message: String) -> Unit
) {
    private var scanCallback: ScanCallback? = null

    @SuppressLint("MissingPermission")
    fun startScan(timeoutMs: Long = 10_000L, onTimeoutLaunch: (suspend () -> Unit) -> Unit) {
        val btMgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btMgr?.adapter
        val scanner = adapter?.bluetoothLeScanner
        if (adapter == null || !adapter.isEnabled || scanner == null) {
            onScanStatus(false, "بلوتوث خاموش است — ابتدا بلوتوث را روشن کنید یا فشار باد را دستی ثبت کنید")
            return
        }
        stopScan()
        var foundCount = 0
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val devName = result.device?.name.orEmpty()
                val rec = result.scanRecord ?: return
                val mfg = rec.manufacturerSpecificData
                val isTpmsName = devName.contains("TPMS", ignoreCase = true)
                // Standard aftermarket BLE TPMS (0x00AC / 0x0100) puts 16-byte sensor payload in manufacturer data
                val payload = mfg?.get(0x00AC) ?: mfg?.get(0x0100) ?: if (isTpmsName && mfg != null && mfg.size() > 0) mfg.valueAt(0) else null
                if (payload != null && payload.size >= 14) {
                    val wheelIdx = (payload[0].toInt() and 0x03).coerceIn(0, 3)
                    val kpaRaw = ((payload[8].toInt() and 0xFF) or ((payload[9].toInt() and 0xFF) shl 8) or ((payload[10].toInt() and 0xFF) shl 16) or ((payload[11].toInt() and 0xFF) shl 24))
                    val psi = (kpaRaw / 1000.0 * 0.1450377).toFloat()
                    val tempC = (payload[12].toInt()).coerceIn(-20, 95)
                    val bat = (payload[13].toInt() and 0xFF).coerceIn(0, 100)
                    if (psi in 5f..95f) {
                        foundCount++
                        onSensorPacket(wheelIdx, psi, tempC, bat, result.device?.address ?: "BLE")
                    }
                }
            }
        }
        scanCallback = cb
        onScanStatus(true, "در حال جستجوی سنسورهای واقعی BLE TPMS روی بلوتوث...")
        runCatching {
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
            scanner.startScan(null, settings, cb)
        }.onFailure {
            onScanStatus(false, "عدم دسترسی به اسکن BLE (مجوز بلوتوث/مکان را بررسی کنید)")
            return
        }
        onTimeoutLaunch {
            kotlinx.coroutines.delay(timeoutMs)
            stopScan()
            val msg = if (foundCount > 0) {
                "$foundCount بسته سنسور واقعی BLE TPMS دریافت شد ✓"
            } else {
                "سنسور BLE TPMS در محدوده یافت نشد — روی هر چرخ بزنید تا فشار باد واقعی را دستی ثبت کنید"
            }
            onScanStatus(false, msg)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val cb = scanCallback ?: return
        scanCallback = null
        val btMgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching { btMgr?.adapter?.bluetoothLeScanner?.stopScan(cb) }
    }
}
