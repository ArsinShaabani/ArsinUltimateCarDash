package ir.arsin.ultimatecardash.ui.apps

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.BitmapDrawable
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.arsin.ultimatecardash.BuildConfig
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.NavMapStyle
import ir.arsin.ultimatecardash.core.NavPlaceResult
import ir.arsin.ultimatecardash.core.RouteSummary
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.hardware.NavigationMath
import ir.arsin.ultimatecardash.hardware.OfflineTileMath
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.gestures.MoveGestureDetector
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView as OsmMapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import org.maplibre.android.maps.MapView as MapLibreMapView

/**
 * Dual-Engine Flagship Automotive Navigation App (v3.1.0):
 * - Engine 1: MapLibre Native 3D Vector GL (`FillExtrusionLayer` REAL 3D extruded buildings, 58° 3D Chase-Cam,
 *             CARTO Dark/Voyager 3D with user API key + OpenFreeMap Fiord/Liberty/Dark 3D!)
 * - Engine 2: OSMDroid 2D HD Offline-Cached Map (Persian streets OLED Night + CARTO Day Retina @2x + 128 MB SQLite cache,
 *             also acts as guaranteed zero-crash fallback on legacy OpenGL ES 2.0 Chinese head units!)
 * - Pro Turn-by-Turn Navigator: up to 3 selectable OSRM alternative routes, Next + "Then Turn" maneuver preview,
 *   road-snapped glowing chevron, 1-tap Route Overview, 7 Iranian POI categories, long-press routing, Persian TTS & Demo Drive!
 */
@Composable
fun NavMapApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current

    var searchOpen by remember { mutableStateOf(false) }
    var stepsOpen by remember { mutableStateOf(false) }
    var stylePickerOpen by remember { mutableStateOf(false) }
    var offlinePickerOpen by remember { mutableStateOf(false) }
    var pinTapMode by remember { mutableStateOf(false) }
    var followVehicle by remember { mutableStateOf(true) }
    var centeredOnFirstFix by remember { mutableStateOf(false) }
    var overviewTrigger by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.onPermissionsGranted()
        vm.requestFreshGpsFix()
        followVehicle = true
    }

    // Automatically re-center map the moment the first real GPS / Fused location fix arrives!
    LaunchedEffect(state.gps.hasFix) {
        if (state.gps.hasFix && !centeredOnFirstFix) {
            centeredOnFirstFix = true
            followVehicle = true
        }
    }

    // Ensure Location binding is fresh whenever user enters the Navigation screen
    LaunchedEffect(Unit) {
        vm.refreshLocationBinding()
    }

    val supportsGlEs3 = remember(context) { isOpenGlEs3Supported(context) }
    val effectiveCartoKey = remember(state.cartoApiKeyOverride) {
        state.cartoApiKeyOverride.ifBlank { BuildConfig.CARTO_BASEMAPS_KEY }.trim()
    }
    val use3dVectorEngine = state.navMapStyle.is3dVector && supportsGlEs3

    val route = state.activeRoute
    val carLat = if (route != null && route.snappedLat != 0.0) route.snappedLat else state.gps.lat
    val carLon = if (route != null && route.snappedLon != 0.0) route.snappedLon else state.gps.lon
    val carBearing = if (route != null && route.snappedLat != 0.0) route.snappedBearingDeg else state.gps.bearingDeg

    Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
        // Dual-Engine Map Surface (Live switchable between 5 3D Vector Building styles & 2 2D Offline HD styles!)
        if (use3dVectorEngine) {
            MapLibre3DNavigationView(
                styleChoice = state.navMapStyle,
                cartoKey = effectiveCartoKey,
                buildings3dEnabled = state.nav3dBuildingsEnabled,
                tilt3d = state.map3dTilt,
                headingUp = state.mapHeadingUp,
                mapZoom = state.mapZoom,
                followVehicle = followVehicle,
                overviewTrigger = overviewTrigger,
                pinTapMode = pinTapMode,
                carLat = carLat,
                carLon = carLon,
                carBearing = carBearing,
                speedKmh = if (route?.simulationActive == true) route.simulationSpeedKmh else state.gps.speedKmh,
                route = route,
                onManualPan = { followVehicle = false },
                onPickDestination = { lat, lon, label ->
                    pinTapMode = false
                    followVehicle = true
                    vm.startRouteToCoordinate(lat, lon, label)
                }
            )
        } else {
            OsmDroid2DNavigationView(
                styleChoice = state.navMapStyle,
                cartoKey = effectiveCartoKey,
                headingUp = state.mapHeadingUp,
                mapZoom = state.mapZoom,
                followVehicle = followVehicle,
                overviewTrigger = overviewTrigger,
                pinTapMode = pinTapMode,
                carLat = carLat,
                carLon = carLon,
                carBearing = carBearing,
                speedKmh = if (route?.simulationActive == true) route.simulationSpeedKmh else state.gps.speedKmh,
                route = route,
                onPickDestination = { lat, lon, label ->
                    pinTapMode = false
                    followVehicle = true
                    vm.startRouteToCoordinate(lat, lon, label)
                }
            )
        }

        // Pin-Drop Mode Banner OR GPS Permission / GPS Off Actionable Banner OR OSM Speed Camera/Bump Alert!
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 50.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!state.gps.permissionGranted) {
                    DashPill(
                        text = "دسترسی موقعیت (GPS) داده نشده — لمس برای اعطا و یافتن مکان شما",
                        backgroundColor = p.heat,
                        foregroundColor = Color.White,
                        icon = Icons.Rounded.GpsOff,
                        onClick = {
                            locPermLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        }
                    )
                } else if (!state.gps.locationEnabled) {
                    DashPill(
                        text = "سرویس مکان‌یاب (GPS) دستگاه خاموش است — لمس برای روشن کردن",
                        backgroundColor = p.warn,
                        foregroundColor = Color.Black,
                        icon = Icons.Rounded.GpsOff,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }

                val hz = state.roadSafety.nearestHazard
                if (hz != null && state.roadSafety.nearestHazardDistM > 0) {
                    DashPill(
                        text = "${hz.labelFa} · در \u2066${state.roadSafety.nearestHazardDistM} m\u2069",
                        backgroundColor = if (hz.type == "camera") p.heat else p.warn,
                        foregroundColor = if (hz.type == "camera") Color.White else Color.Black,
                        icon = Icons.Rounded.Warning
                    )
                }

                if (pinTapMode) {
                    DashPill(
                        text = "روی هر خیابان روی نقشه لمس کنید تا مسیر کشیده شود (یا لمس طولانی)",
                        backgroundColor = p.cool,
                        foregroundColor = Color.Black,
                        icon = Icons.Rounded.PinDrop,
                        onClick = { pinTapMode = false }
                    )
                }
            }
        }

        // Top-Left: Pro Turn-by-Turn Maneuver HUD (with "Then Turn" + Multi-Route Picker) OR Search + POI Panel
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 50.dp, start = 16.dp)
                    .width(362.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (route != null) {
                    ActiveTurnByTurnCard(
                        route = route,
                        voiceMuted = state.navVoiceMuted,
                        stepsOpen = stepsOpen,
                        onToggleSteps = { stepsOpen = !stepsOpen },
                        onToggleVoice = { vm.toggleNavVoiceMuted() },
                        onToggleSim = { vm.toggleRouteSimulation(); followVehicle = true },
                        onSelectAlternative = { idx -> vm.selectRouteAlternative(idx); followVehicle = false; overviewTrigger++ },
                        onEndRoute = { vm.cancelRoute(); stepsOpen = false }
                    )

                    if (stepsOpen && route.steps.isNotEmpty()) {
                        DashCard(radius = 18.dp, backgroundColor = p.card.copy(alpha = 0.96f)) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().height(175.dp).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(route.steps) { idx, st ->
                                    val isCur = idx == route.currentStepIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCur) p.accSoft else p.track.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            maneuverIcon(st.maneuverType, st.maneuverModifier),
                                            null,
                                            tint = if (isCur) p.acc else p.cool,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = st.instructionFa,
                                            color = if (isCur) p.acc else p.tx,
                                            fontSize = 11.sp,
                                            fontWeight = if (isCur) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "\u2066${formatMetersShort(st.distanceMeters)}\u2069",
                                            style = tabularNumberStyle(10f, FontWeight.Bold, p.tx2)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (!searchOpen) {
                    DashCard(
                        radius = 22.dp,
                        backgroundColor = p.card.copy(alpha = 0.94f),
                        topAccentBar = p.cool,
                        onClick = { searchOpen = true; stylePickerOpen = false }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = p.acc, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("کجا برویم؟ (جستجوی خیابان، میدان، مکان)", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("یا روی هر خیابان لمس طولانی کنید تا مسیر سه‌بعدی کشیده شود", color = p.tx2, fontSize = 10.sp)
                            }
                            if (state.navRouting) {
                                CircularProgressIndicator(color = p.acc, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // 7 1-Tap Automotive POI Category Shortcuts (Iran & Global)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val cats = listOf(
                            Triple("پمپ بنزین", "fuel", Icons.Rounded.LocalGasStation),
                            Triple("جایگاه CNG", "cng fuel", Icons.Rounded.LocalGasStation),
                            Triple("پارکینگ", "parking", Icons.Rounded.LocalParking),
                            Triple("تعمیرگاه", "car repair", Icons.Rounded.Build),
                            Triple("بیمارستان", "hospital", Icons.Rounded.LocalHospital),
                            Triple("داروخانه", "pharmacy", Icons.Rounded.LocalPharmacy),
                            Triple("کافه", "cafe", Icons.Rounded.LocalCafe)
                        )
                        items(cats) { (lbl, q, ic) ->
                            DashPill(
                                text = lbl,
                                icon = ic,
                                backgroundColor = p.card.copy(alpha = 0.92f),
                                foregroundColor = p.tx,
                                borderColor = Color.White.copy(alpha = 0.10f),
                                onClick = {
                                    searchOpen = true
                                    stylePickerOpen = false
                                    query = lbl
                                    vm.searchNearbyCategory(q)
                                }
                            )
                        }
                    }

                    // Saved Home / Work Favorites + Pin-Drop Mode
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val home = state.savedPlaces.firstOrNull { it.category == "home" }
                        val work = state.savedPlaces.firstOrNull { it.category == "work" }
                        DashPill(
                            text = if (home != null) "خانه ← مسیر" else "ذخیره خانه",
                            icon = Icons.Rounded.Home,
                            backgroundColor = if (home != null) p.accSoft else p.card.copy(alpha = 0.90f),
                            foregroundColor = if (home != null) p.acc else p.tx2,
                            onClick = {
                                if (home != null) {
                                    vm.startRouteToCoordinate(home.lat, home.lon, home.name)
                                    followVehicle = true
                                } else {
                                    vm.saveCurrentLocationAs("خانه (Home)", "home")
                                }
                            }
                        )
                        DashPill(
                            text = if (work != null) "محل کار ← مسیر" else "ذخیره محل کار",
                            icon = Icons.Rounded.Work,
                            backgroundColor = if (work != null) p.cool.copy(alpha = 0.22f) else p.card.copy(alpha = 0.90f),
                            foregroundColor = if (work != null) p.cool else p.tx2,
                            onClick = {
                                if (work != null) {
                                    vm.startRouteToCoordinate(work.lat, work.lon, work.name)
                                    followVehicle = true
                                } else {
                                    vm.saveCurrentLocationAs("محل کار (Work)", "work")
                                }
                            }
                        )
                        DashPill(
                            text = "پین روی نقشه",
                            icon = Icons.Rounded.PinDrop,
                            backgroundColor = if (pinTapMode) p.cool else p.card.copy(alpha = 0.90f),
                            foregroundColor = if (pinTapMode) Color.Black else p.tx,
                            onClick = { pinTapMode = !pinTapMode }
                        )
                    }
                } else {
                    DashCard(radius = 22.dp, backgroundColor = p.card.copy(alpha = 0.97f), topAccentBar = p.acc) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    placeholder = { Text("مثلاً: میدان آزادی، برج میلاد، ولیعصر...", color = p.tx2, fontSize = 12.sp) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = p.tx,
                                        unfocusedTextColor = p.tx,
                                        focusedBorderColor = p.acc,
                                        unfocusedBorderColor = p.line
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                DashActionButton(
                                    label = "جستجو",
                                    onClick = { vm.searchPlaces(query) },
                                    accent = true,
                                    height = 46.dp
                                )
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = p.tx2,
                                    modifier = Modifier.size(24.dp).clickable { searchOpen = false }
                                )
                            }

                            if (state.searchResults.isEmpty() && !state.navSearching) {
                                Text("مقصدهای سریع (۱-لمسی برای ترسیم فوری مسیر):", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val presets = listOf(
                                        NavPlaceResult("میدان آزادی تهران", "میدان آزادی، تهران", 35.6997, 51.3380, 0f),
                                        NavPlaceResult("برج میلاد تهران", "بزرگراه همت، تهران", 35.7448, 51.3753, 0f),
                                        NavPlaceResult("میدان تجریش", "شمیرانات، تهران", 35.8044, 51.4285, 0f),
                                        NavPlaceResult("میدان ونک", "خیابان ولیعصر، تهران", 35.7575, 51.4099, 0f)
                                    )
                                    items(presets) { pl ->
                                        DashPill(
                                            text = pl.name,
                                            icon = Icons.Rounded.Star,
                                            backgroundColor = p.track,
                                            foregroundColor = p.cool,
                                            onClick = {
                                                vm.startRouteTo(pl)
                                                followVehicle = true
                                                searchOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (state.navSearching) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(color = p.acc, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("در حال جستجو در نقشه...", color = p.tx2, fontSize = 12.sp)
                                }
                            } else if (state.searchResults.isNotEmpty()) {
                                LazyColumn(modifier = Modifier.height(175.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.searchResults) { place ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(p.track)
                                                .clickable {
                                                    vm.startRouteTo(place)
                                                    followVehicle = true
                                                    searchOpen = false
                                                }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(place.name, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(place.subtitle, color = p.tx2, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text("\u2066${"%.1f".format(place.distanceKm)} km\u2069", color = p.acc, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top-Right: Map Style Selector + Offline Iran Maps + 3D Buildings Quick Badge (Crisp Persian RTL!)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashPill(
                    text = state.navMapStyle.labelFa
                        .replace("CARTO", "\u2066CARTO\u2069")
                        .replace("OLED", "\u2066OLED\u2069")
                        .replace("HD", "\u2066HD\u2069") + " ▾",
                    icon = Icons.Rounded.Layers,
                    backgroundColor = if (stylePickerOpen) p.cool else p.card.copy(alpha = 0.93f),
                    foregroundColor = if (stylePickerOpen) Color.Black else p.cool,
                    borderColor = p.cool.copy(alpha = 0.45f),
                    onClick = { stylePickerOpen = !stylePickerOpen; offlinePickerOpen = false }
                )
                DashPill(
                    text = if (state.offlineMap.downloading) "آفلاین ${state.offlineMap.downloadedTiles}/${state.offlineMap.totalTiles}"
                    else "نقشه آفلاین",
                    icon = Icons.Rounded.CloudDownload,
                    backgroundColor = if (offlinePickerOpen || state.offlineMap.downloading) p.warn else p.card.copy(alpha = 0.91f),
                    foregroundColor = if (offlinePickerOpen || state.offlineMap.downloading) Color.Black else p.warn,
                    borderColor = p.warn.copy(alpha = 0.45f),
                    onClick = { offlinePickerOpen = !offlinePickerOpen; stylePickerOpen = false }
                )
                if (use3dVectorEngine) {
                    DashPill(
                        text = if (state.nav3dBuildingsEnabled) "ساختمان \u20663D\u2069 ✓" else "ساختمان \u20663D\u2069",
                        icon = Icons.Rounded.Apartment,
                        backgroundColor = if (state.nav3dBuildingsEnabled) p.accSoft else p.card.copy(alpha = 0.90f),
                        foregroundColor = if (state.nav3dBuildingsEnabled) p.acc else p.tx2,
                        borderColor = if (state.nav3dBuildingsEnabled) p.acc.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f),
                        onClick = { vm.toggle3dBuildings() }
                    )
                }
            }
        }

        // Bottom-Left: Crisp Automotive Speed + OSM Red-Ring Road Speed Limit Sign + Real GPS Provider Telemetry Pod
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 86.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val roadLimit = state.roadSafety.roadSpeedLimitKmh
            if (roadLimit > 0) {
                val rawCur = if (state.obd.connected) state.obd.speedKmh else state.gps.speedKmh.roundToInt()
                val exceeding = rawCur > roadLimit + 5
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(if (exceeding) Color(0xFFFFE4E6) else Color.White)
                        .border(6.dp, Color(0xFFDC2626), CircleShape)
                        .clickable { vm.refreshRoadHazardsNow() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$roadLimit",
                        style = tabularNumberStyle(20f, FontWeight.ExtraBold, Color.Black)
                    )
                }
            }

            DashCard(
                radius = 20.dp,
                backgroundColor = p.card.copy(alpha = 0.92f),
                onClick = { vm.refreshRoadHazardsNow() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val rawSpd = when {
                        route?.simulationActive == true -> route.simulationSpeedKmh
                        state.obd.connected -> state.obd.speedKmh.toFloat()
                        else -> state.gps.speedKmh
                    }
                    val spd = if (state.metricUnits) rawSpd.roundToInt() else (rawSpd * 0.621371f).roundToInt()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$spd", style = tabularNumberStyle(28f, FontWeight.ExtraBold, if (state.speedWarningActive) p.heat else p.tx))
                        Text(if (state.metricUnits) "km/h" else "mph", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        val gpsLabel = when {
                            route?.simulationActive == true -> "SIM DRIVE"
                            !state.gps.permissionGranted -> "NO GPS PERM"
                            !state.gps.locationEnabled -> "GPS OFF"
                            state.gps.hasFix -> {
                                val prov = state.gps.provider.uppercase().ifBlank { "GPS" }
                                val accStr = "±${state.gps.accuracyM.roundToInt()}m"
                                if (state.gps.satellites > 0) "$prov · ${state.gps.satellites} SAT · $accStr" else "$prov LOCK · $accStr"
                            }
                            else -> "SEARCHING GPS..."
                        }
                        Text(
                            text = gpsLabel,
                            color = when {
                                route?.simulationActive == true -> p.warn
                                !state.gps.permissionGranted || !state.gps.locationEnabled -> p.heat
                                state.gps.hasFix -> p.acc
                                else -> p.cool
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("${state.gps.altitudeM.roundToInt()} m · ${carBearing.roundToInt()}°", style = tabularNumberStyle(12f, FontWeight.Bold, p.tx))
                        if (state.roadSafety.cachedHazardsCount > 0) {
                            Text("OSM · ${state.roadSafety.cachedHazardsCount} دوربین/سرعت‌گیر", color = p.cool, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Bottom-Center: Active Route Arrival ETA Bar
        if (route != null) {
            val arrivalMs = System.currentTimeMillis() + route.remainingEtaMinutes * 60_000L
            val arrivalStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(arrivalMs))
            DashCard(
                radius = 22.dp,
                backgroundColor = p.card.copy(alpha = 0.94f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${route.remainingEtaMinutes} min", style = tabularNumberStyle(18f, FontWeight.ExtraBold, p.acc))
                        Text("زمان باقیمانده", color = p.tx2, fontSize = 9.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${"%.1f".format(route.remainingDistanceKm)} km", style = tabularNumberStyle(16f, FontWeight.Bold, p.tx))
                        Text("فاصله تا مقصد", color = p.tx2, fontSize = 9.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(arrivalStr, style = tabularNumberStyle(16f, FontWeight.Bold, p.cool))
                        Text("ساعت رسیدن", color = p.tx2, fontSize = 9.sp)
                    }
                }
            }
        }

        // Right-Edge Floating Automotive Controls (3D Tilt, Heading/North, Overview, GPX, +/- Zoom, Recenter)
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (use3dVectorEngine) {
                MapFab(
                    icon = Icons.Rounded.ViewInAr,
                    active = state.map3dTilt,
                    onClick = { vm.toggleMap3dTilt(); followVehicle = true }
                )
            }
            MapFab(icon = Icons.Rounded.Explore, active = state.mapHeadingUp, onClick = { vm.toggleMapHeadingUp(); followVehicle = true })
            if (route != null) {
                MapFab(
                    icon = Icons.Rounded.Map,
                    active = !followVehicle,
                    onClick = { followVehicle = false; overviewTrigger++ }
                )
            }
            MapFab(
                icon = if (state.recordingTrail) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                active = state.recordingTrail,
                danger = state.recordingTrail,
                onClick = { vm.toggleTrailRecording() }
            )
            MapFab(icon = Icons.Rounded.Add, onClick = { vm.setMapZoom(state.mapZoom + 1.0) })
            MapFab(icon = Icons.Rounded.Remove, onClick = { vm.setMapZoom(state.mapZoom - 1.0) })
            MapFab(
                icon = Icons.Rounded.MyLocation,
                active = followVehicle && state.gps.hasFix,
                danger = !state.gps.permissionGranted || !state.gps.locationEnabled,
                onClick = {
                    if (!state.gps.permissionGranted) {
                        locPermLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    } else if (!state.gps.locationEnabled) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    } else {
                        vm.requestFreshGpsFix()
                        followVehicle = true
                        vm.setMapZoom(if (use3dVectorEngine) 17.0 else 16.0)
                    }
                }
            )
        }

        // Floating Offline Iran & Regional Map Pack Downloader Drawer!
        if (offlinePickerOpen) {
            val om = state.offlineMap
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                DashCard(
                    radius = 22.dp,
                    backgroundColor = p.card.copy(alpha = 0.97f),
                    borderColor = p.warn.copy(alpha = 0.55f),
                    topAccentBar = p.warn,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 96.dp, end = 68.dp)
                        .width(366.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(418.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("دانلود نقشه آفلاین ایران (بدون اینترنت)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Icon(Icons.Rounded.Close, null, tint = p.tx2, modifier = Modifier.size(20.dp).clickable { offlinePickerOpen = false })
                        }
                        Text(
                            "${om.statusText} · حجم کش: \u2066${"%.1f".format(om.cacheSizeMb)} MB\u2069",
                            color = if (om.downloading) p.warn else p.acc,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (om.downloading && om.totalTiles > 0) {
                            LinearProgressIndicator(
                                progress = { (om.downloadedTiles.toFloat() / om.totalTiles.toFloat()).coerceIn(0f, 1f) },
                                color = p.warn,
                                trackColor = p.track,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                            )
                            DashActionButton(label = "توقف دانلود", danger = true, height = 34.dp, modifier = Modifier.fillMaxWidth(), onClick = { vm.cancelOfflineDownload() })
                        }

                        DashActionButton(
                            label = "دانلود اطراف موقعیت فعلی GPS (زوم ۱۱ تا ۱۵)",
                            icon = Icons.Rounded.GpsFixed,
                            accent = true,
                            height = 38.dp,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.downloadCurrentGpsOfflineArea() }
                        )

                        OfflineTileMath.defaultIranPresets().forEach { preset ->
                            val isDone = preset.id in om.downloadedRegionIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDone) p.accSoft else p.track.copy(alpha = 0.75f))
                                    .clickable(enabled = !om.downloading) { vm.downloadOfflineRegion(preset) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.nameFa, color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("زوم \u2066${preset.minZoom}-${preset.maxZoom}\u2069 · حدود \u2066~${preset.approxSizeMb} MB\u2069", color = p.tx2, fontSize = 10.sp)
                                }
                                Icon(
                                    if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                    null,
                                    tint = if (isDone) p.acc else p.cool,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (om.cacheSizeMb > 0.1f) {
                            DashActionButton(
                                label = "پاکسازی کل کش نقشه آفلاین",
                                icon = Icons.Rounded.Delete,
                                danger = true,
                                height = 34.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { vm.clearOfflineMapCache() }
                            )
                        }
                    }
                }
            }
        }

        // Floating 7-Map Style Picker Drawer (rendered cleanly above map & clear of right-edge FAB rail!)
        if (stylePickerOpen) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                DashCard(
                    radius = 22.dp,
                    backgroundColor = p.card.copy(alpha = 0.97f),
                    borderColor = p.cool.copy(alpha = 0.5f),
                    topAccentBar = p.cool,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 96.dp, end = 68.dp)
                        .width(348.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(410.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("انتخاب نوع نقشه و نمای سه‌بعدی", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Icon(
                                Icons.Rounded.Close,
                                null,
                                tint = p.tx2,
                                modifier = Modifier.size(20.dp).clickable { stylePickerOpen = false }
                            )
                        }

                        if (!supportsGlEs3) {
                            Text(
                                "توجه: گرافیک این دستگاه OpenGL ES 2.0 است؛ برای جلوگیری از کرش، نقشه‌های ۲بعدی آفلاین فعال می‌شوند (روی گوشی‌ها و مانیتورهای جدید، ۵ نقشه سه‌بعدی ساختمان‌ها با ۶۰ فریم فعال است).",
                                color = p.warn,
                                fontSize = 10.sp
                            )
                        }

                        Text("نقشه‌های سه‌بعدی با نمای ساختمان‌ها (\u20663D Vector GL\u2069)", color = p.acc, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NavMapStyle.entries.filter { it.is3dVector }.forEach { st ->
                            MapStyleOptionRow(
                                style = st,
                                selected = state.navMapStyle == st,
                                enabled = supportsGlEs3,
                                onClick = {
                                    vm.setNavMapStyle(st)
                                    stylePickerOpen = false
                                }
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        Text("نقشه‌های دوبعدی فارسی با کش آفلاین (\u20662D HD\u2069)", color = p.cool, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NavMapStyle.entries.filter { !it.is3dVector }.forEach { st ->
                            MapStyleOptionRow(
                                style = st,
                                selected = state.navMapStyle == st,
                                enabled = true,
                                onClick = {
                                    vm.setNavMapStyle(st)
                                    stylePickerOpen = false
                                }
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text("موتور مسیریاب (${state.lastRouteProviderUsed.ifBlank { "۵-موتوره خودکار" }})", color = p.warn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ir.arsin.ultimatecardash.core.NavRouterProvider.entries) { rp ->
                                val sel = state.navRouterProvider == rp
                                DashPill(
                                    text = when (rp) {
                                        ir.arsin.ultimatecardash.core.NavRouterProvider.AUTO_MULTI -> "خودکار ۵-موتوره"
                                        ir.arsin.ultimatecardash.core.NavRouterProvider.VALHALLA -> "Valhalla"
                                        ir.arsin.ultimatecardash.core.NavRouterProvider.BROUTER -> "BRouter"
                                        ir.arsin.ultimatecardash.core.NavRouterProvider.OSRM -> "OSRM"
                                        ir.arsin.ultimatecardash.core.NavRouterProvider.NESHAN -> "نشان"
                                    },
                                    backgroundColor = if (sel) p.warn else p.track,
                                    foregroundColor = if (sel) Color.Black else p.tx,
                                    onClick = { vm.setNavRouterProvider(rp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hardware-Accelerated 60 FPS MapLibre Native 3D Vector Navigation Surface:
 * - REAL 3D Extruded Buildings (`FillExtrusionLayer` on CARTO `protomaps/buildings` & OpenFreeMap `openmaptiles/building`)
 * - 58° Tilted 3D Chase-Cam with dynamic forward look-ahead so upcoming turns & 3D buildings fill 70% of the screen
 * - Glowing dual-layer 3D route ribbons + alternative route lines + map-projected emerald vehicle chevron
 */
@Composable
private fun MapLibre3DNavigationView(
    styleChoice: NavMapStyle,
    cartoKey: String,
    buildings3dEnabled: Boolean,
    tilt3d: Boolean,
    headingUp: Boolean,
    mapZoom: Double,
    followVehicle: Boolean,
    overviewTrigger: Int,
    pinTapMode: Boolean,
    carLat: Double,
    carLon: Double,
    carBearing: Float,
    speedKmh: Float,
    route: RouteSummary?,
    onManualPan: () -> Unit,
    onPickDestination: (Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vehicleBitmap = remember { createVehicleArrowBitmap() }
    val destBitmap = remember { createDestPinBitmap() }

    val styleUrl = remember(styleChoice, cartoKey) {
        when (styleChoice) {
            NavMapStyle.CARTO_DARK_3D ->
                if (cartoKey.isNotBlank()) "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json?key=$cartoKey"
                else "https://tiles.openfreemap.org/styles/fiord"
            NavMapStyle.CARTO_VOYAGER_3D ->
                if (cartoKey.isNotBlank()) "https://basemaps.cartocdn.com/gl/voyager-gl-style/style.json?key=$cartoKey"
                else "https://tiles.openfreemap.org/styles/liberty"
            NavMapStyle.OFM_FIORD_3D -> "https://tiles.openfreemap.org/styles/fiord"
            NavMapStyle.OFM_LIBERTY_3D -> "https://tiles.openfreemap.org/styles/liberty"
            NavMapStyle.OFM_DARK_3D -> "https://tiles.openfreemap.org/styles/dark"
            else -> "https://tiles.openfreemap.org/styles/fiord"
        }
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReadyVersion by remember { mutableIntStateOf(0) }
    val latestPinTap = remember { mutableStateOf(pinTapMode) }
    latestPinTap.value = pinTapMode

    val mapView = remember {
        runCatching { MapLibre.getInstance(context.applicationContext) }
        val opts = MapLibreMapOptions.createFromAttributes(context).apply {
            textureMode(true)
        }
        MapLibreMapView(context, opts).apply {
            onCreate(null)
            getMapAsync { mlMap ->
                mlMap.uiSettings.apply {
                    isCompassEnabled = false
                    isLogoEnabled = false
                    isAttributionEnabled = false
                    isTiltGesturesEnabled = true
                    isRotateGesturesEnabled = true
                }
                mlMap.addOnMapLongClickListener { pt ->
                    onPickDestination(pt.latitude, pt.longitude, "مقصد انتخابی روی نقشه ۳بعدی")
                    true
                }
                mlMap.addOnMapClickListener { pt ->
                    if (latestPinTap.value) {
                        onPickDestination(pt.latitude, pt.longitude, "مقصد پین‌شده روی نقشه")
                        true
                    } else false
                }
                mlMap.addOnMoveListener(object : MapLibreMap.OnMoveListener {
                    override fun onMoveBegin(detector: MoveGestureDetector) { onManualPan() }
                    override fun onMove(detector: MoveGestureDetector) {}
                    override fun onMoveEnd(detector: MoveGestureDetector) {}
                })
                mapRef = mlMap
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> {}
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        runCatching {
            mapView.onStart()
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    // Load vector style & inject REAL 3D extruded buildings + glowing route & vehicle layers cleanly
    LaunchedEffect(mapRef, styleUrl) {
        val mlMap = mapRef ?: return@LaunchedEffect
        runCatching {
            mlMap.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
                runCatching {
                    inject3dBuildingsAndNavigationLayers(
                        style = loadedStyle,
                        styleChoice = styleChoice,
                        buildingsEnabled = buildings3dEnabled,
                        vehicleBitmap = vehicleBitmap,
                        destBitmap = destBitmap
                    )
                    styleReadyVersion++
                }
            }
        }
    }

    // Live toggle 3D building extrusion visibility without reloading the whole map style!
    LaunchedEffect(mapRef, buildings3dEnabled, styleReadyVersion) {
        val style = mapRef?.style ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect
        runCatching {
            val opacity = if (buildings3dEnabled) 0.88f else 0f
            (style.getLayer("arsin-3d-buildings") as? FillExtrusionLayer)?.setProperties(
                PropertyFactory.fillExtrusionOpacity(opacity)
            )
            (style.getLayer("building-3d") as? FillExtrusionLayer)?.setProperties(
                PropertyFactory.fillExtrusionOpacity(opacity)
            )
        }
    }

    // Update GeoJSON sources for active route, alternative route, destination pin & road-snapped vehicle chevron
    LaunchedEffect(mapRef, styleReadyVersion, route?.coordinates, route?.altCoordinates, carLat, carLon, carBearing) {
        val mlMap = mapRef ?: return@LaunchedEffect
        val style = mlMap.style ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect
        runCatching {
            val mainCoords = route?.coordinates.orEmpty()
            val altCoords = route?.altCoordinates.orEmpty()
            style.getSourceAs<GeoJsonSource>("arsin-main-route-src")
                ?.setGeoJson(
                    if (mainCoords.size >= 2) org.maplibre.geojson.FeatureCollection.fromFeature(
                        org.maplibre.geojson.Feature.fromGeometry(
                            org.maplibre.geojson.LineString.fromLngLats(
                                mainCoords.map { org.maplibre.geojson.Point.fromLngLat(it.second, it.first) }
                            )
                        )
                    ) else org.maplibre.geojson.FeatureCollection.fromFeatures(emptyList())
                )
            style.getSourceAs<GeoJsonSource>("arsin-alt-route-src")
                ?.setGeoJson(
                    if (altCoords.size >= 2) org.maplibre.geojson.FeatureCollection.fromFeature(
                        org.maplibre.geojson.Feature.fromGeometry(
                            org.maplibre.geojson.LineString.fromLngLats(
                                altCoords.map { org.maplibre.geojson.Point.fromLngLat(it.second, it.first) }
                            )
                        )
                    ) else org.maplibre.geojson.FeatureCollection.fromFeatures(emptyList())
                )

            val destPt = mainCoords.lastOrNull()
            style.getSourceAs<GeoJsonSource>("arsin-dest-src")?.setGeoJson(
                if (destPt != null) org.maplibre.geojson.FeatureCollection.fromFeature(
                    org.maplibre.geojson.Feature.fromGeometry(
                        org.maplibre.geojson.Point.fromLngLat(destPt.second, destPt.first)
                    )
                ) else org.maplibre.geojson.FeatureCollection.fromFeatures(emptyList())
            )
            val vehFeat = org.maplibre.geojson.Feature.fromGeometry(
                org.maplibre.geojson.Point.fromLngLat(carLon, carLat)
            ).apply { addNumberProperty("bearing", carBearing) }
            style.getSourceAs<GeoJsonSource>("arsin-vehicle-src")
                ?.setGeoJson(org.maplibre.geojson.FeatureCollection.fromFeature(vehFeat))
        }
    }

    // Smooth 3D Chase-Cam camera tracking (58° tilt + dynamic speed zoom + forward look-ahead!)
    LaunchedEffect(mapRef, styleReadyVersion, carLat, carLon, carBearing, tilt3d, headingUp, mapZoom, followVehicle, route != null) {
        val mlMap = mapRef ?: return@LaunchedEffect
        if (!followVehicle) return@LaunchedEffect
        runCatching {
            val targetZoom = when {
                route != null && speedKmh > 85f -> minOf(mapZoom, 15.6)
                route != null && tilt3d -> maxOf(mapZoom, 17.0)
                else -> mapZoom
            }
            val (camLat, camLon) = if (tilt3d && headingUp && route != null) {
                NavigationMath.offsetCoordinate(carLat, carLon, carBearing, 72.0)
            } else {
                carLat to carLon
            }
            val pos = CameraPosition.Builder()
                .target(LatLng(camLat, camLon))
                .zoom(targetZoom)
                .tilt(if (tilt3d) (if (route != null) 58.0 else 48.0) else 0.0)
                .bearing(if (headingUp) carBearing.toDouble() else 0.0)
                .build()
            mlMap.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 360)
        }
    }

    // 1-tap Route Overview framing entire route bounding box cleanly!
    LaunchedEffect(overviewTrigger) {
        if (overviewTrigger <= 0) return@LaunchedEffect
        val mlMap = mapRef ?: return@LaunchedEffect
        val pts = route?.coordinates ?: return@LaunchedEffect
        if (pts.size < 2) return@LaunchedEffect
        runCatching {
            val b = LatLngBounds.Builder()
            pts.forEach { b.include(LatLng(it.first, it.second)) }
            mlMap.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), 140, 120, 140, 140), 550)
        }
    }

    AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
}

private fun inject3dBuildingsAndNavigationLayers(
    style: Style,
    styleChoice: NavMapStyle,
    buildingsEnabled: Boolean,
    vehicleBitmap: Bitmap,
    destBitmap: Bitmap
) {
    val sourceIds = style.sources.map { it.id }.toSet()
    val firstSymbolId = style.layers.firstOrNull { it is SymbolLayer }?.id
    val buildingOpacity = if (buildingsEnabled) 0.88f else 0f

    // 1. REAL 3D Extruded Buildings Layer (auto-detects CARTO Protomaps vs OpenFreeMap OpenMapTiles!)
    val existingLiberty3d = style.getLayer("building-3d") as? FillExtrusionLayer
    if (existingLiberty3d != null) {
        existingLiberty3d.setProperties(
            PropertyFactory.fillExtrusionOpacity(buildingOpacity),
            PropertyFactory.fillExtrusionVerticalGradient(true)
        )
    } else if (style.getLayer("arsin-3d-buildings") == null) {
        val buildingSpec = when {
            "protomaps" in sourceIds -> arrayOf("protomaps", "buildings", "height", "min_height")
            "openmaptiles" in sourceIds -> arrayOf("openmaptiles", "building", "render_height", "render_min_height")
            else -> null
        }
        if (buildingSpec != null) {
            val srcId = buildingSpec[0]
            val srcLayer = buildingSpec[1]
            val heightProp = buildingSpec[2]
            val minHeightProp = buildingSpec[3]
            val heightExpr = Expression.toNumber(Expression.coalesce(Expression.get(heightProp), Expression.literal(13f)))
            val baseExpr = Expression.toNumber(Expression.coalesce(Expression.get(minHeightProp), Expression.literal(0f)))
            val colorExpr = when (styleChoice) {
                NavMapStyle.CARTO_DARK_3D -> Expression.interpolate(
                    Expression.linear(), heightExpr,
                    Expression.stop(0f, Expression.color(0xFF192334.toInt())),
                    Expression.stop(25f, Expression.color(0xFF25354C.toInt())),
                    Expression.stop(75f, Expression.color(0xFF395274.toInt()))
                )
                NavMapStyle.OFM_FIORD_3D -> Expression.interpolate(
                    Expression.linear(), heightExpr,
                    Expression.stop(0f, Expression.color(0xFF22334D.toInt())),
                    Expression.stop(25f, Expression.color(0xFF2F476B.toInt())),
                    Expression.stop(75f, Expression.color(0xFF476999.toInt()))
                )
                NavMapStyle.OFM_DARK_3D -> Expression.interpolate(
                    Expression.linear(), heightExpr,
                    Expression.stop(0f, Expression.color(0xFF181D26.toInt())),
                    Expression.stop(25f, Expression.color(0xFF262F3E.toInt())),
                    Expression.stop(75f, Expression.color(0xFF3B4961.toInt()))
                )
                else -> Expression.interpolate(
                    Expression.linear(), heightExpr,
                    Expression.stop(0f, Expression.color(0xFFD2DAE3.toInt())),
                    Expression.stop(25f, Expression.color(0xFFE1E8F0.toInt())),
                    Expression.stop(75f, Expression.color(0xFFF3F6FA.toInt()))
                )
            }

            val extrudeLayer = FillExtrusionLayer("arsin-3d-buildings", srcId).apply {
                sourceLayer = srcLayer
                minZoom = 13.5f
                setProperties(
                    PropertyFactory.fillExtrusionColor(colorExpr),
                    PropertyFactory.fillExtrusionHeight(heightExpr),
                    PropertyFactory.fillExtrusionBase(baseExpr),
                    PropertyFactory.fillExtrusionOpacity(buildingOpacity),
                    PropertyFactory.fillExtrusionVerticalGradient(true)
                )
            }
            if (firstSymbolId != null) {
                style.addLayerBelow(extrudeLayer, firstSymbolId)
            } else {
                style.addLayer(extrudeLayer)
            }
        }
    }

    // 2. Alternative Route Source + Dashed Slate Layer
    val emptyFc = """{"type":"FeatureCollection","features":[]}"""
    if (style.getSource("arsin-alt-route-src") == null) style.addSource(GeoJsonSource("arsin-alt-route-src", emptyFc))
    if (style.getLayer("arsin-alt-route-layer") == null) {
        style.addLayer(
            LineLayer("arsin-alt-route-layer", "arsin-alt-route-src").withProperties(
                PropertyFactory.lineColor(0xFF64748B.toInt()),
                PropertyFactory.lineWidth(6.5f),
                PropertyFactory.lineOpacity(0.75f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // 3. Main Active OSRM Route (Dual-Layer Neon Halo + Bright Cyan Core)
    if (style.getSource("arsin-main-route-src") == null) style.addSource(GeoJsonSource("arsin-main-route-src", emptyFc))
    if (style.getLayer("arsin-main-route-halo") == null) {
        style.addLayer(
            LineLayer("arsin-main-route-halo", "arsin-main-route-src").withProperties(
                PropertyFactory.lineColor(0xFF0284C7.toInt()),
                PropertyFactory.lineWidth(19f),
                PropertyFactory.lineOpacity(0.45f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer("arsin-main-route-core") == null) {
        style.addLayer(
            LineLayer("arsin-main-route-core", "arsin-main-route-src").withProperties(
                PropertyFactory.lineColor(0xFF38E8FF.toInt()),
                PropertyFactory.lineWidth(8.5f),
                PropertyFactory.lineOpacity(0.98f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // 4. Destination Beacon (SymbolLayer with vector pin bitmap — zero CircleLayer GL2Encoder crash!)
    style.addImage("arsin-dest-pin", destBitmap)
    if (style.getSource("arsin-dest-src") == null) style.addSource(GeoJsonSource("arsin-dest-src", emptyFc))
    if (style.getLayer("arsin-dest-layer") == null) {
        style.addLayer(
            SymbolLayer("arsin-dest-layer", "arsin-dest-src").withProperties(
                PropertyFactory.iconImage("arsin-dest-pin"),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.0f)
            )
        )
    }

    // 5. Road-Projected 3D Vehicle Chevron
    style.addImage("arsin-vehicle-chevron", vehicleBitmap)
    if (style.getSource("arsin-vehicle-src") == null) style.addSource(GeoJsonSource("arsin-vehicle-src", emptyFc))
    if (style.getLayer("arsin-vehicle-layer") == null) {
        style.addLayer(
            SymbolLayer("arsin-vehicle-layer", "arsin-vehicle-src").withProperties(
                PropertyFactory.iconImage("arsin-vehicle-chevron"),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.05f),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconRotate(Expression.get("bearing"))
            )
        )
    }
}

/**
 * Offline-Cached 2D HD Map Engine (OSMDroid — 128 MB SQLite cache, Persian street labels & CARTO @2x with API key,
 * guaranteed zero-crash even on legacy OpenGL ES 2.0 Android 8 head units).
 */
@Composable
private fun OsmDroid2DNavigationView(
    styleChoice: NavMapStyle,
    cartoKey: String,
    headingUp: Boolean,
    mapZoom: Double,
    followVehicle: Boolean,
    overviewTrigger: Int,
    pinTapMode: Boolean,
    carLat: Double,
    carLon: Double,
    carBearing: Float,
    speedKmh: Float,
    route: RouteSummary?,
    onPickDestination: (Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cartoSuffix = remember(cartoKey) {
        if (cartoKey.isNotBlank()) "@2x.png?key=$cartoKey" else "@2x.png"
    }
    val cartoDayHd = remember(cartoSuffix) {
        object : OnlineTileSourceBase(
            "CartoVoyagerHD_v2", 2, 19, 512, "@2x.png",
            arrayOf(
                "https://basemaps.cartocdn.com/rastertiles/voyager/",
                "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
                "https://b.basemaps.cartocdn.com/rastertiles/voyager/"
            )
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String =
                "$baseUrl${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}$cartoSuffix"
        }
    }

    val midnightNightFilter = remember {
        val desat = ColorMatrix().apply { setSaturation(0.22f) }
        val invertDark = ColorMatrix(
            floatArrayOf(
                -0.88f, 0f, 0f, 0f, 224f,
                0f, -0.87f, 0f, 0f, 228f,
                0f, 0f, -0.84f, 0f, 236f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        invertDark.preConcat(desat)
        ColorMatrixColorFilter(invertDark)
    }

    val vehicleDrawable = remember(context) { BitmapDrawable(context.resources, createVehicleArrowBitmap()) }
    val destDrawable = remember(context) { BitmapDrawable(context.resources, createDestPinBitmap()) }
    val latestPinTap = remember { mutableStateOf(pinTapMode) }
    latestPinTap.value = pinTapMode

    val mapView = remember {
        OsmMapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            controller.setZoom(mapZoom)
            controller.setCenter(GeoPoint(carLat, carLon))
        }
    }

    val altRouteLine = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = 0x9964748B.toInt()
            outlinePaint.strokeWidth = 9f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
        }
    }
    val mainRouteHalo = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = 0x660284C7
            outlinePaint.strokeWidth = 22f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
        }
    }
    val mainRouteCore = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = 0xFF38E8FF.toInt()
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
        }
    }
    val destMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = destDrawable
            isEnabled = false
        }
    }
    val vehicleMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = vehicleDrawable
            isFlat = false
        }
    }

    DisposableEffect(mapView) {
        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(pt: GeoPoint): Boolean {
                if (latestPinTap.value) {
                    onPickDestination(pt.latitude, pt.longitude, "مقصد پین‌شده روی نقشه")
                    return true
                }
                return false
            }

            override fun longPressHelper(pt: GeoPoint): Boolean {
                onPickDestination(pt.latitude, pt.longitude, "مقصد انتخابی روی نقشه")
                return true
            }
        })
        mapView.overlays.clear()
        mapView.overlays.add(eventsOverlay)
        mapView.overlays.add(altRouteLine)
        mapView.overlays.add(mainRouteHalo)
        mapView.overlays.add(mainRouteCore)
        mapView.overlays.add(destMarker)
        mapView.overlays.add(vehicleMarker)
        mapView.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = false
            override fun onZoom(event: ZoomEvent?): Boolean = false
        })
        onDispose { runCatching { mapView.onDetach() } }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        runCatching { mapView.onResume() }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onPause() }
        }
    }

    LaunchedEffect(styleChoice, cartoDayHd) {
        if (styleChoice == NavMapStyle.CARTO_DAY_2D || !styleChoice.isDark) {
            mapView.setTileSource(cartoDayHd)
            mapView.overlayManager.tilesOverlay.setColorFilter(null)
        } else {
            mapView.setTileSource(TileSourceFactory.MAPNIK)
            mapView.overlayManager.tilesOverlay.setColorFilter(midnightNightFilter)
        }
        mapView.invalidate()
    }

    LaunchedEffect(route?.coordinates, route?.altCoordinates, carLat, carLon, carBearing, headingUp, mapZoom, followVehicle) {
        val mainPts = route?.coordinates?.map { GeoPoint(it.first, it.second) }.orEmpty()
        val altPts = route?.altCoordinates?.map { GeoPoint(it.first, it.second) }.orEmpty()
        mainRouteHalo.setPoints(mainPts)
        mainRouteCore.setPoints(mainPts)
        altRouteLine.setPoints(altPts)

        val dest = mainPts.lastOrNull()
        if (dest != null) {
            destMarker.position = dest
            destMarker.isEnabled = true
        } else {
            destMarker.isEnabled = false
        }

        val carPt = GeoPoint(carLat, carLon)
        vehicleMarker.position = carPt
        if (headingUp) {
            vehicleMarker.isFlat = false
            vehicleMarker.rotation = 0f
        } else {
            vehicleMarker.isFlat = true
            vehicleMarker.rotation = -carBearing
        }

        if (followVehicle) {
            val targetZoom = when {
                route != null && speedKmh > 90f -> minOf(mapZoom, 15.0)
                route != null -> maxOf(mapZoom, 16.0)
                else -> mapZoom
            }
            mapView.mapOrientation = if (headingUp) -carBearing else 0f
            mapView.controller.animateTo(carPt, targetZoom, 320L)
        }
        mapView.invalidate()
    }

    LaunchedEffect(overviewTrigger) {
        if (overviewTrigger <= 0) return@LaunchedEffect
        val pts = route?.coordinates?.map { GeoPoint(it.first, it.second) }.orEmpty()
        if (pts.size >= 2) {
            runCatching {
                mapView.mapOrientation = 0f
                mapView.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(pts), true, 120)
            }
        }
    }

    AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
}

@Composable
private fun MapStyleOptionRow(
    style: NavMapStyle,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val p = LocalDashPalette.current
    val bg = when {
        selected -> p.accSoft
        !enabled -> p.track.copy(alpha = 0.35f)
        else -> p.track.copy(alpha = 0.78f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (selected) p.acc else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (style.is3dVector) Icons.Rounded.Apartment else Icons.Rounded.Layers,
            contentDescription = null,
            tint = if (selected) p.acc else if (enabled) p.cool else p.tx2,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = style.labelFa,
                color = if (enabled) p.tx else p.tx2,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
            )
            Text(
                text = style.subtitleFa,
                color = p.tx2,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, null, tint = p.acc, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ActiveTurnByTurnCard(
    route: RouteSummary,
    voiceMuted: Boolean,
    stepsOpen: Boolean,
    onToggleSteps: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleSim: () -> Unit,
    onSelectAlternative: (Int) -> Unit,
    onEndRoute: () -> Unit
) {
    val p = LocalDashPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DashCard(
            backgroundColor = Color(0xFF0E1D16),
            borderColor = p.acc.copy(alpha = 0.85f),
            topAccentBar = p.acc,
            radius = 22.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(p.acc),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = maneuverIcon(route.nextManeuverType, route.nextManeuverModifier),
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "\u2066${formatMetersShort(route.nextDistMeters)}\u2069",
                            style = tabularNumberStyle(26f, FontWeight.ExtraBold, p.acc)
                        )
                        Text(
                            text = route.nextManeuverFa.ifBlank { route.nextManeuver },
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // "Then Turn" Preview Strip (just like Google Maps / Neshan!)
                if (route.thenManeuverFa.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF08120E))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("بعدش:", color = p.cool, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Icon(
                            maneuverIcon(route.thenManeuverType, route.thenManeuverModifier),
                            null,
                            tint = p.cool,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = route.thenManeuverFa,
                            color = Color(0xFFD1E5DA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (route.offRouteMeters > 45f && !route.simulationActive) {
                    Text("خروج از مسیر تشخیص داده شد — در حال محاسبه مسیر جایگزین...", color = p.warn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Multi-Route Alternatives Selector Strip (when OSRM provides 2–3 route options!)
                if (route.alternatives.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(route.alternatives) { alt ->
                            val isSel = alt.index == route.selectedAlternativeIndex
                            DashPill(
                                text = "${if (alt.index == 0) "سریع‌ترین" else "مسیر ${alt.index + 1}"} · \u2066${alt.etaMinutes}m / ${"%.1f".format(alt.distanceKm)}km\u2069",
                                backgroundColor = if (isSel) p.cool else Color(0xFF13261D),
                                foregroundColor = if (isSel) Color.Black else Color(0xFFB8D3C6),
                                onClick = { onSelectAlternative(alt.index) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashPill(
                        text = if (route.simulationActive) "توقف شبیه‌ساز" else "تست حرکت",
                        icon = if (route.simulationActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        backgroundColor = if (route.simulationActive) p.warn else p.accSoft,
                        foregroundColor = if (route.simulationActive) Color.Black else p.acc,
                        onClick = onToggleSim
                    )
                    DashPill(
                        text = "مراحل (${route.steps.size})",
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        backgroundColor = if (stepsOpen) p.cool else p.track,
                        foregroundColor = if (stepsOpen) Color.Black else p.tx,
                        onClick = onToggleSteps
                    )
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(p.track).clickable { onToggleVoice() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (voiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            null,
                            tint = if (voiceMuted) p.heat else p.acc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    DashPill(
                        text = "پایان",
                        backgroundColor = p.heat.copy(alpha = 0.22f),
                        foregroundColor = p.heat,
                        onClick = onEndRoute
                    )
                }
            }
        }
    }
}

private fun isOpenGlEs3Supported(context: Context): Boolean = runCatching {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
}.getOrDefault(false)

private fun maneuverIcon(type: String, modifier: String): ImageVector = when (type.lowercase()) {
    "arrive" -> Icons.Rounded.Flag
    "roundabout", "rotary" -> Icons.Rounded.RoundaboutRight
    else -> when (modifier.lowercase()) {
        "right", "sharp right" -> Icons.Rounded.TurnRight
        "slight right" -> Icons.Rounded.TurnSlightRight
        "left", "sharp left" -> Icons.Rounded.TurnLeft
        "slight left" -> Icons.Rounded.TurnSlightLeft
        "uturn" -> Icons.Rounded.UTurnLeft
        else -> Icons.Rounded.Straight
    }
}

private fun formatMetersShort(m: Int): String =
    if (m >= 1000) "${"%.1f".format(m / 1000f)} km" else "${(m / 10 * 10).coerceAtLeast(10)} m"

private fun createVehicleArrowBitmap(): Bitmap {
    val size = 60
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557BC96A
        style = Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size / 2f, 27f, glowPaint)

    val path = AndroidPath().apply {
        moveTo(size / 2f, 6f)
        lineTo(size - 10f, size - 9f)
        lineTo(size / 2f, size - 19f)
        lineTo(10f, size - 9f)
        close()
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF7BC96A.toInt()
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)
    return bmp
}

private fun createDestPinBitmap(): Bitmap {
    val size = 56
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawCircle(size / 2f, size / 2f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FF4A5A })
    canvas.drawCircle(size / 2f, size / 2f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF4A5A.toInt() })
    canvas.drawCircle(size / 2f, size / 2f, 5.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
    return bmp
}

@Composable
private fun MapFab(
    icon: ImageVector,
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
