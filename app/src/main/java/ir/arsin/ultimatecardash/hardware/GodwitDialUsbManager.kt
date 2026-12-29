package ir.arsin.ultimatecardash.hardware

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import ir.arsin.ultimatecardash.core.KnobScale
import ir.arsin.ultimatecardash.core.KnobState
import ir.arsin.ultimatecardash.core.RingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin Android USB Host implementation of TrailCurrent Godwit's Dial Protocol v1
 * (`hmi/src/dialprotocol.h` & `dial-common/docs/protocol.md`).
 * Supports Elecrow CrowPanel 1.28" and Waveshare ESP32-S3 Knob 1.8" over USB without root.
 */
object GodwitDialProtocol {
    const val VERSION = 1
    const val REPORT_LEN = 63 // payload bytes after 1-byte Report ID (64 bytes total)

    // Dial -> Head unit
    const val IN_EVENT: Byte = 0x01
    const val IN_ICON_REQ: Byte = 0x02
    const val FEATURE_INFO: Byte = 0x03

    const val EV_DOWN = 1
    const val EV_UP = 2
    const val EV_TURN = 3

    // Head unit -> Dial
    const val OUT_RING: Byte = 0x10
    const val OUT_TEXT: Byte = 0x11
    const val OUT_FACE: Byte = 0x12
    const val OUT_HAPTIC: Byte = 0x16

    const val FIELD_LABEL = 0
    const val FIELD_VALUE = 1
    const val FIELD_UNIT = 2
    const val FIELD_SUB = 3
    const val FIELD_ICON = 4

    const val COLOR_TX = 0
    const val COLOR_ACC = 1
    const val COLOR_HEAT = 2
    const val COLOR_COOL = 3
    const val COLOR_WARN = 4

    const val FACE_DARK = 0x01
    const val FACE_SMALL = 0x02
    const val PAGER_NONE = 0xFF

    data class DialEvent(val side: Int, val kind: Int, val arg: Int)

    fun encodeRingReport(leds: List<RingEngine.Rgb>): ByteArray {
        val buf = ByteArray(1 + REPORT_LEN)
        buf[0] = OUT_RING
        for (i in 0 until 5) {
            val rgb = leds.getOrNull(i) ?: RingEngine.Rgb(0, 0, 0)
            buf[1 + i * 3] = rgb.r.coerceIn(0, 255).toByte()
            buf[2 + i * 3] = rgb.g.coerceIn(0, 255).toByte()
            buf[3 + i * 3] = rgb.b.coerceIn(0, 255).toByte()
        }
        return buf
    }

    fun encodeTextReport(field: Int, text: String): ByteArray {
        val buf = ByteArray(1 + REPORT_LEN)
        buf[0] = OUT_TEXT
        buf[1] = (field and 0xFF).toByte()
        val utf8 = text.toByteArray(StandardCharsets.UTF_8)
        val count = minOf(utf8.size, REPORT_LEN - 2)
        System.arraycopy(utf8, 0, buf, 2, count)
        return buf
    }

    fun encodeFaceReport(knob: KnobState, dark: Boolean, backlight: Int = 255): ByteArray {
        val buf = ByteArray(1 + REPORT_LEN)
        buf[0] = OUT_FACE
        val small = knob.value.length >= 6
        var flags = 0
        if (dark) flags = flags or FACE_DARK
        if (small) flags = flags or FACE_SMALL
        val colorCode = when (knob.colorName) {
            "acc" -> COLOR_ACC
            "heat" -> COLOR_HEAT
            "cool" -> COLOR_COOL
            "warn" -> COLOR_WARN
            else -> COLOR_TX
        }
        val scaleCode = when (knob.scale) {
            KnobScale.NONE -> 0
            KnobScale.SPLIT -> 1
            KnobScale.DOTS -> 2
            KnobScale.SELECT -> 3
            KnobScale.RAMP -> 4
        }
        buf[1] = flags.toByte()
        buf[2] = colorCode.toByte()
        buf[3] = (if (small) 30 else 48).toByte()
        buf[4] = 44.toByte()
        buf[5] = 0.toByte()
        buf[6] = PAGER_NONE.toByte()
        buf[7] = backlight.coerceIn(10, 255).toByte()
        buf[8] = scaleCode.toByte()
        buf[9] = knob.scaleSteps.coerceIn(0, 255).toByte()
        buf[10] = knob.scalePos.coerceIn(0, 255).toByte()
        return buf
    }

    fun encodeHapticReport(strength: Int): ByteArray {
        val buf = ByteArray(1 + REPORT_LEN)
        buf[0] = OUT_HAPTIC
        buf[1] = strength.coerceIn(1, 255).toByte()
        return buf
    }

    fun decodeInEvent(side: Int, report: ByteArray): DialEvent? {
        if (report.size < 3 || report[0] != IN_EVENT) return null
        val kind = report[1].toInt() and 0xFF
        val arg = report[2].toInt() // signed delta for EV_TURN
        return DialEvent(side, kind, arg)
    }
}

class GodwitDialUsbManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onDialEvent: (side: Int, kind: Int, arg: Int) -> Unit,
    private val onConnectionChanged: (leftConnected: Boolean, rightConnected: Boolean) -> Unit
) {
    companion object {
        private const val ACTION_USB_PERMISSION = "ir.arsin.ultimatecardash.USB_DIAL_PERMISSION"
        private const val GODWIT_NAME_PREFIX = "TrailCurrent Godwit Dial"
    }

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private data class ActiveDial(
        val side: Int,
        val device: UsbDevice,
        val iface: UsbInterface,
        val connection: UsbDeviceConnection,
        val epIn: UsbEndpoint,
        val epOut: UsbEndpoint?,
        var readerJob: Job? = null
    )

    private val dials = mutableMapOf<Int, ActiveDial>()
    private var receiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_USB_PERMISSION,
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> scanAndConnect()
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    dev?.let { detachDevice(it.deviceId) }
                }
            }
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(ACTION_USB_PERMISSION)
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(usbReceiver, filter)
            }
            receiverRegistered = true
        }
        scanAndConnect()
    }

    fun stop() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(usbReceiver) }
            receiverRegistered = false
        }
        dials.values.toList().forEach { closeDial(it) }
        dials.clear()
        notifyState()
    }

    fun scanAndConnect() {
        val mgr = usbManager ?: return
        val devices = runCatching { mgr.deviceList.values }.getOrNull() ?: return
        for (dev in devices) {
            if (!isGodwitDial(dev)) continue
            if (dials.values.any { it.device.deviceId == dev.deviceId }) continue
            if (!mgr.hasPermission(dev)) {
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else 0
                val pi = PendingIntent.getBroadcast(context, dev.deviceId, Intent(ACTION_USB_PERMISSION), flags)
                runCatching { mgr.requestPermission(dev, pi) }
            } else {
                openDial(dev)
            }
        }
    }

    private fun isGodwitDial(dev: UsbDevice): Boolean {
        val product = runCatching { dev.productName }.getOrNull().orEmpty()
        if (product.startsWith(GODWIT_NAME_PREFIX, ignoreCase = true)) return true
        // Fallback: Espressif TinyUSB VID with Vendor HID interface
        if (dev.vendorId == 0x303A || dev.vendorId == 0xCAFE) {
            for (i in 0 until dev.interfaceCount) {
                if (dev.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_HID) return true
            }
        }
        return false
    }

    private fun openDial(dev: UsbDevice) {
        val mgr = usbManager ?: return
        var hidIface: UsbInterface? = null
        var epIn: UsbEndpoint? = null
        var epOut: UsbEndpoint? = null
        for (i in 0 until dev.interfaceCount) {
            val iface = dev.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_HID) {
                hidIface = iface
                for (e in 0 until iface.endpointCount) {
                    val ep = iface.getEndpoint(e)
                    if (ep.direction == UsbConstants.USB_DIR_IN) epIn = ep
                    if (ep.direction == UsbConstants.USB_DIR_OUT) epOut = ep
                }
                break
            }
        }
        if (hidIface == null || epIn == null) return
        val conn = mgr.openDevice(dev) ?: return
        if (!conn.claimInterface(hidIface, true)) {
            conn.close()
            return
        }

        val product = runCatching { dev.productName }.getOrNull().orEmpty()
        val side = when {
            product.contains("Right", ignoreCase = true) -> 1
            product.contains("Left", ignoreCase = true) -> 0
            !dials.containsKey(0) -> 0
            else -> 1
        }

        dials[side]?.let { closeDial(it) }
        val active = ActiveDial(side, dev, hidIface, conn, epIn, epOut)
        active.readerJob = scope.launch(Dispatchers.IO) {
            val buf = ByteArray(64)
            while (isActive) {
                val read = conn.bulkTransfer(epIn, buf, buf.size, 80)
                if (read > 0) {
                    GodwitDialProtocol.decodeInEvent(side, buf)?.let { ev ->
                        onDialEvent(ev.side, ev.kind, ev.arg)
                    }
                } else {
                    delay(10)
                }
            }
        }
        dials[side] = active
        notifyState()
    }

    fun sendRing(side: Int, leds: List<RingEngine.Rgb>) {
        val dial = dials[side] ?: return
        val report = GodwitDialProtocol.encodeRingReport(leds)
        writeReport(dial, report)
    }

    fun sendFace(side: Int, knob: KnobState, dark: Boolean, backlight: Int) {
        val dial = dials[side] ?: return
        writeReport(dial, GodwitDialProtocol.encodeTextReport(GodwitDialProtocol.FIELD_LABEL, knob.label))
        writeReport(dial, GodwitDialProtocol.encodeTextReport(GodwitDialProtocol.FIELD_VALUE, knob.value))
        writeReport(dial, GodwitDialProtocol.encodeTextReport(GodwitDialProtocol.FIELD_UNIT, knob.unit))
        writeReport(dial, GodwitDialProtocol.encodeTextReport(GodwitDialProtocol.FIELD_SUB, knob.sub))
        writeReport(dial, GodwitDialProtocol.encodeFaceReport(knob, dark, backlight))
    }

    fun sendHaptic(side: Int, strength: Int) {
        val dial = dials[side] ?: return
        writeReport(dial, GodwitDialProtocol.encodeHapticReport(strength))
    }

    private fun writeReport(dial: ActiveDial, report: ByteArray) {
        scope.launch(Dispatchers.IO) {
            val epOut = dial.epOut
            if (epOut != null) {
                runCatching { dial.connection.bulkTransfer(epOut, report, report.size, 50) }
            } else {
                // HID SET_REPORT over control endpoint 0
                val reportId = report[0].toInt() and 0xFF
                val wValue = (0x02 shl 8) or reportId
                runCatching {
                    dial.connection.controlTransfer(0x21, 0x09, wValue, dial.iface.id, report, report.size, 50)
                }
            }
        }
    }

    private fun detachDevice(deviceId: Int) {
        val target = dials.values.firstOrNull { it.device.deviceId == deviceId } ?: return
        dials.remove(target.side)
        closeDial(target)
        notifyState()
    }

    private fun closeDial(dial: ActiveDial) {
        dial.readerJob?.cancel()
        runCatching { dial.connection.releaseInterface(dial.iface) }
        runCatching { dial.connection.close() }
    }

    private fun notifyState() {
        onConnectionChanged(dials.containsKey(0), dials.containsKey(1))
    }
}
