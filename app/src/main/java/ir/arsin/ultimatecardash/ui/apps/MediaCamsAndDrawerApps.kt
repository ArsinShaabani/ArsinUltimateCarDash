package ir.arsin.ultimatecardash.ui.apps

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.MediaFileItem
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * REAL Multi-View Automotive CameraX + REAL MP4 Dashcam VideoCapture Recording + Parking Guides + MCU 360 Bridge.
 * Properly rebinds front/rear lenses on switch and genuinely saves H.264 MP4 dashcam recordings to Movies/ArsinDashcam!
 */
@Composable
fun CamerasApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val slots = listOf("عقب / Rear", "جلو / Front")

    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
    }

    fun startOrStopRealDashcam() {
        val currentRec = activeRecording
        if (currentRec != null) {
            runCatching { currentRec.stop() }
            activeRecording = null
            vm.onDashcamRecordingChanged(false, 0, "")
            return
        }
        val vc = videoCaptureRef ?: run {
            vm.showToast("دوربین آماده ضبط نیست — مجوز دوربین را بررسی کنید")
            return
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val cv = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "ArsinDashcam_$stamp.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/ArsinDashcam")
            }
        }
        val outputOpts = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(cv).build()

        runCatching {
            activeRecording = vc.output
                .prepareRecording(context, outputOpts)
                .start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> vm.onDashcamRecordingChanged(true, 0, "")
                        is VideoRecordEvent.Status -> {
                            val sec = (event.recordingStats.recordedDurationNanos / 1_000_000_000L).toInt()
                            vm.onDashcamRecordingChanged(true, sec, "")
                        }
                        is VideoRecordEvent.Finalize -> {
                            activeRecording = null
                            val savedUri = event.outputResults.outputUri.toString()
                            vm.onDashcamRecordingChanged(false, 0, if (event.hasError()) "" else savedUri)
                            if (!event.hasError()) vm.refreshMediaLibraries()
                        }
                    }
                }
        }.onFailure {
            vm.showToast("خطای شروع ضبط دش‌کم: ${it.message}")
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        DashCard(modifier = Modifier.fillMaxSize(), radius = 24.dp, backgroundColor = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Rebind CameraX cleanly whenever user switches between Rear (0) and Front (1)!
                key(state.activeCameraSlot) {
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
                                    val recorder = Recorder.Builder()
                                        .setQualitySelector(QualitySelector.from(Quality.HD))
                                        .build()
                                    val vc = VideoCapture.withOutput(recorder)
                                    videoCaptureRef = vc

                                    val selector = if (state.activeCameraSlot == 1) {
                                        CameraSelector.DEFAULT_FRONT_CAMERA
                                    } else {
                                        CameraSelector.DEFAULT_BACK_CAMERA
                                    }
                                    provider.unbindAll()
                                    provider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Automotive Reverse Parking Distance Guidelines overlay
                if (state.showParkingLines) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawLine(p.heat, Offset(w * 0.22f, h * 0.92f), Offset(w * 0.30f, h * 0.72f), 5f, StrokeCap.Round)
                        drawLine(p.heat, Offset(w * 0.78f, h * 0.92f), Offset(w * 0.70f, h * 0.72f), 5f, StrokeCap.Round)
                        drawLine(p.heat, Offset(w * 0.30f, h * 0.72f), Offset(w * 0.70f, h * 0.72f), 3f)
                        drawLine(p.warn, Offset(w * 0.30f, h * 0.72f), Offset(w * 0.36f, h * 0.54f), 4f, StrokeCap.Round)
                        drawLine(p.warn, Offset(w * 0.70f, h * 0.72f), Offset(w * 0.64f, h * 0.54f), 4f, StrokeCap.Round)
                        drawLine(p.warn, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.64f, h * 0.54f), 2.5f)
                        drawLine(p.acc, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.41f, h * 0.40f), 3.5f, StrokeCap.Round)
                        drawLine(p.acc, Offset(w * 0.64f, h * 0.54f), Offset(w * 0.59f, h * 0.40f), 3.5f, StrokeCap.Round)
                    }
                }

                // Top Camera Controls & Real Dashcam REC Button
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
                        val m = state.dashcamElapsedSec / 60
                        val s = state.dashcamElapsedSec % 60
                        DashPill(
                            text = if (state.dashcamRecording) "REC %02d:%02d ●".format(m, s) else "ضبط دش‌کم (MP4)",
                            backgroundColor = if (state.dashcamRecording) p.heat else Color.Black.copy(alpha = 0.68f),
                            foregroundColor = if (state.dashcamRecording) p.onAlert else Color.White,
                            icon = if (state.dashcamRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            onClick = { startOrStopRealDashcam() }
                        )
                        DashPill(
                            text = if (state.showParkingLines) "خطوط پارک ✓" else "خطوط پارک",
                            backgroundColor = Color.Black.copy(alpha = 0.68f),
                            foregroundColor = if (state.showParkingLines) p.acc else Color.White,
                            icon = Icons.Rounded.GridOn,
                            onClick = { vm.toggleParkingLines() }
                        )
                        DashPill(
                            text = tr("Native 360 / AHD", "دوربین فابریک / ۳۶۰"),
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

/**
 * REAL Async Thumbnail Photo Gallery + Full-Screen Lightbox Viewer with Next/Prev!
 */
@Composable
fun PicturesApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
    var viewerIdx by remember { mutableIntStateOf(-1) }

    if (viewerIdx in state.photos.indices) {
        val item = state.photos[viewerIdx]
        var fullBmp by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(item.uriString) {
            fullBmp = withContext(Dispatchers.IO) { decodeScaledBitmap(context, item.uriString, 1280) }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val bmp = fullBmp
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashPill("${item.name} (${viewerIdx + 1}/${state.photos.size})", Color.Black.copy(alpha = 0.72f), Color.White)
                DashPill("بستن", p.heat, Color.White, icon = Icons.Rounded.Close, onClick = { viewerIdx = -1 })
            }
            if (viewerIdx > 0) {
                Box(
                    modifier = Modifier.align(Alignment.CenterStart).padding(16.dp).size(48.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)).clickable { viewerIdx-- },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
            if (viewerIdx < state.photos.lastIndex) {
                Box(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp).size(48.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)).clickable { viewerIdx++ },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ChevronRight, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Pictures (${state.photos.size})", "گالری تصاویر واقعی (${state.photos.size})"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            DashActionButton(label = tr("Scan USB / Storage", "اسکن حافظه"), accent = true, height = 40.dp, onClick = { vm.refreshMediaLibraries() })
        }
        if (state.photos.isEmpty()) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = p.tx2, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("No photos detected yet. Plug in USB or grant Storage permission.", "عکسی پیدا نشد. دسترسی حافظه را بدهید یا فلش USB وصل کنید."), color = p.tx2, fontSize = 14.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(state.photos) { idx, photo ->
                    PhotoThumbCard(photo = photo, onClick = { viewerIdx = idx })
                }
            }
        }
    }
}

@Composable
private fun PhotoThumbCard(photo: MediaFileItem, onClick: () -> Unit) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
    var thumb by remember(photo.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo.uriString) {
        thumb = withContext(Dispatchers.IO) { decodeScaledBitmap(context, photo.uriString, 260) }
    }
    DashCard(radius = 16.dp, onClick = onClick) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(110.dp).background(p.track),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = photo.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = p.tx2, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(photo.name, color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${"%.1f".format(photo.sizeMb)} MB", color = p.tx2, fontSize = 10.sp)
            }
        }
    }
}

private fun decodeScaledBitmap(context: android.content.Context, uriStr: String, maxDim: Int): Bitmap? = runCatching {
    val uri = Uri.parse(uriStr)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()

/** Hardware-accelerated ExoPlayer Video Player with Close/Back button & Park Safety Lock */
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
                    DashActionButton(label = tr("Disable Park Lock", "غیرفعال‌سازی قفل حرکت"), onClick = { vm.setParkSafetyLock(false) })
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
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashPill(
                    text = if (state.videoFullscreen) "خروج از تمام‌صفحه" else "تمام‌صفحه",
                    backgroundColor = Color.Black.copy(alpha = 0.72f),
                    foregroundColor = Color.White,
                    icon = if (state.videoFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    onClick = { vm.toggleVideoFullscreen() }
                )
                DashPill(
                    text = "بازگشت",
                    backgroundColor = p.heat,
                    foregroundColor = Color.White,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = { vm.closeVideoPlayer() }
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Videos (${state.videos.size})", "ویدیوها و کلیپ‌های دش‌کم (${state.videos.size})"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            DashActionButton(label = tr("Refresh Videos", "بروزرسانی"), accent = true, height = 40.dp, onClick = { vm.refreshMediaLibraries() })
        }
        if (state.videos.isEmpty()) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Movie, null, tint = p.tx2, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("No videos found on Local or USB storage.", "ویدیویی در حافظه یا فلش USB پیدا نشد (یا با دش‌کم ضبط کنید)."), color = p.tx2, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(state.videos) { vid ->
                    DashCard(modifier = Modifier.fillMaxWidth(), onClick = { vm.openVideo(vid.uriString) }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Movie, null, tint = p.acc)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(vid.name, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/** Built-in Android All-Apps Drawer */
@Composable
fun AndroidAppDrawerApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
