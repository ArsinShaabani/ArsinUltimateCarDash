package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import ir.arsin.ultimatecardash.core.DtcFaultCode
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
import java.util.UUID

/**
 * Pure-Kotlin SAE J1979 OBD-II (ELM327 Bluetooth SPP) + Peugeot 206 Iranize (TU5/TU3 EcoMux)
 * Extended 12-Sensor Codec, Speed-Density Fuel Calculator, Real Mode 03/04 DTC Parser,
 * and TrailCurrent SLCAN Encoder.
 */
object CanObdCodec {

    private val KNOWN_206_DTCS = mapOf(
        "P0105" to "MAP / Barometric Pressure Circuit",
        "P0106" to "MAP Sensor Range / Performance",
        "P0115" to "Engine Coolant Temp Sensor Circuit",
        "P0118" to "Coolant Temp Sensor High Input",
        "P0120" to "Throttle Position Sensor (TPS) Circuit",
        "P0130" to "O2 Sensor Bank 1 Sensor 1 Circuit",
        "P0135" to "O2 Sensor Heater Circuit (B1S1)",
        "P0171" to "System Too Lean (Bank 1)",
        "P0172" to "System Too Rich (Bank 1)",
        "P0300" to "Random / Multiple Cylinder Misfire",
        "P0301" to "Cylinder 1 Misfire Detected",
        "P0302" to "Cylinder 2 Misfire Detected",
        "P0303" to "Cylinder 3 Misfire Detected",
        "P0304" to "Cylinder 4 Misfire Detected",
        "P0420" to "Catalyst System Efficiency Below Threshold",
        "P0500" to "Vehicle Speed Sensor (VSS) Malfunction",
        "P0562" to "System Voltage Low"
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

    /**
     * Parses real SAE J1979 Mode 03 DTC response (e.g. "43 01 71 04 20" -> P0171, P0420).
     */
    fun parseElmDtcCodes(response: String): List<DtcFaultCode> {
        val tokens = tokenizeHex(response)
        val start = tokens.indexOf("43")
        if (start < 0) return emptyList()
        val payload = tokens.drop(start + 1)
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
            val desc = KNOWN_206_DTCS[code] ?: "Stored ECU Fault Code ($code)"
            val severity = if (code.startsWith("P03") || code == "P0115") "CRITICAL" else "WARN"
            if (out.none { it.code == code }) {
                out.add(DtcFaultCode(code, desc, severity))
            }
        }
        return out
    }

    /**
     * Speed-Density instant fuel consumption (L/h) for MAP-based engines without MAF
     * (specifically Peugeot 206 TU3 1.360L & TU5 1.587L).
     */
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
        // Gasoline Stoichiometric 14.7:1, Density ~735 g/L
        return ((mafGramsPerSec * 3600f) / (14.7f * 735f)).coerceIn(0f, 45f)
    }

    fun estimateFuelLPer100Km(fuelLh: Float, speedKmh: Int): Float =
        if (speedKmh >= 5) ((fuelLh / speedKmh) * 100f).coerceIn(0f, 35f) else 0f

    private fun extractPidBytes(raw: String, modeHex: String, pidHex: String): List<Int>? {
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

class CanObdEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStateUpdate: (VehicleObdState) -> Unit,
    private val onTerminalLine: (String) -> Unit = {}
) {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var current = VehicleObdState()
    private var pollJob: Job? = null
    private var socket: BluetoothSocket? = null
    private var writer: OutputStreamWriter? = null
    private var reader: BufferedReader? = null
    @Volatile
    private var terminalBusy = false

    @SuppressLint("MissingPermission")
    fun listPairedObdDevices(): List<Pair<String, String>> {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = bm?.adapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices.map { (it.name ?: "BT Device") to it.address }
                .sortedByDescending { (name, _) ->
                    name.contains("OBD", true) || name.contains("ELM", true) ||
                        name.contains("VLINK", true) || name.contains("VGATE", true) || name.contains("CAN", true)
                }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connectBluetoothElm327(
        macAddress: String,
        profile: ObdVehicleProfile,
        onStatus: (String) -> Unit
    ) {
        disconnect()
        pollJob = scope.launch(Dispatchers.IO) {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter
            if (adapter == null) {
                onStatus("Bluetooth adapter unavailable")
                return@launch
            }
            val device: BluetoothDevice = runCatching { adapter.getRemoteDevice(macAddress) }.getOrNull() ?: run {
                onStatus("Invalid Bluetooth address")
                return@launch
            }
            onStatus("Connecting to ${device.name ?: macAddress} (${profile.shortName})...")
            onTerminalLine("> Connecting ${device.name ?: macAddress} [${profile.shortName}]")

            val sock = runCatching { device.createRfcommSocketToServiceRecord(SPP_UUID) }.getOrNull()
            if (sock == null) {
                onStatus("RFCOMM socket error")
                return@launch
            }
            val connected = runCatching {
                adapter.cancelDiscovery()
                sock.connect()
                true
            }.getOrDefault(false)

            if (!connected) {
                runCatching { sock.close() }
                onStatus("ELM327 connection failed — check ignition ON & pairing")
                onTerminalLine("! RFCOMM connect failed")
                return@launch
            }

            socket = sock
            writer = OutputStreamWriter(sock.outputStream)
            reader = BufferedReader(InputStreamReader(sock.inputStream))

            // Run profile-specific ELM327 initialization sequence (e.g. Peugeot 206 Iranize CAN / KWP2000)
            var chipBanner = "ELM327"
            for (cmd in profile.initCommands) {
                val resp = sendCmdSync(cmd, timeoutMs = if (cmd == "ATZ") 1600 else 700)
                onTerminalLine("$cmd -> ${resp.replace("\r", " ").trim()}")
                if (cmd == "ATZ" || cmd == "ATI") {
                    if (resp.contains("ELM327", true)) chipBanner = resp.trim().take(24)
                    delay(250)
                }
            }
            val ati = sendCmdSync("ATI", 600).replace("\r", " ").trim()
            if (ati.isNotBlank()) {
                chipBanner = ati.take(28)
                onTerminalLine("ATI -> $chipBanner")
            }

            current = current.copy(
                connected = true,
                transport = "${device.name ?: "ELM327"} · ${profile.shortName}",
                adapterChipInfo = chipBanner
            )
            onStateUpdate(current)
            onStatus("Connected · $chipBanner")

            var cycle = 0
            while (isActive && sock.isConnected) {
                if (terminalBusy) {
                    delay(150)
                    continue
                }
                val ok = runCatching {
                    // Fast critical loop (every tick)
                    CanObdCodec.parseElmRpm(sendCmdSync("010C"))?.let { current = current.copy(rpm = it) }
                    CanObdCodec.parseElmSpeedKmh(sendCmdSync("010D"))?.let { current = current.copy(speedKmh = it) }
                    CanObdCodec.parseElmMapKpa(sendCmdSync("010B"))?.let { current = current.copy(mapKpa = it) }
                    CanObdCodec.parseElmThrottlePct(sendCmdSync("0111"))?.let { current = current.copy(throttlePct = it) }

                    // Secondary sensors (interleaved every 3rd tick for low latency on 206 ECUs)
                    when (cycle % 3) {
                        0 -> {
                            CanObdCodec.parseElmCoolantC(sendCmdSync("0105"))?.let { current = current.copy(coolantTempC = it) }
                            CanObdCodec.parseElmIatC(sendCmdSync("010F"))?.let { current = current.copy(iatC = it) }
                            CanObdCodec.parseElmEngineLoadPct(sendCmdSync("0104"))?.let { current = current.copy(engineLoadPct = it) }
                        }
                        1 -> {
                            CanObdCodec.parseElmTimingAdvanceDeg(sendCmdSync("010E"))?.let { current = current.copy(timingAdvanceDeg = it) }
                            CanObdCodec.parseElmStftPct(sendCmdSync("0106"))?.let { current = current.copy(stftPct = it) }
                            CanObdCodec.parseElmLtftPct(sendCmdSync("0107"))?.let { current = current.copy(ltftPct = it) }
                        }
                        else -> {
                            CanObdCodec.parseElmO2Volts(sendCmdSync("0114"))?.let { current = current.copy(o2Volts = it) }
                            CanObdCodec.parseElmFuelPct(sendCmdSync("012F"))?.let { current = current.copy(fuelPct = it) }
                            val ecuV = CanObdCodec.parseElmControlModuleVolts(sendCmdSync("0142"))
                            val batV = ecuV ?: CanObdCodec.parseElmVoltage(sendCmdSync("ATRV"))
                            batV?.let { current = current.copy(batteryVolts = it) }
                        }
                    }
                    cycle++

                    // Compute live Speed-Density fuel consumption for TU3 (1.36L) / TU5 (1.587L)
                    val lh = CanObdCodec.estimateInstantFuelLh(
                        rpm = current.rpm,
                        mapKpa = current.mapKpa,
                        iatC = current.iatC,
                        displacementLiters = profile.displacementLiters
                    )
                    val l100 = CanObdCodec.estimateFuelLPer100Km(lh, current.speedKmh)
                    current = current.copy(instantFuelLh = lh, instantFuelLPer100 = l100)
                    onStateUpdate(current)
                }.isSuccess
                if (!ok) break
                delay(280)
            }
            disconnect()
            onStatus("OBD-II disconnected")
        }
    }

    /** Reads real stored DTC fault codes (Mode 03) from connected ECU */
    fun readStoredDtcs(onResult: (List<DtcFaultCode>) -> Unit) {
        if (!current.connected) {
            onResult(emptyList())
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val resp = runCatching { sendCmdSync("03", 1500) }.getOrDefault("")
            terminalBusy = false
            onTerminalLine("03 -> ${resp.replace("\r", " ").trim()}")
            onResult(CanObdCodec.parseElmDtcCodes(resp))
        }
    }

    /** Sends real Mode 04 clear DTC command to connected ECU */
    fun clearStoredDtcs(onDone: (Boolean) -> Unit) {
        if (!current.connected) {
            onDone(false)
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val resp = runCatching { sendCmdSync("04", 1500) }.getOrDefault("")
            terminalBusy = false
            onTerminalLine("04 -> ${resp.replace("\r", " ").trim()}")
            onDone(resp.contains("44", true) || resp.contains("OK", true))
        }
    }

    /** Sends an interactive AT / OBD / CAN Sniffer command directly from the live terminal UI */
    fun sendCustomTerminalCommand(command: String) {
        val cmd = command.trim().uppercase()
        if (cmd.isEmpty()) return
        if (!current.connected) {
            onTerminalLine("$cmd -> [Not connected to ELM327 — Pair & Connect first]")
            return
        }
        scope.launch(Dispatchers.IO) {
            terminalBusy = true
            val timeout = if (cmd == "ATMA") 2200L else 900L
            val resp = runCatching { sendCmdSync(cmd, timeout) }.getOrElse { "ERR: ${it.message}" }
            if (cmd == "ATMA") {
                // Stop monitor-all stream cleanly with a carriage return
                runCatching { sendCmdSync("", 400) }
            }
            terminalBusy = false
            val lines = resp.split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }.take(12)
            onTerminalLine("> $cmd")
            lines.forEach { onTerminalLine("  $it") }
            if (lines.isEmpty()) onTerminalLine("  (no data)")
        }
    }

    @Synchronized
    private fun sendCmdSync(cmd: String, timeoutMs: Long = 800L): String {
        val w = writer ?: return ""
        val r = reader ?: return ""
        w.write("$cmd\r")
        w.flush()
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (r.ready()) {
                val ch = r.read()
                if (ch == -1) break
                if (ch.toChar() == '>') break
                sb.append(ch.toChar())
            } else {
                Thread.sleep(12)
            }
        }
        return sb.toString()
    }

    fun disconnect() {
        pollJob?.cancel()
        pollJob = null
        runCatching { socket?.close() }
        socket = null
        writer = null
        reader = null
        terminalBusy = false
        if (current.connected) {
            current = current.copy(connected = false, transport = "Standby (GPS Active)")
            onStateUpdate(current)
        }
    }
}
