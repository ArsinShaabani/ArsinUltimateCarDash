package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

/**
 * Full-bleed MapLibre Native Vector/Offline Map with Destination Search,
 * Turn-by-Turn guidance card, live GPS speed badge, 2D/3D tilt, and GPX trail recorder.
 */
@Composable
fun NavMapApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }

    val mapStyleUrl = remember(state.darkTheme, state.offlineTilesPath) {
        when {
            state.offlineTilesPath.isNotBlank() -> state.offlineTilesPath
            state.darkTheme -> "https://tiles.openfreemap.org/styles/dark"
            else -> "https://tiles.openfreemap.org/styles/liberty"
        }
    }

    val mapView = remember {
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                Lifecycle.Event.ON_DESTROY -> runCatching { mapView.onDestroy() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
        }
    }

    LaunchedEffect(mapStyleUrl, mapLibreRef) {
        mapLibreRef?.setStyle(Style.Builder().fromUri(mapStyleUrl))
    }

    LaunchedEffect(state.gps.lat, state.gps.lon, state.mapZoom, state.map3dTilt, state.mapHeadingUp, mapLibreRef) {
        val map = mapLibreRef ?: return@LaunchedEffect
        val pos = CameraPosition.Builder()
            .target(LatLng(state.gps.lat, state.gps.lon))
            .zoom(state.mapZoom)
            .tilt(if (state.map3dTilt) 50.0 else 0.0)
            .bearing(if (state.mapHeadingUp) state.gps.bearingDeg.toDouble() else 0.0)
            .build()
        runCatching { map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 350) }
    }

    Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
        // Real MapLibre Native GL MapView (gracefully renders fallback grid if offline with no cache)
        AndroidView(
            factory = {
                mapView.getMapAsync { mlMap ->
                    mlMap.uiSettings.isCompassEnabled = false
                    mlMap.uiSettings.isLogoEnabled = false
                    mlMap.uiSettings.isAttributionEnabled = false
                    mlMap.setStyle(Style.Builder().fromUri(mapStyleUrl))
                    mapLibreRef = mlMap
                }
                mapView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle center vehicle chevron indicator
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(44.dp)
        ) {
            val path = Path().apply {
                moveTo(size.width / 2f, 4f)
                lineTo(size.width - 8f, size.height - 6f)
                lineTo(size.width / 2f, size.height - 16f)
                lineTo(8f, size.height - 6f)
                close()
            }
            drawPath(path, color = p.cool)
            drawPath(path, color = Color.Black, style = Stroke(width = 2.5f))
        }

        // Top-left: Active Route Maneuver Card OR "Where to?" search bar
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 54.dp, start = 18.dp)
                .width(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.activeRoute != null) {
                val r = state.activeRoute
                DashCard(backgroundColor = p.acc, borderColor = p.acc, radius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Navigation, null, tint = p.onAcc, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${r.nextDistMeters} m",
                                    style = tabularNumberStyle(26f, FontWeight.ExtraBold, p.onAcc)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.2f))
                                    .clickable { vm.cancelRoute() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(tr("End", "پایان"), color = p.onAcc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(r.nextManeuver, color = p.onAcc.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.nextStreet, color = p.onAcc, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${r.destinationName} · ${"%.1f".format(r.distanceKm)} km · ${r.etaMinutes} min",
                            color = p.onAcc.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
            } else if (!searchOpen) {
                DashCard(
                    radius = 24.dp,
                    backgroundColor = p.card.copy(alpha = 0.94f),
                    onClick = { searchOpen = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = p.acc, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tr("Where to? (Offline / Online)", "کجا برویم؟ (جستجوی مسیر)"),
                            color = p.tx2,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                DashCard(radius = 22.dp, backgroundColor = p.card.copy(alpha = 0.97f)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                placeholder = { Text(tr("City, street, POI...", "نام مکان یا خیابان..."), color = p.tx2, fontSize = 14.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = p.tx,
                                    unfocusedTextColor = p.tx,
                                    focusedBorderColor = p.acc,
                                    unfocusedBorderColor = p.line
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            DashActionButton(
                                label = tr("Go", "جستجو"),
                                onClick = { vm.searchPlaces(query) },
                                accent = true,
                                height = 46.dp
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = p.tx2,
                                modifier = Modifier.size(26.dp).clickable { searchOpen = false }
                            )
                        }
                        if (state.searchResults.isNotEmpty()) {
                            LazyColumn(modifier = Modifier.height(170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.searchResults) { place ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(p.track)
                                            .clickable {
                                                vm.startRouteTo(place)
                                                searchOpen = false
                                            }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(place.name, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(place.subtitle, color = p.tx2, fontSize = 11.sp, maxLines = 1)
                                        }
                                        Text("${"%.1f".format(place.distanceKm)} km", color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live GPS Telemetry Mini-Card
            DashCard(radius = 20.dp, backgroundColor = p.card.copy(alpha = 0.88f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val spd = if (state.metricUnits) state.gps.speedKmh.roundToInt() else (state.gps.speedKmh * 0.621371f).roundToInt()
                    Column {
                        Text(
                            text = "$spd",
                            style = tabularNumberStyle(30f, FontWeight.ExtraBold, p.tx)
                        )
                        Text(if (state.metricUnits) "km/h" else "mph", color = p.tx2, fontSize = 11.sp)
                    }
                    Column {
                        Text(
                            text = "${state.gps.altitudeM.roundToInt()} m",
                            style = tabularNumberStyle(15f, FontWeight.Bold, p.acc)
                        )
                        Text(
                            text = if (state.gps.hasFix) "GPS · ${state.gps.satellites} sats" else "GPS Ready",
                            color = p.tx2,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Right-edge floating automotive map controls (North/Heading, 2D/3D, Record GPX, +/- Zoom)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapFab(icon = Icons.Rounded.Explore, active = state.mapHeadingUp, onClick = { vm.toggleMapHeadingUp() })
            MapFab(icon = Icons.Rounded.Layers, active = state.map3dTilt, onClick = { vm.toggleMap3d() })
            MapFab(
                icon = if (state.recordingTrail) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                active = state.recordingTrail,
                danger = state.recordingTrail,
                onClick = { vm.toggleTrailRecording() }
            )
            MapFab(icon = Icons.Rounded.Add, onClick = { vm.setMapZoom(state.mapZoom + 1.0) })
            MapFab(icon = Icons.Rounded.Remove, onClick = { vm.setMapZoom(state.mapZoom - 1.0) })
            MapFab(icon = Icons.Rounded.MyLocation, onClick = { vm.setMapZoom(15.5) })
        }
    }
}

@Composable
private fun MapFab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalDashPalette.current
    val bg = when {
        danger -> p.heat
        active -> p.acc
        else -> p.card.copy(alpha = 0.92f)
    }
    val fg = when {
        danger -> p.onAlert
        active -> p.onAcc
        else -> p.tx
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
    }
}

/** GPX Trails Manager */
@Composable
fun TrailsApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(tr("GPX Trails & Off-Road Tracks", "مسیرهای GPX و آفرود"), color = p.tx, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(tr("Crash-safe incremental GPX recorder survives ACC power cuts", "ضبط ایمن مسیر GPX با مقاومت در برابر قطع ناگهانی برق خودرو"), color = p.tx2, fontSize = 13.sp)
            }
            DashActionButton(
                label = if (state.recordingTrail) tr("Stop Recording (${"%.2f".format(state.recordedTrailKm)} km)", "توقف ضبط") else tr("Start GPX Recording", "شروع ضبط مسیر"),
                icon = if (state.recordingTrail) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                accent = !state.recordingTrail,
                danger = state.recordingTrail,
                onClick = { vm.toggleTrailRecording() }
            )
        }

        if (state.gpxTrails.isEmpty()) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Route, null, tint = p.tx2, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(tr("No saved GPX trails yet — press Start Recording above.", "هنوز مسیر GPX ذخیره نشده است."), color = p.tx2, fontSize = 15.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(state.gpxTrails) { trail ->
                    DashCard(modifier = Modifier.fillMaxWidth(), onClick = { vm.toggleTrailVisible(trail.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF000000L or trail.colorHex.toLong()))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(trail.name, color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("${"%.2f".format(trail.distanceKm)} km · ${trail.pointsCount} waypoints", color = p.tx2, fontSize = 12.sp)
                                }
                            }
                            Icon(
                                if (trail.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = if (trail.visible) p.acc else p.tx2
                            )
                        }
                    }
                }
            }
        }
    }
}
