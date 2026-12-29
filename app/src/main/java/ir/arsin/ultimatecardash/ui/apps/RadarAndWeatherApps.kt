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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.RadarTarget
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AircraftScopeApp(state: DashUiState) {
    TrafficScopeScreen(
        title = tr("Aircraft ADS-B Radar", "رادار پروازهای اطراف (ADS-B)"),
        subtitle = "1090 MHz RTL-SDR / Demo Scope",
        maxRangeNm = 35f,
        accentColor = LocalDashPalette.current.cool,
        targets = state.aircraftTargets,
        isShips = false
    )
}

@Composable
fun ShipsScopeApp(state: DashUiState) {
    TrafficScopeScreen(
        title = tr("Marine AIS Radar", "رادار کشتی‌ها (AIS)"),
        subtitle = "162 MHz VHF RTL-SDR / Demo Scope",
        maxRangeNm = 12f,
        accentColor = LocalDashPalette.current.acc,
        targets = state.shipTargets,
        isShips = true
    )
}

@Composable
private fun TrafficScopeScreen(
    title: String,
    subtitle: String,
    maxRangeNm: Float,
    accentColor: Color,
    targets: List<RadarTarget>,
    isShips: Boolean
) {
    val p = LocalDashPalette.current
    var selected by remember(targets) { mutableStateOf(targets.firstOrNull()) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Left Polar Radar Scope Canvas
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp) {
            Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f - 10f
                    for (ring in 1..3) {
                        drawCircle(
                            color = p.line.copy(alpha = 0.55f),
                            radius = maxR * (ring / 3f),
                            center = c,
                            style = Stroke(width = 1.5f)
                        )
                    }
                    drawLine(p.line.copy(alpha = 0.4f), Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), 1f)
                    drawLine(p.line.copy(alpha = 0.4f), Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), 1f)
                    drawCircle(color = p.tx, radius = 4f, center = c)

                    targets.forEach { t ->
                        val frac = (t.distanceNm / maxRangeNm).coerceIn(0.08f, 0.95f)
                        val rad = (t.bearingDeg - 90f) * PI / 180.0
                        val pt = Offset(c.x + (maxR * frac * cos(rad)).toFloat(), c.y + (maxR * frac * sin(rad)).toFloat())
                        val isSel = selected?.id == t.id
                        if (isSel) {
                            drawCircle(color = accentColor.copy(alpha = 0.28f), radius = 16f, center = pt)
                        }
                        drawCircle(color = if (isSel) accentColor else p.tx, radius = if (isSel) 7f else 5f, center = pt)
                    }
                }
                Text(
                    text = "${maxRangeNm.toInt()} NM",
                    color = p.tx2,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
        }

        // Right Target List & Detail Card
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    if (isShips) Icons.Rounded.DirectionsBoat else Icons.Rounded.AirplanemodeActive,
                    null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(title, color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = p.tx2, fontSize = 12.sp)
                }
            }

            selected?.let { sel ->
                DashCard(modifier = Modifier.fillMaxWidth(), borderColor = accentColor, radius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(sel.callsign, color = accentColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text(sel.subtitle, color = p.tx2, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (!isShips) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${sel.altitudeFt} ft", style = tabularNumberStyle(14f, FontWeight.Bold, p.tx))
                                    Text("ALT", color = p.tx2, fontSize = 10.sp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${sel.speedKts} kt", style = tabularNumberStyle(14f, FontWeight.Bold, p.tx))
                                Text("SPD", color = p.tx2, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${sel.distanceNm} nm", style = tabularNumberStyle(14f, FontWeight.Bold, accentColor))
                                Text("DIST", color = p.tx2, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(targets) { t ->
                    val isSel = selected?.id == t.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) p.accSoft else p.card)
                            .clickable { selected = t }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(t.callsign, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(t.subtitle, color = p.tx2, fontSize = 11.sp)
                        }
                        Text("${t.distanceNm} nm · ${t.bearingDeg.toInt()}°", style = tabularNumberStyle(13f, FontWeight.SemiBold, accentColor))
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherApp(state: DashUiState) {
    val p = LocalDashPalette.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                DashPill(tr("LIVE CONDITIONS", "وضعیت آب‌وهوا"), p.warn.copy(alpha = 0.2f), p.warn, icon = Icons.Rounded.WbSunny)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Icon(Icons.Rounded.WbSunny, null, tint = p.warn, modifier = Modifier.size(64.dp))
                    Column {
                        Text("${state.climate.outsideTempC}°C", style = tabularNumberStyle(54f, FontWeight.ExtraBold, p.tx))
                        Text(tr("Clear Sky · Low Wind", "آسمان صاف · باد ملایم"), color = p.tx2, fontSize = 16.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("ALTITUDE", color = p.tx2, fontSize = 11.sp); Text("${state.gps.altitudeM.toInt()} m", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)) }
                    Column { Text("HUMIDITY", color = p.tx2, fontSize = 11.sp); Text("34%", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)) }
                    Column { Text("PRESSURE", color = p.tx2, fontSize = 11.sp); Text("1016 hPa", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)) }
                }
            }
        }

        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Weather Radio Channels (VHF 162 MHz)", "کانال‌های رادیو هواشناسی"), color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                val channels = listOf(
                    Triple("162.400 MHz", "WX-1", "Regional Broadcast"),
                    Triple("162.425 MHz", "WX-2", "Highway Advisory"),
                    Triple("162.475 MHz", "WX-4", "Mountain Pass Weather"),
                    Triple("162.550 MHz", "WX-7", "Primary Alert Channel")
                )
                channels.forEach { (freq, code, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.track)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(code, color = p.warn, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(desc, color = p.tx2, fontSize = 12.sp)
                        }
                        Text(freq, style = tabularNumberStyle(14f, FontWeight.Bold, p.tx))
                    }
                }
            }
        }
    }
}
