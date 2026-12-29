package ir.arsin.ultimatecardash.ui.apps

import android.app.Activity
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

/**
 * Full Automotive Settings + Dedicated Android Kiosk Lock & Safe Debloat/Turbo Optimizer.
 */
@Composable
fun SettingsAndOptimizerApp(state: DashUiState, vm: DashViewModel, activity: Activity) {
    val p = LocalDashPalette.current
    var activeTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        Triple(0, Icons.Rounded.Lock, tr("Car Lock & Kiosk", "قفل خودرو و کیوسک")),
        Triple(1, Icons.Rounded.Bolt, tr("Debloat & Turbo", "سبک‌سازی اندروید")),
        Triple(2, Icons.Rounded.Usb, tr("Hardware & MCU", "سخت‌افزار و ولوم")),
        Triple(3, Icons.Rounded.Palette, tr("Display & Lang", "نمایشگر و زبان")),
        Triple(4, Icons.Rounded.Mic, tr("Voice & Maps", "صوت و نقشه"))
    )

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Sidebar Navigation
        DashCard(modifier = Modifier.width(230.dp).fillMaxHeight(), radius = 22.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEach { (idx, icon, title) ->
                    val sel = activeTab == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) p.acc else p.card)
                            .clickable { activeTab = idx }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = if (sel) p.onAcc else p.tx2, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(title, color = if (sel) p.onAcc else p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Right Content Panel
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 24.dp) {
            when (activeTab) {
                0 -> KioskLockTab(state, vm, activity)
                1 -> SafeDebloatTurboTab(state, vm)
                2 -> HardwareAndMcuTab(state, vm)
                3 -> DisplayAndLangTab(state, vm)
                4 -> VoiceAndMapsTab(state, vm)
            }
        }
    }
}

@Composable
private fun KioskLockTab(state: DashUiState, vm: DashViewModel, activity: Activity) {
    val p = LocalDashPalette.current
    val k = state.kiosk
    val usedMb = (k.totalRamMb - k.availRamMb).coerceAtLeast(0)
    val ramRatio = if (k.totalRamMb > 0) usedMb.toFloat() / k.totalRamMb else 0.4f

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr("Dedicated Car Lock (Kiosk Mode)", "قفل اختصاصی روی مانیتور خودرو"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${tr("Detected Unit", "پلتفرم شناسایی‌شده")}: ${k.detectedHeadUnitPlatform}", color = p.cool, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            DashPill(
                text = if (k.kioskLockActive) tr("LOCKED", "قفل فعال") else tr("UNLOCKED", "آزاد"),
                backgroundColor = if (k.kioskLockActive) p.acc else p.track,
                foregroundColor = if (k.kioskLockActive) p.onAcc else p.tx2,
                icon = if (k.kioskLockActive) Icons.Rounded.Lock else Icons.Rounded.LockOpen
            )
        }

        // Live RAM Monitor + 1-Click Background Trimmer
        DashCard(backgroundColor = p.track.copy(alpha = 0.7f), radius = 18.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, null, tint = p.acc, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "RAM: ${k.availRamMb} MB Free / ${k.totalRamMb} MB Total",
                            style = tabularNumberStyle(14f, FontWeight.Bold, p.tx)
                        )
                    }
                    DashActionButton(
                        label = tr("Trim Background RAM", "آزادسازی رم"),
                        icon = Icons.Rounded.CleaningServices,
                        accent = true,
                        height = 38.dp,
                        onClick = { vm.trimRamNow() }
                    )
                }
                LinearProgressIndicator(
                    progress = { ramRatio.coerceIn(0.05f, 1f) },
                    color = if (ramRatio > 0.85f) p.heat else p.acc,
                    trackColor = p.card,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // Action Buttons: Default Home Launcher + Dedicated Lock Task
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashActionButton(
                label = if (k.isDefaultHomeLauncher) tr("Default Home: ACTIVE", "لانچر پیش‌فرض: فعال") else tr("Set as Default Car Launcher", "تنظیم به‌عنوان لانچر پیش‌فرض"),
                icon = Icons.Rounded.Home,
                accent = !k.isDefaultHomeLauncher,
                modifier = Modifier.weight(1f),
                onClick = { vm.kioskManager.openHomeLauncherPicker() }
            )
            DashActionButton(
                label = if (k.kioskLockActive) tr("Release Kiosk Lock", "باز کردن قفل کیوسک") else tr("Lock Android to CarDash", "قفل کامل اندروید روی داشبورد"),
                icon = if (k.kioskLockActive) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                accent = !k.kioskLockActive,
                danger = k.kioskLockActive,
                modifier = Modifier.weight(1f),
                onClick = { vm.toggleKioskLock(activity) }
            )
        }

        // Boot / Screen / Immersive switches
        SettingSwitchRow(tr("Auto-Start on Cold Boot / ACC ON", "اجرای خودکار هنگام روشن شدن ماشین"), k.autoStartOnBoot) { vm.setAutoStartOnBoot(it) }
        SettingSwitchRow(tr("Keep Screen Awake (Never Auto-Sleep)", "روشن ماندن دائمی نمایشگر"), k.keepScreenOn) { vm.setKeepScreenOn(it) }
        SettingSwitchRow(tr("Immersive Fullscreen (Hide Android Bars)", "تمام‌صفحه (مخفی کردن نوارهای اندروید)"), k.immersiveFullscreen) { vm.setImmersiveFullscreen(it) }

        // Status Badges + One-Time ADB Device Owner Command
        DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Device Owner: ${if (k.isDeviceOwner) "ACTIVE ✓" else "Not Set"} · Root (su): ${if (k.isRootAvailable) "Detected ✓" else "No"}",
                    color = if (k.isDeviceOwner || k.isRootAvailable) p.acc else p.warn,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tr(
                        "For silent boot-time Kiosk Lock & zero-root debloat, run once from PC via ADB (or tools/arsin-car-optimizer.ps1):",
                        "برای قفل دائمی بدون روت و غیرفعال‌سازی سرویس‌های اضافه، یک‌بار از کامپیوتر اسکریپت tools/arsin-car-optimizer را اجرا کنید:"
                    ),
                    color = p.tx2,
                    fontSize = 12.sp
                )
                Text(
                    text = vm.kioskManager.generateAdbLockCommand(),
                    color = p.cool,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SafeDebloatTurboTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val k = state.kiosk

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = p.acc, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Safe Android Service Optimizer", "بهینه‌ساز ایمن سرویس‌های اندروید"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    tr(
                        "MCU Safety Shield protects FYT/TS10/Allwinner/MTK audio, DSP, Bluetooth, CAN & reverse camera.",
                        "سپر ایمنی MCU از صدا، بلوتوث، CAN و دوربین دنده عقب مانیتورهای FYT/TS10/MTK محافظت می‌کند."
                    ),
                    color = p.acc,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = tr("Turbo Optimize All", "سبک‌سازی کامل"),
                    icon = Icons.Rounded.Bolt,
                    accent = true,
                    height = 40.dp,
                    onClick = { vm.runFullDedicatedOptimize(disable = true) }
                )
                DashActionButton(
                    label = tr("Restore All", "بازگردانی همه"),
                    height = 40.dp,
                    onClick = { vm.runFullDedicatedOptimize(disable = false) }
                )
            }
        }

        if (k.lastActionMessage.isNotBlank()) {
            Text(k.lastActionMessage, color = p.warn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        if (k.debloatCandidates.isEmpty()) {
            DashCard(backgroundColor = p.track.copy(alpha = 0.6f), radius = 18.dp, modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Shield, null, tint = p.acc, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("System is already super clean! No heavy bloatware packages detected.", "سیستم اندروید شما سبک است و برنامه سنگین اضافه‌ای یافت نشد."), color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(k.debloatCandidates) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.track)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("${item.category} · ${item.packageName}", color = p.tx2, fontSize = 11.sp)
                        }
                        DashActionButton(
                            label = if (item.isDisabled) tr("Restore", "فعال‌سازی") else tr("Disable", "غیرفعال"),
                            accent = item.isDisabled,
                            danger = !item.isDisabled,
                            height = 36.dp,
                            onClick = { vm.toggleDebloatPackage(item.packageName, item.isDisabled) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareAndMcuTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr("Dual USB Rotary Dials & Head Unit MCU", "ولوم‌های USB و ارتباط با MCU مانیتور"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 18.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Godwit USB HID Dials (CrowPanel 1.28\" / Waveshare Knob 1.8\")", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Left Dial: ${if (state.leftDialConnected) "CONNECTED ✓" else "Not Plugged"} · Right Dial: ${if (state.rightDialConnected) "CONNECTED ✓" else "Not Plugged"}",
                    color = if (state.leftDialConnected || state.rightDialConnected) p.acc else p.tx2,
                    fontSize = 13.sp
                )
                Text("Steering Wheel Controls (SWC) KeyEvents are mapped automatically to Volume, Track & Voice.", color = p.tx2, fontSize = 12.sp)
            }
        }

        Text(tr("Native MCU Shortcuts (${state.kiosk.detectedHeadUnitPlatform})", "میان‌برهای بومی MCU مانیتور"), color = p.tx2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashActionButton(label = "MCU Radio", onClick = { vm.launchNativeRadio() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "MCU BT Phone", onClick = { vm.launchNativePhone() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "DSP Equalizer", onClick = { vm.launchNativeDsp() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "360 / Rear Cam", onClick = { vm.launchNativeCamera() }, modifier = Modifier.weight(1f))
        }

        Text(tr("Bench Gear Simulator (Test Reverse Camera & Park Lock)", "شبیه‌ساز دنده برای تست روی میز"), color = p.tx2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("P", "R", "N", "D").forEach { g ->
                DashActionButton(
                    label = "Gear $g",
                    accent = state.obd.gear == g,
                    danger = g == "R" && state.obd.gear == "R",
                    modifier = Modifier.weight(1f),
                    onClick = { vm.setGearDemo(g) }
                )
            }
        }
    }
}

@Composable
private fun DisplayAndLangTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr("Display, Theme & Language", "نمایشگر، تم و زبان"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        SettingSwitchRow(tr("OLED Night Theme (Pure Black)", "تم شب OLED (مشکی مطلق)"), state.darkTheme) { vm.setDarkTheme(it) }
        SettingSwitchRow(tr("Persian Language (فارسی)", "زبان فارسی (Persian / English)"), state.persian) { vm.setPersian(it) }
        SettingSwitchRow(tr("Metric Units (km/h, °C)", "واحد متریک (کیلومتر و سانتی‌گراد)"), state.metricUnits) { vm.setMetricUnits(it) }
        SettingSwitchRow(tr("Park Safety Lock (Pause video while driving)", "قفل ایمنی ویدیو حین حرکت"), state.parkSafetyLockEnabled) { vm.setParkSafetyLock(it) }

        Column {
            Text("${tr("Night Dimmer Brightness", "روشنایی نمایشگر")}: ${state.screenDimPercent}%", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = state.screenDimPercent.toFloat(),
                onValueChange = { vm.setScreenDimPercent(it.toInt()) },
                valueRange = 25f..100f,
                colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.track)
            )
        }
    }
}

@Composable
private fun VoiceAndMapsTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var tilesPath by remember(state.offlineTilesPath) { mutableStateOf(state.offlineTilesPath) }
    var llmUrl by remember(state.llmEndpointUrl) { mutableStateOf(state.llmEndpointUrl) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr("Offline Maps & Voice Assistant", "نقشه آفلاین و دستیار صوتی"), color = p.tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = tilesPath,
            onValueChange = { tilesPath = it },
            label = { Text("Offline MapLibre Style / PMTiles URI (optional)", color = p.tx2) },
            placeholder = { Text("file:///sdcard/godwit-maps/style.json", color = p.tx2) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
            modifier = Modifier.fillMaxWidth()
        )
        DashActionButton(label = tr("Save Offline Map URI", "ذخیره مسیر نقشه آفلاین"), accent = true, height = 42.dp, onClick = { vm.setOfflineTilesPath(tilesPath) })

        OutlinedTextField(
            value = llmUrl,
            onValueChange = { llmUrl = it },
            label = { Text("Optional Local/LAN OpenAI/Ollama LLM Endpoint", color = p.tx2) },
            placeholder = { Text("http://127.0.0.1:11434", color = p.tx2) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.cool, unfocusedBorderColor = p.line),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashActionButton(label = tr("Save LLM Endpoint", "ذخیره آدرس LLM"), onClick = { vm.setLlmEndpoint(llmUrl); vm.showToast("LLM endpoint saved") })
            DashActionButton(label = tr("Test Voice Assistant", "تست دستیار صوتی"), icon = Icons.Rounded.Mic, accent = true, onClick = { vm.startVoiceAssistant() })
        }

        Text(
            text = "ArsinUltimateCarDash v1.0.0 (MIT) · Android 8.0+ (API 26) Port inspired by TrailCurrent Godwit.",
            color = p.tx2,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun SettingSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = LocalDashPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.track.copy(alpha = 0.65f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = p.onAcc, checkedTrackColor = p.acc)
        )
    }
}
