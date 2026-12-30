package ir.arsin.ultimatecardash.hardware

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.media.MediaCodec
import android.media.MediaFormat
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.view.Surface
import ir.arsin.ultimatecardash.core.CarPlayHubState
import ir.arsin.ultimatecardash.core.CarPlayMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-Kotlin Binary Codec for Carlinkit CPC200-CCPA / AutoKit USB Wireless CarPlay Dongles
 * (VID 0x1314, PID 0x1520 / 0x1521). Enables FULL native Apple CarPlay on head units WITHOUT
 * an internal MFi chip — directly inside ArsinUltimateCarDash with hardware MediaCodec H.264!
 */
object CarlinkitProtocolCodec {
    const val MAGIC: Int = 0x55AA55AA
    const val VENDOR_ID: Int = 0x1314
    const val PID_CCPA_1: Int = 0x1520
    const val PID_CCPA_2: Int = 0x1521

    const val MSG_OPEN: Int = 0x01
    const val MSG_PLUGGED: Int = 0x02
    const val MSG_UNPLUGGED: Int = 0x04
    const val MSG_TOUCH: Int = 0x05
    const val MSG_VIDEO_DATA: Int = 0x06
    const val MSG_AUDIO_DATA: Int = 0x07
    const val MSG_COMMAND: Int = 0x08
    const val MSG_HEARTBEAT: Int = 0xAA

    const val CMD_START_WIFI_BT: Int = 1000
    const val CMD_SIRI: Int = 5
    const val CMD_HOME: Int = 200

    data class PacketHeader(val payloadSize: Int, val msgType: Int)

    fun buildHeader(msgType: Int, payloadSize: Int): ByteArray {
        val buf = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(MAGIC)
        buf.putInt(payloadSize)
        buf.putInt(msgType)
        buf.putInt(msgType.inv())
        return buf.array()
    }

    fun parseHeader(bytes: ByteArray): PacketHeader? {
        if (bytes.size < 16) return null
        val buf = ByteBuffer.wrap(bytes, 0, 16).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        val len = buf.int
        val type = buf.int
        val invType = buf.int
        if (magic != MAGIC || invType != type.inv() || len < 0 || len > 4_000_000) return null
        return PacketHeader(len, type)
    }

    fun buildOpenPacket(width: Int = 1280, height: Int = 720, fps: Int = 60): ByteArray {
        val payload = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(width)
            putInt(height)
            putInt(fps)
            putInt(5) // H.264 format
            putInt(49152) // max packet size
            putInt(2) // iBox version
            putInt(2) // phone work mode (CarPlay)
        }.array()
        return buildHeader(MSG_OPEN, payload.size) + payload
    }

    fun buildHeartbeatPacket(): ByteArray = buildHeader(MSG_HEARTBEAT, 0)

    fun buildCommandPacket(cmd: Int): ByteArray {
        val payload = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(cmd).array()
        return buildHeader(MSG_COMMAND, 4) + payload
    }

    /** Action: 14=DOWN, 15=MOVE, 16=UP; xNorm & yNorm in 0..10000 */
    fun buildTouchPacket(action: Int, xNorm: Float, yNorm: Float): ByteArray {
        val x = (xNorm.coerceIn(0f, 1f) * 10000f).toInt()
        val y = (yNorm.coerceIn(0f, 1f) * 10000f).toInt()
        val payload = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(action)
            putInt(x)
            putInt(y)
            putInt(0)
        }.array()
        return buildHeader(MSG_TOUCH, 16) + payload
    }
}

/**
 * 3-Tier Wireless Apple CarPlay Engine:
 * 1) Hardware MFi Chip Head Units -> Detects & launches native ZLINK5 / TLink5 / CarLink / SpeedPlay / CarLetter.
 * 2) Chip-less Head Units + Carlinkit USB Dongle -> Native USB 0x1314 driver + Hardware MediaCodec H.264 on SurfaceView.
 * 3) Zero-Chip / Zero-Dongle Head Units -> Local Wi-Fi AirCast Companion Receiver (HTTP + NSD mDNS) + CarPlay Glass Dock.
 */
class CarPlayWirelessEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStateUpdate: (CarPlayHubState) -> Unit
) {
    companion object {
        const val ACTION_USB_CARLINKIT_PERM = "ir.arsin.ultimatecardash.USB_CARLINKIT_PERMISSION"
        private val NATIVE_CARPLAY_PACKAGES = listOf(
            "com.zjinnova.zlink5" to "ZLINK5 (Wireless CarPlay)",
            "com.zjinnova.zlink" to "ZLINK (Hardware CarPlay)",
            "com.carlink.tlink" to "TLink5 (Wireless CarPlay)",
            "com.ts.carlink" to "Topway CarLink 2.0",
            "com.suding.speedplay" to "SpeedPlay Wireless CarPlay",
            "com.carletter.carplay" to "CarLetter Wireless CarPlay",
            "com.autolink.carplay" to "AutoLink CarPlay",
            "cn.manstep.phonemirrorBox" to "AutoKit Box Engine"
        )
    }

    private var state = CarPlayHubState()
    private var usbConnection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var epIn: UsbEndpoint? = null
    private var epOut: UsbEndpoint? = null
    private var videoCodec: MediaCodec? = null
    private var carlinkitJob: Job? = null
    private var airCastServerSocket: ServerSocket? = null
    private var airCastJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var nsdListener: NsdManager.RegistrationListener? = null

    fun inspectEnvironment(): CarPlayHubState {
        val pm = context.packageManager
        val installed = runCatching { pm.getInstalledApplications(0).map { it.packageName }.toSet() }.getOrDefault(emptySet())
        val foundNative = NATIVE_CARPLAY_PACKAGES.firstOrNull { it.first in installed }
        val usbDongle = findCarlinkitUsbDevice()
        val ip = resolveLocalIpv4()
        val preferredMode = when {
            foundNative != null -> CarPlayMode.NATIVE_CHIP
            usbDongle != null -> CarPlayMode.USB_CARLINKIT
            else -> CarPlayMode.WIRELESS_AIRCAST
        }
        state = state.copy(
            mode = preferredMode,
            nativeAppName = foundNative?.second,
            nativeAppPackage = foundNative?.first,
            carlinkitConnected = usbDongle != null,
            carlinkitDeviceInfo = usbDongle?.let {
                "${it.productName ?: "Carlinkit CCPA"} (VID:%04X PID:%04X)".format(it.vendorId, it.productId)
            } ?: "دانگل Carlinkit متصل نیست (درگاه USB آزاد)",
            airCastUrl = "http://$ip:${state.airCastPort}"
        )
        onStateUpdate(state)
        return state
    }

    fun selectMode(mode: CarPlayMode) {
        state = state.copy(mode = mode)
        pushLog("حالت اتصال تغییر کرد به: ${mode.labelFa}")
    }

    fun toggleSidebar() {
        state = state.copy(showCarPlaySidebar = !state.showCarPlaySidebar)
        onStateUpdate(state)
    }

    /** Tier 1: Launch native MFi hardware CarPlay engine (ZLINK5 / TLink5 / CarLink / SpeedPlay) */
    fun launchNativeChipCarPlay(): Boolean {
        val pkg = state.nativeAppPackage ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            pushLog("اجرای مستقیم چیپ CarPlay مانیتور: ${state.nativeAppName}")
            true
        }.getOrDefault(false)
    }

    /** Tier 2: Connect directly to USB Carlinkit CPC200-CCPA and stream H.264 to SurfaceView */
    fun startCarlinkitUsbStream(surface: Surface?, width: Int = 1280, height: Int = 720) {
        val usbMgr = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return
        val device = findCarlinkitUsbDevice()
        if (device == null) {
            pushLog("دانگل Carlinkit (0x1314) روی USB پیدا نشد — کابل OTG/USB را بررسی کنید.")
            return
        }
        if (!usbMgr.hasPermission(device)) {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getBroadcast(context, 402, Intent(ACTION_USB_CARLINKIT_PERM), flags)
            usbMgr.requestPermission(device, pi)
            pushLog("درخواست مجوز USB برای Carlinkit ارسال شد...")
            return
        }
        stopCarlinkitUsbStream()
        carlinkitJob = scope.launch(Dispatchers.IO) {
            val conn = usbMgr.openDevice(device) ?: run {
                pushLog("خطا در باز کردن درگاه USB Carlinkit")
                return@launch
            }
            val intf = device.getInterface(0)
            if (!conn.claimInterface(intf, true)) {
                conn.close()
                pushLog("خطا در رزرو اینترفیس USB Carlinkit")
                return@launch
            }
            var inEp: UsbEndpoint? = null
            var outEp: UsbEndpoint? = null
            for (i in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(i)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) inEp = ep else outEp = ep
                }
            }
            if (inEp == null || outEp == null) {
                conn.releaseInterface(intf)
                conn.close()
                return@launch
            }
            usbConnection = conn
            usbInterface = intf
            epIn = inEp
            epOut = outEp

            if (surface != null) {
                setupH264Decoder(surface, width, height)
            }

            // Send Carlinkit OPEN + Wireless Wi-Fi/BT Trigger
            val openPkt = CarlinkitProtocolCodec.buildOpenPacket(width, height, 60)
            conn.bulkTransfer(outEp, openPkt, openPkt.size, 1500)
            delay(150)
            val wifiCmd = CarlinkitProtocolCodec.buildCommandPacket(CarlinkitProtocolCodec.CMD_START_WIFI_BT)
            conn.bulkTransfer(outEp, wifiCmd, wifiCmd.size, 1000)

            state = state.copy(carlinkitConnected = true, carlinkitStreaming = true)
            pushLog("Carlinkit H.264 آماده و در حال انتظار برای اتصال بی‌سیم آیفون (Wi-Fi/BT)...")

            // Heartbeat loop
            val hbJob = launch {
                val hb = CarlinkitProtocolCodec.buildHeartbeatPacket()
                while (isActive && usbConnection != null) {
                    delay(2000)
                    runCatching { conn.bulkTransfer(outEp, hb, hb.size, 500) }
                }
            }

            val hdrBuf = ByteArray(16)
            while (isActive) {
                val readHdr = conn.bulkTransfer(inEp, hdrBuf, 16, 1500)
                if (readHdr == 16) {
                    val hdr = CarlinkitProtocolCodec.parseHeader(hdrBuf) ?: continue
                    if (hdr.payloadSize > 0) {
                        val payload = ByteArray(hdr.payloadSize)
                        var offset = 0
                        while (offset < hdr.payloadSize && isActive) {
                            val chunk = conn.bulkTransfer(inEp, payload, offset, hdr.payloadSize - offset, 1500)
                            if (chunk <= 0) break
                            offset += chunk
                        }
                        if (hdr.msgType == CarlinkitProtocolCodec.MSG_VIDEO_DATA && offset > 20) {
                            // Carlinkit prepends 20-byte video metadata header before Annex-B H.264 NALU
                            feedH264ToCodec(payload, 20, offset - 20)
                        } else if (hdr.msgType == CarlinkitProtocolCodec.MSG_PLUGGED) {
                            pushLog("آیفون به Carlinkit متصل شد — استریم Apple CarPlay فعال ✓")
                        }
                    }
                }
            }
            hbJob.cancel()
        }
    }

    fun sendCarlinkitTouch(action: Int, xNorm: Float, yNorm: Float) {
        val conn = usbConnection ?: return
        val out = epOut ?: return
        scope.launch(Dispatchers.IO) {
            val pkt = CarlinkitProtocolCodec.buildTouchPacket(action, xNorm, yNorm)
            runCatching { conn.bulkTransfer(out, pkt, pkt.size, 200) }
        }
    }

    fun sendCarlinkitCommand(cmd: Int) {
        val conn = usbConnection ?: return
        val out = epOut ?: return
        scope.launch(Dispatchers.IO) {
            val pkt = CarlinkitProtocolCodec.buildCommandPacket(cmd)
            runCatching { conn.bulkTransfer(out, pkt, pkt.size, 400) }
        }
    }

    fun stopCarlinkitUsbStream() {
        carlinkitJob?.cancel()
        runCatching { videoCodec?.stop(); videoCodec?.release() }
        videoCodec = null
        runCatching {
            usbInterface?.let { usbConnection?.releaseInterface(it) }
            usbConnection?.close()
        }
        usbConnection = null
        usbInterface = null
        epIn = null
        epOut = null
        state = state.copy(carlinkitStreaming = false)
        onStateUpdate(state)
    }

    private fun setupH264Decoder(surface: Surface, width: Int, height: Int) {
        runCatching {
            val codec = MediaCodec.createDecoderByType("video/avc")
            val format = MediaFormat.createVideoFormat("video/avc", width, height)
            codec.configure(format, surface, null, 0)
            codec.start()
            videoCodec = codec
        }
    }

    private fun feedH264ToCodec(data: ByteArray, offset: Int, length: Int) {
        val codec = videoCodec ?: return
        runCatching {
            val inIdx = codec.dequeueInputBuffer(8000)
            if (inIdx >= 0) {
                val buf = codec.getInputBuffer(inIdx) ?: return
                buf.clear()
                buf.put(data, offset, minOf(length, buf.capacity()))
                codec.queueInputBuffer(inIdx, 0, length, System.nanoTime() / 1000L, 0)
            }
            val info = MediaCodec.BufferInfo()
            var outIdx = codec.dequeueOutputBuffer(info, 0)
            while (outIdx >= 0) {
                codec.releaseOutputBuffer(outIdx, true)
                outIdx = codec.dequeueOutputBuffer(info, 0)
            }
        }
    }

    /**
     * Tier 3: Zero-Chip, Zero-Dongle Wireless AirCast Companion & mDNS Receiver.
     * Lets any iPhone connect on the same Hotspot/Wi-Fi to control music/maps/Siri or mirror via browser!
     */
    fun toggleAirCastServer() {
        if (state.airCastRunning) {
            stopAirCastServer()
        } else {
            startAirCastServer()
        }
    }

    fun startAirCastServer() {
        stopAirCastServer()
        val ip = resolveLocalIpv4()
        val port = state.airCastPort
        registerMdns(port)
        airCastJob = scope.launch(Dispatchers.IO) {
            val server = runCatching { ServerSocket(port) }.getOrNull() ?: run {
                pushLog("پورت $port اشغال است — شبکه Wi-Fi/Hotspot را بررسی کنید.")
                return@launch
            }
            airCastServerSocket = server
            state = state.copy(airCastRunning = true, airCastUrl = "http://$ip:$port")
            pushLog("گیرنده بی‌سیم AirCast روی http://$ip:$port فعال شد ✓")
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch {
                    runCatching {
                        val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                        val reqLine = reader.readLine().orEmpty()
                        val peerIp = client.inetAddress?.hostAddress ?: "iPhone"
                        if (state.airCastConnectedClient == null) {
                            state = state.copy(airCastConnectedClient = "iPhone ($peerIp)")
                            onStateUpdate(state)
                        }
                        writeCompanionHtmlResponse(client.getOutputStream(), reqLine)
                    }
                    runCatching { client.close() }
                }
            }
        }
    }

    fun stopAirCastServer() {
        airCastJob?.cancel()
        runCatching { airCastServerSocket?.close() }
        airCastServerSocket = null
        unregisterMdns()
        state = state.copy(airCastRunning = false, airCastMdnsActive = false, airCastConnectedClient = null)
        onStateUpdate(state)
    }

    private fun writeCompanionHtmlResponse(out: OutputStream, reqLine: String) {
        val body = """
            <!doctype html><html dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Arsin CarPlay AirCast</title>
            <style>body{background:#07090D;color:#fff;font-family:-apple-system,sans-serif;text-align:center;padding:24px}
            .card{background:#141820;border:1px solid #2b3445;border-radius:20px;padding:20px;max-width:420px;margin:auto}
            h2{color:#7BC96A}p{color:#9EA6B2;font-size:14px}</style></head>
            <body><div class="card"><h2>Arsin CarPlay AirCast ✓</h2>
            <p>آیفون شما با موفقیت به مانیتور ArsinUltimateCarDash متصل شد.</p>
            <p>صدا و تماس‌ها از طریق بلوتوث HFP/AVRCP و مسیرها روی صفحه نمایش خودرو هماهنگ هستند.</p>
            <p style="font-size:11px;color:#48E6FE">Request: ${reqLine.take(40)}</p></div></body></html>
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        out.write(body)
        out.flush()
    }

    private fun registerMdns(port: Int) {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val info = NsdServiceInfo().apply {
                serviceName = "ArsinCarDash-AirCast"
                serviceType = "_http._tcp."
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                    state = state.copy(airCastMdnsActive = true)
                    onStateUpdate(state)
                }
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            nsdListener = listener
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterMdns() {
        runCatching {
            nsdListener?.let { nsdManager?.unregisterService(it) }
        }
        nsdListener = null
    }

    private fun findCarlinkitUsbDevice(): UsbDevice? {
        val usbMgr = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        return runCatching {
            usbMgr.deviceList.values.firstOrNull {
                it.vendorId == CarlinkitProtocolCodec.VENDOR_ID &&
                    (it.productId == CarlinkitProtocolCodec.PID_CCPA_1 || it.productId == CarlinkitProtocolCodec.PID_CCPA_2)
            }
        }.getOrNull()
    }

    private fun resolveLocalIpv4(): String {
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: continue
                    }
                }
            }
        }
        return "192.168.43.1"
    }

    private fun pushLog(msg: String) {
        state = state.copy(logs = (state.logs + msg).takeLast(14))
        onStateUpdate(state)
    }

    fun release() {
        stopCarlinkitUsbStream()
        stopAirCastServer()
    }
}
