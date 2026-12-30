package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import ir.arsin.ultimatecardash.core.BtObdDeviceItem
import ir.arsin.ultimatecardash.core.BtObdTransportType
import ir.arsin.ultimatecardash.core.DiagReadinessState
import ir.arsin.ultimatecardash.core.DtcFaultCode
import ir.arsin.ultimatecardash.core.FreezeFrameSnapshot
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.VehicleObdState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Pure-Kotlin SAE J1979 OBD-II + Peugeot 206 (TU3/TU5 EcoMux/BSI) Codec:
 * - Modes 01 (12+ live PIDs + MIL/Readiness + Supported PIDs bitmap)
 * - Mode 02 (Freeze Frame snapshot)
 * - Modes 03 / 07 / 0A (Confirmed, Pending & Permanent DTCs with 55+ bilingual EN/FA descriptions)
 * - Mode 04 (Clear DTCs & Reset Fuel Trims)
 * - Mode 09 (VIN ASCII decoder)
 * - Speed-Density Fuel Consumption (TU3 1.36L / TU5 1.587L / Custom)
 * - TrailCurrent SLCAN Frame Encoder
 */
object CanObdCodec {

    /** Bilingual EN + FA Peugeot 206 / PSA / IKCO / SAE J2012 DTC Dictionary */
    val DTC_DICTIONARY: Map<String, Pair<String, String>> = mapOf(
        "P0100" to ("MAF / Air Flow Circuit Malfunction" to "خطای مدار سنسور جریان هوا"),
        "P0105" to ("MAP / Barometric Pressure Circuit" to "خطای مدار سنسور فشار منیفولد (مپ)"),
        "P0106" to ("MAP Sensor Range / Performance" to "عملکرد نامناسب سنسور مپ یا نشتی خلاء منیفولد"),
        "P0107" to ("MAP Sensor Low Input" to "ولتاژ پایین سنسور فشار منیفولد (مپ)"),
        "P0108" to ("MAP Sensor High Input" to "ولتاژ بالای سنسور فشار منیفولد (مپ)"),
        "P0110" to ("Intake Air Temp (IAT) Sensor Circuit" to "خطای سنسور دمای هوای ورودی"),
        "P0115" to ("Engine Coolant Temp (ECT) Circuit" to "خطای فشنگی آب / سنسور دمای آب موتور"),
        "P0117" to ("Coolant Temp Sensor Low Input" to "اتصال کوتاه یا دمای غیرعادی فشنگی آب"),
        "P0118" to ("Coolant Temp Sensor High Input" to "قطعی سیم یا خرابی فشنگی آب موتور"),
        "P0120" to ("Throttle Position Sensor (TPS) Circuit" to "خطای پتانسیومتر دریچه گاز (TPS)"),
        "P0121" to ("Throttle Position Sensor Range/Perf" to "عدم تطابق سیگنال دریچه گاز"),
        "P0122" to ("Throttle Position Sensor Low Input" to "ولتاژ پایین سنسور دریچه گاز"),
        "P0123" to ("Throttle Position Sensor High Input" to "ولتاژ بالای سنسور دریچه گاز"),
        "P0130" to ("O2 Sensor Circuit (Bank 1 Sensor 1)" to "خطای سنسور اکسیژن بالا (اول)"),
        "P0131" to ("O2 Sensor Low Voltage (B1S1)" to "ولتاژ پایین سنسور اکسیژن بالا (مخلوط رقیق)"),
        "P0132" to ("O2 Sensor High Voltage (B1S1)" to "ولتاژ بالای سنسور اکسیژن بالا (مخلوط غنی)"),
        "P0134" to ("O2 Sensor No Activity Detected (B1S1)" to "عدم پاسخگویی سنسور اکسیژن بالا"),
        "P0135" to ("O2 Sensor Heater Circuit (B1S1)" to "خطای المنت گرمکن سنسور اکسیژن بالا"),
        "P0136" to ("O2 Sensor Circuit (Bank 1 Sensor 2)" to "خطای سنسور اکسیژن پایین (بعد کاتالیزور)"),
        "P0141" to ("O2 Sensor Heater Circuit (B1S2)" to "خطای گرمکن سنسور اکسیژن پایین"),
        "P0170" to ("Fuel Trim Malfunction (Bank 1)" to "خطای تنظیم پاشش سوخت"),
        "P0171" to ("System Too Lean (Bank 1)" to "مخلوط سوخت رقیق (افت فشار پمپ بنزین یا نشتی هوا)"),
        "P0172" to ("System Too Rich (Bank 1)" to "مخلوط سوخت غنی (نشتی انژکتور یا خرابی سنسور اکسیژن)"),
        "P0201" to ("Injector Circuit Malfunction - Cyl 1" to "خطای مدار سوزن انژکتور سیلندر ۱"),
        "P0202" to ("Injector Circuit Malfunction - Cyl 2" to "خطای مدار سوزن انژکتور سیلندر ۲"),
        "P0203" to ("Injector Circuit Malfunction - Cyl 3" to "خطای مدار سوزن انژکتور سیلندر ۳"),
        "P0204" to ("Injector Circuit Malfunction - Cyl 4" to "خطای مدار سوزن انژکتور سیلندر ۴"),
        "P0220" to ("Throttle / Pedal Position Sensor B" to "خطای سنسور دوم پدال یا دریچه گاز برقی"),
        "P0300" to ("Random / Multiple Cylinder Misfire" to "احتراق ناقص تصادفی (شمع، کویل یا بنزین)"),
        "P0301" to ("Cylinder 1 Misfire Detected" to "احتراق ناقص (میس‌فایر) سیلندر ۱"),
        "P0302" to ("Cylinder 2 Misfire Detected" to "احتراق ناقص (میس‌فایر) سیلندر ۲"),
        "P0303" to ("Cylinder 3 Misfire Detected" to "احتراق ناقص (میس‌فایر) سیلندر ۳"),
        "P0304" to ("Cylinder 4 Misfire Detected" to "احتراق ناقص (میس‌فایر) سیلندر ۴"),
        "P0325" to ("Knock Sensor 1 Circuit Malfunction" to "خطای سنسور ناک (ضربه موتور)"),
        "P0335" to ("Crankshaft Position Sensor A Circuit" to "خطای سنسور دور موتور (میل‌لنگ)"),
        "P0340" to ("Camshaft Position Sensor A Circuit" to "خطای سنسور موقعیت میل‌سوپاپ"),
        "P0351" to ("Ignition Coil A Primary/Secondary" to "خطای کویل جرقه ۱ و ۴"),
        "P0352" to ("Ignition Coil B Primary/Secondary" to "خطای کویل جرقه ۲ و ۳"),
        "P0420" to ("Catalyst System Efficiency Below Threshold" to "افت راندمان کاتالیزور اگزوز"),
        "P0443" to ("Evap Purge Control Valve Circuit" to "خطای شیر برقی کنیستر بخار بنزین"),
        "P0480" to ("Cooling Fan 1 Control Circuit" to "خطای مدار رله دور کند فن رادیاتور"),
        "P0481" to ("Cooling Fan 2 Control Circuit" to "خطای مدار رله دور تند فن رادیاتور"),
        "P0500" to ("Vehicle Speed Sensor (VSS) Malfunction" to "خطای سنسور سرعت خودرو (کیلومتر)"),
        "P0505" to ("Idle Control System (Stepper) Malfunction" to "خطای استپر موتور / کنترل دور آرام"),
        "P0560" to ("System Voltage Malfunction" to "نوسان غیرعادی ولتاژ سیستم برق"),
        "P0562" to ("System Voltage Low" to "ولتاژ پایین باتری یا ضعف دینام"),
        "P0563" to ("System Voltage High" to "ولتاژ بیش از حد دینام (آفتامات)"),
        "P0571" to ("Brake Switch A Circuit Malfunction" to "خطای فشنگی پدال ترمز"),
        "P0606" to ("ECU Processor Fault" to "خطای پردازنده داخلی ایسیو (ECU)"),
        "P0704" to ("Clutch Switch Input Circuit" to "خطای فشنگی پدال کلاچ"),
        "P1336" to ("PSA Crank/Misfire Adaptation Fault" to "خطای احتراق ناقص / آداپتیشن دور موتور پژو"),
        "P1631" to ("PSA Internal ECU / Immobilizer Fault" to "خطای ایموبلایزر یا داخلی ایسیو پژو"),
        "U0001" to ("High Speed CAN Communication Bus" to "اختلال در شبکه پرسرعت CAN خودرو"),
        "U0100" to ("Lost Comm With Engine ECU" to "قطع ارتباط شبکه با ایسیو موتور"),
        "U0121" to ("Lost Comm With ABS Module" to "قطع ارتباط شبکه با یونیت ترمز ABS"),
        "U0140" to ("Lost Comm With Body Control Module (BCM)" to "قطع ارتباط با نود مرکزی بدنه (BCM/CBM)"),
        "U0155" to ("Lost Comm With Instrument Cluster (ICN)" to "قطع ارتباط شبکه با پشت‌آمپر (ICN)")
    )

    fun parseElmRpm(response: String): Int? {
        val b = extractPidBytes(response, "41", "0C") ?: return null
        return if (b.size >= 2) ((b[0] * 256) + b[1]) / 4 else null
    }

    fun parseElmSpeedKmh(response: String): Int? =
        extractPidBytes(response, "41", "0D")?.firstOrNull()

    fun parseElmCoolantC(response: String): Int? =
        extractPidBytes(response, "41", "05")?.firstOrNull()?.minus(40)

    fun parseElmEngineLoadPct(response: String): Int? =
        extractPidBytes(response, "41", "04")?.firstOrNull()?.let { (it * 100) / 255 }

    fun parseElmStftPct(response: String): Float? =
        extractPidBytes(response, "41", "06")?.firstOrNull()?.let { ((it - 128) * 100f) / 128f }

    fun parseElmLtftPct(response: String): Float? =
        extractPidBytes(response, "41", "07")?.firstOrNull()?.let { ((it - 128) * 100f) / 128f }

    fun parseElmMapKpa(response: String): Int? =
        extractPidBytes(response, "41", "0B")?.firstOrNull()

    fun parseElmTimingAdvanceDeg(response: String): Float? =
        extractPidBytes(response, "41", "0E")?.firstOrNull()?.let { (it / 2f) - 64f }

    fun parseElmIatC(response: String): Int? =
        extractPidBytes(response, "41", "0F")?.firstOrNull()?.minus(40)

    fun parseElmThrottlePct(response: String): Int? =
        extractPidBytes(response, "41", "11")?.firstOrNull()?.let { (it * 100) / 255 }

    fun parseElmO2Volts(response: String): Float? =
        extractPidBytes(response, "41", "14")?.firstOrNull()?.let { it / 200f }

    fun parseElmFuelPct(response: String): Int? =
        extractPidBytes(response, "41", "2F")?.firstOrNull()?.let { (it * 100) / 255 }

    fun parseElmControlModuleVolts(response: String): Float? {
        val b = extractPidBytes(response, "41", "42") ?: return null
        return if (b.size >= 2) ((b[0] * 256) + b[1]) / 1000f else null
    }

    fun parseElmVoltage(response: String): Float? {
        val m = Regex("(\\d{1,2}\\.\\d)\\s*V?", RegexOption.IGNORE_CASE).find(response) ?: return null
        return m.groupValues[1].toFloatOrNull()
    }

    /** Mode 01 PID 01: MIL Check Engine Lamp + DTC Count + Readiness Monitors */
    fun parseReadiness(response: String): DiagReadinessState? {
        val b = extractPidBytes(response, "41", "01") ?: return null
        if (b.size < 4) return null
        val a = b[0]
        val bb = b[1]
        val d = b[3]
        return DiagReadinessState(
            milOn = (a and 0x80) != 0,
            dtcCountFromMil = a and 0x7F,
            misfireReady = (bb and 0x10) == 0,
            fuelSystemReady = (bb and 0x20) == 0,
            catalystReady = (d and 0x01) == 0,
            o2SensorReady = (d and 0x20) == 0
        )
    }

    /** Counts bits set in a 4-byte Mode 01 supported PIDs bitmap (0100 / 0120 / 0140) */
    fun countSupportedPids(response: String, pidHex: String): Int {
        val b = extractPidBytes(response, "41", pidHex) ?: return 0
        if (b.size < 4) return 0
        return b.take(4).sumOf { Integer.bitCount(it and 0xFF) }
    }

    /** Mode 09 PID 02: Decodes ASCII Vehicle Identification Number (VIN) */
    fun parseVin(response: String): String? {
        val tokens = tokenizeHex(response)
        val idx = tokens.indexOf("49")
        if (idx < 0 || idx + 2 >= tokens.size) return null
        val bytes = tokens.drop(idx + 3).mapNotNull { it.toIntOrNull(16) }
            .filter { it in 0x30..0x39 || it in 0x41..0x5A }
        if (bytes.size < 10) return null
        return bytes.take(17).map { it.toChar() }.joinToString("")
    }

    /**
     * Parses SAE J1979 DTC responses for ANY bank:
     * - Mode 03 -> response header "43" (Confirmed)
     * - Mode 07 -> response header "47" (Pending)
     * - Mode 0A -> response header "4A" (Permanent)
     */
    fun parseElmDtcCodes(response: String, modeHeader: String = "43", category: String = "Confirmed"): List<DtcFaultCode> {
        val tokens = tokenizeHex(response)
        val start = tokens.indexOf(modeHeader.uppercase())
        if (start < 0) return emptyList()
        var payload = tokens.drop(start + 1)
        // On ISO-TP CAN (11-bit), the first byte after 43/47/4A is sometimes the DTC count
        if (payload.size % 2 == 1 && payload.isNotEmpty()) {
            payload = payload.drop(1)
        }
        val out = mutableListOf<DtcFaultCode>()
        var i = 0
        while (i + 1 < payload.size) {
            val b1 = payload[i].toIntOrNull(16) ?: break
            val b2 = payload[i + 1].toIntOrNull(16) ?: break
            i += 2
            if (b1 == 0 && b2 == 0) continue
            val prefix = when ((b1 shr 6) and 0x03) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val d1 = (b1 shr 4) and 0x03
            val d2 = b1 and 0x0F
            val d3 = (b2 shr 4) and 0x0F
            val d4 = b2 and 0x0F
            val code = "%c%X%X%X%X".format(prefix, d1, d2, d3, d4)
            val entry = DTC_DICTIONARY[code]
            val descEn = entry?.first ?: "ECU Fault Code ($code)"
            val descFa = entry?.second ?: "کد خطای ثبت‌شده در ایسیو ($code)"
            val severity = if (code.startsWith("P03") || code == "P0115" || code == "P0562" || code.startsWith("U01")) "CRITICAL" else "WARN"
            if (out.none { it.code == code }) {
                out.add(DtcFaultCode(code, descEn, descFa, severity, category))
            }
        }
        return out
    }

    fun estimateInstantFuelLh(
        rpm: Int,
        mapKpa: Int,
        iatC: Int,
        displacementLiters: Float,
        volumetricEfficiency: Float = 0.82f
    ): Float {
        if (rpm <= 200 || mapKpa <= 5) return 0f
        val iatKelvin = (iatC + 273.15f).coerceAtLeast(220f)
        val imap = (rpm * mapKpa) / (iatKelvin * 2f)
        val mafGramsPerSec = (imap / 60f) * volumetricEfficiency * displacementLiters * (28.97f / 8.314f)
        return ((mafGramsPerSec * 3600f) / (14.7f * 735f)).coerceIn(0f, 45f)
    }

    fun estimateFuelLPer100Km(fuelLh: Float, speedKmh: Int): Float =
        if (speedKmh >= 5) ((fuelLh / speedKmh) * 100f).coerceIn(0f, 35f) else 0f

    fun extractPidBytes(raw: String, modeHex: String, pidHex: String): List<Int>? {
        val tokens = tokenizeHex(raw)
        for (i in 0 until tokens.size - 1) {
            if (tokens[i] == modeHex && tokens[i + 1] == pidHex) {
                return tokens.drop(i + 2).mapNotNull { it.toIntOrNull(16) }
            }
        }
        return null
    }

    private fun tokenizeHex(raw: String): List<String> =
        raw.uppercase()
            .replace("\r", " ").replace("\n", " ").replace(">", " ")
            .split(Regex("\\s+"))
            .filter { it.length == 2 && it.all { c -> c in '0'..'9' || c in 'A'..'F' } }

    fun encodeTrailCurrentAmbientSlcan(on: Boolean, hueDeg: Float, sat: Float, brightnessPct: Int): String {
        val en = if (on) 1 else 0
        val hue = hueDeg.toInt().coerceIn(0, 359)
        val hueLo = hue and 0xFF
        val hueHi = (hue shr 8) and 0xFF
        val s = (sat * 255f).toInt().coerceIn(0, 255)
        val b = (brightnessPct * 255 / 100).coerceIn(0, 255)
        return String.format("t6F05%02X%02X%02X%02X%02X\r", en, hueLo, hueHi, s, b)
    }

    fun encodeTrailCurrentLightSlcan(channelId: Int, on: Boolean, brightnessPct: Int): String {
        val ch = channelId.coerceIn(0, 15)
        val en = if (on) 1 else 0
        val pwm = (brightnessPct * 255 / 100).coerceIn(0, 255)
        return String.format("t3103%02X%02X%02X\r", ch, en, pwm)
    }
}

/** Unified serial-over-Bluetooth interface supporting BOTH BLE GATT (YMOBD B02-V) and Classic SPP */
private interface ObdTransport {
    val isConnected: Boolean
    fun sendCommand(cmd: String, timeoutMs: Long): String
    fun close()
}

private class ClassicSppTransport(private val socket: BluetoothSocket) : ObdTransport {
    private val writer = OutputStreamWriter(socket.outputStream)
    private val reader = BufferedReader(InputStreamReader(socket.inputStream))

    override val isConnected: Boolean get() = socket.isConnected

    @Synchronized
    override fun sendCommand(cmd: String, timeoutMs: Long): String {
        writer.write("$cmd\r")
        writer.flush()
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (reader.ready()) {
                val ch = reader.read()
                if (ch == -1) break
                if (ch.toChar() == '>') break
                sb.append(ch.toChar())
            } else {
                Thread.sleep(12)
            }
        }
        return sb.toString()
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

/**
 * Native Android BLE GATT UART transport tailored for YMOBD B02-V (BLE 5.1 / BK3432 / TLSR8253),
 * Vgate iCar Pro BLE, V-LINK BLE, and all FFF0 / FFE0 / 18F0 / Nordic UART ELM327 adapters.
 */
@SuppressLint("MissingPermission")
private class BleGattObdTransport(
    private val context: Context,
    private val device: BluetoothDevice
) : ObdTransport {
    companion object {
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private val KNOWN_SERVICE_PREFIXES = listOf("0000fff0", "0000ffe0", "000018f0", "6e400001", "e7810a71", "4880c12c")
    }

    private var gatt: BluetoothGatt? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private var notifyChar: BluetoothGattCharacteristic? = null
    @Volatile private var connectedFlag = false
    private val readyLatch = CountDownLatch(1)
    private val respLock = Object()
    private val rxBuf = StringBuilder()
    @Volatile private var promptSeen = false

    override val isConnected: Boolean get() = connectedFlag && writeChar != null

    fun connectBlocking(timeoutMs: Long = 9000L): Boolean {
        val cb = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    connectedFlag = true
                    runCatching { g.requestMtu(128) }
                    g.discoverServices()
                } else {
                    connectedFlag = false
                    readyLatch.countDown()
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    readyLatch.countDown()
                    return
                }
                locateUartCharacteristics(g)
                val n = notifyChar
                if (n != null && writeChar != null) {
                    g.setCharacteristicNotification(n, true)
                    val desc = n.getDescriptor(CCCD_UUID)
                    if (desc != null) {
                        @Suppress("DEPRECATION")
                        desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        g.writeDescriptor(desc)
                    } else {
                        readyLatch.countDown()
                    }
                } else {
                    readyLatch.countDown()
                }
            }

            override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                readyLatch.countDown()
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                val bytes = characteristic.value ?: return
                onBytesReceived(bytes)
            }

            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
                onBytesReceived(value)
            }
        }

        gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, cb, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, cb)
        }
        readyLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
        return isConnected
    }

    private fun locateUartCharacteristics(g: BluetoothGatt) {
        val services = g.services.orEmpty()
        // 1. Prefer well-known ELM327 BLE UART services (FFF0, FFE0, 18F0, Nordic UART)
        val sorted = services.sortedByDescending { svc ->
            val u = svc.uuid.toString().lowercase()
            if (KNOWN_SERVICE_PREFIXES.any { u.startsWith(it) }) 1 else 0
        }
        for (svc in sorted) {
            val u = svc.uuid.toString().lowercase()
            if (u.startsWith("00001800") || u.startsWith("00001801") || u.startsWith("0000180a")) continue
            var w: BluetoothGattCharacteristic? = null
            var n: BluetoothGattCharacteristic? = null
            for (ch in svc.characteristics) {
                val props = ch.properties
                val canNotify = (props and (BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0
                val canWrite = (props and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                if (canNotify && n == null) n = ch
                if (canWrite && w == null) w = ch
            }
            if (w != null && n != null) {
                writeChar = w
                notifyChar = n
                return
            }
        }
    }

    private fun onBytesReceived(bytes: ByteArray) {
        val text = String(bytes, StandardCharsets.UTF_8)
        synchronized(respLock) {
            rxBuf.append(text)
            if (text.contains('>')) {
                promptSeen = true
                respLock.notifyAll()
            }
        }
    }

    @Synchronized
    override fun sendCommand(cmd: String, timeoutMs: Long): String {
        val g = gatt ?: return ""
        val w = writeChar ?: return ""
        synchronized(respLock) {
            rxBuf.setLength(0)
            promptSeen = false
        }
        val payload = "$cmd\r".toByteArray(StandardCharsets.UTF_8)
        val writeType = if ((w.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        // Chunk into 20-byte packets for universal BLE 4.0/5.1 ELM327 compatibility
        var offset = 0
        while (offset < payload.size) {
            val end = minOf(offset + 20, payload.size)
            val chunk = payload.copyOfRange(offset, end)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(w, chunk, writeType)
            } else {
                @Suppress("DEPRECATION")
                w.writeType = writeType
                @Suppress("DEPRECATION")
                w.value = chunk
                @Suppress("DEPRECATION")
                g.writeCharacteristic(w)
            }
            offset = end
            if (offset < payload.size) Thread.sleep(18)
        }

        val deadline = System.currentTimeMillis() + timeoutMs
        synchronized(respLock) {
            while (!promptSeen && System.currentTimeMillis() < deadline) {
                val remain = (deadline - System.currentTimeMillis()).coerceAtLeast(10)
                respLock.wait(minOf(remain, 120))
            }
            return rxBuf.toString().substringBefore('>')
        }
    }

    override fun close() {
        connectedFlag = false
        runCatching { gatt?.disconnect(); gatt?.close() }
        gatt = null
        writeChar = null
        notifyChar = null
    }
}

class CanObdEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStateUpdate: (VehicleObdState) -> Unit,
    private val onTerminalLine: (String) -> Unit = {},
    private val onRawCanLine: (String) -> Unit = {}
) {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private val OBD_NAME_HINTS = listOf("YMOBD", "B02", "YMIOT", "OBD", "ELM", "VLINK", "VGATE", "V-LINK", "CAR", "CAN")
    }

    private var current = VehicleObdState()
    private var pollJob: Job? = null
    private var bleScanJob: Job? = null
    private var transport: ObdTransport? = null
    @Volatile private var terminalBusy = false
    @Volatile private var fastPollMode = false
    @Volatile private var customDisplacementL: Float = 1.587f
    @Volatile private var volumetricEfficiency: Float = 0.82f
    @Volatile private var speedCorrectionPct: Int = 0

    fun setFastPollMode(enabled: Boolean) {
        fastPollMode = enabled
    }

    fun setCalibration(displacementL: Float, vePct: Int, speedCorrPct: Int) {
        customDisplacementL = displacementL.coerceIn(0.8f, 6.5f)
        volumetricEfficiency = (vePct.coerceIn(60, 100) / 100f)
        speedCorrectionPct = speedCorrPct.coerceIn(-15, 15)
    }

    private fun isLikelyObdName(name: String): Boolean =
        OBD_NAME_HINTS.any { name.contains(it, ignoreCase = true) }

    @SuppressLint("MissingPermission")
    fun listPairedClassicDevices(): List<BtObdDeviceItem> {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = bm?.adapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices.map {
                val n = it.name ?: "Bluetooth Device"
                BtObdDeviceItem(
                    name = n,
                    address = it.address,
                    transport = BtObdTransportType.CLASSIC_SPP,
                    isRecommendedObd = isLikelyObdName(n)
                )
            }.sortedByDescending { it.isRecommendedObd }
        }.getOrDefault(emptyList())
    }

    /**
     * Scans nearby BLE OBD-II adapters (such as YMOBD B02-V!) AND merges paired Classic SPP adapters
     * into one clean list sorted with OBD adapters on top.
     */
    @SuppressLint("MissingPermission")
    fun scanBluetoothObdDevices(
        onDevicesUpdated: (List<BtObdDeviceItem>) -> Unit,
        onScanFinished: () -> Unit
    ) {
        bleScanJob?.cancel()
        val found = linkedMapOf<String, BtObdDeviceItem>()
        listPairedClassicDevices().forEach { found["SPP_${it.address}"] = it }
        onDevicesUpdated(found.values.sortedByDescending { it.isRecommendedObd })

        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val scanner = bm?.adapter?.bluetoothLeScanner
        if (scanner == null) {
            onScanFinished()
            return
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val name = runCatching { result.scanRecord?.deviceName ?: dev.name }.getOrNull().orEmpty()
                if (name.isBlank()) return
                val rec = isLikelyObdName(name)
                val key = "BLE_${dev.address}"
                found[key] = BtObdDeviceItem(
                    name = name,
                    address = dev.address,
                    transport = BtObdTransportType.BLE,
                    rssi = result.rssi,
                    isRecommendedObd = rec
                )
                onDevicesUpdated(
                    found.values.sortedWith(
                        compareByDescending<BtObdDeviceItem> { it.isRecommendedObd }
                            .thenBy { it.transport != BtObdTransportType.BLE }
                            .thenByDescending { it.rssi }
                    )
                )
            }
        }

        bleScanJob = scope.launch(Dispatchers.IO) {
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
            val started = runCatching { scanner.startScan(null, settings, callback); true }.getOrDefault(false)
            if (started) {
                delay(5500)
                runCatching { scanner.stopScan(callback) }
            }
            onScanFinished()
        }
    }

    @SuppressLint("MissingPermission")
    fun connectAdapter(
        deviceItem: BtObdDeviceItem,
        profile: ObdVehicleProfile,
        onStatus: (String) -> Unit,
        onDiagMetadata: (protocolDesc: String, vin: String, supportedPids: Int) -> Unit = { _, _, _ -> }
    ) {
        disconnect()
        pollJob = scope.launch(Dispatchers.IO) {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter
            if (adapter == null) {
                onStatus("Bluetooth adapter unavailable")
                return@launch
            }
            val btDevice = runCatching { adapter.getRemoteDevice(deviceItem.address) }.getOrNull() ?: run {
                onStatus("Invalid Bluetooth MAC address")
                return@launch
            }

            onStatus("Connecting ${deviceItem.name} [${deviceItem.transport.name}] · ${profile.shortName}...")
            onTerminalLine("> Connecting ${deviceItem.name} (${deviceItem.transport}) [${profile.shortName}]")

            val activeTransport: ObdTransport? = if (deviceItem.transport == BtObdTransportType.BLE) {
                val ble = BleGattObdTransport(context, btDevice)
                if (ble.connectBlocking(9000L)) ble else { ble.close(); null }
            } else {
                connectClassicSpp(adapter, btDevice)
            }

            if (activeTransport == null) {
                onStatus("Connection failed — ensure Ignition ON & adapter powered")
                onTerminalLine("! Transport connect failed (${deviceItem.transport})")
                return@launch
            }

            transport = activeTransport

            var chipBanner = "ELM327"
            for (cmd in profile.initCommands) {
                val resp = activeTransport.sendCommand(cmd, if (cmd == "ATZ") 1700 else 750)
                onTerminalLine("$cmd -> ${resp.replace("\r", " ").trim()}")
                if (cmd == "ATZ") delay(250)
            }
            val ati = activeTransport.sendCommand("ATI", 700).replace("\r", " ").trim()
            if (ati.isNotBlank()) {
                chipBanner = ati.take(30)
                onTerminalLine("ATI -> $chipBanner")
            }

            val pid00 = activeTransport.sendCommand("0100", 1400)
            val pid20 = activeTransport.sendCommand("0120", 900)
            val pid40 = activeTransport.sendCommand("0140", 900)
            val supportedCount = CanObdCodec.countSupportedPids(pid00, "00") +
                CanObdCodec.countSupportedPids(pid20, "20") +
                CanObdCodec.countSupportedPids(pid40, "40")
            val protoDesc = activeTransport.sendCommand("ATDP", 700).replace("\r", " ").trim().ifBlank { profile.ecuHint }
            val vin = CanObdCodec.parseVin(activeTransport.sendCommand("0902", 1400)) ?: "--"

            onTerminalLine("ATDP -> $protoDesc · PIDs: $supportedCount · VIN: $vin")
            onDiagMetadata(protoDesc, vin, supportedCount)

            current = current.copy(
                connected = true,
                profile = profile,
                transport = "${deviceItem.name} (${deviceItem.transport.name}) · ${profile.shortName}",
                adapterChipInfo = chipBanner
            )
            onStateUpdate(current)
            onStatus("Connected · $chipBanner · $protoDesc")

            var cycle = 0
            while (isActive && activeTransport.isConnected) {
                if (terminalBusy) {
                    delay(150)
                    continue
                }
                val ok = runCatching {
                    CanObdCodec.parseElmRpm(activeTransport.sendCommand("010C", 700))?.let { current = current.copy(rpm = it) }
                    CanObdCodec.parseElmSpeedKmh(activeTransport.sendCommand("010D", 700))?.let { raw ->
                        val corrected = (raw * (100 + speedCorrectionPct) / 100f).toInt().coerceAtLeast(0)
                        current = current.copy(speedKmh = corrected)
                    }
                    CanObdCodec.parseElmMapKpa(activeTransport.sendCommand("010B", 700))?.let { current = current.copy(mapKpa = it) }
                    CanObdCodec.parseElmThrottlePct(activeTransport.sendCommand("0111", 700))?.let { current = current.copy(throttlePct = it) }

                    when (cycle % 3) {
                        0 -> {
                            CanObdCodec.parseElmCoolantC(activeTransport.sendCommand("0105", 700))?.let { current = current.copy(coolantTempC = it) }
                            CanObdCodec.parseElmIatC(activeTransport.sendCommand("010F", 700))?.let { current = current.copy(iatC = it) }
                            CanObdCodec.parseElmEngineLoadPct(activeTransport.sendCommand("0104", 700))?.let { current = current.copy(engineLoadPct = it) }
                        }
                        1 -> {
                            CanObdCodec.parseElmTimingAdvanceDeg(activeTransport.sendCommand("010E", 700))?.let { current = current.copy(timingAdvanceDeg = it) }
                            CanObdCodec.parseElmStftPct(activeTransport.sendCommand("0106", 700))?.let { current = current.copy(stftPct = it) }
                            CanObdCodec.parseElmLtftPct(activeTransport.sendCommand("0107", 700))?.let { current = current.copy(ltftPct = it) }
                        }
                        else -> {
                            CanObdCodec.parseElmO2Volts(activeTransport.sendCommand("0114", 700))?.let { current = current.copy(o2Volts = it) }
                            CanObdCodec.parseElmFuelPct(activeTransport.sendCommand("012F", 700))?.let { current = current.copy(fuelPct = it) }
                            val ecuV = CanObdCodec.parseElmControlModuleVolts(activeTransport.sendCommand("0142", 700))
                            val batV = ecuV ?: CanObdCodec.parseElmVoltage(activeTransport.sendCommand("ATRV", 600))
                            batV?.let { current = current.copy(batteryVolts = it) }
                        }
                    }
                    cycle++

                    val disp = if (customDisplacementL > 0.8f) customDisplacementL else profile.displacementLiters
                    val lh = CanObdCodec.estimateInstantFuelLh(current.rpm, current.mapKpa, current.iatC, disp, volumetricEfficiency)
                    val l100 = CanObdCodec.estimateFuelLPer100Km(lh, current.speedKmh)
                    current = current.copy(instantFuelLh = lh, instantFuelLPer100 = l100)
                    onStateUpdate(current)
                }.isSuccess
                if (!ok) break
                delay(if (fastPollMode) 115 else 280)
            }
            disconnect()
            onStatus("OBD-II disconnected")
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectClassicSpp(adapter: BluetoothAdapter, device: BluetoothDevice): ObdTransport? {
        runCatching { adapter.cancelDiscovery() }
        // Standard SPP UUID first
        runCatching {
            val sock = device.createRfcommSocketToServiceRecord(SPP_UUID)
            sock.connect()
            return ClassicSppTransport(sock)
        }
        // Fallback reflection channel 1 for Chinese Android 8 head units
        return runCatching {
            val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val sock = m.invoke(device, 1) as BluetoothSocket
            sock.connect()
            ClassicSppTransport(sock)
        }.getOrNull()
    }

    /**
     * 1-Tap Peugeot 206 Auto-Probe: Tests CAN 500k (ATSP6) -> KWP Fast (ATSP5) -> KWP Slow (ATSP4) -> Auto (ATSP0)
     * and reports which exact protocol answered `0100` on the user's YMOBD B02-V!
     */
    fun autoProbe206Protocols(onReport: (report: String, matchedProtocolDesc: String) -> Unit) {
        val tr = transport
        if (tr == null || !tr.isConnected) {
            onReport("Connect your YMOBD B02-V adapter first!", "Not Connected")
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val candidates = listOf(
                Triple("ATSP6", "ISO 15765-4 CAN 500k (EcoMux Crouse/SP/EasyU/SSAT/ME17)", listOf("ATSP6", "ATSH7E0", "ATAL", "ATST32")),
                Triple("ATSP5", "ISO 14230-4 KWP2000 Fast (Bosch ME7.4.4/5 / J34P)", listOf("ATSP5", "ATIIA13", "ATIB96", "ATST32")),
                Triple("ATSP4", "ISO 14230-4 KWP2000 Slow (Legacy S2000 / K-Line)", listOf("ATSP4", "ATSH8110F1", "ATIIA13")),
                Triple("ATSP0", "Automatic OBD-II Protocol Search", listOf("ATSP0"))
            )
            var matched = ""
            var desc = "Unknown"
            for ((code, label, cmds) in candidates) {
                onTerminalLine("> Probing $code ($label)...")
                cmds.forEach { tr.sendCommand(it, 700) }
                val r = tr.sendCommand("0100", 1600)
                onTerminalLine("  0100 -> ${r.replace("\r", " ").trim()}")
                if (r.contains("41 00", true) || r.contains("4100", true)) {
                    desc = tr.sendCommand("ATDP", 700).replace("\r", " ").trim().ifBlank { label }
                    matched = "MATCHED $code ✓ · $desc"
                    break
                }
            }
            terminalBusy = false
            onReport(
                matched.ifBlank { "No ECU response on CAN/KWP — verify Ignition ON (engine running) & YMOBD seated firmly" },
                desc
            )
        }
    }

    /** Full Multi-Mode Diagnostic Scan: Mode 0101 (MIL/Readiness) + Mode 03 + Mode 07 + Mode 0A + Mode 02 Freeze Frame */
    fun runFullDiagnosticScan(
        onComplete: (
            readiness: DiagReadinessState,
            confirmed: List<DtcFaultCode>,
            pending: List<DtcFaultCode>,
            permanent: List<DtcFaultCode>,
            freezeFrame: FreezeFrameSnapshot?
        ) -> Unit
    ) {
        val tr = transport
        if (tr == null || !tr.isConnected) {
            onComplete(DiagReadinessState(), emptyList(), emptyList(), emptyList(), null)
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val r01 = tr.sendCommand("0101", 1000)
            val readiness = CanObdCodec.parseReadiness(r01) ?: DiagReadinessState()
            val r03 = tr.sendCommand("03", 1500)
            val r07 = tr.sendCommand("07", 1500)
            val r0a = tr.sendCommand("0A", 1200)
            val confirmed = CanObdCodec.parseElmDtcCodes(r03, "43", "Confirmed")
            val pending = CanObdCodec.parseElmDtcCodes(r07, "47", "Pending")
            val permanent = CanObdCodec.parseElmDtcCodes(r0a, "4A", "Permanent")

            var ff: FreezeFrameSnapshot? = null
            if (confirmed.isNotEmpty() || readiness.milOn) {
                val ffRpm = CanObdCodec.extractPidBytes(tr.sendCommand("020C00", 800), "42", "0C")
                    ?.let { if (it.size >= 2) ((it[0] * 256) + it[1]) / 4 else 0 } ?: 0
                val ffSpd = CanObdCodec.extractPidBytes(tr.sendCommand("020D00", 800), "42", "0D")?.firstOrNull() ?: 0
                val ffCool = CanObdCodec.extractPidBytes(tr.sendCommand("020500", 800), "42", "05")?.firstOrNull()?.minus(40) ?: 0
                val ffLoad = CanObdCodec.extractPidBytes(tr.sendCommand("020400", 800), "42", "04")?.firstOrNull()?.let { (it * 100) / 255 } ?: 0
                ff = FreezeFrameSnapshot(
                    dtcTrigger = confirmed.firstOrNull()?.code ?: "--",
                    rpm = ffRpm,
                    speedKmh = ffSpd,
                    coolantC = ffCool,
                    loadPct = ffLoad
                )
            }
            terminalBusy = false
            onTerminalLine("DIAG SCAN: Confirmed=${confirmed.size}, Pending=${pending.size}, Permanent=${permanent.size}, MIL=${readiness.milOn}")
            onComplete(readiness, confirmed, pending, permanent, ff)
        }
    }

    /** Mode 04: Clears all Stored/Pending DTCs, extinguishes MIL lamp, and resets ECU fuel trims */
    fun clearStoredDtcs(onDone: (Boolean) -> Unit) {
        val tr = transport
        if (tr == null || !tr.isConnected) {
            onDone(false)
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val resp = runCatching { tr.sendCommand("04", 1600) }.getOrDefault("")
            terminalBusy = false
            onTerminalLine("04 (Clear DTC & Reset Trims) -> ${resp.replace("\r", " ").trim()}")
            onDone(resp.contains("44", true) || resp.contains("OK", true))
        }
    }

    fun sendCustomTerminalCommand(command: String) {
        val cmd = command.trim().uppercase()
        if (cmd.isEmpty()) return
        val tr = transport
        if (tr == null || !tr.isConnected) {
            onTerminalLine("$cmd -> [Connect YMOBD B02-V or ELM327 first]")
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val timeout = if (cmd == "ATMA") 2200L else 1000L
            val resp = runCatching { tr.sendCommand(cmd, timeout) }.getOrElse { "ERR: ${it.message}" }
            if (cmd == "ATMA") runCatching { tr.sendCommand("", 400) }
            terminalBusy = false
            val lines = resp.split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }.take(24)
            onTerminalLine("> $cmd")
            lines.forEach { line ->
                onTerminalLine("  $line")
                onRawCanLine(line)
            }
            if (lines.isEmpty()) onTerminalLine("  (no data)")
        }
    }

    /** Safe UDS / OBD Diagnostic Service Request with live reply callback */
    fun sendUdsDiagnosticRequest(command: String, onReply: (String) -> Unit) {
        val cmd = command.trim().uppercase()
        val tr = transport
        if (tr == null || !tr.isConnected) {
            val msg = "آداپتور متصل نیست — ابتدا YMOBD B02-V را وصل کنید"
            onTerminalLine("$cmd -> $msg")
            onReply(msg)
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val resp = runCatching { tr.sendCommand(cmd, 1200L) }.getOrElse { "ERR: ${it.message}" }
            terminalBusy = false
            val clean = resp.replace('\r', ' ').replace('\n', ' ').trim().ifBlank { "NO DATA" }
            onTerminalLine("UDS [$cmd] -> $clean")
            onReply(clean)
        }
    }

    fun disconnect() {
        pollJob?.cancel()
        pollJob = null
        bleScanJob?.cancel()
        bleScanJob = null
        runCatching { transport?.close() }
        transport = null
        terminalBusy = false
        if (current.connected) {
            current = current.copy(connected = false, transport = "Standby (GPS Active)")
            onStateUpdate(current)
        }
    }
}
