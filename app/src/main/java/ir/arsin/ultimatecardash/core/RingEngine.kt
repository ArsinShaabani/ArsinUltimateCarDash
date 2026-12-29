package ir.arsin.ultimatecardash.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Direct Kotlin port of TrailCurrent Godwit's `hmi/qml/Ring.js`.
 * Computes 5 premultiplied RGB LED colors (at -144, -72, 0, 72, 144 deg)
 * for both the virtual on-screen encoder indicators and physical USB HID dials.
 */
object RingEngine {

    val POS = intArrayOf(-144, -72, 0, 72, 144)

    const val COOL = 0x48E6FE
    const val WARM = 0xFF5453
    const val NEU = 0xEBEBEB
    const val GREEN = 0x7BC96A
    const val LIME = 0x74FE00
    const val AMBER = 0xFFC107
    const val RED = 0xFF5453
    const val CYAN = 0x48E6FE
    const val BLUE = 0x48A8FE
    const val WHITE = 0xFFFFFF

    data class Rgb(val r: Int, val g: Int, val b: Int) {
        fun toArgbInt(): Int = (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
    }

    data class LedSample(val colorHex: Int, val alpha: Float)

    data class RingFx(
        val pressTime: Float? = null,
        val detentIndex: Int? = null,
        val detentTime: Float? = null,
        val bumpDir: Int? = null,
        val bumpTime: Float? = null,
        val holdColor: Int? = null,
        val holdTime: Float? = null
    )

    fun clamp(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))

    fun hexToRgb(hex: Int): Rgb = Rgb(
        r = (hex shr 16) and 0xFF,
        g = (hex shr 8) and 0xFF,
        b = hex and 0xFF
    )

    fun mix(a: Int, b: Int, t: Float): Int {
        val ca = hexToRgb(a)
        val cb = hexToRgb(b)
        val tt = clamp(t, 0f, 1f)
        val r = (ca.r + (cb.r - ca.r) * tt).roundToInt()
        val g = (ca.g + (cb.g - ca.g) * tt).roundToInt()
        val bl = (ca.b + (cb.b - ca.b) * tt).roundToInt()
        return (r shl 16) or (g shl 8) or bl
    }

    val WARMW = mix(WHITE, AMBER, 0.35f)

    fun angleDiff(a: Float, b: Float): Float = abs(((a - b) % 360f + 540f) % 360f - 180f)

    fun pulse(tSec: Float, hz: Float): Float = 0.5f + 0.5f * sin(tSec * PI * 2.0 * hz).toFloat()

    fun fill5(level: Float, colorHex: Int, dim: Float = 0.05f): (Int, Float) -> LedSample = { k, _ ->
        val a = clamp(level * 5f - k, 0f, 1f)
        LedSample(colorHex, max(a, dim))
    }

    fun mark5(pos: Float, colorHex: Int, dim: Float = 0.05f): (Int, Float) -> LedSample = { k, _ ->
        val a = max(0f, 1f - abs(pos * 4f - k))
        LedSample(colorHex, if (a > 0.02f) a else dim)
    }

    fun dir5(dirDeg: Float, colorHex: Int, dim: Float = 0.04f): (Int, Float) -> LedSample = { k, _ ->
        val a = max(0f, 1f - angleDiff(POS[k].toFloat(), dirDeg) / 72f)
        LedSample(colorHex, if (a > 0.02f) a else dim)
    }

    fun comet5(k: Int, tSec: Float, revPerSec: Float): Float {
        val h = ((tSec * revPerSec * 360f) % 360f + 360f) % 360f
        val th = ((POS[k] + 360) % 360).toFloat()
        val d = if (revPerSec >= 0f) ((h - th + 360f) % 360f) else ((th - h + 360f) % 360f)
        return if (d < 150f) 1f - d / 150f else 0f
    }

    fun allC(colorHex: Int, alpha: Float): (Int, Float) -> LedSample = { _, _ ->
        LedSample(colorHex, alpha)
    }

    /** Ambient HSV -> RGB (hue 0..360, saturation 0..1 at full value) */
    fun hsv(h: Float, s: Float): Int {
        val hh = (((h % 360f) + 360f) % 360f) / 60f
        val c = clamp(s, 0f, 1f)
        val x = c * (1f - abs(hh % 2f - 1f))
        val m = 1f - c
        val (rf, gf, bf) = when (floor(hh).toInt() % 6) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    private val HUE_NAMES = listOf(
        12 to "Red", 38 to "Orange", 50 to "Amber", 68 to "Yellow",
        95 to "Lime", 150 to "Green", 175 to "Teal", 200 to "Cyan",
        222 to "Sky Blue", 252 to "Blue", 272 to "Indigo", 292 to "Violet",
        318 to "Purple", 338 to "Magenta", 352 to "Pink", 360 to "Red"
    )

    fun colourName(h: Float, s: Float): String {
        if (s < 0.12f) return "White"
        val hh = ((h % 360f) + 360f) % 360f
        val base = HUE_NAMES.firstOrNull { hh < it.first }?.second ?: "Red"
        return if (s < 0.45f) "Soft $base" else base
    }

    fun gradTemp(t: Float): Int =
        if (t < 0.5f) mix(COOL, NEU, t * 2f) else mix(NEU, WARM, (t - 0.5f) * 2f)

    fun signalColor(s: Float): Int =
        if (s < 0.5f) mix(RED, AMBER, s * 2f) else mix(AMBER, LIME, (s - 0.5f) * 2f)

    fun urgencyColor(u: Float): Int = when {
        u < 0.5f -> mix(CYAN, LIME, u * 2f)
        u < 0.85f -> mix(LIME, AMBER, (u - 0.5f) / 0.35f)
        else -> mix(AMBER, mix(AMBER, RED, 0.45f), (u - 0.85f) / 0.15f)
    }

    /**
     * Composites one 5-LED frame with press, detent, end-stop bump and hold-sweep FX.
     */
    fun frame(
        spec: ((Int, Float) -> LedSample?)?,
        fx: RingFx,
        tSec: Float,
        gain: Float = 1f
    ): List<Rgb> {
        val out = ArrayList<Rgb>(5)
        for (k in 0 until 5) {
            val base = spec?.invoke(k, tSec)
            var c: Int? = base?.colorHex
            var a: Float = base?.alpha ?: 0f

            fx.pressTime?.let { pt ->
                val q = 1f - (tSec - pt) / 0.3f
                if (q > 0f) {
                    c = if (c != null) mix(c!!, WHITE, q * 0.7f) else WHITE
                    a = max(a, q * 0.9f)
                }
            }
            if (fx.detentIndex == k && fx.detentTime != null) {
                val q2 = 1f - (tSec - fx.detentTime) / 0.22f
                if (q2 > 0f) {
                    c = if (c != null) mix(c!!, WHITE, q2 * 0.8f) else WHITE
                    a = max(a, q2)
                }
            }
            if (fx.bumpDir != null && fx.bumpTime != null && k == (if (fx.bumpDir > 0) 4 else 0)) {
                val q3 = 1f - (tSec - fx.bumpTime) / 0.45f
                if (q3 > 0f) {
                    c = RED
                    a = max(a, q3)
                }
            }
            if (fx.holdColor != null && fx.holdTime != null) {
                val p = (tSec - fx.holdTime) / 0.43f
                if (p > 0f && k < p * 5f) {
                    c = fx.holdColor
                    a = 1f
                }
            }

            val finalAlpha = if (c != null && a > 0.02f) clamp(a * gain, 0f, 1f) else 0f
            if (finalAlpha <= 0f) {
                out.add(Rgb(0, 0, 0))
            } else {
                val rgb = hexToRgb(c!!)
                out.add(
                    Rgb(
                        (rgb.r * finalAlpha).roundToInt(),
                        (rgb.g * finalAlpha).roundToInt(),
                        (rgb.b * finalAlpha).roundToInt()
                    )
                )
            }
        }
        return out
    }
}
