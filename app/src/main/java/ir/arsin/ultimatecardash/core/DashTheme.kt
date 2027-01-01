package ir.arsin.ultimatecardash.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

/**
 * 6 bespoke automotive accent themes that dynamically transform all gauges,
 * dock highlights, active tiles, and on-screen glowing rotary rings.
 */
enum class DashAccentPreset(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val darkAccent: Color,
    val lightAccent: Color,
    val ringHex: Int
) {
    EMERALD("emerald", "Godwit Emerald", "زمردی گادویت", Color(0xFF7BC96A), Color(0xFF3D7B31), 0x7BC96A),
    CYAN("cyan", "Cyber Cyan", "فیروزه‌ای سایبری", Color(0xFF48E6FE), Color(0xFF00708A), 0x48E6FE),
    AMBER("amber", "AMG Amber", "کهربایی اسپرت", Color(0xFFFFC107), Color(0xFFB26A00), 0xFFC107),
    CRIMSON("crimson", "Track Crimson", "قرمز پیست", Color(0xFFFF5453), Color(0xFFC62828), 0xFF5453),
    ICE("ice", "Polestar Ice", "یخی پول‌استار", Color(0xFF93C5FD), Color(0xFF1D4ED8), 0x93C5FD),
    VIOLET("violet", "Hyper Violet", "بنفش نئون", Color(0xFFA855F7), Color(0xFF6D28D9), 0xA855F7);

    companion object {
        fun fromId(id: String): DashAccentPreset = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

/**
 * Exact TrailCurrent Godwit automotive design tokens (Day & OLED Night),
 * tuned for zero-GPU-cost crisp readability on 2GB+ Chinese Android 8+ head units.
 */
@Immutable
data class DashPalette(
    val dark: Boolean,
    val accentPreset: DashAccentPreset,
    val bg: Color,
    val screen: Color,
    val card: Color,
    val track: Color,
    val raise: Color,
    val line: Color,
    val tx: Color,
    val tx2: Color,
    val acc: Color,
    val onAcc: Color,
    val accSoft: Color,
    val heat: Color,
    val cool: Color,
    val warn: Color,
    val onAlert: Color,
    val chrome: Color,
    val btBlue: Color,
    val lime: Color,
    val shadows: Boolean
) {
    fun named(name: String): Color = when (name) {
        "acc" -> acc
        "heat" -> heat
        "cool" -> cool
        "warn" -> warn
        else -> tx
    }
}

fun buildDashPalette(dark: Boolean, preset: DashAccentPreset = DashAccentPreset.EMERALD): DashPalette {
    val acc = if (dark) preset.darkAccent else preset.lightAccent
    val accSoft = if (dark) acc.copy(alpha = 0.22f) else acc.copy(alpha = 0.16f)
    return if (dark) {
        DashPalette(
            dark = true,
            accentPreset = preset,
            bg = Color(0xFF000000),
            screen = Color(0xFF000000),
            card = Color(0xFF16181C),
            track = Color(0xFF252930),
            raise = Color(0xFF343942),
            line = Color(0xFF2E333D),
            tx = Color(0xFFFFFFFF),
            tx2 = Color(0xFF9EA6B2),
            acc = acc,
            onAcc = Color(0xFF040608),
            accSoft = accSoft,
            heat = Color(0xFFFF5453),
            cool = Color(0xFF48E6FE),
            warn = Color(0xFFFFC107),
            onAlert = Color(0xFF000000),
            chrome = Color(0xEB080A0D),
            btBlue = Color(0xFF48A8FE),
            lime = Color(0xFF74FE00),
            shadows = false
        )
    } else {
        DashPalette(
            dark = false,
            accentPreset = preset,
            bg = Color(0xFFF3F5F7),
            screen = Color(0xFFFFFFFF),
            card = Color(0xFFFFFFFF),
            track = Color(0xFFE7EBEF),
            raise = Color(0xFFFFFFFF),
            line = Color(0xFFCBD2D9),
            tx = Color(0xFF12161A),
            tx2 = Color(0xFF4B5563),
            acc = acc,
            onAcc = Color(0xFFFFFFFF),
            accSoft = accSoft,
            heat = Color(0xFFC62828),
            cool = Color(0xFF00708A),
            warn = Color(0xFF8A5A00),
            onAlert = Color(0xFFFFFFFF),
            chrome = Color(0xEEF3F5F7),
            btBlue = Color(0xFF1565C0),
            lime = Color(0xFF3D7B31),
            shadows = true
        )
    }
}

val DarkDashPalette = buildDashPalette(dark = true)
val LightDashPalette = buildDashPalette(dark = false)

val LocalDashPalette = staticCompositionLocalOf { DarkDashPalette }
val LocalPersianMode = staticCompositionLocalOf { false }

@Composable
fun ArsinDashTheme(
    dark: Boolean,
    accentPreset: DashAccentPreset = DashAccentPreset.EMERALD,
    persian: Boolean = false,
    fontScaleMultiplier: Float = 1.0f,
    uiDensityMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val palette = buildDashPalette(dark = dark, preset = accentPreset)
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density * uiDensityMultiplier.coerceIn(0.90f, 1.30f),
        fontScale = baseDensity.fontScale * fontScaleMultiplier.coerceIn(0.85f, 1.45f)
    )
    CompositionLocalProvider(
        LocalDashPalette provides palette,
        LocalPersianMode provides persian,
        LocalDensity provides scaledDensity,
        content = content
    )
}

/** Tabular numerals text style so speed/clock/temps never jitter horizontally */
fun tabularNumberStyle(
    sizeSp: Float,
    weight: FontWeight = FontWeight.Bold,
    color: Color = Color.Unspecified
) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    fontFeatureSettings = "tnum",
    color = color
)

/** Concise bilingual helper: returns Persian when FA mode is active, otherwise English */
@Composable
fun tr(en: String, fa: String): String = if (LocalPersianMode.current) fa else en

fun trSync(persian: Boolean, en: String, fa: String): String = if (persian) fa else en
