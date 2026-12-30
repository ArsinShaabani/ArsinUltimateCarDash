package ir.arsin.ultimatecardash.hardware

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import ir.arsin.ultimatecardash.core.BodyCanProfile
import ir.arsin.ultimatecardash.core.LearnedCanRule
import ir.arsin.ultimatecardash.core.VehicleBodyState

/**
 * Pure-Kotlin Peugeot 206 / PSA CAN2004 + Iranian EcoMux (Crouse / Sazeh Pouyesh) Body Frame Decoder.
 *
 * Decodes:
 * - Doors (Front Left, Front Right, Rear Left, Rear Right, Trunk, Hood)
 * - Outside Mirror Temperature (°C)
 * - Automatic Climate A/C Compressor, Blower Speed, Auto Mode
 * - Steering Wheel Stalk Controls (Volume +/-, Next/Prev, Source, Mute)
 * - Warning Lamps (Handbrake, Seatbelt, Headlights, High Beam, Turn Signals, Reverse Gear)
 * - Plus a Live Byte-Diff Auto-Learner for custom EcoMux Crouse / Sazeh Pouyesh BCM CAN IDs!
 */
object Peugeot206BodyCanDecoder {

    /** Decoded Steering Wheel Control actions from PSA CAN 0x21F or Canbus Box */
    enum class SwcAction(val labelFa: String) {
        VOL_UP("افزایش صدا (فرمان)"),
        VOL_DOWN("کاهش صدا (فرمان)"),
        MUTE("بی‌صدا (فرمان)"),
        NEXT_TRACK("آهنگ بعدی (فرمان)"),
        PREV_TRACK("آهنگ قبلی (فرمان)"),
        SOURCE("تغییر منبع / مود (فرمان)"),
        VOICE("دستیار صوتی (فرمان)")
    }

    data class DecodeResult(
        val state: VehicleBodyState,
        val swcAction: SwcAction? = null,
        val matched: Boolean = false
    )

    /**
     * Parses a raw CAN line from ELM327 `ATH1`/`ATMA` or SLCAN (`t2208...` or `220 80 00 ...`).
     * Returns `(canIdInt, byteArray)` or null if invalid.
     */
    fun parseRawCanLine(line: String): Pair<Int, IntArray>? {
        val clean = line.trim().uppercase()
        if (clean.isEmpty()) return null
        // Format 1: SLCAN "t22088000..." (t + 3-hex ID + 1-hex DLC + data bytes)
        if (clean.startsWith("T") && clean.length >= 5) {
            val id = clean.substring(1, 4).toIntOrNull(16) ?: return null
            val dlc = clean.substring(4, 5).toIntOrNull(16)?.coerceIn(0, 8) ?: return null
            val hexData = clean.drop(5)
            val bytes = IntArray(dlc) { i ->
                hexData.substringOrNull(i * 2, i * 2 + 2)?.toIntOrNull(16) ?: 0
            }
            return id to bytes
        }
        // Format 2: ELM327 with ATH1 "220 80 00 12 00 00 00 00 00" or "0F6 8E 7F ..."
        val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.size >= 2 && parts[0].length in 3..4 && parts[0].all { it in '0'..'9' || it in 'A'..'F' }) {
            val id = parts[0].toIntOrNull(16) ?: return null
            val bytes = parts.drop(1).mapNotNull { it.toIntOrNull(16) }.take(8).toIntArray()
            if (bytes.isNotEmpty()) return id to bytes
        }
        return null
    }

    /**
     * Decodes a single CAN frame against PSA CAN2004 / 206 BSI standard IDs + user's Learned EcoMux rules.
     */
    fun decodeFrame(
        canId: Int,
        data: IntArray,
        current: VehicleBodyState
    ): DecodeResult {
        if (data.isEmpty()) return DecodeResult(current, null, false)
        val frameHex = "%03X %s".format(canId, data.joinToString(" ") { "%02X".format(it and 0xFF) })
        var next = current
        var swc: SwcAction? = null
        var matched = false

        // 1. Apply any user-learned EcoMux Crouse / Sazeh Pouyesh custom byte/bit mappings first
        val idHex = "%03X".format(canId)
        for (rule in current.learnedRules) {
            if (rule.canIdHex.equals(idHex, ignoreCase = true) && rule.byteIndex in data.indices) {
                val active = (data[rule.byteIndex] and rule.bitMask) != 0
                matched = true
                when (rule.signalKey) {
                    "DOOR_FL" -> next = next.copy(frontLeftDoorOpen = active)
                    "DOOR_FR" -> next = next.copy(frontRightDoorOpen = active)
                    "DOOR_RL" -> next = next.copy(rearLeftDoorOpen = active)
                    "DOOR_RR" -> next = next.copy(rearRightDoorOpen = active)
                    "TRUNK" -> next = next.copy(trunkOpen = active)
                    "HOOD" -> next = next.copy(hoodOpen = active)
                    "AC_ON" -> next = next.copy(acCompressorOn = active)
                    "HANDBRAKE" -> next = next.copy(handbrakeEngaged = active)
                    "SWC_VOL_UP" -> if (active) swc = SwcAction.VOL_UP
                    "SWC_VOL_DOWN" -> if (active) swc = SwcAction.VOL_DOWN
                    "SWC_NEXT" -> if (active) swc = SwcAction.NEXT_TRACK
                    "SWC_PREV" -> if (active) swc = SwcAction.PREV_TRACK
                }
            }
        }

        // 2. Documented PSA CAN2004 / Peugeot 206-207 Comfort & Body CAN IDs
        when (canId) {
            // 0x220: Door & Hatch Ajar Status (PSA Comfort CAN)
            0x220 -> {
                val b0 = data[0]
                next = next.copy(
                    frontLeftDoorOpen = (b0 and 0x80) != 0,
                    frontRightDoorOpen = (b0 and 0x40) != 0,
                    rearLeftDoorOpen = (b0 and 0x20) != 0,
                    rearRightDoorOpen = (b0 and 0x10) != 0,
                    trunkOpen = (b0 and 0x08) != 0,
                    hoodOpen = (b0 and 0x04) != 0
                )
                matched = true
            }

            // 0x0F6: BSI Ignition, Outside Mirror Temp (byte[5] / 2 - 40), Reverse Gear (byte[7] bit 7)
            0x0F6 -> {
                if (data.size >= 6) {
                    val rawTemp = data[5]
                    if (rawTemp in 1..254) {
                        val extTemp = (rawTemp / 2.0f) - 40.0f
                        if (extTemp in -35f..65f) {
                            next = next.copy(outsideTempC = extTemp)
                        }
                    }
                }
                if (data.size >= 8) {
                    next = next.copy(reverseActive = (data[7] and 0x80) != 0)
                }
                matched = true
            }

            // 0x21F: Steering Wheel Audio Control Stalk (PSA COM2000 / EcoMux Stalk)
            0x21F -> {
                val b0 = data[0]
                swc = when {
                    (b0 and 0x08) != 0 && (b0 and 0x04) != 0 -> SwcAction.MUTE
                    (b0 and 0x08) != 0 -> SwcAction.VOL_UP
                    (b0 and 0x04) != 0 -> SwcAction.VOL_DOWN
                    (b0 and 0x80) != 0 -> SwcAction.NEXT_TRACK
                    (b0 and 0x40) != 0 -> SwcAction.PREV_TRACK
                    (b0 and 0x02) != 0 -> SwcAction.SOURCE
                    else -> null
                }
                if (swc != null) {
                    next = next.copy(lastSwcCommand = swc.labelFa)
                }
                matched = true
            }

            // 0x1D0: Automatic Climate Control (A/C, Blower Speed, Auto Mode)
            0x1D0 -> {
                if (data.size >= 3) {
                    val acFlag = (data[0] and 0x40) == 0 && (data[0] and 0x04) != 0
                    val autoFlag = (data[0] and 0x20) != 0
                    val blower = (data[2] and 0x0F).coerceIn(0, 7)
                    next = next.copy(
                        acCompressorOn = acFlag,
                        acAutoMode = autoFlag,
                        acBlowerLevel = blower
                    )
                    matched = true
                }
            }

            // 0x128: Instrument Cluster Tell-Tales (Handbrake, Seatbelt, Lights, Turn Indicators)
            0x128 -> {
                if (data.size >= 5) {
                    next = next.copy(
                        handbrakeEngaged = (data[0] and 0x04) != 0,
                        seatbeltUnfastened = (data[0] and 0x40) != 0,
                        headlightsOn = (data[4] and 0x80) != 0,
                        highBeamOn = (data[4] and 0x20) != 0,
                        leftTurnOn = (data[4] and 0x02) != 0,
                        rightTurnOn = (data[4] and 0x04) != 0
                    )
                    matched = true
                }
            }
        }

        if (matched) {
            val doorChangedToOpen = next.anyDoorOpen && !current.anyDoorOpen
            next = next.copy(
                sourceLabel = "${current.profile.labelFa} ✓",
                lastDecodedFrame = frameHex,
                decodedFramesCount = current.decodedFramesCount + 1,
                doorPopupVisible = if (doorChangedToOpen) true else if (!next.anyDoorOpen) false else next.doorPopupVisible
            )
        }
        return DecodeResult(next, swc, matched)
    }

    /**
     * Compares two CAN snapshots (baseline vs trigger) to auto-learn EcoMux Crouse / Sazeh Pouyesh
     * proprietary body CAN IDs when the user opens a door or presses a steering wheel button!
     */
    fun detectChangedBit(
        baseline: Map<Int, IntArray>,
        afterAction: Map<Int, IntArray>,
        signalKey: String,
        labelFa: String
    ): LearnedCanRule? {
        for ((id, newBytes) in afterAction) {
            val oldBytes = baseline[id] ?: continue
            val len = minOf(oldBytes.size, newBytes.size)
            for (i in 0 until len) {
                val diff = (oldBytes[i] xor newBytes[i]) and 0xFF
                if (diff != 0 && Integer.bitCount(diff) <= 2) {
                    return LearnedCanRule(
                        signalKey = signalKey,
                        labelFa = labelFa,
                        canIdHex = "%03X".format(id),
                        byteIndex = i,
                        bitMask = diff
                    )
                }
            }
        }
        return null
    }

    private fun String.substringOrNull(start: Int, end: Int): String? =
        if (start >= 0 && end <= length && start < end) substring(start, end) else null
}

/**
 * Dual-Source Android Vehicle Body Listener:
 * 1) Listens to aftermarket Chinese Head Unit Canbus Decoder Boxes (Raise / Hiworld / SimpleSoft / XP
 *    on FYT UIS7862, Topway TS10, Allwinner, XYAuto/MTK) via standard system Canbus broadcasts.
 * 2) Accepts raw CAN frames directly from CanObdEngine (`ATH1`/`ATMA` / USB-CAN).
 */
class VehicleBodyDecoderEngine(
    private val context: Context,
    private val onBodyUpdate: (VehicleBodyState, Peugeot206BodyCanDecoder.SwcAction?) -> Unit
) {
    private var latestState = VehicleBodyState()
    private var receiverRegistered = false
    private val baselineFrames = mutableMapOf<Int, IntArray>()
    private val liveFrames = mutableMapOf<Int, IntArray>()

    private val canbusActions = listOf(
        "com.syu.canbus.DOOR_INFO",
        "com.syu.canbus.AC_INFO",
        "com.syu.canbus.OUTSIDE_TEMP",
        "com.ts.canbus.DOOR_STATUS",
        "com.ts.canbus.AIR_INFO",
        "com.tw.canbus.ACTION_CANBUS_DATA",
        "com.xyauto.canbus.CANBUS_BROADCAST",
        "com.hiworld.canbus.DATA_UPDATE",
        "com.microntek.canbus.door",
        "android.intent.action.DOOR_STATUS"
    )

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val extras = intent.extras ?: return
            var next = latestState
            var changed = false

            // Extract door bitmask or individual boolean flags across FYT / Topway / Hiworld / Raise boxes
            val doorMask = when {
                extras.containsKey("door_status") -> extras.getInt("door_status", -1)
                extras.containsKey("door") -> extras.getInt("door", -1)
                extras.containsKey("doors") -> extras.getInt("doors", -1)
                else -> -1
            }
            if (doorMask >= 0) {
                next = next.copy(
                    frontLeftDoorOpen = (doorMask and 0x01) != 0 || (doorMask and 0x80) != 0,
                    frontRightDoorOpen = (doorMask and 0x02) != 0 || (doorMask and 0x40) != 0,
                    rearLeftDoorOpen = (doorMask and 0x04) != 0 || (doorMask and 0x20) != 0,
                    rearRightDoorOpen = (doorMask and 0x08) != 0 || (doorMask and 0x10) != 0,
                    trunkOpen = (doorMask and 0x10) != 0 || (doorMask and 0x08) != 0,
                    hoodOpen = (doorMask and 0x20) != 0
                )
                changed = true
            }
            if (extras.containsKey("fl_door")) {
                next = next.copy(
                    frontLeftDoorOpen = extras.getBoolean("fl_door", next.frontLeftDoorOpen),
                    frontRightDoorOpen = extras.getBoolean("fr_door", next.frontRightDoorOpen),
                    rearLeftDoorOpen = extras.getBoolean("rl_door", next.rearLeftDoorOpen),
                    rearRightDoorOpen = extras.getBoolean("rr_door", next.rearRightDoorOpen),
                    trunkOpen = extras.getBoolean("trunk", next.trunkOpen),
                    hoodOpen = extras.getBoolean("hood", next.hoodOpen)
                )
                changed = true
            }

            // Outside Temperature from Canbus Box
            if (extras.containsKey("outside_temp") || extras.containsKey("temp_out")) {
                val raw = extras.getFloat("outside_temp", extras.getFloat("temp_out", Float.NaN))
                if (!raw.isNaN() && raw in -40f..70f) {
                    next = next.copy(outsideTempC = raw)
                    changed = true
                }
            }

            // Climate / A/C status from Canbus Box
            if (extras.containsKey("ac_on")) {
                next = next.copy(
                    acCompressorOn = extras.getBoolean("ac_on", next.acCompressorOn),
                    acAutoMode = extras.getBoolean("ac_auto", next.acAutoMode),
                    acBlowerLevel = extras.getInt("fan_speed", next.acBlowerLevel).coerceIn(0, 7)
                )
                changed = true
            }

            if (changed) {
                next = next.copy(
                    sourceLabel = "کنباس باکس مانیتور (زنده ✓)",
                    decodedFramesCount = next.decodedFramesCount + 1,
                    doorPopupVisible = next.anyDoorOpen
                )
                latestState = next
                onBodyUpdate(next, null)
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun start() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply { canbusActions.forEach { addAction(it) } }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered = true
        }
    }

    fun stop() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(receiver) }
        receiverRegistered = false
    }

    fun setState(state: VehicleBodyState) {
        latestState = state
    }

    fun feedRawCanLine(rawLine: String) {
        val parsed = Peugeot206BodyCanDecoder.parseRawCanLine(rawLine) ?: return
        val (id, bytes) = parsed
        liveFrames[id] = bytes
        val res = Peugeot206BodyCanDecoder.decodeFrame(id, bytes, latestState)
        if (res.matched) {
            latestState = res.state
            onBodyUpdate(res.state, res.swcAction)
        }
    }

    fun captureLearningBaseline() {
        baselineFrames.clear()
        liveFrames.forEach { (k, v) -> baselineFrames[k] = v.copyOf() }
    }

    fun completeLearningSignal(signalKey: String, labelFa: String): LearnedCanRule? {
        val rule = Peugeot206BodyCanDecoder.detectChangedBit(baselineFrames, liveFrames, signalKey, labelFa)
        if (rule != null) {
            val updatedRules = latestState.learnedRules.filterNot { it.signalKey == signalKey } + rule
            latestState = latestState.copy(learnedRules = updatedRules, learningActive = false)
            onBodyUpdate(latestState, null)
        }
        return rule
    }
}
