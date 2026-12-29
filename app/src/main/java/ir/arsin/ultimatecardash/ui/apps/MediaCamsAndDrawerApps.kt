package ir.arsin.ultimatecardash.ui.apps

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

/** Multi-View Automotive Cameras (CameraX + Parking Guidelines + Native MCU 360/Rear Cam Bridge) */
@Composable
fun CamerasApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val slots = listOf("Rear", "Front", "Left", "Right")

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        DashCard(modifier = Modifier.fillMaxSize(), radius = 24.dp, backgroundColor = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Live CameraX feed (automatically binds Rear or Front/USB camera if present)
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            runCatching {
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val selector = if (state.activeCameraSlot == 1) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, selector, preview)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Automotive Reverse Parking Distance Guidelines overlay
                if (state.showParkingLines) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        // Red closest zone
                        drawLine(p.heat, Offset(w * 0.22f, h * 0.92f), Offset(w * 0.30f, h * 0.72f), 5f, StrokeCap.Round)
                        drawLine(p.heat, Offset(w * 0.78f, h * 0.92f), Offset(w * 0.70f, h * 0.72f), 5f, StrokeCap.Round)
                        drawLine(p.heat, Offset(w * 0.30f, h * 0.72f), Offset(w * 0.70f, h * 0.72f), 3f)
                        // Amber middle zone
                        drawLine(p.warn, Offset(w * 0.30f, h * 0.72f), Offset(w * 0.36f, h * 0.54f), 4f, StrokeCap.Round)
                        drawLine(p.warn, Offset(w * 0.70f, h * 0.72f), Offset(w * 0.64f, h * 0.54f), 4f, StrokeCap.Round)
                        drawLine(p.warn, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.64f, h * 0.54f), 2.5f)
                        // Green safe zone
                        drawLine(p.acc, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.41f, h * 0.40f), 3.5f, StrokeCap.Round)
                        drawLine(p.acc, Offset(w * 0.64f, h * 0.54f), Offset(w * 0.59f, h * 0.40f), 3.5f, StrokeCap.Round)
                    }
                }

                // Top Camera View Switcher & Native MCU 360 Bridge
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp).align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        slots.forEachIndexed { idx, name ->
                            val sel = state.activeCameraSlot == idx
                            DashPill(
                                text = name,
                                backgroundColor = if (sel) p.acc else Color.Black.copy(alpha = 0.65f),
                                foregroundColor = if (sel) p.onAcc else Color.White,
                                onClick = { vm.selectCameraSlot(idx) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashPill(
                            text = if (state.dashcamRecording) "REC Loop ●" else "Dashcam",
                            backgroundColor = if (state.dashcamRecording) p.heat else Color.Black.copy(alpha = 0.65f),
                            foregroundColor = if (state.dashcamRecording) p.onAlert else Color.White,
                            icon = Icons.Rounded.FiberManualRecord,
                            onClick = { vm.toggleDashcamRecording() }
                        )
                        DashPill(
                            text = if (state.showParkingLines) "Guides ON" else "Guides OFF",
                            backgroundColor = Color.Black.copy(alpha = 0.65f),
                            foregroundColor = if (state.showParkingLines) p.acc else Color.White,
                            icon = Icons.Rounded.GridOn,
                            onClick = { vm.toggleParkingLines() }
                        )
                        DashPill(
                            text = tr("Native 360 / AHD Cam", "دوربین فابریک / ۳۶۰"),
                            backgroundColor = p.cool,
                            foregroundColor = Color.Black,
                            icon = Icons.Rounded.Videocam,
                            onClick = { vm.launchNativeCamera() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PicturesApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Pictures (Local & USB)", "گالری تصاویر (داخلی و فلش)"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            DashActionButton(label = tr("Scan USB / Storage", "اسکن حافظه"), accent = true, height = 40.dp, onClick = { vm.refreshMediaLibraries() })
        }
        if (state.photos.isEmpty()) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = p.tx2, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("No photos detected yet. Plug in a USB drive or grant Storage permission.", "عکسی پیدا نشد. فلش USB وصل کنید یا دسترسی حافظه را بدهید."), color = p.tx2, fontSize = 14.sp)
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(state.photos) { photo ->
                    DashCard(radius = 16.dp) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = p.acc, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(photo.name, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${"%.1f".format(photo.sizeMb)} MB", color = p.tx2, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Hardware-accelerated ExoPlayer Video Player with Park Safety Lock option */
@Composable
fun VideosApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current

    if (state.parkSafetyLockEnabled && state.obd.gear != "P") {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DashCard(radius = 24.dp) {
                Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("Video paused while driving (Park Safety Lock)", "پخش ویدیو حین حرکت قفل است"), color = p.warn, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    DashActionButton(label = tr("Disable Park Lock in Settings", "تغییر در تنظیمات"), onClick = { vm.setParkSafetyLock(false) })
                }
            }
        }
        return
    }

    if (state.activeVideoUri != null) {
        val exo = remember(state.activeVideoUri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(state.activeVideoUri))
                prepare()
                playWhenReady = true
            }
        }
        DisposableEffect(exo) {
            onDispose { exo.release() }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { player = exo } },
                modifier = Modifier.fillMaxSize()
            )
            DashPill(
                text = if (state.videoFullscreen) "Exit Fullscreen" else "Fullscreen",
                backgroundColor = Color.Black.copy(alpha = 0.7f),
                foregroundColor = Color.White,
                icon = if (state.videoFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                onClick = { vm.toggleVideoFullscreen() },
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Videos (Hardware ExoPlayer)", "ویدیوها (پخش سخت‌افزاری)"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            DashActionButton(label = tr("Refresh Videos", "بروزرسانی"), accent = true, height = 40.dp, onClick = { vm.refreshMediaLibraries() })
        }
        if (state.videos.isEmpty()) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Movie, null, tint = p.tx2, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("No videos found on Local or USB storage.", "ویدیویی در حافظه داخلی یا فلش USB پیدا نشد."), color = p.tx2, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(state.videos) { vid ->
                    DashCard(modifier = Modifier.fillMaxWidth(), onClick = { vm.openVideo(vid.uriString) }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Movie, null, tint = p.acc)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(vid.name, color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("${"%.1f".format(vid.sizeMb)} MB ${if (vid.isUsb) "· USB" else "· Local"}", color = p.tx2, fontSize = 12.sp)
                                }
                            }
                            DashPill("PLAY", p.acc, p.onAcc)
                        }
                    }
                }
            }
        }
    }
}

/** Built-in Android All-Apps Drawer (launch Waze, Neshan, Balad, Spotify, etc. seamlessly) */
@Composable
fun AndroidAppDrawerApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Installed Android Apps (${state.androidApps.size})", "برنامه‌های نصب‌شده اندروید (${state.androidApps.size})"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            DashActionButton(label = tr("Refresh", "بروزرسانی"), height = 40.dp, onClick = { vm.refreshSystemInfo() })
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 145.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.androidApps) { app ->
                DashCard(radius = 18.dp, onClick = { vm.launchAndroidApp(app.packageName) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Android, null, tint = if (app.isSystem) p.cool else p.acc, modifier = Modifier.size(30.dp))
                        Text(app.label, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Text(app.packageName.substringAfterLast('.'), color = p.tx2, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
