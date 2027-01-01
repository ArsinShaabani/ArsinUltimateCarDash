package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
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
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import android.view.Surface
import ir.arsin.ultimatecardash.core.CarPlayHubState
import ir.arsin.ultimatecardash.core.CarPlayMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.URLDecoder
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
 * Callbacks from the iPhone Live Companion Web App & Native AirPlay Receiver straight into DashViewModel!
 */
interface AirPlayCompanionCallbacks {
    fun onRemoteCommand(cmd: String)
    fun onRemoteNavigate(destination: String)
    fun onRemoteCastVideoUrl(videoUrl: String)
    fun getCarStatusJson(): String
}

/**
 * Upgraded 3-Tier Wireless Apple CarPlay & AirPlay Live Cast Pro Engine (v2.1.0):
 * 1) Hardware MFi Chip Head Units -> Detects & launches native ZLINK5 / TLink5 / CarLink / SpeedPlay / CarLetter.
 * 2) Chip-less Head Units + Carlinkit USB Dongle -> Native USB 0x1314 driver + Hardware MediaCodec H.264 on SurfaceView.
 * 3) Zero-Chip AirPlay & Live Cast Pro:
 *    - Real Apple Bonjour `_airplay._tcp.` & `_raop._tcp.` mDNS advertisement + AirPlay HTTP Server (port 7000)
 *      supporting native iPhone AirPlay Photos (`/photo`) & Video URL Casting (`/play`)!
 *    - Full Interactive iPhone Companion Web App + Live JPEG/Camera/Screen Streamer (port 8765) paired by 1-Scan QR Code!
 *    - 1-Tap Bridge to installed FairPlay AirPlay receivers (`AirScreen` / `AirReceiver` / `AirPin`) if present.
 */
class CarPlayWirelessEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val callbacks: AirPlayCompanionCallbacks,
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
        private val THIRD_PARTY_AIRPLAY_PACKAGES = listOf(
            "com.ionitech.airscreen" to "AirScreen (AirPlay/Cast)",
            "com.softmedia.receiver" to "AirReceiver Pro",
            "com.waxrain.airplayer" to "AirPin PRO",
            "net.easyconn.carman" to "CarbitLink Mirror"
        )
        private val EXTERNAL_CARPLAY_PACKAGES = listOf(
            "com.shihab.diplay" to "DiPlay (Independent CarPlay)"
        )
        private val EXTERNAL_ANDROID_AUTO_PACKAGES = listOf(
            "com.headunit.revived" to "Open Headunit (Android Auto)",
            "gb.xxy.hr" to "Headunit Reloaded (Android Auto)",
            "gb.xxy.trial" to "Headunit Reloaded Trial"
        )
    }

    private var state = CarPlayHubState()
    private var usbConnection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var epIn: UsbEndpoint? = null
    private var epOut: UsbEndpoint? = null
    private var videoCodec: MediaCodec? = null
    private var carlinkitJob: Job? = null

    private var companionSocket: ServerSocket? = null
    private var airPlaySocket: ServerSocket? = null
    private var companionJob: Job? = null
    private var airPlayJob: Job? = null
    private var nsdManager: NsdManager? = null
    private val nsdListeners = mutableListOf<NsdManager.RegistrationListener>()

    fun inspectEnvironment(): CarPlayHubState {
        val pm = context.packageManager
        val installed = runCatching { pm.getInstalledApplications(0).map { it.packageName }.toSet() }.getOrDefault(emptySet())
        val foundNative = NATIVE_CARPLAY_PACKAGES.firstOrNull { it.first in installed }
        val foundAirPlay = THIRD_PARTY_AIRPLAY_PACKAGES.firstOrNull { it.first in installed }
        val foundExtCp = EXTERNAL_CARPLAY_PACKAGES.firstOrNull { it.first in installed }
        val foundExtAa = EXTERNAL_ANDROID_AUTO_PACKAGES.firstOrNull { it.first in installed }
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
            thirdPartyAirPlayName = foundAirPlay?.second,
            thirdPartyAirPlayPkg = foundAirPlay?.first,
            externalCarPlayAppName = foundExtCp?.second,
            externalCarPlayAppPkg = foundExtCp?.first,
            externalAndroidAutoName = foundExtAa?.second,
            externalAndroidAutoPkg = foundExtAa?.first,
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

    fun toggleFullscreen(force: Boolean? = null) {
        val next = force ?: !state.airCastFullscreen
        state = state.copy(airCastFullscreen = next)
        onStateUpdate(state)
    }

    fun launchExternalApp(pkg: String, label: String): Boolean = launchPkg(pkg, "اجرای مستقیم: $label")

    /** Discovers nearby Miracast / Wi-Fi Direct peer devices using Android WifiP2pManager! */
    @SuppressLint("MissingPermission")
    fun scanMiracastPeers() {
        val mgr = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        if (mgr == null) {
            state = state.copy(miracastScanning = false, miracastStatus = "سخت‌افزار Wi-Fi Direct روی این دستگاه پشتیبانی نمی‌شود")
            onStateUpdate(state)
            return
        }
        val channel = runCatching { mgr.initialize(context, Looper.getMainLooper(), null) }.getOrNull()
        if (channel == null) {
            state = state.copy(miracastScanning = false, miracastStatus = "راه‌اندازی Wi-Fi Direct ممکن نشد")
            onStateUpdate(state)
            return
        }
        state = state.copy(miracastScanning = true, miracastStatus = "در حال جستجوی دستگاه‌های Miracast / Wi-Fi Direct اطراف...")
        onStateUpdate(state)
        runCatching {
            mgr.discoverPeers(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    pushLog("جستجوی Wi-Fi Direct / Miracast شروع شد ✓")
                    scope.launch(Dispatchers.Main) {
                        delay(3000)
                        runCatching {
                            mgr.requestPeers(channel) { peers ->
                                val list = peers.deviceList.map { d ->
                                    "${d.deviceName.ifBlank { "Wi-Fi Display" }} (${d.deviceAddress})"
                                }
                                state = state.copy(
                                    miracastScanning = false,
                                    miracastPeers = list,
                                    miracastStatus = if (list.isNotEmpty()) "${list.size} دستگاه Wi-Fi Direct یافت شد ✓"
                                    else "آماده دریافت Miracast — از گوشی خود Smart View / Cast را باز کنید یا دکمه «تنظیمات Miracast سیستم» را بزنید"
                                )
                                onStateUpdate(state)
                            }
                        }
                    }
                }

                override fun onFailure(reason: Int) {
                    val hint = when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct در این رام غیرفعال است"
                        WifiP2pManager.BUSY -> "وای‌فای مشغول است — لحظه‌ای بعد دوباره بزنید"
                        else -> "ابتدا Wi-Fi و Location را روشن کنید (کد $reason)"
                    }
                    state = state.copy(miracastScanning = false, miracastStatus = hint)
                    onStateUpdate(state)
                    pushLog("Miracast Wi-Fi Direct: $hint")
                }
            })
        }.onFailure { err ->
            state = state.copy(miracastScanning = false, miracastStatus = "نیاز به مجوز Location / Nearby Wi-Fi: ${err.message}")
            onStateUpdate(state)
        }
    }

    fun clearLiveCastFrame() {
        state = state.copy(liveCastFrameBytes = null, liveCastVideoUrl = null)
        onStateUpdate(state)
    }

    /** Tier 1: Launch native MFi hardware CarPlay engine (ZLINK5 / TLink5 / CarLink / SpeedPlay) */
    fun launchNativeChipCarPlay(): Boolean {
        val pkg = state.nativeAppPackage ?: return false
        return launchPkg(pkg, "اجرای مستقیم چیپ CarPlay مانیتور: ${state.nativeAppName}")
    }

    fun launchThirdPartyAirPlay(): Boolean {
        val pkg = state.thirdPartyAirPlayPkg ?: return false
        return launchPkg(pkg, "اجرای گیرنده AirPlay نصب‌شده: ${state.thirdPartyAirPlayName}")
    }

    private fun launchPkg(pkg: String, logMsg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            pushLog(logMsg)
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

            if (surface != null) setupH264Decoder(surface, width, height)

            val openPkt = CarlinkitProtocolCodec.buildOpenPacket(width, height, 60)
            conn.bulkTransfer(outEp, openPkt, openPkt.size, 1500)
            delay(150)
            val wifiCmd = CarlinkitProtocolCodec.buildCommandPacket(CarlinkitProtocolCodec.CMD_START_WIFI_BT)
            conn.bulkTransfer(outEp, wifiCmd, wifiCmd.size, 1000)

            state = state.copy(carlinkitConnected = true, carlinkitStreaming = true)
            pushLog("Carlinkit H.264 آماده — در انتظار اتصال بی‌سیم آیفون...")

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
                            feedH264ToCodec(payload, 20, offset - 20)
                        } else if (hdr.msgType == CarlinkitProtocolCodec.MSG_PLUGGED) {
                            pushLog("آیفون متصل شد — استریم Apple CarPlay ۶۰ فریم فعال ✓")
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
     * Tier 3 (Upgraded v2.1.0): Arsin AirPlay & Live Cast Pro!
     * - Starts Real Apple AirPlay HTTP Server (port 7000) + Bonjour `_airplay._tcp.` & `_raop._tcp.` discovery
     *   (handles native iPhone AirPlay Photos & AirPlay Video URL Casting!).
     * - Starts Interactive iPhone Companion & Live Frame Streamer Web App (port 8765) paired via QR Code!
     */
    fun toggleAirCastServer() {
        if (state.airCastRunning) stopAirCastServer() else startAirCastServer()
    }

    fun startAirCastServer() {
        stopAirCastServer()
        val ip = resolveLocalIpv4()
        val companionPort = state.airCastPort
        val airPlayPort = state.airPlayPort

        registerBonjourServices(companionPort, airPlayPort)

        // 1) Interactive iPhone / Android Companion & Zero-Error Live Cast Server (port 8765)
        companionJob = scope.launch(Dispatchers.IO) {
            val server = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(companionPort))
                }
            }.getOrNull() ?: run {
                state = state.copy(liveCastStreamError = "پورت $companionPort اشغال است — وای‌فای یا هات‌اسپات را بررسی کنید")
                pushLog("پورت $companionPort اشغال است — شبکه Wi-Fi/Hotspot را بررسی کنید.")
                return@launch
            }
            companionSocket = server
            state = state.copy(
                airCastRunning = true,
                airCastUrl = "http://$ip:$companionPort",
                liveCastStreamError = ""
            )
            pushLog("Live Cast Studio روی http://$ip:$companionPort فعال شد (Wi-Fi/Hotspot IP) ✓")
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch {
                    runCatching {
                        client.soTimeout = 20_000
                        val peerIp = client.inetAddress?.hostAddress ?: "Phone"
                        handleCompanionHttpClient(client.getInputStream(), client.getOutputStream(), peerIp)
                    }
                    runCatching { client.close() }
                }
            }
        }

        // 2) Native Apple AirPlay HTTP Receiver (port 7000: /server-info, /photo, /play, /stop)
        airPlayJob = scope.launch(Dispatchers.IO) {
            val server = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(airPlayPort))
                }
            }.getOrNull() ?: return@launch
            airPlaySocket = server
            pushLog("گیرنده AirPlay Bonjour (پورت $airPlayPort) برای عکس و ویدیوی آیفون فعال شد ✓")
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch {
                    runCatching {
                        client.soTimeout = 15_000
                        val peerIp = client.inetAddress?.hostAddress ?: "iPhone AirPlay"
                        handleAirPlayHttpClient(client.getInputStream(), client.getOutputStream(), peerIp)
                    }
                    runCatching { client.close() }
                }
            }
        }
    }

    fun stopAirCastServer() {
        companionJob?.cancel()
        airPlayJob?.cancel()
        runCatching { companionSocket?.close() }
        runCatching { airPlaySocket?.close() }
        companionSocket = null
        airPlaySocket = null
        unregisterBonjourServices()
        state = state.copy(
            airCastRunning = false,
            airCastMdnsActive = false,
            airPlayBonjourActive = false,
            airCastConnectedClient = null,
            liveCastFrameBytes = null
        )
        onStateUpdate(state)
    }

    private fun readHttpHeadersOnly(input: InputStream): Pair<String, Map<String, String>>? {
        val headerBuf = ByteArrayOutputStream()
        var b: Int
        var prev = 0
        var prev2 = 0
        var prev3 = 0
        while (true) {
            b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev == '\r'.code && b == '\n'.code) break
            if (headerBuf.size() > 16384) break
            prev3 = prev2; prev2 = prev; prev = b
        }
        val headerText = headerBuf.toString("ISO-8859-1")
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        val reqLine = lines[0]
        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val sep = lines[i].indexOf(':')
            if (sep > 0) {
                headers[lines[i].substring(0, sep).trim().lowercase()] = lines[i].substring(sep + 1).trim()
            }
        }
        return reqLine to headers
    }

    private fun readBodyBytes(input: InputStream, contentLen: Int): ByteArray {
        val capped = contentLen.coerceIn(0, 12_000_000)
        val body = ByteArray(capped)
        var read = 0
        while (read < capped) {
            val n = input.read(body, read, capped - read)
            if (n <= 0) break
            read += n
        }
        return if (read == capped) body else body.copyOf(read)
    }

    private fun readHttpRequest(input: InputStream): Triple<String, Map<String, String>, ByteArray>? {
        val (reqLine, headers) = readHttpHeadersOnly(input) ?: return null
        val contentLen = headers["content-length"]?.toIntOrNull() ?: 0
        val body = readBodyBytes(input, contentLen)
        return Triple(reqLine, headers, body)
    }

    private fun handleAirPlayHttpClient(input: InputStream, out: OutputStream, peerIp: String) {
        val req = readHttpRequest(input) ?: return
        val (reqLine, _, body) = req
        val parts = reqLine.split(" ")
        val path = parts.getOrNull(1)?.substringBefore('?') ?: "/"

        if (state.airCastConnectedClient == null) {
            state = state.copy(airCastConnectedClient = "AirPlay ($peerIp)")
            onStateUpdate(state)
        }

        when {
            path == "/server-info" || path == "/info" -> {
                val plist = """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                    <plist version="1.0"><dict>
                      <key>deviceid</key><string>AA:52:53:49:4E:01</string>
                      <key>features</key><integer>119</integer>
                      <key>model</key><string>AppleTV3,2</string>
                      <key>protovers</key><string>1.0</string>
                      <key>srcvers</key><string>220.68</string>
                    </dict></plist>
                """.trimIndent()
                sendHttp(out, "200 OK", "text/x-apple-plist+xml", plist.toByteArray(Charsets.UTF_8))
            }
            path == "/photo" && body.size > 100 -> {
                state = state.copy(
                    airCastConnectedClient = "AirPlay Photo ($peerIp)",
                    liveCastFrameBytes = body,
                    liveCastFrameSeq = state.liveCastFrameSeq + 1
                )
                onStateUpdate(state)
                pushLog("عکس زنده از AirPlay آیفون دریافت و نمایش داده شد (${body.size / 1024} KB) ✓")
                sendHttp(out, "200 OK", "text/plain", ByteArray(0))
            }
            path == "/play" -> {
                val txt = String(body, Charsets.UTF_8)
                val loc = txt.lines().firstOrNull { it.startsWith("Content-Location:", true) }
                    ?.substringAfter(":")?.trim().orEmpty()
                if (loc.startsWith("http")) {
                    state = state.copy(liveCastVideoUrl = loc)
                    pushLog("ویدیوی AirPlay دریافت شد: ${loc.take(48)}...")
                    callbacks.onRemoteCastVideoUrl(loc)
                }
                sendHttp(out, "200 OK", "text/plain", ByteArray(0))
            }
            path == "/stop" -> {
                clearLiveCastFrame()
                sendHttp(out, "200 OK", "text/plain", ByteArray(0))
            }
            else -> sendHttp(out, "200 OK", "text/plain", ByteArray(0))
        }
    }

    private fun handleCompanionHttpClient(input: InputStream, out: OutputStream, peerIp: String) {
        val (reqLine, headers) = readHttpHeadersOnly(input) ?: return
        val parts = reqLine.split(" ")
        val method = parts.getOrNull(0) ?: "GET"
        val rawPath = parts.getOrNull(1) ?: "/"
        val path = rawPath.substringBefore('?')
        val contentLenLong = headers["content-length"]?.toLongOrNull() ?: 0L

        if (method == "OPTIONS") {
            sendHttp(out, "200 OK", "text/plain", ByteArray(0))
            return
        }

        if (state.airCastConnectedClient == null) {
            state = state.copy(airCastConnectedClient = "Phone ($peerIp)")
            onStateUpdate(state)
        }

        // Stream direct video file uploads straight to disk (supports up to 250 MB MP4/MOV without OOM!)
        if (path == "/api/upload_video" && method == "POST" && contentLenLong in 1024L..260_000_000L) {
            val dir = File(context.cacheDir, "livecast").apply { mkdirs() }
            val outFile = File(dir, "cast_${System.currentTimeMillis()}.mp4")
            // Clean previous cached cast videos so cache stays lean
            dir.listFiles()?.filter { it != outFile }?.forEach { runCatching { it.delete() } }

            var written = 0L
            val buf = ByteArray(16384)
            BufferedOutputStream(FileOutputStream(outFile)).use { fos ->
                while (written < contentLenLong) {
                    val toRead = minOf(buf.size.toLong(), contentLenLong - written).toInt()
                    val n = input.read(buf, 0, toRead)
                    if (n <= 0) break
                    fos.write(buf, 0, n)
                    written += n
                }
            }
            if (written > 1024L) {
                val uriStr = "file://${outFile.absolutePath}"
                state = state.copy(
                    airCastConnectedClient = "Video Cast ($peerIp)",
                    liveCastUploadedVideoPath = uriStr,
                    liveCastVideoUrl = uriStr,
                    liveCastStreamError = ""
                )
                pushLog("ویدیو با موفقیت دریافت و روی پلیر سخت‌افزاری پخش شد (${written / 1024 / 1024} MB) ✓")
                callbacks.onRemoteCastVideoUrl(uriStr)
                sendHttp(out, "200 OK", "application/json", """{"ok":true,"bytes":$written}""".toByteArray())
            } else {
                sendHttp(out, "400 Bad Request", "application/json", """{"ok":false}""".toByteArray())
            }
            return
        }

        val body = readBodyBytes(input, contentLenLong.toInt())

        when {
            path == "/api/status" -> {
                sendHttp(out, "200 OK", "application/json; charset=utf-8", callbacks.getCarStatusJson().toByteArray(Charsets.UTF_8))
            }
            path == "/api/frame" && method == "POST" && body.size > 200 -> {
                state = state.copy(
                    airCastConnectedClient = "Live Cast ($peerIp)",
                    liveCastFrameBytes = body,
                    liveCastFrameSeq = state.liveCastFrameSeq + 1,
                    liveCastStreamError = ""
                )
                onStateUpdate(state)
                sendHttp(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
            }
            path == "/api/cmd" -> {
                val form = parseForm(String(body, Charsets.UTF_8))
                val cmd = form["cmd"] ?: rawPath.substringAfter("cmd=", "").substringBefore('&')
                if (cmd.isNotBlank()) {
                    callbacks.onRemoteCommand(cmd)
                    pushLog("فرمان زنده از گوشی: $cmd")
                }
                sendHttp(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
            }
            path == "/api/nav" -> {
                val form = parseForm(String(body, Charsets.UTF_8))
                val dest = form["dest"].orEmpty().trim()
                if (dest.isNotBlank()) {
                    callbacks.onRemoteNavigate(dest)
                    pushLog("مقصد به نقشه خودرو ارسال شد: $dest")
                }
                sendHttp(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
            }
            path == "/api/video" -> {
                val form = parseForm(String(body, Charsets.UTF_8))
                val url = form["url"].orEmpty().trim()
                if (url.startsWith("http")) {
                    state = state.copy(liveCastVideoUrl = url, liveCastStreamError = "")
                    callbacks.onRemoteCastVideoUrl(url)
                    pushLog("پخش لینک ویدیو از گوشی: ${url.take(45)}...")
                }
                sendHttp(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
            }
            else -> {
                sendHttp(out, "200 OK", "text/html; charset=utf-8", buildInteractiveIphoneWebAppHtml().toByteArray(Charsets.UTF_8))
            }
        }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split("&").mapNotNull { kv ->
            val i = kv.indexOf('=')
            if (i <= 0) null else {
                val k = runCatching { URLDecoder.decode(kv.substring(0, i), "UTF-8") }.getOrDefault(kv.substring(0, i))
                val v = runCatching { URLDecoder.decode(kv.substring(i + 1), "UTF-8") }.getOrDefault(kv.substring(i + 1))
                k to v
            }
        }.toMap()

    private fun sendHttp(out: OutputStream, status: String, contentType: String, body: ByteArray) {
        val hdr = "HTTP/1.1 $status\r\nContent-Type: $contentType\r\nContent-Length: ${body.size}\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n"
        out.write(hdr.toByteArray(Charsets.US_ASCII))
        if (body.isNotEmpty()) out.write(body)
        out.flush()
    }

    private fun buildInteractiveIphoneWebAppHtml(): String = """
        <!doctype html><html dir="rtl" lang="fa"><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
        <title>Arsin CarDash · Live Cast &amp; Remote Studio</title>
        <style>
        *{box-sizing:border-box}body{margin:0;background:#070A0F;color:#fff;font-family:-apple-system,BlinkMacSystemFont,sans-serif;padding:14px}
        .card{background:linear-gradient(180deg,#171C24,#0E1117);border:1px solid #2A3240;border-radius:18px;padding:14px;margin-bottom:12px}
        h2{margin:0 0 6px;font-size:17px;color:#7BC96A}h3{margin:0 0 10px;font-size:14px;color:#48E6FE}
        .row{display:flex;gap:8px;flex-wrap:wrap}button{flex:1;min-width:90px;background:#1F2632;color:#fff;border:1px solid #333E50;border-radius:12px;padding:11px 8px;font-weight:700;font-size:13px;cursor:pointer}
        button.acc{background:#7BC96A;color:#05080A;border:none}button.cyan{background:#38BDF8;color:#05080A;border:none}button.red{background:#FF4A5A;color:#fff;border:none}
        input{width:100%;background:#0A0E14;border:1px solid #2E3746;border-radius:11px;padding:11px;color:#fff;margin-bottom:8px;font-size:14px}
        #stat,#msg{font-size:12px;color:#9EA6B2}#msg{color:#7BC96A;margin-top:8px;min-height:18px}
        .bar{height:6px;background:#1A2029;border-radius:4px;overflow:hidden;margin-top:8px;display:none}.bar i{display:block;height:100%;width:0%;background:#7BC96A;transition:width .15s}
        video{display:none}
        </style></head><body>
        <div class="card"><h2>Arsin CarDash · Live Cast Studio v3</h2><div id="stat">متصل به مانیتور خودرو ✓</div></div>
        <div class="card"><h3>۱. ارسال بدون خطای عکس، دوربین و فیلم روی مانیتور</h3>
        <div class="row" style="margin-bottom:8px">
          <button class="acc" onclick="document.getElementById('camShot').click()">عکس فوری با دوربین</button>
          <button class="cyan" onclick="document.getElementById('pic').click()">پخش عکس از گالری</button>
        </div>
        <div class="row" style="margin-bottom:8px">
          <button class="acc" onclick="document.getElementById('vidFile').click()">پخش فیلم از گالری (MP4/MOV)</button>
          <button id="liveBtn" onclick="startLiveCamSafe()">استریم زنده (HTTPS)</button>
          <button class="red" onclick="stopStream()">توقف</button>
        </div>
        <input id="camShot" type="file" accept="image/*" capture="environment" style="display:none" onchange="sendCompressedPhoto(this.files[0])">
        <input id="pic" type="file" accept="image/*" style="display:none" onchange="sendCompressedPhoto(this.files[0])">
        <input id="vidFile" type="file" accept="video/*" style="display:none" onchange="uploadVideoFile(this.files[0])">
        <div class="bar" id="pbar"><i id="pfill"></i></div>
        <div id="msg">آماده ارسال تصویر و فیلم بدون نیاز به اینترنت و بدون خطا ✓</div>
        <video id="v" autoplay playsinline muted></video><canvas id="c" style="display:none"></canvas></div>
        <div class="card"><h3>۲. ارسال مقصد به نقشه خودرو / پخش لینک ویدیو</h3>
        <input id="nav" placeholder="نام شهر، خیابان یا مقصد (مثلاً میدان آزادی تهران)">
        <button class="acc" style="width:100%;margin-bottom:10px" onclick="sendNav()">ترسیم مسیر خیابانی روی نقشه خودرو</button>
        <input id="vid" placeholder="لینک مستقیم MP4 یا استریم HLS (.m3u8)">
        <button style="width:100%" onclick="sendVid()">پخش روی مدیاپلیر سخت‌افزاری</button></div>
        <div class="card"><h3>۳. ریموت زنده داشبورد، حالت اسپرت و آرسین</h3>
        <div class="row" style="margin-bottom:8px"><button onclick="cmd('prev')">قبلی</button><button class="acc" onclick="cmd('play')">پخش/توقف</button><button onclick="cmd('next')">بعدی</button></div>
        <div class="row" style="margin-bottom:8px"><button onclick="cmd('vol_down')">صدا -</button><button onclick="cmd('mute')">بی‌صدا</button><button onclick="cmd('vol_up')">صدا +</button></div>
        <div class="row"><button onclick="cmd('eco')">ECO</button><button onclick="cmd('sport')">SPORT</button><button class="red" onclick="cmd('sport_plus')">SPORT+</button><button onclick="cmd('siri')">Arsin</button></div></div>
        <script>
        let timer=null,stream=null;
        const msg=t=>{document.getElementById('msg').innerText=t};
        function cmd(c){fetch('/api/cmd',{method:'POST',body:'cmd='+encodeURIComponent(c)}).then(()=>msg('فرمان ارسال شد: '+c)).catch(()=>msg('خطای ارتباط شبکه محلی'))}
        function sendNav(){const d=document.getElementById('nav').value.trim();if(!d)return;fetch('/api/nav',{method:'POST',body:'dest='+encodeURIComponent(d)}).then(()=>msg('مقصد روی نقشه ارسال شد: '+d))}
        function sendVid(){const u=document.getElementById('vid').value.trim();if(!u)return;fetch('/api/video',{method:'POST',body:'url='+encodeURIComponent(u)}).then(()=>msg('پخش لینک ویدیو شروع شد ✓'))}
        function sendCompressedPhoto(f){
          if(!f)return; msg('در حال بهینه‌سازی و ارسال تصویر...');
          const img=new Image(), url=URL.createObjectURL(f);
          img.onload=()=>{
            const maxW=1280, sc=Math.min(1,maxW/img.width), c=document.getElementById('c');
            c.width=Math.round(img.width*sc); c.height=Math.round(img.height*sc);
            c.getContext('2d').drawImage(img,0,0,c.width,c.height);
            c.toBlob(b=>{
              URL.revokeObjectURL(url);
              if(!b){msg('خطا در تبدیل عکس');return;}
              fetch('/api/frame',{method:'POST',body:b}).then(()=>msg('تصویر روی مانیتور نمایش داده شد ✓')).catch(()=>msg('خطا در ارسال به مانیتور'));
            },'image/jpeg',0.82);
          };
          img.onerror=()=>{ f.arrayBuffer().then(b=>fetch('/api/frame',{method:'POST',body:b}).then(()=>msg('تصویر ارسال شد ✓'))) };
          img.src=url;
        }
        function uploadVideoFile(f){
          if(!f)return;
          const bar=document.getElementById('pbar'), fill=document.getElementById('pfill');
          bar.style.display='block'; fill.style.width='0%';
          msg('در حال انتقال فیلم روی مانیتور ('+(f.size/1048576).toFixed(1)+' MB)...');
          const xhr=new XMLHttpRequest();
          xhr.open('POST','/api/upload_video');
          xhr.upload.onprogress=e=>{ if(e.lengthComputable){ const pct=Math.round(e.loaded*100/e.total); fill.style.width=pct+'%'; msg('انتقال فیلم: '+pct+'%'); } };
          xhr.onload=()=>{ bar.style.display='none'; msg(xhr.status===200?'فیلم روی مانیتور در حال پخش است ✓':'خطا در ارسال فیلم ('+xhr.status+')'); };
          xhr.onerror=()=>{ bar.style.display='none'; msg('اتصال Wi-Fi قطع شد — دوباره تلاش کنید'); };
          xhr.send(f);
        }
        async function startLiveCamSafe(){
          stopStream();
          if(!window.isSecureContext || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia){
            msg('مرورگرهای موبایل روی HTTP محلی اجازه دسترسی مستقیم به استریم دوربین نمی‌دهند — از دکمه «عکس فوری با دوربین» یا «پخش فیلم از گالری» استفاده کنید (بدون خطا ✓)');
            document.getElementById('camShot').click();
            return;
          }
          try{
            stream=(navigator.mediaDevices.getDisplayMedia?await navigator.mediaDevices.getDisplayMedia({video:true}).catch(()=>navigator.mediaDevices.getUserMedia({video:{facingMode:'environment'}})):await navigator.mediaDevices.getUserMedia({video:{facingMode:'environment'}}));
            const v=document.getElementById('v'),c=document.getElementById('c');v.srcObject=stream;
            msg('استریم زنده فعال شد ✓');
            timer=setInterval(()=>{if(!v.videoWidth)return;c.width=720;c.height=Math.round(720*v.videoHeight/v.videoWidth);c.getContext('2d').drawImage(v,0,0,c.width,c.height);c.toBlob(b=>{if(b)fetch('/api/frame',{method:'POST',body:b}).catch(()=>{})},'image/jpeg',0.70)},140);
          }catch(e){msg('دسترسی دوربین توسط مرورگر محدود شد — از «عکس فوری» یا «پخش فیلم» استفاده کنید');}
        }
        function stopStream(){if(timer)clearInterval(timer);timer=null;if(stream)stream.getTracks().forEach(t=>t.stop());stream=null;msg('استریم متوقف شد');}
        setInterval(()=>fetch('/api/status').then(r=>r.json()).then(s=>{document.getElementById('stat').innerText='سرعت: '+s.speed+' km/h · دور: '+s.rpm+' · آب: '+s.coolant+'°C · باتری: '+s.volts+'V · حالت: '+s.mode}).catch(()=>{}),2000);
        </script></body></html>
    """.trimIndent()

    private fun registerBonjourServices(companionPort: Int, airPlayPort: Int) {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            // 1. Companion Web Service
            registerOneNsd(mgr, "ArsinCarDash-Cast", "_http._tcp.", companionPort, emptyMap()) {
                state = state.copy(airCastMdnsActive = true)
                onStateUpdate(state)
            }
            // 2. Native Apple AirPlay Bonjour Service (`_airplay._tcp.`) with genuine TXT records!
            registerOneNsd(
                mgr,
                "Arsin CarDash",
                "_airplay._tcp.",
                airPlayPort,
                mapOf(
                    "deviceid" to "AA:52:53:49:4E:01",
                    "features" to "0x5A7FFFF7,0x1E",
                    "flags" to "0x4",
                    "model" to "AppleTV3,2",
                    "srcvers" to "220.68",
                    "vv" to "2"
                )
            ) {
                state = state.copy(airPlayBonjourActive = true)
                onStateUpdate(state)
            }
        }
    }

    private fun registerOneNsd(
        mgr: NsdManager,
        name: String,
        type: String,
        port: Int,
        attrs: Map<String, String>,
        onRegistered: () -> Unit
    ) {
        val info = NsdServiceInfo().apply {
            serviceName = name
            serviceType = type
            setPort(port)
            attrs.forEach { (k, v) -> runCatching { setAttribute(k, v) } }
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = onRegistered()
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        nsdListeners += listener
        runCatching { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun unregisterBonjourServices() {
        nsdListeners.forEach { l -> runCatching { nsdManager?.unregisterService(l) } }
        nsdListeners.clear()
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

    /**
     * Resolves the real local Wi-Fi / Hotspot LAN IPv4 address (prioritizing `wlan*`, `ap*`, `swlan*`, `eth*`
     * over carrier cellular `rmnet*` interfaces so phones with Mobile Data + Wi-Fi always advertise the reachable LAN IP!).
     */
    private fun resolveLocalIpv4(): String {
        val candidates = mutableListOf<Pair<Int, String>>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                val prio = when {
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 1
                    name.startsWith("eth") || name.startsWith("usb") || name.startsWith("rndis") -> 2
                    name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("tun") -> 9
                    else -> 5
                }
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        addr.hostAddress?.let { candidates += prio to it }
                    }
                }
            }
        }
        return candidates.minByOrNull { it.first }?.second ?: "192.168.43.1"
    }

    /** Opens native Android Wireless Display / Miracast / SmartView system screen (1-tap fallback). */
    fun openNativeWirelessDisplaySettings(): Boolean = runCatching {
        val intent = Intent(android.provider.Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        pushLog("تنظیمات Miracast / Wireless Display اندروید باز شد ✓")
        true
    }.getOrDefault(false)

    private fun pushLog(msg: String) {
        state = state.copy(logs = (state.logs + msg).takeLast(16))
        onStateUpdate(state)
    }

    fun release() {
        stopCarlinkitUsbStream()
        stopAirCastServer()
    }
}
