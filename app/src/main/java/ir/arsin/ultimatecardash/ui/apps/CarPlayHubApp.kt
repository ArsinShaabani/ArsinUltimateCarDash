package ir.arsin.ultimatecardash.ui.apps

import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ir.arsin.ultimatecardash.core.CarPlayMode
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

/**
 * Clean 4-Mode Real CarPlay & Cast Hub (`DashAppId.CARPLAY` — v3.3.0):
 * 1) ArsinCarPlay Companion App (`ir.arsin.carplay` cloned from open-source DiPlay) -> Chip-less CarPlay + ArsinDash return button!
 * 2) Native Hardware MFi Chip (`ZLINK5 / TLink5 / CarLink 2.0 / SpeedPlay`) -> 1-tap launch.
 * 3) Carlinkit USB Dongle (`CPC200-CCPA`) -> Native USB 0x1314 driver + hardware MediaCodec H.264.
 * 4) Miracast & Wireless Screen Cast (`WifiP2pManager` + `ACTION_CAST_SETTINGS` + Android Auto Headunit).
 * (All simulated AirPlay/CarPlay modes have been removed per user request.)
 */
@Composable
fun CarPlayHubApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 4 Real Connection Modes Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPlayMode.entries.forEach { m ->
                    val sel = cp.mode == m
                    val accent = when (m) {
                        CarPlayMode.ARSIN_CARPLAY -> p.acc
                        CarPlayMode.NATIVE_CHIP -> p.cool
                        CarPlayMode.USB_CARLINKIT -> Color(0xFFA855F7)
                        CarPlayMode.MIRACAST_MIRROR -> p.warn
                    }
                    DashCard(
                        modifier = Modifier.weight(1f).height(60.dp),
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
                                    CarPlayMode.ARSIN_CARPLAY -> Icons.Rounded.CastConnected
                                    CarPlayMode.NATIVE_CHIP -> Icons.Rounded.Memory
                                    CarPlayMode.USB_CARLINKIT -> Icons.Rounded.Usb
                                    CarPlayMode.MIRACAST_MIRROR -> Icons.AutoMirrored.Rounded.ScreenShare
                                },
                                contentDescription = null,
                                tint = if (sel) accent else p.tx2,
                                modifier = Modifier.size(20.dp)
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
                    height = 56.dp,
                    onClick = { vm.refreshCarPlayHub() }
                )
            }

            // Main Stage + Quick Controls & Log
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashCard(
                    modifier = Modifier.weight(1.42f).fillMaxHeight(),
                    radius = 24.dp,
                    topAccentBar = when (cp.mode) {
                        CarPlayMode.ARSIN_CARPLAY -> p.acc
                        CarPlayMode.NATIVE_CHIP -> p.cool
                        CarPlayMode.USB_CARLINKIT -> Color(0xFFA855F7)
                        CarPlayMode.MIRACAST_MIRROR -> p.warn
                    }
                ) {
                    when (cp.mode) {
                        CarPlayMode.ARSIN_CARPLAY -> ArsinCarPlayCompanionStage(state, vm)
                        CarPlayMode.NATIVE_CHIP -> NativeChipCarPlayStage(state, vm)
                        CarPlayMode.USB_CARLINKIT -> CarlinkitNativeH264Stage(state, vm)
                        CarPlayMode.MIRACAST_MIRROR -> MiracastMirrorStage(state, vm)
                    }
                }

                // Right Sidebar: Quick Phone/Voice Controls + Live Engine Log
                DashCard(modifier = Modifier.weight(0.68f).fillMaxHeight(), radius = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PhoneIphone, null, tint = p.cool, modifier = Modifier.size(20.dp))
                                Text("کنترل سریع گوشی و کارپلی", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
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
                                label = "اسکن مجدد اپ‌ها و USB",
                                icon = Icons.Rounded.Refresh,
                                height = 38.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { vm.refreshCarPlayHub() }
                            )
                        }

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
                            Text("CARPLAY & CAST LOG", color = p.cool, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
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

@Composable
private fun ArsinCarPlayCompanionStage(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cp = state.carPlay
    val installed = cp.arsinCarPlayInstalled

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                if (installed) Icons.Rounded.CheckCircle else Icons.Rounded.CastConnected,
                null,
                tint = if (installed) p.acc else p.cool,
                modifier = Modifier.size(30.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("حالت ۱: اپلیکیشن مکمل ArsinCarPlay (بدون چیپ · بر پایه DiPlay)", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (installed) "نصب و آماده اجرا ✓ · ${cp.arsinCarPlayLabel} (${cp.arsinCarPlayPackage})"
                    else "اپلیکیشن مکمل ArsinCarPlay هنوز روی این دستگاه نصب نشده است",
                    color = if (installed) p.acc else p.warn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        DashCard(radius = 18.dp, backgroundColor = Color(0xFF0A0E14), modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(15.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("ویژگی‌های ArsinCarPlay (فورک اختصاصی از DiPlay متن‌باز):", color = p.acc, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("• پشتیبانی از CarPlay سیمی (USB) و بی‌سیم (Wi-Fi Direct / هات‌اسپات مانیتور / شبکه مشترک) بدون نیاز به چیپ داخلی کارپلی", color = p.tx, fontSize = 12.sp)
                Text("• دکمه اختصاصی «ArsinDash» جایگزین لوگوی BYD در محیط اپل کارپلی ← با یک لمس مستقیم به داشبورد ArsinUltimateCarDash برمی‌گردید!", color = p.cool, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("• پشتیبانی از رابط کاربری فارسی و احراز هویت سخت‌افزاری USB/CH341 یا بیلد محلی (کاملاً متن‌باز GPL-3.0).", color = p.tx2, fontSize = 11.sp)
                Text("• همچنین در صورت نصب بودن نسخه اصلی DiPlay، این صفحه به‌صورت خودکار آن را هم شناسایی و با ۱ لمس اجرا می‌کند.", color = p.tx2, fontSize = 11.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (installed) {
                DashActionButton(
                    label = "اجرای مستقیم ${cp.arsinCarPlayLabel ?: "ArsinCarPlay"}",
                    icon = Icons.Rounded.CastConnected,
                    accent = true,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.launchArsinCarPlay() }
                )
                DashActionButton(
                    label = "بروزرسانی از GitHub",
                    icon = Icons.Rounded.Download,
                    modifier = Modifier.weight(0.65f),
                    onClick = { vm.openArsinCarPlayDownload() }
                )
            } else {
                DashActionButton(
                    label = "دانلود و نصب ArsinCarPlay از GitHub",
                    icon = Icons.Rounded.Download,
                    accent = true,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.openArsinCarPlayDownload() }
                )
                DashActionButton(
                    label = "بررسی مجدد نصب",
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.weight(0.55f),
                    onClick = { vm.refreshCarPlayHub() }
                )
            }
        }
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
                Text("حالت ۲: مانیتورهای دارای چیپ سخت‌افزاری CarPlay", color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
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
                    label = "رفتن به ArsinCarPlay (بدون چیپ)",
                    modifier = Modifier.weight(1f),
                    onClick = { vm.setCarPlayMode(CarPlayMode.ARSIN_CARPLAY) }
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
                Text("حالت ۳: درایور بومی دانگل USB Carlinkit CPC200-CCPA", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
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
                    Text("بدون نیاز به نصب اپ AutoKit! دانگل Carlinkit CCPA را به USB مانیتور بزنید و استریم را شروع کنید.", color = p.tx2, fontSize = 11.sp)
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
                Icon(Icons.AutoMirrored.Rounded.ScreenShare, null, tint = p.warn, modifier = Modifier.size(28.dp))
                Column {
                    Text("حالت ۴: میرورکست (Miracast) و کست بی‌سیم صفحه", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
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
                Text("۲. هر دو دستگاه بدون نیاز به اینترنت و از طریق Wi-Fi Direct به هم وصل می‌شوند.", color = p.tx2, fontSize = 11.sp)

                if (cp.miracastPeers.isNotEmpty()) {
                    Text("دستگاه‌های Wi-Fi Direct شناسایی‌شده:", color = p.acc, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    cp.miracastPeers.forEach { peer ->
                        DashPill(peer, p.accSoft, p.acc, icon = Icons.AutoMirrored.Rounded.ScreenShare)
                    }
                }

                if (cp.externalAndroidAutoPkg != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("اپلیکیشن Android Auto نصب‌شده روی این دستگاه:", color = p.cool, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    DashActionButton(
                        label = "اجرای ${cp.externalAndroidAutoName}",
                        accent = true,
                        height = 38.dp,
                        onClick = { vm.launchExternalProjectionApp(cp.externalAndroidAutoPkg, cp.externalAndroidAutoName ?: "Android Auto") }
                    )
                }
            }
        }

        DashActionButton(
            label = "باز کردن Miracast / Wireless Display سیستم",
            icon = Icons.AutoMirrored.Rounded.ScreenShare,
            accent = true,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.openNativeWirelessDisplaySettings() }
        )
    }
}
