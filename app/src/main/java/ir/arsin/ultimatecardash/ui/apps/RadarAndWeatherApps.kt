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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.RadarTarget
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real Live Overhead Aircraft Radar powered by OpenSky Network ADS-B centered on user's GPS!
 */
@Composable
fun AircraftScopeApp(state: DashUiState, vm: DashViewModel) {
    LaunchedEffect(Unit) {
        if (state.aircraftTargets.isEmpty() && !state.aircraftLoading) {
            vm.refreshLiveAircraftRadar()
        }
    }
    TrafficScopeScreen(
        title = tr("Live Overhead Aircraft Radar (ADS-B)", "رادار زنده پروازهای اطراف (OpenSky ADS-B)"),
        subtitle = "${state.aircraftLiveSource} · ${state.aircraftTargets.size} live targets",
        maxRangeNm = 75f,
        accentColor = LocalDashPalette.current.cool,
        targets = state.aircraftTargets,
        isShips = false,
        loading = state.aircraftLoading,
        onRefresh = { vm.refreshLiveAircraftRadar() }
    )
}

@Composable
fun ShipsScopeApp(state: DashUiState) {
    TrafficScopeScreen(
        title = tr("Marine AIS Radar", "رادار دریایی (AIS RTL-SDR)"),
        subtitle = "162 MHz VHF RTL-SDR Hardware Required",
        maxRangeNm = 15f,
        accentColor = LocalDashPalette.current.acc,
        targets = state.shipTargets,
        isShips = true,
        loading = false,
        onRefresh = null
    )
}

@Composable
private fun TrafficScopeScreen(
    title: String,
    subtitle: String,
    maxRangeNm: Float,
    accentColor: Color,
    targets: List<RadarTarget>,
    isShips: Boolean,
    loading: Boolean,
    onRefresh: (() -> Unit)?
) {
    val p = LocalDashPalette.current
    var selected by remember(targets) { mutableStateOf(targets.firstOrNull()) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Polar Radar Scope Canvas
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 26.dp, topAccentBar = accentColor) {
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
                    drawCircle(color = p.acc, radius = 5f, center = c)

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
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(
                        if (isShips) Icons.Rounded.DirectionsBoat else Icons.Rounded.AirplanemodeActive,
                        null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(title, color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(subtitle, color = p.tx2, fontSize = 11.sp)
                    }
                }
                if (onRefresh != null) {
                    DashActionButton(
                        label = if (loading) "..." else "بروزرسانی زنده",
                        icon = Icons.Rounded.Refresh,
                        accent = true,
                        height = 38.dp,
                        onClick = onRefresh
                    )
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

            if (targets.isEmpty()) {
                DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 20.dp) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = accentColor, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("در حال دریافت پروازهای زنده اطراف GPS شما از OpenSky...", color = p.tx2, fontSize = 13.sp)
                        } else {
                            Text(
                                if (isShips) "برای دریافت سیگنال کشتی‌ها، دانگل RTL-SDR متصل کنید."
                                else "در حال حاضر پروازی در محدوده یافت نشد یا اینترنت قطع است — «بروزرسانی زنده» را بزنید.",
                                color = p.tx2,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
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
}

/**
 * REAL Live GPS Weather App powered by Open-Meteo (Live Current + 10-Hour Strip + 5-Day Forecast).
 */
@Composable
fun WeatherApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val w = state.weather

    LaunchedEffect(Unit) {
        if (!w.loaded && !w.loading) {
            vm.refreshLiveWeather()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left: Live Current Conditions Card
        DashCard(modifier = Modifier.weight(1.02f).fillMaxHeight(), radius = 26.dp, topAccentBar = p.warn) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DashPill(
                            text = if (w.loaded) "\u2066LIVE GPS · ${w.lastUpdatedLabel}\u2069" else "\u2066OPEN-METEO LIVE\u2069",
                            backgroundColor = p.warn.copy(alpha = 0.2f),
                            foregroundColor = p.warn,
                            icon = weatherIconForCode(w.weatherCode)
                        )
                        DashActionButton(
                            label = if (w.loading) "..." else "بروزرسانی",
                            icon = Icons.Rounded.Refresh,
                            accent = true,
                            height = 36.dp,
                            onClick = { vm.refreshLiveWeather() }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Icon(weatherIconForCode(w.weatherCode), null, tint = p.warn, modifier = Modifier.size(68.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("\u2066${w.tempC.roundToInt()}°C\u2069", style = tabularNumberStyle(54f, FontWeight.ExtraBold, p.tx))
                            Text(w.conditionFa, color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("دمای حسی \u2066${w.feelsLikeC.roundToInt()}°C\u2069  ·  \u2066${w.locationLabel}\u2069", color = p.tx2, fontSize = 12.sp)
                        }
                    }

                    if (w.error.isNotBlank()) {
                        Text(w.error, color = p.heat, fontSize = 11.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text("رطوبت", color = p.tx2, fontSize = 11.sp); Text("\u2066${w.humidityPct}%\u2069", style = tabularNumberStyle(16f, FontWeight.Bold, p.cool)) }
                        Column { Text("سرعت باد", color = p.tx2, fontSize = 11.sp); Text("\u2066${w.windKmh.roundToInt()} km/h\u2069", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)) }
                        Column { Text("فشار هوا", color = p.tx2, fontSize = 11.sp); Text("\u2066${w.pressureHpa} hPa\u2069", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)) }
                        Column { Text("شاخص \u2066UV\u2069", color = p.tx2, fontSize = 11.sp); Text("\u2066${"%.1f".format(w.uvIndex)}\u2069", style = tabularNumberStyle(16f, FontWeight.Bold, p.warn)) }
                    }
                }
            }
        }

        // Right: Live 10-Hour Strip + 5-Day Forecast
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DashCard(modifier = Modifier.fillMaxWidth().weight(0.88f), radius = 22.dp, topAccentBar = p.cool) {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("پیش‌بینی ساعتی مسیر (۱۰ ساعت آینده)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        if (w.hourly.isEmpty()) {
                            Text(if (w.loading) "در حال دریافت داده‌های زنده..." else "برای دریافت پیش‌بینی به اینترنت متصل شوید.", color = p.tx2, fontSize = 12.sp)
                        } else {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(w.hourly) { h ->
                                        Column(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(p.track)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(h.hourLabel, style = tabularNumberStyle(11f, FontWeight.SemiBold, p.tx2))
                                            Icon(weatherIconForCode(h.weatherCode), null, tint = p.warn, modifier = Modifier.size(20.dp))
                                            Text("${h.tempC}°", style = tabularNumberStyle(16f, FontWeight.ExtraBold, p.tx))
                                            Text("${h.precipProbPct}%", style = tabularNumberStyle(10f, FontWeight.Bold, p.cool))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DashCard(modifier = Modifier.fillMaxWidth().weight(1.12f), radius = 22.dp) {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("پیش‌بینی ۵ روز آینده", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        w.daily.forEach { d ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.track).padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(weatherIconForCode(d.weatherCode), null, tint = p.warn, modifier = Modifier.size(18.dp))
                                    Text(d.dayLabel, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "حداقل \u2066${d.minC}°\u2069  /  حداکثر \u2066${d.maxC}°\u2069",
                                    style = tabularNumberStyle(13f, FontWeight.Bold, p.acc)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun weatherIconForCode(code: Int): ImageVector = when (code) {
    0 -> Icons.Rounded.WbSunny
    1, 2, 3 -> Icons.Rounded.Cloud
    45, 48 -> Icons.Rounded.Air
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.WaterDrop
    71, 73, 75, 77 -> Icons.Rounded.Grain
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.WbSunny
}
