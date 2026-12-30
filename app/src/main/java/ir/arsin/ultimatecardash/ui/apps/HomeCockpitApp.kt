package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.OnScreenKnobsMode
import ir.arsin.ultimatecardash.core.SpeedometerStyle
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import ir.arsin.ultimatecardash.ui.chrome.OnScreenRotaryDial
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Flagship Luxury OLED Split-Cockpit Dashboard (v2.0.0):
 * Pixel-faithful to the flagship preview:
 * - Twin machined knurled haptic rotary dials with glowing 5-LED bezels
 * - Hero dual-arc bloom Speedometer + RPM Tachometer Cluster
 * - Live Vector Mini-Map Navigation Card with glowing route path
 * - Now Playing Glass Card with neon spectrum artwork badge
 * - Top-glowing Telemetry Tiles (TPMS / OBD & Battery / Trip & Sport / Quick Actions)
 */
@Composable
fun HomeCockpitApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val showSideKnobs = state.onScreenKnobsMode == OnScreenKnobsMode.PINNED_COCKPIT

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Machined Rotary Dial (Volume / Mute / Voice)
        if (showSideKnobs) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.width(172.dp)
            ) {
                OnScreenRotaryDial(
                    knob = state.leftKnob,
                    hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                    onTurn = { vm.actKnob(0, "turn", it) },
                    onPress = { vm.actKnob(0, "press") },
                    onHold = { vm.actKnob(0, "hold") },
                    size = 166.dp
                )
                DashPill(
                    text = tr("Voice", "فرمان صوتی"),
                    backgroundColor = Color(0xFF101914),
                    foregroundColor = p.acc,
                    borderColor = p.acc.copy(alpha = 0.35f),
                    icon = Icons.Rounded.Mic,
                    onClick = { vm.startVoiceAssistant() }
                )
            }
        }

        // Center Flagship Bento Cockpit Grid
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Hero Instrument Cluster (Glowing Dual-Arc Speed + RPM + Drive Mode)
            SpeedometerClusterCard(
                state = state,
                onCycleStyle = { vm.cycleSpeedometerStyle() },
                onOpenSport = { vm.openApp(DashAppId.SPORT) },
                modifier = Modifier.weight(1.06f).fillMaxHeight()
            )

            // 2. Center Stack: Live Vector Mini-Map Nav Card + Now Playing Glass Card
            Column(
                modifier = Modifier.weight(1.02f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Vector Mini-Map Navigation Card
                DashCard(
                    modifier = Modifier.fillMaxWidth().weight(1.08f),
                    radius = 22.dp,
                    borderColor = if (state.activeRoute != null) p.cool.copy(alpha = 0.6f) else null,
                    onClick = { vm.openApp(DashAppId.NAV) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Navigation, null, tint = p.acc, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.activeRoute != null) tr("ACTIVE ROUTE", "مسیر فعال") else "MAPLIBRE NAV",
                                    color = p.cool,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.0.sp
                                )
                                Text(
                                    text = state.activeRoute?.let { "${it.nextDistMeters} m · ${it.nextStreet}" }
                                        ?: tr("350 m · Vector Map Ready", "نقشه آفلاین و آنلاین آماده"),
                                    color = p.tx,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Lightweight Hardware-Accelerated Vector Road Mini-Preview Canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A0D12))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                // Dark subtle city road grid lines
                                val roadCol = Color(0xFF1F2733)
                                drawLine(roadCol, Offset(w * 0.10f, h * 0.92f), Offset(w * 0.34f, h * 0.12f), strokeWidth = 5f)
                                drawLine(roadCol, Offset(w * 0.05f, h * 0.52f), Offset(w * 0.95f, h * 0.42f), strokeWidth = 5f)
                                drawLine(roadCol, Offset(w * 0.72f, h * 0.95f), Offset(w * 0.86f, h * 0.10f), strokeWidth = 4f)
                                drawLine(roadCol, Offset(w * 0.25f, h * 0.22f), Offset(w * 0.92f, h * 0.18f), strokeWidth = 3.5f)

                                // Glowing cyan navigation route path
                                val routePath = Path().apply {
                                    moveTo(w * 0.48f, h * 0.92f)
                                    lineTo(w * 0.48f, h * 0.46f)
                                    lineTo(w * 0.78f, h * 0.36f)
                                    lineTo(w * 0.82f, h * 0.08f)
                                }
                                drawPath(
                                    routePath,
                                    color = p.cool.copy(alpha = 0.26f),
                                    style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    routePath,
                                    color = p.cool,
                                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )

                                // Glowing Emerald GPS Arrowhead
                                val arrow = Path().apply {
                                    moveTo(w * 0.48f, h * 0.58f)
                                    lineTo(w * 0.42f, h * 0.76f)
                                    lineTo(w * 0.48f, h * 0.71f)
                                    lineTo(w * 0.54f, h * 0.76f)
                                    close()
                                }
                                drawPath(arrow, color = p.acc)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.activeRoute?.let { "${"%.1f".format(it.distanceKm)} km · ${it.etaMinutes} min" }
                                    ?: "${state.gps.altitudeM.roundToInt()}m · ${state.gps.satellites} sats",
                                style = tabularNumberStyle(11f, FontWeight.SemiBold, p.tx2)
                            )
                            Text(
                                text = "${state.gps.bearingDeg.roundToInt()}°",
                                style = tabularNumberStyle(11f, FontWeight.Bold, p.cool)
                            )
                        }
                    }
                }

                // Now Playing Media Glass Card
                val curTrack = state.tracks.getOrNull(state.currentTrackIndex)
                DashCard(
                    modifier = Modifier.fillMaxWidth().weight(0.84f),
                    radius = 22.dp,
                    onClick = { vm.openApp(DashAppId.MEDIA) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("NOW PLAYING", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Neon synth spectrum cover art badge
                            Canvas(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFF0A0D14))
                            ) {
                                val bars = listOf(0.45f, 0.85f, 0.62f, 0.95f, 0.52f)
                                val bw = size.width / 7f
                                bars.forEachIndexed { idx, frac ->
                                    val bh = size.height * frac * 0.72f
                                    drawLine(
                                        brush = Brush.verticalGradient(listOf(p.cool, p.acc)),
                                        start = Offset(bw * (idx + 1.4f), size.height - 6f),
                                        end = Offset(bw * (idx + 1.4f), size.height - 6f - bh),
                                        strokeWidth = bw * 0.62f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = curTrack?.title ?: tr("Media Player", "پخش‌کننده موزیک"),
                                    color = p.tx,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = curTrack?.artist ?: "Local & USB Audio",
                                    color = p.tx2,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(p.track.copy(alpha = 0.7f)).clickable { vm.prevTrack() },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.SkipPrevious, null, tint = p.tx, modifier = Modifier.size(20.dp)) }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(p.acc, p.acc.copy(alpha = 0.8f))))
                                    .clickable { vm.togglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (state.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    null,
                                    tint = p.onAcc,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(p.track.copy(alpha = 0.7f)).clickable { vm.nextTrack() },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.SkipNext, null, tint = p.tx, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }

            // 3. Right Top-Glow Telemetry Stack (TPMS / OBD & Battery / Sport & Trip + 4 Quick Pro Launchers)
            Column(
                modifier = Modifier.weight(0.84f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val minPsi = state.tpms.tires.minOfOrNull { it.psi } ?: 32f
                val tpmsOk = minPsi >= state.tpms.lowPsiThreshold
                QuickTelemetryTile(
                    icon = Icons.Rounded.TireRepair,
                    title = tr("TPMS", "باد لاستیک"),
                    value = if (tpmsOk) "${"%.1f".format(minPsi)} PSI" else "LOW PSI!",
                    accent = if (tpmsOk) p.acc else p.heat,
                    onClick = { vm.openApp(DashAppId.TPMS) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickTelemetryTile(
                    icon = Icons.Rounded.Thermostat,
                    title = tr("OBD / Battery", "دما و باتری"),
                    value = "${state.obd.coolantTempC}°C · ${"%.1f".format(state.obd.batteryVolts)}V",
                    accent = p.cool,
                    onClick = { vm.openApp(DashAppId.DIAG) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickTelemetryTile(
                    icon = if (state.body.anyDoorOpen) Icons.Rounded.DirectionsCar else Icons.Rounded.LocalGasStation,
                    title = if (state.body.anyDoorOpen) tr("DOOR OPEN!", "درب خودرو باز است!") else tr("Trip A · ${state.sport.driveMode.labelEn}", "سفر · ${state.sport.driveMode.labelFa}"),
                    value = if (state.body.anyDoorOpen) tr("Check Doors", "بررسی درب‌ها") else "${"%.1f".format(state.trip.tripAKm)} km",
                    accent = if (state.body.anyDoorOpen) p.heat else p.warn,
                    onClick = { vm.openApp(if (state.body.anyDoorOpen) DashAppId.DIAG else DashAppId.SPORT) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                // 4 Flagship Quick Action Squares: CarPlay, Sport+ Tune, Persian Diag, Kiosk/Theme
                Row(modifier = Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    MiniSquareAction(
                        icon = Icons.Rounded.CastConnected,
                        active = state.carPlay.airCastRunning || state.carPlay.carlinkitStreaming,
                        activeColor = p.cool,
                        onClick = { vm.openApp(DashAppId.CARPLAY) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = Icons.Rounded.Speed,
                        active = state.sport.driveMode.id.startsWith("sport"),
                        activeColor = p.heat,
                        onClick = { vm.openApp(DashAppId.SPORT) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = Icons.Rounded.Build,
                        active = state.obd.connected,
                        activeColor = p.acc,
                        onClick = { vm.openApp(DashAppId.DIAG) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = if (state.kiosk.kioskLockActive) Icons.Rounded.Lock else Icons.Rounded.Palette,
                        active = true,
                        activeColor = p.warn,
                        onClick = { vm.cycleAccentPreset() },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        // Right Machined Rotary Dial (Brightness / Gauge Style / Accent Theme)
        if (showSideKnobs) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.width(172.dp)
            ) {
                OnScreenRotaryDial(
                    knob = state.rightKnob,
                    hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                    onTurn = { vm.actKnob(1, "turn", it) },
                    onPress = { vm.actKnob(1, "press") },
                    onHold = { vm.actKnob(1, "hold") },
                    size = 166.dp
                )
                DashPill(
                    text = state.accentPreset.labelEn.substringAfter(" "),
                    backgroundColor = Color(0xFF101914),
                    foregroundColor = p.acc,
                    borderColor = p.acc.copy(alpha = 0.35f),
                    icon = Icons.Rounded.FiberManualRecord,
                    onClick = { vm.cycleAccentPreset() }
                )
            }
        }
    }
}

@Composable
private fun SpeedometerClusterCard(
    state: DashUiState,
    onCycleStyle: () -> Unit,
    onOpenSport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val rawKmh = if (state.obd.connected) state.obd.speedKmh.toFloat() else state.gps.speedKmh
    val shownSpd = if (state.metricUnits) rawKmh.roundToInt() else (rawKmh * 0.621371f).roundToInt()
    val unitLabel = if (state.metricUnits) "km/h" else "mph"
    val speedFrac = (rawKmh / 220f).coerceIn(0.05f, 1f)
    val rpmFrac = (state.obd.rpm / state.sport.redlineRpm.toFloat()).coerceIn(0.12f, 1f)
    val primaryCol = if (state.speedWarningActive) p.heat else p.acc

    DashCard(
        modifier = modifier,
        radius = 26.dp,
        borderColor = if (state.speedWarningActive) p.heat else null,
        onClick = onCycleStyle
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered glowing dot + vehicle name (exact match to flagship mockup!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryCol))
                Text(
                    text = state.smartRules.vehicleName.uppercase(),
                    color = p.tx,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                )
            }

            // Custom Hardware-Accelerated Multi-Layer Bloom Instrument Cluster
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(228.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val strokeW = when (state.speedometerStyle) {
                        SpeedometerStyle.MODERN_ARC -> 14f
                        SpeedometerStyle.DUAL_SPORT -> 12f
                        SpeedometerStyle.MINIMAL_DIGITAL -> 7f
                    }
                    val inset = 16f
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)

                    // Subtle calibrated speed tick marks around outer arc
                    val outerR = size.minDimension / 2f - 4f
                    for (i in 0..24) {
                        val deg = 135f + i * (270f / 24f)
                        val rad = deg * PI / 180.0
                        val len = if (i % 4 == 0) 9f else 4.5f
                        drawLine(
                            color = p.line.copy(alpha = if (i % 4 == 0) 0.7f else 0.35f),
                            start = Offset(c.x + (outerR * cos(rad)).toFloat(), c.y + (outerR * sin(rad)).toFloat()),
                            end = Offset(c.x + ((outerR - len) * cos(rad)).toFloat(), c.y + ((outerR - len) * sin(rad)).toFloat()),
                            strokeWidth = if (i % 4 == 0) 2f else 1.2f
                        )
                    }

                    // Outer Speed Track
                    drawArc(
                        color = p.track.copy(alpha = 0.7f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    // Outer Speed Neon Bloom (wide halo)
                    drawArc(
                        color = primaryCol.copy(alpha = 0.18f),
                        startAngle = 135f,
                        sweepAngle = 270f * speedFrac,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW + 14f, cap = StrokeCap.Round)
                    )
                    // Outer Speed Active Core Sweep
                    drawArc(
                        brush = Brush.sweepGradient(listOf(primaryCol, p.cool, primaryCol)),
                        startAngle = 135f,
                        sweepAngle = 270f * speedFrac,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Inner Glowing Cyan RPM Tachometer Arc
                    if (state.speedometerStyle != SpeedometerStyle.MINIMAL_DIGITAL) {
                        val rInset = inset + 24f
                        val rSize = Size(size.width - rInset * 2, size.height - rInset * 2)
                        val rpmCol = if (rpmFrac > 0.85f) p.heat else p.cool
                        drawArc(
                            color = p.track.copy(alpha = 0.55f),
                            startAngle = 145f,
                            sweepAngle = 250f,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = 8f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = rpmCol.copy(alpha = 0.22f),
                            startAngle = 145f,
                            sweepAngle = 250f * rpmFrac,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = 16f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = rpmCol,
                            startAngle = 145f,
                            sweepAngle = 250f * rpmFrac,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = 8f, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$shownSpd",
                        style = tabularNumberStyle(62f, FontWeight.ExtraBold, if (state.speedWarningActive) p.heat else p.tx)
                    )
                    Text(unitLabel, color = p.tx2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.obd.rpm} RPM · GEAR ${state.obd.gear}",
                    style = tabularNumberStyle(12f, FontWeight.Bold, p.tx)
                )
                DashPill(
                    text = "${state.sport.driveMode.labelEn} ›",
                    backgroundColor = Color(state.sport.driveMode.accentHex).copy(alpha = 0.2f),
                    foregroundColor = Color(state.sport.driveMode.accentHex),
                    onClick = onOpenSport
                )
            }
        }
    }
}

@Composable
private fun QuickTelemetryTile(
    icon: ImageVector,
    title: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    DashCard(
        modifier = modifier,
        radius = 18.dp,
        topAccentBar = accent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Text(value, style = tabularNumberStyle(18f, FontWeight.ExtraBold, p.tx), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniSquareAction(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) activeColor.copy(alpha = 0.16f) else Color(0xFF13171D))
            .border(1.dp, if (active) activeColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f), shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) activeColor else p.tx2, modifier = Modifier.size(21.dp))
    }
}
