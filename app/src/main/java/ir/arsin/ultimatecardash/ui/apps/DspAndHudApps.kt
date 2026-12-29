package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.roundToInt

/**
 * Built-in Native Android 8+ 5-Band Car Audio DSP Equalizer, Bass Boost & 3D Virtualizer.
 */
@Composable
fun AudioDspApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val dsp = state.dsp
    val freqLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    val presets = listOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Balanced" to listOf(2, 1, 0, 2, 3),
        "Bass Heavy" to listOf(9, 6, 1, 2, 4),
        "Vocal Clear" to listOf(-2, 1, 6, 5, 2),
        "Rock" to listOf(6, 3, -1, 4, 7),
        "Night Lounge" to listOf(4, 2, 0, -2, -3)
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header bar + Presets + MCU DSP Bridge
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.GraphicEq, null, tint = p.acc, modifier = Modifier.size(26.dp))
                Column {
                    Text(tr("Car Audio DSP Equalizer", "اکولایزر دیجیتال خودرو (DSP)"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(tr("5-Band Native Android AudioFX + Bass Boost + 3D Stage", "اکولایزر ۵ بانده + تقویت بیس + صدای سه‌بعدی"), color = p.tx2, fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Switch(
                    checked = dsp.enabled,
                    onCheckedChange = { vm.setDspEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = p.onAcc, checkedTrackColor = p.acc)
                )
                DashActionButton(
                    label = tr("Native MCU DSP", "اکولایزر داخلی مانیتور"),
                    icon = Icons.Rounded.Equalizer,
                    height = 40.dp,
                    onClick = { vm.launchNativeDsp() }
                )
            }
        }

        // Preset strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { (name, curve) ->
                val active = dsp.presetName == name
                DashPill(
                    text = name,
                    backgroundColor = if (active) p.acc else p.track,
                    foregroundColor = if (active) p.onAcc else p.tx,
                    onClick = { vm.applyDspPreset(name, curve) }
                )
            }
        }

        // Main EQ Curve + 5 Band Sliders + Bass/3D Stage Side Card
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DashCard(modifier = Modifier.weight(1.35f).fillMaxHeight(), radius = 24.dp) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    // Live glowing frequency response curve
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        val midY = size.height / 2f
                        drawLine(p.line.copy(alpha = 0.5f), Offset(0f, midY), Offset(size.width, midY), 1.5f)
                        val path = Path()
                        dsp.bandsDb.forEachIndexed { idx, db ->
                            val x = size.width * ((idx + 0.5f) / dsp.bandsDb.size.toFloat())
                            val y = midY - (db / 12f) * (size.height * 0.42f)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = if (dsp.enabled) p.acc else p.tx2, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                        dsp.bandsDb.forEachIndexed { idx, db ->
                            val x = size.width * ((idx + 0.5f) / dsp.bandsDb.size.toFloat())
                            val y = midY - (db / 12f) * (size.height * 0.42f)
                            drawCircle(if (dsp.enabled) p.cool else p.tx2, 6f, Offset(x, y))
                        }
                    }

                    // 5 Frequency Band Sliders
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        freqLabels.forEachIndexed { idx, freq ->
                            val db = dsp.bandsDb.getOrElse(idx) { 0 }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(freq, color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
                                Slider(
                                    value = db.toFloat(),
                                    onValueChange = { vm.setDspBand(idx, it.roundToInt()) },
                                    valueRange = -12f..12f,
                                    enabled = dsp.enabled,
                                    colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.track),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                )
                                Text(
                                    text = "%+d dB".format(db),
                                    style = tabularNumberStyle(12f, FontWeight.Bold, if (db > 0) p.acc else p.tx),
                                    modifier = Modifier.width(52.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right Bass Boost & 3D Stage Card
            DashCard(modifier = Modifier.weight(0.65f).fillMaxHeight(), radius = 24.dp) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("BASS BOOST", "تقویت بیس (Sub)"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${dsp.bassBoostPct}%", style = tabularNumberStyle(32f, FontWeight.ExtraBold, p.acc))
                        Slider(
                            value = dsp.bassBoostPct.toFloat(),
                            onValueChange = { vm.setDspBassBoost(it.roundToInt()) },
                            valueRange = 0f..100f,
                            enabled = dsp.enabled,
                            colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.track)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("3D STAGE SURROUND", "صدای فراگیر ۳بعدی"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${dsp.virtualizerPct}%", style = tabularNumberStyle(32f, FontWeight.ExtraBold, p.cool))
                        Slider(
                            value = dsp.virtualizerPct.toFloat(),
                            onValueChange = { vm.setDspVirtualizer(it.roundToInt()) },
                            valueRange = 0f..100f,
                            enabled = dsp.enabled,
                            colors = SliderDefaults.colors(thumbColor = p.cool, activeTrackColor = p.cool, inactiveTrackColor = p.track)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure OLED Black Windshield Night Head-Up Display (HUD) with 1-tap horizontal mirror flip.
 * Reflects crisp Speed, RPM Bar, Gear, Instant Fuel (L/100km), Coolant Warning & Next Turn onto glass!
 */
@Composable
fun WindshieldHudApp(state: DashUiState, vm: DashViewModel) {
    val hud = state.hud
    val hudColors = listOf(Color(0xFF7BC96A), Color(0xFF48E6FE), Color(0xFFFFC107), Color(0xFFFF5453))
    val hudCol = hudColors[hud.colorIndex.coerceIn(0, hudColors.lastIndex)]
    val rawKmh = if (state.obd.connected) state.obd.speedKmh.toFloat() else state.gps.speedKmh
    val shownSpd = if (state.metricUnits) rawKmh.roundToInt() else (rawKmh * 0.621371f).roundToInt()
    val rpmFrac = (state.obd.rpm / 6800f).coerceIn(0.05f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        // Horizontally mirrored OLED projection block
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .graphicsLayer(scaleX = if (hud.mirroredForWindshield) -1f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Segmented high-visibility RPM shift bar
            if (hud.showRpmBar) {
                Canvas(modifier = Modifier.fillMaxWidth(0.75f).height(24.dp)) {
                    val segs = 22
                    val gap = 6f
                    val segW = (size.width - gap * (segs - 1)) / segs
                    val lit = (rpmFrac * segs).roundToInt()
                    for (i in 0 until segs) {
                        val c = when {
                            i >= lit -> Color(0xFF1A1A1A)
                            i >= 18 -> Color(0xFFFF5453)
                            i >= 14 -> Color(0xFFFFC107)
                            else -> hudCol
                        }
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(i * (segW + gap), 0f),
                            size = androidx.compose.ui.geometry.Size(segW, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                    }
                }
            }

            // Giant high-contrast speed + gear + coolant + fuel
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                Text(
                    text = "$shownSpd",
                    style = tabularNumberStyle(148f, FontWeight.ExtraBold, if (state.speedWarningActive) Color(0xFFFF5453) else hudCol)
                )
                Column(modifier = Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (state.metricUnits) "KM/H" else "MPH", color = hudCol.copy(alpha = 0.75f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("GEAR ${state.obd.gear} · ${state.obd.rpm} RPM", style = tabularNumberStyle(22f, FontWeight.Bold, hudCol))
                    Text(
                        "${state.obd.coolantTempC}°C · ${"%.1f".format(state.obd.batteryVolts)}V · ${"%.1f".format(state.obd.instantFuelLPer100)} L/100",
                        style = tabularNumberStyle(18f, FontWeight.SemiBold, hudCol.copy(alpha = 0.85f))
                    )
                }
            }

            // Active turn-by-turn cue if navigating
            if (hud.showNavCue && state.activeRoute != null) {
                val r = state.activeRoute
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Navigation, null, tint = Color(0xFF48E6FE), modifier = Modifier.size(34.dp))
                    Text(
                        text = "${r.nextDistMeters} m · ${r.nextStreet}",
                        style = tabularNumberStyle(28f, FontWeight.ExtraBold, Color(0xFF48E6FE))
                    )
                }
            }
        }

        // Subtle bottom-edge controls (always un-mirrored so driver can tap easily)
        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashPill(
                text = if (hud.mirroredForWindshield) tr("Mirror Mode: ON", "حالت آینه‌ای شیشه: روشن") else tr("Mirror Mode: OFF", "حالت عادی"),
                backgroundColor = Color(0xFF1A1A1A),
                foregroundColor = hudCol,
                icon = Icons.Rounded.Flip,
                onClick = { vm.toggleHudMirror() }
            )
            DashPill(
                text = tr("HUD Color", "رنگ HUD"),
                backgroundColor = Color(0xFF1A1A1A),
                foregroundColor = hudCol,
                icon = Icons.Rounded.Palette,
                onClick = { vm.cycleHudColor() }
            )
            DashPill(
                text = tr("Exit HUD", "خروج از HUD"),
                backgroundColor = Color(0xFF261414),
                foregroundColor = Color(0xFFFF5453),
                icon = Icons.Rounded.Close,
                onClick = { vm.openApp(DashAppId.HOME) }
            )
        }
    }
}
