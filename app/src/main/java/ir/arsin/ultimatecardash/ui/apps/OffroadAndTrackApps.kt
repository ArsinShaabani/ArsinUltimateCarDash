package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.LocalPersianMode
import ir.arsin.ultimatecardash.core.RingEngine
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Live Off-Road Pitch & Roll Inclinometer + Camper Leveling Block Guide */
@Composable
fun LevelingApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val lvl = state.level
    val isLevel = abs(lvl.pitchDeg) <= 1.5f && abs(lvl.rollDeg) <= 1.5f

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Left Pitch Gauge
        InclinometerCard(
            title = tr("PITCH (FORE / AFT)", "شیب طولی (جلو / عقب)"),
            angleDeg = lvl.pitchDeg,
            accent = if (abs(lvl.pitchDeg) > 15f) p.heat else if (abs(lvl.pitchDeg) <= 1.5f) p.acc else p.cool,
            modifier = Modifier.weight(1f).fillMaxHeight()
        )

        // Center Bubble Level + Calibration
        DashCard(modifier = Modifier.weight(0.9f).fillMaxHeight(), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DashPill(
                    text = if (isLevel) tr("VEHICLE LEVEL", "خودرو تراز است") else tr("ADJUST LEVEL", "نیاز به تراز"),
                    backgroundColor = if (isLevel) p.acc else p.warn.copy(alpha = 0.25f),
                    foregroundColor = if (isLevel) p.onAcc else p.warn
                )

                // 2D Spirit Bubble Vial Canvas
                Canvas(modifier = Modifier.size(164.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f - 8f
                    drawCircle(p.track, r, c)
                    drawCircle(p.line, r, c, style = Stroke(2f))
                    drawCircle(p.line.copy(alpha = 0.6f), r * 0.45f, c, style = Stroke(1.5f))
                    drawLine(p.line.copy(alpha = 0.4f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
                    drawLine(p.line.copy(alpha = 0.4f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
                    val bx = c.x + (lvl.rollDeg / 20f).coerceIn(-0.85f, 0.85f) * r
                    val by = c.y + (lvl.pitchDeg / 20f).coerceIn(-0.85f, 0.85f) * r
                    drawCircle(if (isLevel) p.acc else p.cool, 16f, Offset(bx, by))
                }

                Text(
                    text = if (lvl.usingRealSensor) tr("Live IMU Sensor Active", "سنسور شتاب‌سنج فعال") else tr("IMU Waiting / Simulated", "در انتظار سنسور"),
                    color = p.tx2,
                    fontSize = 12.sp
                )

                DashActionButton(
                    label = tr("Zero / Calibrate", "صفر کردن تراز"),
                    icon = Icons.Rounded.CenterFocusStrong,
                    accent = true,
                    onClick = { vm.calibrateLevelZero() }
                )
            }
        }

        // Right Roll Gauge
        InclinometerCard(
            title = tr("ROLL (SIDE TILT)", "شیب عرضی (چپ / راست)"),
            angleDeg = lvl.rollDeg,
            accent = if (abs(lvl.rollDeg) > 15f) p.heat else if (abs(lvl.rollDeg) <= 1.5f) p.acc else p.cool,
            modifier = Modifier.weight(1f).fillMaxHeight()
        )
    }
}

@Composable
private fun InclinometerCard(title: String, angleDeg: Float, accent: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 26.dp) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.size(160.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 10f
                drawCircle(p.track, r, c)
                drawArc(accent.copy(alpha = 0.25f), 0f, 360f, false, style = Stroke(8f))
                rotate(degrees = angleDeg, pivot = c) {
                    drawLine(accent, Offset(c.x - r + 14f, c.y), Offset(c.x + r - 14f, c.y), strokeWidth = 6f, cap = StrokeCap.Round)
                    // Minimal vehicle silhouette box
                    drawRect(
                        color = p.tx.copy(alpha = 0.2f),
                        topLeft = Offset(c.x - 36f, c.y - 24f),
                        size = androidx.compose.ui.geometry.Size(72f, 22f)
                    )
                }
            }
            Text(
                text = "%+.1f°".format(angleDeg),
                style = tabularNumberStyle(34f, FontWeight.ExtraBold, accent)
            )
        }
    }
}

/** Real GPS Performance & Drag Strip Telemetry (0-100 km/h, 0-60 mph, 1/4 Mile, G-Force Trace) */
@Composable
fun TrackDragApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val t = state.track

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Left Speed & Drag Tree Card
        DashCard(modifier = Modifier.weight(0.95f).fillMaxHeight(), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DashPill(
                    text = when {
                        t.running -> "RUN ACTIVE · ${"%.2f".format(t.elapsedSec)}s"
                        t.armed -> "ARMED · LAUNCH WHEN READY"
                        else -> "GPS DRAG TELEMETRY"
                    },
                    backgroundColor = when {
                        t.running -> p.acc
                        t.armed -> p.warn
                        else -> p.track
                    },
                    foregroundColor = if (t.running || t.armed) Color.Black else p.tx,
                    icon = Icons.Rounded.Flag
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${t.currentSpeedKmh.roundToInt()}", style = tabularNumberStyle(68f, FontWeight.ExtraBold, p.tx))
                    Text("km/h · ${"%.2f".format(t.currentG)} G", color = p.cool, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashActionButton(
                        label = if (t.armed) tr("Armed...", "آماده حرکت...") else tr("Arm 0-100", "آماده تست"),
                        icon = Icons.Rounded.Flag,
                        accent = true,
                        modifier = Modifier.weight(1f),
                        onClick = { vm.armDragTimer() }
                    )
                    DashActionButton(
                        label = tr("Reset", "ریست"),
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(0.75f),
                        onClick = { vm.resetDragTimer() }
                    )
                }
            }
        }

        // Right Split Times & Speed Trace Graph
        Column(modifier = Modifier.weight(1.15f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TrackSplitCard("0–60 mph", t.zeroToSixtySec?.let { "%.2fs".format(it) } ?: "--", p.cool, Modifier.weight(1f))
                TrackSplitCard("0–100 km/h", t.zeroToHundredSec?.let { "%.2fs".format(it) } ?: "--", p.acc, Modifier.weight(1f))
                TrackSplitCard("1/4 MILE", t.quarterMileSec?.let { "%.2fs".format(it) } ?: "--", p.warn, Modifier.weight(1f))
                TrackSplitCard("BEST 0-100", t.bestZeroToHundredSec?.let { "%.2fs".format(it) } ?: "--", p.heat, Modifier.weight(1f))
            }

            DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 24.dp) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("SPEED TRACE", "نمودار سرعت"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Peak: ${t.peakSpeedKmh.roundToInt()} km/h · ${"%.2f".format(t.peakG)}G", color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Grid lines
                        for (i in 0..3) {
                            val y = size.height * (i / 3f)
                            drawLine(p.line.copy(alpha = 0.4f), Offset(0f, y), Offset(size.width, y), 1f)
                        }
                        val pts = if (t.speedHistory.size >= 2) t.speedHistory else listOf(0f, 18f, 42f, 67f, 88f, 102f, 114f)
                        val maxV = (pts.maxOrNull() ?: 120f).coerceAtLeast(100f)
                        val path = Path()
                        pts.forEachIndexed { idx, v ->
                            val x = size.width * (idx / (pts.size - 1).coerceAtLeast(1).toFloat())
                            val y = size.height - (v / maxV) * (size.height - 8f)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = p.acc, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackSplitCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 18.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(value, style = tabularNumberStyle(22f, FontWeight.ExtraBold, color))
        }
    }
}

/** Auxiliary Lights & TrailCurrent Relay Control Panel */
@Composable
fun LightsApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    val totalAmps = state.auxLights.sumOf { it.amps.toDouble() }.toFloat()

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr("Auxiliary Lights & Relays", "کنترل چراغ‌ها و رله‌های کمکی"), color = p.tx, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("TrailCurrent CAN / ESP32 Relay · Load: ${"%.1f".format(totalAmps)} A", color = p.tx2, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashActionButton(label = tr("All On", "همه روشن"), accent = true, height = 42.dp, onClick = { vm.setAllLights(true) })
                DashActionButton(label = tr("All Off", "همه خاموش"), danger = true, height = 42.dp, onClick = { vm.setAllLights(false) })
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.auxLights) { ch ->
                DashCard(
                    radius = 22.dp,
                    backgroundColor = if (ch.on) p.accSoft else p.card,
                    borderColor = if (ch.on) p.acc else p.line,
                    onClick = { vm.toggleLightChannel(ch.id) }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = if (ch.on) p.warn else p.tx2, modifier = Modifier.size(28.dp))
                            Text(
                                text = if (ch.on) "${ch.brightness}%" else "OFF",
                                style = tabularNumberStyle(15f, FontWeight.ExtraBold, if (ch.on) p.acc else p.tx2)
                            )
                        }
                        Text(if (fa) ch.nameFa else ch.nameEn, color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = ch.brightness.toFloat(),
                            onValueChange = { vm.setLightBrightness(ch.id, it.roundToInt()) },
                            valueRange = 10f..100f,
                            colors = SliderDefaults.colors(thumbColor = p.warn, activeTrackColor = p.warn, inactiveTrackColor = p.track)
                        )
                    }
                }
            }
        }
    }
}

/** Interactive HSV Cabin Ambient RGB Wheel (synced to Rotary Dial LED Rings & CAN 0x6F0) */
@Composable
fun AmbientApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val curHex = RingEngine.hsv(state.ambientHue, state.ambientSat)
    val curCol = Color(0xFF000000L or curHex.toLong())

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Interactive Hue Ring Canvas
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(250.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val angle = ((Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())) + 450.0) % 360.0).toFloat()
                                val dist = (hypot((offset.x - cx).toDouble(), (offset.y - cy).toDouble()) / (size.width / 2f)).toFloat().coerceIn(0f, 1f)
                                vm.setAmbientHue(angle)
                                vm.setAmbientSaturation(dist)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val offset = change.position
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val angle = ((Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())) + 450.0) % 360.0).toFloat()
                                val dist = (hypot((offset.x - cx).toDouble(), (offset.y - cy).toDouble()) / (size.width / 2f)).toFloat().coerceIn(0f, 1f)
                                vm.setAmbientHue(angle)
                                vm.setAmbientSaturation(dist)
                            }
                        }
                ) {
                    val sweep = Brush.sweepGradient(
                        listOf(
                            Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    )
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f - 14f
                    drawCircle(brush = sweep, radius = r, center = c, style = Stroke(width = 34f))
                    drawCircle(color = if (state.ambientOn) curCol else p.track, radius = r - 38f, center = c)
                }
            }
        }

        // Right Controls & Presets
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(tr("Cabin Ambient RGB", "نورپردازی محیطی کابین"), color = p.tx, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${RingEngine.colourName(state.ambientHue, state.ambientSat)} · CAN 0x6F0 & Dial Rings Synced",
                            color = curCol,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    DashActionButton(
                        label = if (state.ambientOn) "ON" else "OFF",
                        icon = Icons.Rounded.PowerSettingsNew,
                        accent = state.ambientOn,
                        onClick = { vm.toggleAmbient() }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${tr("Brightness", "روشنایی")}: ${state.ambientBrightness}%", color = p.tx2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = state.ambientBrightness.toFloat(),
                        onValueChange = { vm.setAmbientBrightness(it.roundToInt()) },
                        valueRange = 5f..100f,
                        colors = SliderDefaults.colors(thumbColor = curCol, activeTrackColor = curCol, inactiveTrackColor = p.track)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val presets = listOf(132f to "Emerald", 190f to "Cyan", 32f to "Amber", 0f to "Crimson", 275f to "Violet")
                    presets.forEach { (h, name) ->
                        val col = Color(0xFF000000L or RingEngine.hsv(h, 0.9f).toLong())
                        DashPill(
                            text = name,
                            backgroundColor = col.copy(alpha = 0.22f),
                            foregroundColor = col,
                            onClick = { vm.setAmbientHue(h); vm.setAmbientSaturation(0.9f) }
                        )
                    }
                }
            }
        }
    }
}
