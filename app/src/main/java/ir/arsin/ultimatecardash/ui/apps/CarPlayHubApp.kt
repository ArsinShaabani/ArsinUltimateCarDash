package ir.arsin.ultimatecardash.ui.apps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ir.arsin.ultimatecardash.core.CarPlayMode
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * مرکز هوشمند اپل کارپلی بی‌سیم (`CarPlay Hub` — DashAppId.CARPLAY):
 * پشتیبانی کامل از هر ۲ نوع مانیتور اندرویدی:
 * 1) مانیتورهای دارای چیپ CarPlay (ZLINK5 / TLink5 / CarLink 2.0 / SpeedPlay / CarLetter) -> اتصال مستقیم و ۱-لمسی
 * 2) مانیتورهای بدون چیپ با دانگل USB Carlinkit CPC200-CCPA -> درایور بومی USB H.264 MediaCodec داخل خود برنامه بدون AutoKit!
 * 3) مانیتورهای بدون چیپ و بدون دانگل -> گیرنده بی‌سیم محلی AirCast + نوار کناری شیشه‌ای Apple CarPlay + کنترل Siri و بلوتوث!
 */
@Composable
fun CarPlayHubApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay

    // Edge-to-Edge True Fullscreen Mode for AirPlay Pro / Live Cast!
    if (cp.airCastFullscreen) {
        val liveBitmap = remember(cp.liveCastFrameSeq) {
            cp.liveCastFrameBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
        }
        val qrBitmap = remember(cp.airCastUrl) { generateQrCodeBitmap(cp.airCastUrl, 320) }
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (liveBitmap != null) {
                Image(
                    bitmap = liveBitmap.asImageBitmap(),
                    contentDescription = "AirPlay Pro Fullscreen Cast",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(210.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "QR", modifier = Modifier.fillMaxSize())
                        }
                    }
                    Text("حالت تمام‌صفحه AirPlay Pro آماده دریافت تصویر/ویدیو است", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(cp.airCastUrl, style = tabularNumberStyle(13f, FontWeight.Bold, p.cool))
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashPill(
                    text = "خروج از تمام‌صفحه",
                    icon = Icons.Rounded.FullscreenExit,
                    backgroundColor = Color.Black.copy(alpha = 0.78f),
                    foregroundColor = Color.White,
                    borderColor = p.cool.copy(alpha = 0.65f),
                    onClick = { vm.toggleAirCastFullscreen(false) }
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // نوار شیشه‌ای چپ دقیقاً به سبک Apple CarPlay (ساعت، 5G، میانبرهای رنگی، دکمه Home/Siri)
        if (cp.showCarPlaySidebar) {
            AppleCarPlayGlassSidebar(
                state = state,
                onOpenNav = { vm.openApp(DashAppId.NAV) },
                onOpenMedia = { vm.openApp(DashAppId.MEDIA) },
                onOpenPhone = { vm.openApp(DashAppId.PHONE) },
                onOpenDiag = { vm.openApp(DashAppId.DIAG) },
                onTriggerSiri = { vm.triggerCarPlaySiri() },
                modifier = Modifier.width(74.dp).fillMaxHeight()
            )
        }

        // استیج اصلی CarPlay Hub (با جهت RTL برای متون فارسی تمیز و بدون به‌هم‌ریختگی BiDi)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // انتخابگر ۳ حالت اتصال (با چیپ / بدون چیپ Carlinkit / بدون چیپ و بدون دانگل AirCast)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPlayMode.entries.forEach { m ->
                    val sel = cp.mode == m
                    val accent = when (m) {
                        CarPlayMode.NATIVE_CHIP -> p.acc
                        CarPlayMode.USB_CARLINKIT -> p.cool
                        CarPlayMode.WIRELESS_AIRCAST -> Color(0xFFA855F7)
                        CarPlayMode.MIRACAST_MIRROR -> p.warn
                    }
                    DashCard(
                        modifier = Modifier.weight(1f).height(58.dp),
                        radius = 16.dp,
                        topAccentBar = if (sel) accent else null,
                        borderColor = if (sel) accent else null,
                        onClick = { vm.setCarPlayMode(m) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = when (m) {
                                    CarPlayMode.NATIVE_CHIP -> Icons.Rounded.Memory
                                    CarPlayMode.USB_CARLINKIT -> Icons.Rounded.Usb
                                    CarPlayMode.WIRELESS_AIRCAST -> Icons.Rounded.Wifi
                                    CarPlayMode.MIRACAST_MIRROR -> Icons.Rounded.ScreenShare
                                },
                                contentDescription = null,
                                tint = if (sel) accent else p.tx2,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.labelFa, color = if (sel) p.tx else p.tx2, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                Text(m.labelEn, color = p.tx2, fontSize = 8.sp, maxLines = 1)
                            }
                        }
                    }
                }
                DashActionButton(
                    label = "",
                    icon = Icons.Rounded.Refresh,
                    height = 54.dp,
                    onClick = { vm.refreshCarPlayHub() }
                )
            }

            // محتوای اصلی هر حالت
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // پنل زنده CarPlay / استریم / AirCast / Miracast
                DashCard(
                    modifier = Modifier.weight(1.35f).fillMaxHeight(),
                    radius = 24.dp,
                    topAccentBar = when (cp.mode) {
                        CarPlayMode.NATIVE_CHIP -> p.acc
                        CarPlayMode.USB_CARLINKIT -> p.cool
                        CarPlayMode.WIRELESS_AIRCAST -> Color(0xFFA855F7)
                        CarPlayMode.MIRACAST_MIRROR -> p.warn
                    }
                ) {
                    when (cp.mode) {
                        CarPlayMode.NATIVE_CHIP -> NativeChipCarPlayStage(state, vm)
                        CarPlayMode.USB_CARLINKIT -> CarlinkitNativeH264Stage(state, vm)
                        CarPlayMode.WIRELESS_AIRCAST -> WirelessAirCastStage(state, vm)
                        CarPlayMode.MIRACAST_MIRROR -> MiracastMirrorStage(state, vm)
                    }
                }

                // کارت کنترلرهای سریع iPhone + لاگ وضعیت اتصال
                DashCard(modifier = Modifier.weight(0.72f).fillMaxHeight(), radius = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PhoneIphone, null, tint = p.cool, modifier = Modifier.size(20.dp))
                                Text("مرکز کنترل بی‌سیم آیفون", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            DashActionButton(
                                label = "فراخوانی Siri / دستیار صوتی",
                                icon = Icons.Rounded.Mic,
                                accent = true,
                                height = 42.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { vm.triggerCarPlaySiri() }
                            )
                            DashActionButton(
                                label = "باز کردن بلوتوث HFP مانیتور",
                                icon = Icons.Rounded.Call,
                                height = 40.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    if (!vm.mcuBridge.launchNativeBluetoothPhone()) {
                                        vm.openApp(DashAppId.PHONE)
                                    }
                                }
                            )
                            DashActionButton(
                                label = if (cp.showCarPlaySidebar) "مخفی کردن سایدبار CarPlay" else "نمایش سایدبار CarPlay",
                                icon = Icons.Rounded.Apps,
                                height = 38.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { vm.toggleCarPlaySidebar() }
                            )
                        }

                        // لاگ زنده وضعیت اتصال
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("CARPLAY ENGINE LOG", color = p.cool, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            cp.logs.forEach { log ->
                                Text("› $log", color = p.acc, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AppleCarPlayGlassSidebar(
    state: DashUiState,
    onOpenNav: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenDiag: () -> Unit,
    onTriggerSiri: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1C222D), Color(0xFF0E1117))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(timeStr, style = tabularNumberStyle(14f, FontWeight.ExtraBold, Color.White))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SignalCellular4Bar, null, tint = Color(0xFF34D399), modifier = Modifier.size(13.dp))
                Text("5G", color = Color(0xFF9EA6B2), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CarPlayRoundIcon(Icons.Rounded.Navigation, Color(0xFF22C55E), onOpenNav)
            CarPlayRoundIcon(Icons.Rounded.MusicNote, Color(0xFFEC4899), onOpenMedia)
            CarPlayRoundIcon(Icons.Rounded.Call, Color(0xFF3B82F6), onOpenPhone)
            CarPlayRoundIcon(Icons.Rounded.Build, Color(0xFFF59E0B), onOpenDiag)
        }

        // دکمه گرد شیشه‌ای Home / Siri اپل کارپلی
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.45f), Color(0xFF6366F1).copy(alpha = 0.25f))))
                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable { onTriggerSiri() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun CarPlayRoundIcon(icon: ImageVector, bg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f))))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(25.dp))
    }
}

@Composable
private fun NativeChipCarPlayStage(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay
    val found = cp.nativeAppName != null

    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Memory, null, tint = if (found) p.acc else p.warn, modifier = Modifier.size(28.dp))
            Column {
                Text("حالت ۱: مانیتورهای دارای چیپ سخت‌افزاری CarPlay", color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (found) "موتور کارپلی شناسایی شد: ${cp.nativeAppName} (${cp.nativeAppPackage})"
                    else "پکیج ZLINK5 / TLink5 / CarLink2 / SpeedPlay روی این دستگاه یافت نشد",
                    color = if (found) p.acc else p.warn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        DashCard(radius = 18.dp, backgroundColor = Color(0xFF0A0E14)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("نحوه اتصال بی‌سیم روی مانیتورهای دارای چیپ MFi:", color = p.cool, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("۱. بلوتوث آیفون را به مانیتور متصل کنید و گزینه «Use CarPlay» را تأیید کنید.", color = p.tx, fontSize = 12.sp)
                Text("۲. وای‌فای آیفون را روشن نگه دارید (ارتباط تصویر ۶۰ فریم از طریق Wi-Fi Direct 5GHz برقرار می‌شود).", color = p.tx, fontSize = 12.sp)
                Text("۳. روی دکمه زیر بزنید تا رابط کارپلی بی‌سیم فوراً باز شود و هر زمان خواستید به داشبورد آرسین برگردید.", color = p.tx2, fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashActionButton(
                label = if (found) "اجرای مستقیم ${cp.nativeAppName}" else "تلاش برای اجرای ZLINK / TLink",
                icon = Icons.Rounded.CastConnected,
                accent = true,
                modifier = Modifier.weight(1f),
                onClick = { vm.launchNativeCarPlay() }
            )
            if (!found) {
                DashActionButton(
                    label = "رفتن به حالت بدون چیپ (AirCast)",
                    modifier = Modifier.weight(1f),
                    onClick = { vm.setCarPlayMode(CarPlayMode.WIRELESS_AIRCAST) }
                )
            }
        }
    }
}

@Composable
private fun CarlinkitNativeH264Stage(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay
    var surfaceRef by remember { mutableStateOf<android.view.Surface?>(null) }

    DisposableEffect(Unit) {
        onDispose { vm.stopCarlinkitUsb() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("حالت ۲: درایور بومی Carlinkit CPC200-CCPA (مانیتور بدون چیپ)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(cp.carlinkitDeviceInfo, color = if (cp.carlinkitConnected) p.acc else p.cool, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            DashActionButton(
                label = if (cp.carlinkitStreaming) "توقف استریم" else "شروع استریم H.264",
                icon = Icons.Rounded.Usb,
                accent = !cp.carlinkitStreaming,
                danger = cp.carlinkitStreaming,
                height = 38.dp,
                onClick = {
                    if (cp.carlinkitStreaming) vm.stopCarlinkitUsb()
                    else vm.startCarlinkitUsb(surfaceRef, 1280, 720)
                }
            )
        }

        // نمایشگر تمام‌سخت‌افزاری MediaCodec H.264 + ارسال لمس مستقیم به CarPlay!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(1.dp, p.cool.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) { surfaceRef = holder.surface }
                            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { surfaceRef = holder.surface }
                            override fun surfaceDestroyed(holder: SurfaceHolder) { surfaceRef = null }
                        })
                        setOnTouchListener { v, ev ->
                            val xNorm = (ev.x / v.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val yNorm = (ev.y / v.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val act = when (ev.actionMasked) {
                                MotionEvent.ACTION_DOWN -> 14
                                MotionEvent.ACTION_MOVE -> 15
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> 16
                                else -> -1
                            }
                            if (act > 0) vm.sendCarlinkitTouch(act, xNorm, yNorm)
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (!cp.carlinkitStreaming) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                    Icon(Icons.Rounded.Usb, null, tint = p.cool, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("پروتکل باینری Carlinkit (0x55AA55AA) + دیکودر سخت‌افزاری H.264 آماده است", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("بدون نیاز به نصب اپ AutoKit! کافیست دانگل Carlinkit CCPA را به USB مانیتور بزنید و استریم را شروع کنید.", color = p.tx2, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun WirelessAirCastStage(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay
    val violet = Color(0xFFA855F7)

    // Decode live incoming JPEG frame from iPhone AirPlay `/photo` or Live Companion `/api/frame`!
    val liveBitmap = remember(cp.liveCastFrameSeq) {
        cp.liveCastFrameBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }

    // Generate crisp ISO QR Code Bitmap for 1-scan iPhone Camera connection (zero IP typing!)
    val qrBitmap = remember(cp.airCastUrl) { generateQrCodeBitmap(cp.airCastUrl, 240) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("حالت ۳: AirPlay Pro و استریم زنده آیفون (بدون چیپ و بدون دانگل)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (cp.airCastRunning) "فعال ✓ · Bonjour AirPlay (پورت 7000) + وب‌اپ زنده (پورت 8765) · متصل: ${cp.airCastConnectedClient ?: "در انتظار آیفون"}"
                    else "اسکن QR با دوربین آیفون ← استریم زنده تصویر/عکس/ویدیو، ارسال مقصد به نقشه و ریموت کامل ماشین",
                    color = if (cp.airCastRunning) p.acc else p.tx2,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DashActionButton(
                    label = "تمام‌صفحه",
                    icon = Icons.Rounded.Fullscreen,
                    height = 38.dp,
                    onClick = { vm.toggleAirCastFullscreen(true) }
                )
                if (liveBitmap != null) {
                    DashActionButton(label = "بستن تصویر", height = 38.dp, onClick = { vm.clearAirCastFrame() })
                }
                DashActionButton(
                    label = if (cp.airCastRunning) "توقف AirPlay Pro" else "روشن کردن AirPlay Pro",
                    icon = Icons.Rounded.Wifi,
                    accent = !cp.airCastRunning,
                    danger = cp.airCastRunning,
                    height = 38.dp,
                    onClick = { vm.toggleAirCastReceiver() }
                )
            }
        }

        // اگر تصویر یا استریم زنده از آیفون در حال پخش است، تمام‌صفحه داخل استیج نمایش داده شود!
        if (liveBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
                    .border(1.dp, p.cool.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = liveBitmap.asImageBitmap(),
                    contentDescription = "Live iPhone Cast",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clickable { vm.toggleAirCastFullscreen(true) }
                )
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DashPill(
                        text = "تمام‌صفحه",
                        icon = Icons.Rounded.Fullscreen,
                        backgroundColor = p.cool,
                        foregroundColor = Color.Black,
                        onClick = { vm.toggleAirCastFullscreen(true) }
                    )
                    DashPill(
                        text = "LIVE CAST · ${cp.airCastConnectedClient ?: "iPhone"}",
                        backgroundColor = Color.Black.copy(alpha = 0.72f),
                        foregroundColor = p.acc
                    )
                }
            }
        } else {
            // نمایش QR Code قابل اسکن + امکانات واقعی AirPlay Pro
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // کارت QR Code آماده اسکن با دوربین آیفون
                DashCard(
                    modifier = Modifier.width(194.dp).fillMaxHeight(),
                    radius = 18.dp,
                    borderColor = violet.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("اسکن با دوربین آیفون", color = p.cool, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "QR Code",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text("\u2066${cp.airCastUrl}\u2069", style = tabularNumberStyle(10f, FontWeight.Bold, p.tx2), maxLines = 1)
                    }
                }

                // کارت راهنمای ۴ قابلیت واقعی AirPlay Pro + پل به AirScreen/AirReceiver
                DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 18.dp, backgroundColor = Color(0xFF0A0D14)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DashPill(
                                    if (cp.airPlayBonjourActive) "AirPlay Bonjour ✓" else "AirPlay Port 7000",
                                    if (cp.airPlayBonjourActive) p.accSoft else p.track,
                                    if (cp.airPlayBonjourActive) p.acc else p.tx2
                                )
                                DashPill(
                                    if (cp.airCastRunning) "Live Cast Active ✓" else "Companion 8765",
                                    violet.copy(alpha = 0.22f),
                                    violet
                                )
                            }
                            Text("قابلیت‌های واقعی بدون خطا (روی Wi-Fi یا هات‌اسپات آیفون/اندروید):", color = p.cool, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            Text("• ارسال فوری عکس با دوربین و گالری با بهینه‌سازی خودکار (بدون خطای HTTP)", color = p.tx, fontSize = 11.sp)
                            Text("• آپلود و پخش مستقیم فیلم از گالری گوشی (MP4/MOV تا ۲۵۰ مگابایت) در ExoPlayer", color = p.tx, fontSize = 11.sp)
                            Text("• ارسال مقصد به نقشه خودرو و ترسیم فوری مسیر خیابانی OSRM", color = p.tx, fontSize = 11.sp)
                            Text("• ریموت زنده موزیک، صدا، حالت‌های ECO/SPORT/SPORT+ و «آرسین صوتی»", color = p.tx, fontSize = 11.sp)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DashActionButton(
                                label = "Miracast / Cast سیستم",
                                height = 36.dp,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.openWirelessDisplayCast() }
                            )
                            if (cp.thirdPartyAirPlayName != null) {
                                DashActionButton(
                                    label = "اجرای ${cp.thirdPartyAirPlayName}",
                                    accent = true,
                                    height = 36.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { vm.launchThirdPartyAirPlay() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiracastMirrorStage(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.ScreenShare, null, tint = p.warn, modifier = Modifier.size(28.dp))
                Column {
                    Text("حالت ۴: میرورکست (Miracast) و آینه‌سازی صفحه گوشی", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(cp.miracastStatus, color = p.cool, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            DashActionButton(
                label = if (cp.miracastScanning) "در حال اسکن..." else "اسکن Wi-Fi Direct",
                icon = Icons.Rounded.Wifi,
                accent = true,
                height = 38.dp,
                onClick = { vm.scanMiracastPeers() }
            )
        }

        DashCard(radius = 18.dp, backgroundColor = Color(0xFF0A0E14), modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اتصال مستقیم و بدون اینترنت Miracast / Smart View / Wireless Display:", color = p.warn, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("۱. برای آینه‌سازی کامل صفحه گوشی اندروید (سامسونگ Smart View، شیائومی Cast، پیکسل)، دکمه «باز کردن Miracast سیستم» را بزنید یا اسکن Wi-Fi Direct را اجرا کنید.", color = p.tx, fontSize = 11.sp)
                Text("۲. همچنین برای پخش تمام‌صفحه بدون نیاز به Miracast سخت‌افزاری، می‌توانید از AirPlay Pro در حالت تمام‌صفحه استفاده کنید.", color = p.tx2, fontSize = 11.sp)

                if (cp.miracastPeers.isNotEmpty()) {
                    Text("دستگاه‌های Wi-Fi Direct شناسایی‌شده:", color = p.acc, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    cp.miracastPeers.forEach { peer ->
                        DashPill(peer, p.accSoft, p.acc, icon = Icons.Rounded.ScreenShare)
                    }
                }

                // پل ۱-لمسی به برنامه‌های اختیاری نصب‌شده توسط کاربر (مثل DiPlay یا Open Headunit)
                if (cp.externalCarPlayAppPkg != null || cp.externalAndroidAutoPkg != null || cp.thirdPartyAirPlayPkg != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("اپلیکیشن‌های آینه‌سازی / پروجکشن نصب‌شده روی این دستگاه:", color = p.cool, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cp.externalCarPlayAppPkg?.let { pkg ->
                            DashActionButton(
                                label = "اجرای ${cp.externalCarPlayAppName}",
                                accent = true,
                                height = 38.dp,
                                onClick = { vm.launchExternalProjectionApp(pkg, cp.externalCarPlayAppName ?: "DiPlay") }
                            )
                        }
                        cp.externalAndroidAutoPkg?.let { pkg ->
                            DashActionButton(
                                label = "اجرای ${cp.externalAndroidAutoName}",
                                accent = true,
                                height = 38.dp,
                                onClick = { vm.launchExternalProjectionApp(pkg, cp.externalAndroidAutoName ?: "Android Auto") }
                            )
                        }
                        cp.thirdPartyAirPlayPkg?.let { pkg ->
                            DashActionButton(
                                label = "اجرای ${cp.thirdPartyAirPlayName}",
                                height = 38.dp,
                                onClick = { vm.launchExternalProjectionApp(pkg, cp.thirdPartyAirPlayName ?: "AirPlay") }
                            )
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DashActionButton(
                label = "باز کردن Miracast / Wireless Display سیستم",
                icon = Icons.Rounded.ScreenShare,
                accent = true,
                modifier = Modifier.weight(1f),
                onClick = { vm.openWirelessDisplayCast() }
            )
            DashActionButton(
                label = "حالت تمام‌صفحه AirPlay Pro",
                icon = Icons.Rounded.Fullscreen,
                modifier = Modifier.weight(0.8f),
                onClick = {
                    vm.setCarPlayMode(CarPlayMode.WIRELESS_AIRCAST)
                    vm.toggleAirCastFullscreen(true)
                }
            )
        }
    }
}

private fun generateQrCodeBitmap(content: String, sizePx: Int): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    bmp
}.getOrNull()

@Composable
private fun StatusChipCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 14.dp, topAccentBar = color) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, color = p.tx2, fontSize = 10.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.CheckCircle, null, tint = color, modifier = Modifier.size(14.dp))
                Text(value, color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
