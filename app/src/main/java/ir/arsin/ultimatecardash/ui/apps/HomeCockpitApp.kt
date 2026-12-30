package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.TurnRight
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
 * Museum-Grade Flagship OLED Split-Cockpit Dashboard (v2.1.0):
 * Pixel-proportioned to the flagship concept render:
 * - Graceful centered vertical breathing room on pure #000000 OLED black
 * - Twin oversized 216dp CNC-machined gunmetal haptic rotary dials with jewel bezel LEDs
 * - Tightly proportioned Hero Dual-Arc Neon Bloom Speedometer + RPM Cluster
 * - Edgeless dark Vector Mini-Map Navigation Card with glowing route & emerald GPS chevron
 * - Synthwave Neon Horizon Album Art Now-Playing Card
 * - Compact landscape Top-Glow Telemetry Tiles (TPMS / OBD & Battery / Trip) + 4 Quick Pro Launchers
 */
@Composable
fun HomeCockpitApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val showSideKnobs = state.onScreenKnobsMode == OnScreenKnobsMode.PINNED_COCKPIT

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        val compactScreen = maxWidth < 960.dp || maxHeight < 500.dp
        val dialSize = when {
            maxWidth < 840.dp -> 158.dp
            compactScreen -> 182.dp
            else -> 224.dp
        }
        val rowHeight = (maxHeight * 0.88f).coerceIn(320.dp, 462.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(if (compactScreen) 14.dp else 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Oversized CNC Rotary Dial (Volume / Mute / Arsin Voice)
            if (showSideKnobs) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactScreen) 10.dp else 16.dp),
                    modifier = Modifier.width(dialSize + 4.dp)
                ) {
                    OnScreenRotaryDial(
                        knob = state.leftKnob,
                        hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                        onTurn = { vm.actKnob(0, "turn", it) },
                        onPress = { vm.actKnob(0, "press") },
                        onHold = { vm.actKnob(0, "hold") },
                        size = dialSize
                    )
                    DashPill(
                        text = if (state.assistantListening) "Listening..." else tr("Voice", "آرسین صوتی"),
                        backgroundColor = Color(0xFF0E1A12),
                        foregroundColor = if (state.assistantListening) p.cool else p.acc,
                        borderColor = (if (state.assistantListening) p.cool else p.acc).copy(alpha = 0.42f),
                        icon = Icons.Rounded.Mic,
                        onClick = { vm.startVoiceAssistant() }
                    )
                }
            }

            // Center Compact Flagship Bento Cockpit Cluster
            Row(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Speedometer & RPM Cluster Card
                SpeedometerClusterCard(
                    state = state,
                    onCycleStyle = { vm.cycleSpeedometerStyle() },
                    onOpenSport = { vm.openApp(DashAppId.SPORT) },
                    modifier = Modifier.weight(1.04f).fillMaxHeight()
                )

                // 2. Center Stack: Edgeless Vector Map Card + Synthwave Now Playing Card
                Column(
                    modifier = Modifier.weight(0.96f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // MAPLIBRE NAV Card
                    DashCard(
                        modifier = Modifier.fillMaxWidth().weight(1.12f),
                        radius = 22.dp,
                        borderColor = if (state.activeRoute != null) p.cool.copy(alpha = 0.55f) else null,
                        onClick = { vm.openApp(DashAppId.NAV) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(15.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Icon(Icons.Rounded.TurnRight, null, tint = p.acc, modifier = Modifier.size(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.activeRoute != null) tr("ACTIVE ROUTE", "مسیر فعال") else "ARSIN NAV",
                                        color = p.cool,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.1.sp
                                    )
                                    Text(
                                        text = state.activeRoute?.let { "${it.nextDistMeters} m · ${it.nextManeuverFa.ifBlank { it.nextStreet }}" }
                                            ?: tr("Tap to Navigate", "لمس برای مسیریابی"),
                                        color = p.tx,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Dynamic Road Mini-Map: renders REAL active OSRM route polyline & live progress dot!
                            Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val road = if (p.dark) Color(0xFF232B36) else Color(0xFFD6DEE8)
                                    val minor = if (p.dark) Color(0xFF1A2029) else Color(0xFFE5ECF3)
                                    drawLine(minor, Offset(w * 0.04f, h * 0.85f), Offset(w * 0.30f, h * 0.14f), strokeWidth = 4.0f)
                                    drawLine(road, Offset(w * 0.02f, h * 0.56f), Offset(w * 0.96f, h * 0.44f), strokeWidth = 5.0f)
                                    drawLine(road, Offset(w * 0.64f, h * 0.94f), Offset(w * 0.84f, h * 0.06f), strokeWidth = 4.0f)
                                    drawLine(minor, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.94f, h * 0.16f), strokeWidth = 3.0f)

                                    val r = state.activeRoute
                                    if (r != null && r.coordinates.size >= 2) {
                                        val pts = r.coordinates
                                        val minLat = pts.minOf { it.first }
                                        val maxLat = pts.maxOf { it.first }
                                        val minLon = pts.minOf { it.second }
                                        val maxLon = pts.maxOf { it.second }
                                        val latSpan = (maxLat - minLat).coerceAtLeast(0.002)
                                        val lonSpan = (maxLon - minLon).coerceAtLeast(0.002)
                                        fun mapX(lon: Double) = (w * 0.10f + ((lon - minLon) / lonSpan) * w * 0.80f).toFloat()
                                        fun mapY(lat: Double) = (h * 0.90f - ((lat - minLat) / latSpan) * h * 0.80f).toFloat()

                                        val path = Path()
                                        val step = (pts.size / 64).coerceAtLeast(1)
                                        pts.forEachIndexed { idx, (lat, lon) ->
                                            if (idx == 0) path.moveTo(mapX(lon), mapY(lat))
                                            else if (idx % step == 0 || idx == pts.lastIndex) path.lineTo(mapX(lon), mapY(lat))
                                        }
                                        drawPath(path, p.cool.copy(alpha = 0.28f), style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        drawPath(path, p.cool, style = Stroke(4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                                        val dest = pts.last()
                                        drawCircle(p.heat, 5.5f, Offset(mapX(dest.second), mapY(dest.first)))
                                        val curLat = if (r.snappedLat != 0.0) r.snappedLat else pts.first().first
                                        val curLon = if (r.snappedLon != 0.0) r.snappedLon else pts.first().second
                                        drawCircle(p.acc.copy(alpha = 0.35f), 11f, Offset(mapX(curLon), mapY(curLat)))
                                        drawCircle(p.acc, 6f, Offset(mapX(curLon), mapY(curLat)))
                                    } else {
                                        val route = Path().apply {
                                            moveTo(w * 0.47f, h * 0.92f)
                                            lineTo(w * 0.47f, h * 0.48f)
                                            lineTo(w * 0.77f, h * 0.37f)
                                            lineTo(w * 0.81f, h * 0.08f)
                                        }
                                        drawPath(route, p.cool.copy(alpha = 0.28f), style = Stroke(13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        drawPath(route, p.cool, style = Stroke(4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                                        val arrow = Path().apply {
                                            moveTo(w * 0.47f, h * 0.57f)
                                            lineTo(w * 0.41f, h * 0.77f)
                                            lineTo(w * 0.47f, h * 0.72f)
                                            lineTo(w * 0.53f, h * 0.77f)
                                            close()
                                        }
                                        drawPath(arrow, p.acc)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = state.activeRoute?.let { "${"%.1f".format(it.remainingDistanceKm)} km · ${it.remainingEtaMinutes} min" }
                                        ?: if (state.gps.hasFix) "GPS · ${state.gps.satellites} sats" else "GPS Standby",
                                    style = tabularNumberStyle(11f, FontWeight.SemiBold, p.tx2)
                                )
                                Text(
                                    text = "${state.gps.altitudeM.roundToInt()}m · ${state.gps.bearingDeg.roundToInt()}°",
                                    style = tabularNumberStyle(11f, FontWeight.Bold, p.tx2)
                                )
                            }
                        }
                    }

                    // NOW PLAYING Card with Neon Synthwave Cover Art
                    val curTrack = state.tracks.getOrNull(state.currentTrackIndex)
                    DashCard(
                        modifier = Modifier.fillMaxWidth().weight(0.88f),
                        radius = 22.dp,
                        onClick = { vm.openApp(DashAppId.MEDIA) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(15.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("NOW PLAYING", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                // Bespoke Synthwave Neon Grid Cover Art Canvas
                                Canvas(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF130B2E), Color(0xFF0A192F))))
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    // Glowing horizon laser
                                    drawLine(Color(0xFF48E6FE), Offset(0f, h * 0.52f), Offset(w, h * 0.52f), strokeWidth = 2.5f)
                                    drawCircle(
                                        Brush.radialGradient(listOf(Color(0xFFEC4899).copy(alpha = 0.85f), Color.Transparent), Offset(w / 2f, h * 0.45f), w * 0.42f),
                                        radius = w * 0.42f,
                                        center = Offset(w / 2f, h * 0.45f)
                                    )
                                    // Perspective synthwave grid rays
                                    for (i in 0..4) {
                                        val tx = w * (i / 4f)
                                        drawLine(Color(0xFF48E6FE).copy(alpha = 0.55f), Offset(w / 2f, h * 0.52f), Offset(tx, h), strokeWidth = 1.1f)
                                    }
                                    drawLine(Color(0xFFA855F7).copy(alpha = 0.55f), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), strokeWidth = 1f)
                                    drawLine(Color(0xFFA855F7).copy(alpha = 0.45f), Offset(0f, h * 0.88f), Offset(w, h * 0.88f), strokeWidth = 1f)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = curTrack?.title ?: if (state.radioPlaying) "LIVE FM · ${"%.1f".format(state.radioFreqMhz)}" else tr("System Audio / Radio", "موزیک گوشی / رادیو"),
                                        color = p.tx,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = curTrack?.artist ?: tr("Tap for Media & Live FM", "کنترل اسپاتیفای یا رادیو"),
                                        color = p.tx2,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.SkipPrevious, null, tint = p.tx,
                                    modifier = Modifier.size(26.dp).clickable { vm.prevTrack() }
                                )
                                Spacer(Modifier.width(24.dp))
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(p.acc, p.acc.copy(alpha = 0.82f))))
                                        .clickable { vm.togglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (state.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        null,
                                        tint = p.onAcc,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(Modifier.width(24.dp))
                                Icon(
                                    Icons.Rounded.SkipNext, null, tint = p.tx,
                                    modifier = Modifier.size(26.dp).clickable { vm.nextTrack() }
                                )
                            }
                        }
                    }
                }

                // 3. Right Compact Landscape Top-Glow Telemetry Stack
                Column(
                    modifier = Modifier.weight(0.86f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    val minPsi = state.tpms.tires.minOfOrNull { it.psi } ?: 33.2f
                    val tpmsOk = minPsi >= state.tpms.lowPsiThreshold
                    CompactGlowTile(
                        icon = Icons.Rounded.TireRepair,
                        title = tr("TPMS", "باد لاستیک"),
                        value = if (tpmsOk) "${"%.1f".format(minPsi)} PSI" else "LOW PSI!",
                        accent = if (tpmsOk) p.acc else p.heat,
                        onClick = { vm.openApp(DashAppId.TPMS) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    CompactGlowTile(
                        icon = Icons.Rounded.Thermostat,
                        title = tr("OBD / Battery", "دما و باتری"),
                        value = "${state.obd.coolantTempC}°C · ${"%.1f".format(state.obd.batteryVolts)}V",
                        accent = p.cool,
                        onClick = { vm.openApp(DashAppId.DIAG) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    CompactGlowTile(
                        icon = if (state.body.anyDoorOpen) Icons.Rounded.DirectionsCar else Icons.Rounded.LocalGasStation,
                        title = if (state.body.anyDoorOpen) tr("DOOR OPEN!", "درب باز است!") else tr("Trip A", "مسافت سفر"),
                        value = if (state.body.anyDoorOpen) tr("Check 206", "بررسی درب‌ها") else "${"%.1f".format(state.trip.tripAKm)} km",
                        accent = if (state.body.anyDoorOpen) p.heat else p.warn,
                        onClick = { vm.openApp(if (state.body.anyDoorOpen) DashAppId.DIAG else DashAppId.TRIP) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    // 4 Crisp Framed Quick-Launch Action Squares (CarPlay, Sport+, Persian Diag, Kiosk/Theme)
                    Row(modifier = Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassSquareIcon(
                            icon = Icons.Rounded.CastConnected,
                            badgeDot = state.carPlay.airCastRunning || state.carPlay.carlinkitStreaming,
                            badgeColor = p.heat,
                            tint = if (state.carPlay.airCastRunning) p.cool else p.tx2,
                            onClick = { vm.openApp(DashAppId.CARPLAY) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        GlassSquareIcon(
                            icon = Icons.Rounded.Speed,
                            badgeDot = state.sport.driveMode.id.startsWith("sport"),
                            badgeColor = p.warn,
                            tint = Color(state.sport.driveMode.accentHex),
                            onClick = { vm.openApp(DashAppId.SPORT) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        GlassSquareIcon(
                            icon = Icons.Rounded.Build,
                            badgeDot = state.obd.connected,
                            badgeColor = p.acc,
                            tint = if (state.obd.connected) p.acc else p.tx2,
                            onClick = { vm.openApp(DashAppId.DIAG) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        GlassSquareIcon(
                            icon = if (state.kiosk.kioskLockActive) Icons.Rounded.Lock else Icons.Rounded.Palette,
                            badgeDot = state.appUpdate.updateAvailable,
                            badgeColor = p.heat,
                            tint = p.tx2,
                            onClick = { vm.cycleAccentPreset() },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            // Right Oversized CNC Rotary Dial (Brightness / Gauge Style / Theme)
            if (showSideKnobs) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactScreen) 10.dp else 16.dp),
                    modifier = Modifier.width(dialSize + 4.dp)
                ) {
                    OnScreenRotaryDial(
                        knob = state.rightKnob,
                        hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                        onTurn = { vm.actKnob(1, "turn", it) },
                        onPress = { vm.actKnob(1, "press") },
                        onHold = { vm.actKnob(1, "hold") },
                        size = dialSize
                    )
                    DashPill(
                        text = state.accentPreset.labelEn.substringAfter(" "),
                        backgroundColor = Color(0xFF0E1A12),
                        foregroundColor = p.acc,
                        borderColor = p.acc.copy(alpha = 0.42f),
                        icon = Icons.Rounded.FiberManualRecord,
                        onClick = { vm.cycleAccentPreset() }
                    )
                }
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
    val speedFrac = (rawKmh / 220f).coerceIn(0f, 1f)
    val rpmFrac = (state.obd.rpm / state.sport.redlineRpm.toFloat()).coerceIn(0f, 1f)
    val primaryCol = if (state.speedWarningActive) p.heat else p.acc

    DashCard(
        modifier = modifier,
        radius = 26.dp,
        borderColor = if (state.speedWarningActive) p.heat else null,
        onClick = onCycleStyle
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryCol))
                Text(
                    text = state.smartRules.vehicleName.uppercase(),
                    color = p.tx,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                )
            }

            // Sleek Precision Dual-Arc Neon Speedometer + Graduated Digital Binnacle
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(244.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f
                    val strokeW = when (state.speedometerStyle) {
                        SpeedometerStyle.MODERN_ARC -> radius * 0.088f
                        SpeedometerStyle.DUAL_SPORT -> radius * 0.078f
                        SpeedometerStyle.MINIMAL_DIGITAL -> radius * 0.055f
                    }
                    val inset = radius * 0.11f
                    val outerArcR = radius - inset
                    val arcSize = Size(outerArcR * 2f, outerArcR * 2f)

                    // Subtle central glow vignette
                    drawCircle(
                        brush = Brush.radialGradient(listOf(primaryCol.copy(alpha = 0.07f), Color.Transparent), c, radius * 0.85f),
                        radius = radius * 0.85f,
                        center = c
                    )

                    // Precision graduated tick ring around the 260° speedometer track
                    for (t in 0..22) {
                        val deg = 140f + (260f * t / 22f)
                        val rad = deg * PI / 180.0
                        val isMajor = t % 2 == 0
                        val r1 = outerArcR + strokeW * 0.72f
                        val r2 = outerArcR + strokeW * (if (isMajor) 1.15f else 0.96f)
                        drawLine(
                            color = if (isMajor) Color(0xFF394352) else Color(0xFF232A35),
                            start = Offset(c.x + (r1 * cos(rad)).toFloat(), c.y + (r1 * sin(rad)).toFloat()),
                            end = Offset(c.x + (r2 * cos(rad)).toFloat(), c.y + (r2 * sin(rad)).toFloat()),
                            strokeWidth = if (isMajor) 1.8f else 1.1f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Outer Speed Track
                    drawArc(
                        color = if (p.dark) Color(0xFF1A2029) else Color(0xFFDCE3EC),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    val speedSweep = if (speedFrac > 0.005f) 260f * speedFrac else 4f
                    // Outer Speed Wide Neon Bloom
                    drawArc(
                        color = primaryCol.copy(alpha = 0.20f),
                        startAngle = 140f,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round)
                    )
                    // Outer Speed Core Sweep
                    drawArc(
                        brush = Brush.linearGradient(listOf(primaryCol, p.cool)),
                        startAngle = 140f,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Glowing tip beacon at current speed mark
                    val tipRad = (140f + speedSweep) * PI / 180.0
                    val tipPt = Offset(c.x + (outerArcR * cos(tipRad)).toFloat(), c.y + (outerArcR * sin(tipRad)).toFloat())
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = strokeW * 0.28f, center = tipPt)

                    // Inner Glowing Cyan RPM Tachometer Arc
                    if (state.speedometerStyle != SpeedometerStyle.MINIMAL_DIGITAL) {
                        val rInset = inset + strokeW * 1.95f
                        val innerArcR = radius - rInset
                        val rSize = Size(innerArcR * 2f, innerArcR * 2f)
                        val rpmW = radius * 0.056f
                        val rpmCol = if (rpmFrac > 0.85f) p.heat else p.cool
                        drawArc(
                            color = if (p.dark) Color(0xFF161C24) else Color(0xFFE3E9F0),
                            startAngle = 148f,
                            sweepAngle = 244f,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = rpmW, cap = StrokeCap.Round)
                        )
                        if (rpmFrac > 0.01f) {
                            val rpmSweep = (244f * rpmFrac).coerceAtLeast(8f)
                            drawArc(
                                color = rpmCol.copy(alpha = 0.22f),
                                startAngle = 148f,
                                sweepAngle = rpmSweep,
                                useCenter = false,
                                topLeft = Offset(rInset, rInset),
                                size = rSize,
                                style = Stroke(width = rpmW * 2.1f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = rpmCol,
                                startAngle = 148f,
                                sweepAngle = rpmSweep,
                                useCenter = false,
                                topLeft = Offset(rInset, rInset),
                                size = rSize,
                                style = Stroke(width = rpmW, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$shownSpd",
                        style = tabularNumberStyle(68f, FontWeight.ExtraBold, if (state.speedWarningActive) p.heat else p.tx)
                    )
                    Text(unitLabel, color = p.tx2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.obd.rpm} RPM · GEAR ${state.obd.gear}",
                    style = tabularNumberStyle(13f, FontWeight.Bold, p.tx),
                    modifier = Modifier.clickable { onOpenSport() }
                )
            }
        }
    }
}

@Composable
private fun CompactGlowTile(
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
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Text(title, color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = tabularNumberStyle(22f, FontWeight.ExtraBold, p.tx), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GlassSquareIcon(
    icon: ImageVector,
    badgeDot: Boolean,
    badgeColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (p.dark) {
        Brush.verticalGradient(listOf(Color(0xFF181D24), Color(0xFF0E1217)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDF1F5)))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, if (p.dark) Color.White.copy(alpha = 0.12f) else p.line, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
        }
    }
}
