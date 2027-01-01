package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 40dp Godwit automotive top status bar:
 * Left: Manual screen-off button (per Godwit design.md), live clock, gear pill
 * Center: Dynamic priority pill (Call -> Nav Turn -> GPX Recording -> Live GPS Speed)
 * Right: Voice trigger, Day/Night quick toggle, Kiosk Lock indicator, USB Dials, Temp, Battery/OBD, Wi-Fi
 */
@Composable
fun StatusBar(
    state: DashUiState,
    onToggleBlackout: () -> Unit,
    onToggleTheme: () -> Unit,
    onStartVoice: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenKiosk: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    var clockStr by remember { mutableStateOf(formatClockNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockStr = formatClockNow()
            delay(5000)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(if (p.dark) Color(0xFF0A0D11) else Color(0xFFFFFFFF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.BottomCenter)
                .background(if (p.dark) Color.White.copy(alpha = 0.08f) else p.line)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 16.dp)
        ) {
        // Left cluster: Screen-off toggle + Clock + Gear badge
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.track)
                    .clickable { onToggleBlackout() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Screen off", tint = p.tx2, modifier = Modifier.size(16.dp))
            }

            Text(
                text = clockStr,
                style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (state.obd.gear == "R") p.heat else p.track)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = state.obd.gear,
                    color = if (state.obd.gear == "R") p.onAlert else p.acc,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Center priority pill
        Box(modifier = Modifier.align(Alignment.Center)) {
            when {
                state.inCallName != null -> {
                    val mins = state.inCallSeconds / 60
                    val secs = state.inCallSeconds % 60
                    DashPill(
                        text = "${state.inCallName} · %d:%02d".format(mins, secs),
                        backgroundColor = p.acc,
                        foregroundColor = p.onAcc,
                        icon = Icons.Rounded.Call,
                        onClick = onEndCall
                    )
                }
                state.activeRoute != null && state.activeApp != DashAppId.NAV -> {
                    val r = state.activeRoute
                    DashPill(
                        text = "${r.nextDistMeters}m · ${r.nextStreet}",
                        backgroundColor = p.cool,
                        foregroundColor = Color.Black,
                        icon = Icons.Rounded.Navigation
                    )
                }
                state.recordingTrail -> {
                    DashPill(
                        text = "REC GPX · ${"%.2f".format(state.recordedTrailKm)} km",
                        backgroundColor = p.heat,
                        foregroundColor = p.onAlert,
                        icon = Icons.Rounded.FiberManualRecord
                    )
                }
                else -> {
                    val spd = if (state.obd.connected) state.obd.speedKmh else state.gps.speedKmh.toInt()
                    val unit = if (state.metricUnits) "km/h" else "mph"
                    val displaySpd = if (state.metricUnits) spd else (spd * 0.621371f).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "$displaySpd $unit",
                            style = tabularNumberStyle(16f, FontWeight.ExtraBold, p.tx)
                        )
                        if ("rpm" in state.statusBarObdPins) {
                            Text(
                                text = "${state.obd.rpm} RPM",
                                style = tabularNumberStyle(14f, FontWeight.Bold, p.tx2)
                            )
                        }
                        if ("coolant" in state.statusBarObdPins) {
                            Text(
                                text = "${state.obd.coolantTempC}°C",
                                style = tabularNumberStyle(14f, FontWeight.Bold, if (state.obd.coolantTempC > 100) p.heat else p.cool)
                            )
                        }
                        if ("map" in state.statusBarObdPins) {
                            Text(
                                text = "${state.obd.mapKpa} kPa",
                                style = tabularNumberStyle(13f, FontWeight.Bold, p.warn)
                            )
                        }
                    }
                }
            }
        }

        // Right cluster: Voice, Theme, Kiosk Badge, USB Dials, Outside Temp, Voltage/SOC, Wi-Fi/BT
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // "Hey Arsin" Always-Listening Voice Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.assistantListening) p.cool.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onStartVoice() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Hey Arsin Voice",
                    tint = when {
                        state.assistantListening -> p.cool
                        state.assistantWakeActive -> p.acc
                        else -> p.tx2
                    },
                    modifier = Modifier.size(18.dp)
                )
                if (state.assistantWakeActive || state.assistantListening) {
                    Text(
                        text = "Arsin",
                        color = if (state.assistantListening) p.cool else p.acc,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Live Notifications Bell Badge (opens real Notification Center inside PhoneApp!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.liveNotifications.isNotEmpty()) p.cool.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onOpenNotifications() }
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = "Notifications",
                    tint = if (state.liveNotifications.isNotEmpty()) p.cool else p.tx2,
                    modifier = Modifier.size(17.dp)
                )
                if (state.liveNotifications.isNotEmpty()) {
                    Text("${state.liveNotifications.size}", style = tabularNumberStyle(11f, FontWeight.ExtraBold, p.cool))
                }
            }

            // Day / Night quick switch
            Icon(
                imageVector = if (state.darkTheme) Icons.Rounded.NightlightRound else Icons.Rounded.WbSunny,
                contentDescription = "Theme",
                tint = p.tx2,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onToggleTheme() }
            )

            if (state.kiosk.kioskLockActive) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Kiosk Locked",
                    tint = p.acc,
                    modifier = Modifier
                        .size(17.dp)
                        .clickable { onOpenKiosk() }
                )
            }

            if (state.leftDialConnected || state.rightDialConnected) {
                Icon(
                    imageVector = Icons.Rounded.Usb,
                    contentDescription = "USB Dials Connected",
                    tint = p.acc,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Outside Temp (pinned option)
            if ("weather" in state.statusBarObdPins) {
                Text(
                    text = "${state.climate.outsideTempC}°",
                    style = tabularNumberStyle(14f, FontWeight.SemiBold, p.tx)
                )
            }

            // Voltage / SOC (pinned option)
            if ("volts" in state.statusBarObdPins) {
                val voltCol = when {
                    state.obd.batteryVolts < 11.8f -> p.heat
                    state.obd.batteryVolts < 12.2f -> p.warn
                    else -> p.acc
                }
                Text(
                    text = "${"%.1f".format(state.obd.batteryVolts)}V",
                    style = tabularNumberStyle(14f, FontWeight.Bold, voltCol)
                )
            }

            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = if (state.obd.connected || state.btConnectedDevice.isNotBlank()) p.acc else p.tx2,
                modifier = Modifier.size(17.dp)
            )

            if (state.wifiSsid.isNotBlank()) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = p.tx,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        }
    }
}

private fun formatClockNow(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
