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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.roundToInt

/**
 * Flagship Rivian / Polestar / Godwit Fusion Split-Cockpit Dashboard.
 * Embeds live interactive On-Screen Haptic Rotary Dials (so even without Waveshare Knob 1.8",
 * you get the full dual-knob tactile cockpit right on the screen!), Hero Speedometer/RPM Cluster,
 * Live Navigation Preview, Media Control, TPMS & Vehicle Health, and 1-Tap Quick Controls.
 */
@Composable
fun HomeCockpitApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val showSideKnobs = state.onScreenKnobsMode == OnScreenKnobsMode.PINNED_COCKPIT

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Embedded Tactile Rotary Dial (Volume / Mute / Voice)
        if (showSideKnobs) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.width(154.dp)
            ) {
                OnScreenRotaryDial(
                    knob = state.leftKnob,
                    hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                    onTurn = { vm.actKnob(0, "turn", it) },
                    onPress = { vm.actKnob(0, "press") },
                    onHold = { vm.actKnob(0, "hold") },
                    size = 146.dp
                )
                DashPill(
                    text = tr("Voice", "فرمان صوتی"),
                    backgroundColor = p.track,
                    foregroundColor = p.cool,
                    icon = Icons.Rounded.Mic,
                    onClick = { vm.startVoiceAssistant() }
                )
            }
        }

        // Center Bento Cockpit Grid
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Instrument Cluster (Speed + RPM + Style Cycler + Gear + Compass)
            SpeedometerClusterCard(
                state = state,
                onCycleStyle = { vm.cycleSpeedometerStyle() },
                onOpenTrack = { vm.openApp(DashAppId.TRACK) },
                modifier = Modifier.weight(1.08f).fillMaxHeight()
            )

            // Center Stack: Quick Nav Card + Media Widget
            Column(
                modifier = Modifier.weight(1.05f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick Nav / Route / GPS Card
                DashCard(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    radius = 22.dp,
                    borderColor = if (state.activeRoute != null) p.acc else p.line,
                    onClick = { vm.openApp(DashAppId.NAV) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DashPill(
                                text = if (state.activeRoute != null) tr("ACTIVE ROUTE", "مسیر فعال") else tr("MAPLIBRE NAV", "مسیریاب نقشه"),
                                backgroundColor = p.accSoft,
                                foregroundColor = p.acc,
                                icon = Icons.Rounded.Navigation
                            )
                            Text(
                                text = "${state.gps.altitudeM.roundToInt()}m · ${state.gps.bearingDeg.roundToInt()}°",
                                style = tabularNumberStyle(12f, FontWeight.Bold, p.tx2)
                            )
                        }
                        if (state.activeRoute != null) {
                            val r = state.activeRoute
                            Column {
                                Text("${r.nextDistMeters} m · ${r.nextStreet}", color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${r.destinationName} · ${"%.1f".format(r.distanceKm)} km · ${r.etaMinutes} min", color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Column {
                                Text(tr("Tap for Full-Screen Vector Map", "لمس برای نقشه تمام‌صفحه"), color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (state.gps.hasFix) "GPS Locked · ${state.gps.satellites} sats · Trip ${"%.1f".format(state.trip.tripAKm)} km"
                                    else "Offline PMTiles & OpenFreeMap Ready",
                                    color = p.tx2,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Now Playing Media Widget
                val curTrack = state.tracks.getOrNull(state.currentTrackIndex)
                DashCard(
                    modifier = Modifier.fillMaxWidth().weight(0.92f),
                    radius = 22.dp,
                    onClick = { vm.openApp(DashAppId.MEDIA) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(p.accSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, tint = p.acc, modifier = Modifier.size(22.dp))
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
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(p.track).clickable { vm.prevTrack() },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.SkipPrevious, null, tint = p.tx, modifier = Modifier.size(20.dp)) }

                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(p.acc).clickable { vm.togglePlayPause() },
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
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(p.track).clickable { vm.nextTrack() },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.SkipNext, null, tint = p.tx, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }

            // Right Vehicle Health & Quick Toggles Column
            Column(
                modifier = Modifier.weight(0.78f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val minPsi = state.tpms.tires.minOfOrNull { it.psi } ?: 32f
                val tpmsOk = minPsi >= state.tpms.lowPsiThreshold
                QuickTelemetryTile(
                    icon = Icons.Rounded.TireRepair,
                    title = tr("TPMS", "باد لاستیک"),
                    value = if (tpmsOk) "${"%.1f".format(minPsi)} PSI" else "LOW!",
                    accent = if (tpmsOk) p.acc else p.heat,
                    onClick = { vm.openApp(DashAppId.TPMS) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickTelemetryTile(
                    icon = Icons.Rounded.Thermostat,
                    title = tr("OBD / Battery", "دما و باتری"),
                    value = "${state.obd.coolantTempC}°C · ${"%.1f".format(state.obd.batteryVolts)}V",
                    accent = p.cool,
                    onClick = { vm.openApp(DashAppId.ENERGY) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickTelemetryTile(
                    icon = Icons.Rounded.LocalGasStation,
                    title = tr("Trip A", "مسافت سفر"),
                    value = "${"%.1f".format(state.trip.tripAKm)} km",
                    accent = p.warn,
                    onClick = { vm.openApp(DashAppId.TRIP) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                // Quick Action Row: Dashcam REC, Lights, Theme Accent, Kiosk
                Row(modifier = Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniSquareAction(
                        icon = Icons.Rounded.FiberManualRecord,
                        active = state.dashcamRecording,
                        activeColor = p.heat,
                        onClick = { vm.toggleDashcamRecording() },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = Icons.Rounded.Lightbulb,
                        active = state.auxLights.any { it.on },
                        activeColor = p.warn,
                        onClick = { vm.openApp(DashAppId.LIGHTS) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = Icons.Rounded.Palette,
                        active = true,
                        activeColor = p.acc,
                        onClick = { vm.cycleAccentPreset() },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MiniSquareAction(
                        icon = Icons.Rounded.Lock,
                        active = state.kiosk.kioskLockActive,
                        activeColor = p.acc,
                        onClick = { vm.openApp(DashAppId.SETTINGS) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        // Right Embedded Tactile Rotary Dial (Brightness / Gauge Style / Accent Theme)
        if (showSideKnobs) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.width(154.dp)
            ) {
                OnScreenRotaryDial(
                    knob = state.rightKnob,
                    hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                    onTurn = { vm.actKnob(1, "turn", it) },
                    onPress = { vm.actKnob(1, "press") },
                    onHold = { vm.actKnob(1, "hold") },
                    size = 146.dp
                )
                DashPill(
                    text = state.accentPreset.labelEn.substringAfter(" "),
                    backgroundColor = p.accSoft,
                    foregroundColor = p.acc,
                    icon = Icons.Rounded.Palette,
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
    onOpenTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val rawKmh = if (state.obd.connected) state.obd.speedKmh.toFloat() else state.gps.speedKmh
    val shownSpd = if (state.metricUnits) rawKmh.roundToInt() else (rawKmh * 0.621371f).roundToInt()
    val unitLabel = if (state.metricUnits) "km/h" else "mph"
    val speedFrac = (rawKmh / 220f).coerceIn(0.03f, 1f)
    val rpmFrac = (state.obd.rpm / 7000f).coerceIn(0.08f, 1f)
    val warnColor = if (state.speedWarningActive) p.heat else p.acc

    DashCard(
        modifier = modifier,
        radius = 26.dp,
        borderColor = if (state.speedWarningActive) p.heat else p.line,
        onClick = onCycleStyle
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(state.smartRules.vehicleName.uppercase(), color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                DashPill(
                    text = if (state.speedWarningActive) "LIMIT ${state.smartRules.speedLimitAlertKmh}" else state.speedometerStyle.id.uppercase(),
                    backgroundColor = if (state.speedWarningActive) p.heat else p.track,
                    foregroundColor = if (state.speedWarningActive) p.onAlert else p.tx2
                )
            }

            // Custom Hardware-Accelerated Canvas Instrument Cluster
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(210.dp)) {
                    val strokeW = when (state.speedometerStyle) {
                        SpeedometerStyle.MODERN_ARC -> 18f
                        SpeedometerStyle.DUAL_SPORT -> 14f
                        SpeedometerStyle.MINIMAL_DIGITAL -> 8f
                    }
                    val inset = 14f
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)

                    // Outer Speed Track + Glowing Active Sweep
                    drawArc(
                        color = p.track,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(p.cool, warnColor, p.warn)),
                        startAngle = 135f,
                        sweepAngle = 270f * speedFrac,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Inner RPM Tachometer Ring in Dual Sport & Modern Arc modes
                    if (state.speedometerStyle != SpeedometerStyle.MINIMAL_DIGITAL) {
                        val rInset = inset + 24f
                        val rSize = Size(size.width - rInset * 2, size.height - rInset * 2)
                        drawArc(
                            color = p.track.copy(alpha = 0.65f),
                            startAngle = 145f,
                            sweepAngle = 250f,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (rpmFrac > 0.82f) p.heat else p.cool,
                            startAngle = 145f,
                            sweepAngle = 250f * rpmFrac,
                            useCenter = false,
                            topLeft = Offset(rInset, rInset),
                            size = rSize,
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$shownSpd",
                        style = tabularNumberStyle(58f, FontWeight.ExtraBold, if (state.speedWarningActive) p.heat else p.tx)
                    )
                    Text(unitLabel, color = p.tx2, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.obd.rpm} RPM · GEAR ${state.obd.gear}",
                        style = tabularNumberStyle(12f, FontWeight.Bold, p.cool)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Explore, null, tint = p.acc, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pitch ${"%.1f".format(state.level.pitchDeg)}°", style = tabularNumberStyle(12f, FontWeight.SemiBold, p.tx2))
                }
                Text(
                    text = tr("0-100 Track ›", "تست شتاب ›"),
                    color = p.acc,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onOpenTrack() }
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
    DashCard(modifier = modifier, radius = 18.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(value, style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.tx), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else p.card)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) activeColor else p.tx2, modifier = Modifier.size(20.dp))
    }
}
