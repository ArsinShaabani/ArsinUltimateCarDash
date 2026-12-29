package ir.arsin.ultimatecardash.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Exact TrailCurrent Godwit automotive design tokens (Day & OLED Night),
 * tuned for zero-GPU-cost crisp readability on 2GB+ Chinese Android 8+ head units.
 */
@Immutable
data class DashPalette(
    val dark: Boolean,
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

val DarkDashPalette = DashPalette(
    dark = true,
    bg = Color(0xFF000000),
    screen = Color(0xFF000000),
    card = Color(0xFF1A1A1A),
    track = Color(0xFF2A2A2A),
    raise = Color(0xFF3A3A3A),
    line = Color(0xFF3A3A3A),
    tx = Color(0xFFFFFFFF),
    tx2 = Color(0xFFAAAAAA),
    acc = Color(0xFF7BC96A),
    onAcc = Color(0xFF000000),
    accSoft = Color(0x3D52A441),
    heat = Color(0xFFFF5453),
    cool = Color(0xFF48E6FE),
    warn = Color(0xFFFFC107),
    onAlert = Color(0xFF000000),
    chrome = Color(0xE80A0A0A),
    btBlue = Color(0xFF48A8FE),
    lime = Color(0xFF74FE00),
    shadows = false
)

val LightDashPalette = DashPalette(
    dark = false,
    bg = Color(0xFFF5F5F5),
    screen = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    track = Color(0xFFEBEBEB),
    raise = Color(0xFFFFFFFF),
    line = Color(0xFFCACACA),
    tx = Color(0xFF1A1A1A),
    tx2 = Color(0xFF4A4A4A),
    acc = Color(0xFF3D7B31),
    onAcc = Color(0xFFFFFFFF),
    accSoft = Color(0xFFDCEDD9),
    heat = Color(0xFFC62828),
    cool = Color(0xFF00708A),
    warn = Color(0xFF8A5A00),
    onAlert = Color(0xFFFFFFFF),
    chrome = Color(0xEBF5F5F5),
    btBlue = Color(0xFF1565C0),
    lime = Color(0xFF3D7B31),
    shadows = true
)

val LocalDashPalette = staticCompositionLocalOf { DarkDashPalette }
val LocalPersianMode = staticCompositionLocalOf { false }

@Composable
fun ArsinDashTheme(
    dark: Boolean,
    persian: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (dark) DarkDashPalette else LightDashPalette
    CompositionLocalProvider(
        LocalDashPalette provides palette,
        LocalPersianMode provides persian,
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
