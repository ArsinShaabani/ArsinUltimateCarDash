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
import android.net.Uri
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
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-Kotlin Binary Codec for Carlinkit CPC200-CCPA / AutoKit USB Wireless CarPlay Dongles
 * (VID 0x1314, PID 0x1520 / 0x1521). Enables native Apple CarPlay on head units WITHOUT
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
 * Clean 4-Mode Real CarPlay & Cast Engine (v3.3.0 — ZERO simulated AirPlay/CarPlay!):
 * 1) ArsinCarPlay Companion App (`ir.arsin.carplay` / `ir.arsin.carplay.hudtest` / `com.shihab.diplay`) -> 1-tap handoff for chip-less head units!
 * 2) Hardware MFi Chip Head Units -> Detects & launches native ZLINK5 / TLink5 / CarLink / SpeedPlay / CarLetter.
 * 3) Carlinkit USB Dongle (CPC200-CCPA) -> Native USB 0x1314 driver + Hardware MediaCodec H.264 on SurfaceView.
 * 4) Native Miracast / Wi-Fi Direct Screen Casting (`WifiP2pManager` + `ACTION_CAST_SETTINGS` + Android Auto Headunit).
 */
class CarPlayWirelessEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStateUpdate: (CarPlayHubState) -> Unit
) {
    companion object {
        const val ACTION_USB_CARLINKIT_PERM = "ir.arsin.ultimatecardash.USB_CARLINKIT_PERMISSION"
        const val ARSIN_CARPLAY_RELEASES_URL = "https://github.com/ArsinShaabani/ArsinCarPlay/releases/latest"

        private val ARSIN_CARPLAY_PACKAGES = listOf(
            "ir.arsin.carplay" to "ArsinCarPlay (اپ مکمل رسمی)",
            "ir.arsin.carplay.hudtest" to "ArsinCarPlay (نسخه تست)",
            "com.shihab.diplay" to "DiPlay (نسخه اصلی)",
            "com.shihab.diplay.hudtest" to "DiPlay (نسخه تست)"
        )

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

    fun inspectEnvironment(): CarPlayHubState {
        val pm = context.packageManager
        val installed = runCatching { pm.getInstalledApplications(0).map { it.packageName }.toSet() }.getOrDefault(emptySet())
        val foundArsinCp = ARSIN_CARPLAY_PACKAGES.firstOrNull { it.first in installed }
        val foundNative = NATIVE_CARPLAY_PACKAGES.firstOrNull { it.first in installed }
        val foundExtAa = EXTERNAL_ANDROID_AUTO_PACKAGES.firstOrNull { it.first in installed }
        val usbDongle = findCarlinkitUsbDevice()
        val preferredMode = when {
            foundArsinCp != null -> CarPlayMode.ARSIN_CARPLAY
            foundNative != null -> CarPlayMode.NATIVE_CHIP
            usbDongle != null -> CarPlayMode.USB_CARLINKIT
            else -> CarPlayMode.ARSIN_CARPLAY
        }
        state = state.copy(
            mode = preferredMode,
            arsinCarPlayInstalled = foundArsinCp != null,
            arsinCarPlayPackage = foundArsinCp?.first,
            arsinCarPlayLabel = foundArsinCp?.second,
            nativeAppName = foundNative?.second,
            nativeAppPackage = foundNative?.first,
            externalAndroidAutoName = foundExtAa?.second,
            externalAndroidAutoPkg = foundExtAa?.first,
            carlinkitConnected = usbDongle != null,
            carlinkitDeviceInfo = usbDongle?.let {
                "${it.productName ?: "Carlinkit CCPA"} (VID:%04X PID:%04X)".format(it.vendorId, it.productId)
            } ?: "دانگل Carlinkit متصل نیست (درگاه USB آزاد)"
        )
        onStateUpdate(state)
        return state
    }

    fun selectMode(mode: CarPlayMode) {
        state = state.copy(mode = mode)
        pushLog("حالت اتصال انتخاب شد: ${mode.labelFa}")
    }

    /** Mode 1: Launch ArsinCarPlay companion app (cloned & customized from open-source DiPlay) */
    fun launchArsinCarPlay(): Boolean {
        val pkg = state.arsinCarPlayPackage ?: return false
        return launchPkg(pkg, "اجرای مستقیم اپ مکمل ${state.arsinCarPlayLabel ?: "ArsinCarPlay"} ✓")
    }

    /** Opens ArsinCarPlay GitHub Releases page so user can download & install the companion APK */
    fun openArsinCarPlayDownload(): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ARSIN_CARPLAY_RELEASES_URL))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        pushLog("صفحه دانلود ArsinCarPlay روی GitHub باز شد ✓")
        true
    }.getOrDefault(false)

    /** Mode 2: Launch native MFi hardware CarPlay engine (ZLINK5 / TLink5 / CarLink / SpeedPlay) */
    fun launchNativeChipCarPlay(): Boolean {
        val pkg = state.nativeAppPackage ?: return false
        return launchPkg(pkg, "اجرای مستقیم چیپ CarPlay مانیتور: ${state.nativeAppName}")
    }

    fun launchExternalApp(pkg: String, label: String): Boolean = launchPkg(pkg, "اجرای مستقیم: $label")

    private fun launchPkg(pkg: String, logMsg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            pushLog(logMsg)
            true
        }.getOrDefault(false)
    }

    /** Mode 3: Connect directly to USB Carlinkit CPC200-CCPA and stream H.264 to SurfaceView */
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

    /** Mode 4: Real Miracast / Wi-Fi Direct Peer Discovery via Android WifiP2pManager */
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
                                    else "آماده دریافت Miracast — از گوشی Smart View / Cast را بزنید یا دکمه «تنظیمات Miracast سیستم» را باز کنید"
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

    /** Opens native Android Wireless Display / Miracast / SmartView system screen. */
    fun openNativeWirelessDisplaySettings(): Boolean = runCatching {
        val intent = Intent(android.provider.Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        pushLog("تنظیمات Miracast / Wireless Display اندروید باز شد ✓")
        true
    }.getOrDefault(false)

    private fun findCarlinkitUsbDevice(): UsbDevice? {
        val usbMgr = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        return runCatching {
            usbMgr.deviceList.values.firstOrNull {
                it.vendorId == CarlinkitProtocolCodec.VENDOR_ID &&
                    (it.productId == CarlinkitProtocolCodec.PID_CCPA_1 || it.productId == CarlinkitProtocolCodec.PID_CCPA_2)
            }
        }.getOrNull()
    }

    private fun pushLog(msg: String) {
        state = state.copy(logs = (state.logs + msg).takeLast(16))
        onStateUpdate(state)
    }

    fun release() {
        stopCarlinkitUsbStream()
    }
}
