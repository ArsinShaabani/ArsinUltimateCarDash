package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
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
 * Pure-Kotlin OBD-II (ELM327 Bluetooth SPP) & TrailCurrent CAN Frame Codec.
 * Decodes real vehicle RPM, Speed, Coolant Temp, Battery Voltage, Throttle & Fuel Level,
 * plus encodes TrailCurrent Ambient RGB (`0x6F0`) and Aux Relay frames (`0x310`) over SLCAN.
 */
object CanObdCodec {

    fun parseElmRpm(response: String): Int? {
        val bytes = extractPidBytes(response, "41", "0C") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    fun parseElmSpeedKmh(response: String): Int? {
        val bytes = extractPidBytes(response, "41", "0D") ?: return null
        return bytes.firstOrNull()
    }

    fun parseElmCoolantC(response: String): Int? {
        val bytes = extractPidBytes(response, "41", "05") ?: return null
        return bytes.firstOrNull()?.minus(40)
    }

    fun parseElmThrottlePct(response: String): Int? {
        val bytes = extractPidBytes(response, "41", "11") ?: return null
        return bytes.firstOrNull()?.let { (it * 100) / 255 }
    }

    fun parseElmFuelPct(response: String): Int? {
        val bytes = extractPidBytes(response, "41", "2F") ?: return null
        return bytes.firstOrNull()?.let { (it * 100) / 255 }
    }

    fun parseElmVoltage(response: String): Float? {
        val m = Regex("(\\d{1,2}\\.\\d)\\s*V?", RegexOption.IGNORE_CASE).find(response) ?: return null
        return m.groupValues[1].toFloatOrNull()
    }

    private fun extractPidBytes(raw: String, modeHex: String, pidHex: String): List<Int>? {
        val tokens = raw.uppercase()
            .replace("\r", " ").replace("\n", " ").replace(">", " ")
            .split(Regex("\\s+"))
            .filter { it.length == 2 && it.all { c -> c in '0'..'9' || c in 'A'..'F' } }
        for (i in 0 until tokens.size - 1) {
            if (tokens[i] == modeHex && tokens[i + 1] == pidHex) {
                return tokens.drop(i + 2).mapNotNull { it.toIntOrNull(16) }
            }
        }
        return null
    }

    /**
     * Encodes TrailCurrent Tributary Ambient Lighting CAN frame (`0x6F0`) into SLCAN ASCII command.
     * Matches `hmi/src/tributary.h`: [enabled, hue_lo, hue_hi, sat_0_255, brightness_0_255].
     */
    fun encodeTrailCurrentAmbientSlcan(on: Boolean, hueDeg: Float, sat: Float, brightnessPct: Int): String {
        val en = if (on) 1 else 0
        val hue = hueDeg.toInt().coerceIn(0, 359)
        val hueLo = hue and 0xFF
        val hueHi = (hue shr 8) and 0xFF
        val s = (sat * 255f).toInt().coerceIn(0, 255)
        val b = (brightnessPct * 255 / 100).coerceIn(0, 255)
        return String.format("t6F05%02X%02X%02X%02X%02X\r", en, hueLo, hueHi, s, b)
    }

    /** Encodes TrailCurrent Aux Light / Relay channel command (`0x310`) into SLCAN ASCII command */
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
    private val onStateUpdate: (VehicleObdState) -> Unit
) {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var current = VehicleObdState()
    private var pollJob: Job? = null
    private var socket: BluetoothSocket? = null

    @SuppressLint("MissingPermission")
    fun listPairedObdDevices(): List<Pair<String, String>> {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = bm?.adapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices.map { (it.name ?: "BT Device") to it.address }
                .sortedByDescending { (name, _) ->
                    name.contains("OBD", true) || name.contains("ELM", true) || name.contains("VLINK", true) || name.contains("CAN", true)
                }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connectBluetoothElm327(macAddress: String, onStatus: (String) -> Unit) {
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
            onStatus("Connecting to ${device.name ?: macAddress}...")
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
                onStatus("ELM327 connection failed")
                return@launch
            }

            socket = sock
            val writer = OutputStreamWriter(sock.outputStream)
            val reader = BufferedReader(InputStreamReader(sock.inputStream))

            fun sendCmd(cmd: String): String {
                writer.write("$cmd\r")
                writer.flush()
                val sb = StringBuilder()
                val deadline = System.currentTimeMillis() + 900
                while (System.currentTimeMillis() < deadline) {
                    if (reader.ready()) {
                        val ch = reader.read()
                        if (ch == -1) break
                        if (ch.toChar() == '>') break
                        sb.append(ch.toChar())
                    } else {
                        Thread.sleep(15)
                    }
                }
                return sb.toString()
            }

            // Initialize ELM327
            runCatching {
                sendCmd("ATZ")
                delay(300)
                sendCmd("ATE0")
                sendCmd("ATL0")
                sendCmd("ATSP0")
            }

            current = current.copy(connected = true, transport = "Bluetooth ELM327 (${device.name ?: macAddress})")
            onStateUpdate(current)
            onStatus("Connected to ${device.name ?: macAddress}")

            while (isActive && sock.isConnected) {
                val ok = runCatching {
                    CanObdCodec.parseElmRpm(sendCmd("010C"))?.let { current = current.copy(rpm = it) }
                    CanObdCodec.parseElmSpeedKmh(sendCmd("010D"))?.let { current = current.copy(speedKmh = it) }
                    CanObdCodec.parseElmCoolantC(sendCmd("0105"))?.let { current = current.copy(coolantTempC = it) }
                    CanObdCodec.parseElmThrottlePct(sendCmd("0111"))?.let { current = current.copy(throttlePct = it) }
                    CanObdCodec.parseElmFuelPct(sendCmd("012F"))?.let { current = current.copy(fuelPct = it) }
                    CanObdCodec.parseElmVoltage(sendCmd("ATRV"))?.let { current = current.copy(batteryVolts = it) }
                    onStateUpdate(current)
                }.isSuccess
                if (!ok) break
                delay(350)
            }
            disconnect()
            onStatus("OBD-II disconnected")
        }
    }

    fun disconnect() {
        pollJob?.cancel()
        pollJob = null
        runCatching { socket?.close() }
        socket = null
        if (current.connected) {
            current = current.copy(connected = false, transport = "Demo")
            onStateUpdate(current)
        }
    }
}
