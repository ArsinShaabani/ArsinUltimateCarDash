package ir.arsin.ultimatecardash.ui.apps

import android.app.Activity
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.arsin.ultimatecardash.core.AutoNightMode
import ir.arsin.ultimatecardash.core.CockpitLayoutTheme
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DockSlotItem
import ir.arsin.ultimatecardash.core.NavRouterProvider
import ir.arsin.ultimatecardash.hardware.OfflineTileMath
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.AddonModuleId
import ir.arsin.ultimatecardash.core.DashAccentPreset
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.LocalPersianMode
import ir.arsin.ultimatecardash.core.OnScreenKnobsMode
import ir.arsin.ultimatecardash.core.SpeedometerStyle
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

/**
 * Full Automotive Settings + Modular Hardware Add-Ons Center + Cockpit Themes +
 * Smart Car Automation Rules + Dedicated Android Kiosk Lock & Safe Debloat/Turbo Optimizer.
 */
@Composable
fun SettingsAndOptimizerApp(state: DashUiState, vm: DashViewModel, activity: Activity) {
    val p = LocalDashPalette.current
    var activeTab by remember { mutableIntStateOf(1) } // Default directly to Visual Theme Studio & Font/Admin Controls!

    val tabs = listOf(
        Triple(1, Icons.Rounded.Palette, tr("Themes, Font & Admin", "گالری تم، فونت و مدیریت")),
        Triple(0, Icons.Rounded.Extension, tr("Add-On Modules", "ماژول‌های اختیاری")),
        Triple(2, Icons.Rounded.AutoAwesome, tr("Smart Car Rules", "قوانین هوشمند")),
        Triple(3, Icons.Rounded.Lock, tr("Car Lock & Kiosk", "قفل خودرو و کیوسک")),
        Triple(4, Icons.Rounded.Bolt, tr("Debloat & Turbo", "سبک‌سازی اندروید")),
        Triple(5, Icons.Rounded.Usb, tr("Hardware & MCU", "MCU و شبیه‌ساز")),
        Triple(6, Icons.Rounded.Mic, tr("Hey Arsin & Maps", "دستیار آرسین و نقشه")),
        Triple(7, Icons.Rounded.SystemUpdate, tr("App Updates (OTA)", "آپدیت و بروزرسانی"))
    )

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Sidebar Navigation (7 crisp tabs)
        DashCard(modifier = Modifier.width(226.dp).fillMaxHeight(), radius = 22.dp) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { (idx, icon, title) ->
                    val sel = activeTab == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (sel) p.acc else p.card)
                            .clickable { activeTab = idx }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = if (sel) p.onAcc else p.tx2, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(title, color = if (sel) p.onAcc else p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Right Content Panel
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 24.dp) {
            when (activeTab) {
                0 -> ModularAddonsTab(state, vm)
                1 -> CockpitAndStyleTab(state, vm)
                2 -> SmartCarRulesTab(state, vm)
                3 -> KioskLockTab(state, vm, activity)
                4 -> SafeDebloatTurboTab(state, vm)
                5 -> HardwareAndMcuTab(state, vm)
                6 -> VoiceAndMapsTab(state, vm)
                7 -> AppUpdatesOtaTab(state, vm, activity)
            }
        }
    }
}

/**
 * Optional Plug-In Hardware Modules Manager:
 * Every external gadget (Waveshare Knob 1.8", CrowPanel, OBD-II, BLE TPMS, RTL-SDR, Dashcam, CAN Relays, LLM)
 * is cleanly toggleable — zero RAM/CPU when OFF, plug-and-play when ON!
 */
@Composable
private fun ModularAddonsTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("Optional Hardware Add-On Modules", "ماژول‌های سخت‌افزاری اختیاری (پلاگین)"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(
                    tr(
                        "Everything works standalone on your touchscreen! Enable external modules only if you buy & plug them in (0% CPU/RAM when OFF).",
                        "همه امکانات به‌صورت لمسی روی خود مانیتور کار می‌کنند! ماژول‌های سخت‌افزاری اضافه را فقط در صورت نیاز فعال کنید."
                    ),
                    color = p.tx2,
                    fontSize = 12.sp
                )
            }
            DashPill("${state.enabledAddons.size}/${AddonModuleId.entries.size} ON", p.accSoft, p.acc)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(AddonModuleId.entries) { addon ->
                val enabled = addon in state.enabledAddons
                val statusTag = when (addon) {
                    AddonModuleId.USB_ROTARY_DIALS -> if (state.leftDialConnected || state.rightDialConnected) "USB CONNECTED ✓" else if (enabled) "LISTENING USB" else "OFF (Touch Knobs Active)"
                    AddonModuleId.OBD_CAN_ADAPTER -> if (state.obd.connected) "OBD LIVE ✓" else if (enabled) "READY" else "OFF (GPS Active)"
                    AddonModuleId.DASHCAM_LOOP -> if (state.dashcamRecording) "REC ACTIVE" else if (enabled) "STANDBY" else "OFF"
                    else -> if (enabled) "ENABLED" else "OFF (0 MB)"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (enabled) p.accSoft.copy(alpha = 0.5f) else p.track.copy(alpha = 0.65f))
                        .clickable { vm.setAddonEnabled(addon, !enabled) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (fa) addon.titleFa else addon.titleEn, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(statusTag, color = if (enabled) p.acc else p.tx2, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(if (fa) addon.hardwareFa else addon.hardwareEn, color = p.tx2, fontSize = 11.sp)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { vm.setAddonEnabled(addon, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = p.onAcc, checkedTrackColor = p.acc)
                    )
                }
            }
        }
    }
}

/**
 * Cockpit Appearance, 6 Accent Presets, On-Screen Haptic Rotary Knobs Mode, Speedometer Style & Language.
 */
@Composable
private fun CockpitAndStyleTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    var vehicleNameInput by remember(state.smartRules.vehicleName) { mutableStateOf(state.smartRules.vehicleName) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("گالری تم‌های داشبورد (الهام از StradaOS · ۶ چیدمان زنده)", color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

                // 2x3 Visual Theme Gallery Grid with Live Miniature Graphic Previews!
                val allThemes = CockpitLayoutTheme.entries
                allThemes.chunked(3).forEach { rowThemes ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowThemes.forEach { th ->
                            val sel = state.cockpitTheme == th
                            val thCol = Color(th.badgeColorHex)
                            DashCard(
                                modifier = Modifier.weight(1f).height(124.dp),
                                radius = 18.dp,
                                borderColor = if (sel) thCol else Color.White.copy(alpha = 0.08f),
                                topAccentBar = if (sel) thCol else null,
                                onClick = { vm.setCockpitTheme(th) }
                            ) {
                                Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    // Miniature graphical wireframe preview of each cockpit layout!
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF070A0F))
                                    ) {
                                        ThemeMiniPreviewCanvas(theme = th, accent = thCol, modifier = Modifier.fillMaxSize())
                                        if (sel) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                null,
                                                tint = thCol,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(th.labelFa, color = if (sel) thCol else p.tx, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                        Text(th.subtitleFa, color = p.tx2, fontSize = 9.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Global System Font Size & Touch Scale (Safe Driving Legibility!)
                DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 18.dp, topAccentBar = p.cool) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.FormatSize, null, tint = p.cool, modifier = Modifier.size(20.dp))
                                Text("اندازه فونت کل سیستم و درشتی گزینه‌ها هنگام رانندگی", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text("\u2066${(state.uiFontScale * 100).toInt()}%\u2069", style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.acc))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("فشرده 95%" to 0.95f, "استاندارد 100%" to 1.0f, "درشت رانندگی 115%" to 1.15f, "خیلی درشت 130%" to 1.30f).forEach { (lbl, sc) ->
                                val active = kotlin.math.abs(state.uiFontScale - sc) < 0.04f
                                DashActionButton(label = lbl, accent = active, height = 36.dp, modifier = Modifier.weight(1f), onClick = { vm.setUiFontScale(sc) })
                            }
                        }
                        Slider(
                            value = state.uiFontScale,
                            onValueChange = { vm.setUiFontScale(it) },
                            valueRange = 0.85f..1.40f,
                            colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.card)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("درشتی دکمه‌ها:", color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            listOf("عادی 100%" to 1.0f, "درشت لمسی 110%" to 1.10f, "فوق‌درشت 120%" to 1.20f).forEach { (lbl, sc) ->
                                val active = kotlin.math.abs(state.uiTouchScale - sc) < 0.04f
                                DashActionButton(label = lbl, accent = active, height = 34.dp, modifier = Modifier.weight(1f), onClick = { vm.setUiTouchScale(sc) })
                            }
                        }
                    }
                }

                // Admin Controls: Customizable Bottom Dock Shortcuts (Built-in OR Installed Android Apps!)
                var editingDockSlotIdx by remember { mutableIntStateOf(-1) }
                DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 18.dp, topAccentBar = p.cool) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("شخصی‌سازی ۶ میانبر نوار پایین (Dock · اپ داخلی یا اندرویدی)", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            DashPill("پیش‌فرض", p.card, p.tx2, onClick = { vm.resetDefaultDockSlots(); editingDockSlotIdx = -1 })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.dockSlots.forEachIndexed { idx, slot ->
                                val sel = editingDockSlotIdx == idx
                                DashActionButton(
                                    label = "${idx + 1}. ${slot.labelFa.take(8)}",
                                    accent = sel,
                                    height = 36.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { editingDockSlotIdx = if (sel) -1 else idx }
                                )
                            }
                        }
                        if (editingDockSlotIdx in state.dockSlots.indices) {
                            Text("اپلیکیشن جدید برای دکمه شماره ${editingDockSlotIdx + 1} انتخاب کنید:", color = p.acc, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("اپ‌های داخلی Arsin:", color = p.tx2, fontSize = 10.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(DashAppId.entries) { app ->
                                    DashPill(
                                        text = app.labelFa,
                                        backgroundColor = p.card,
                                        foregroundColor = p.tx,
                                        onClick = {
                                            vm.updateDockSlot(editingDockSlotIdx, DockSlotItem("builtin", app.id, app.labelFa, app.labelEn))
                                            editingDockSlotIdx = -1
                                        }
                                    )
                                }
                            }
                            if (state.androidApps.isNotEmpty()) {
                                Text("اپ‌های اندروید نصب‌شده (نشان، بلد، اسپاتیفای، تلگرام...):", color = p.tx2, fontSize = 10.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.androidApps.take(25)) { extApp ->
                                        DashPill(
                                            text = extApp.label,
                                            backgroundColor = p.accSoft,
                                            foregroundColor = p.acc,
                                            onClick = {
                                                vm.updateDockSlot(editingDockSlotIdx, DockSlotItem("android", extApp.packageName, extApp.label, extApp.label))
                                                editingDockSlotIdx = -1
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin Controls: Pin up to 4 Live OBD Metrics to Top StatusBar + JSON Backup/Restore!
                DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 18.dp, topAccentBar = p.warn) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تنظیمات مدیریتی نوار بالا (پین تا ۴ شاخص OBD) + بکاپ آفلاین", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("rpm" to "دور موتور RPM", "coolant" to "دمای آب °C", "volts" to "ولتاژ باتری", "map" to "بوست MAP", "weather" to "دمای هوا").forEach { (key, lbl) ->
                                val pinned = key in state.statusBarObdPins
                                DashPill(
                                    text = lbl,
                                    backgroundColor = if (pinned) p.accSoft else p.card,
                                    foregroundColor = if (pinned) p.acc else p.tx2,
                                    onClick = { vm.toggleStatusBarObdPin(key) }
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DashActionButton(label = "ذخیره بکاپ کل تنظیمات (JSON)", icon = Icons.Rounded.Save, accent = true, height = 38.dp, modifier = Modifier.weight(1f), onClick = { vm.exportSettingsBackupToFile() })
                            DashActionButton(label = "بازیابی از فایل بکاپ", height = 38.dp, modifier = Modifier.weight(1f), onClick = { vm.importSettingsBackupFromFile() })
                        }
                    }
                }

                // 5-Provider Routing Engine Selector + Free Neshan Iran API Key
                DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 18.dp, topAccentBar = p.acc) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("موتور مسیریابی ۵-منبعه (رفع دائمی خطای سرور OSRM)", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NavRouterProvider.entries.forEach { rp ->
                                val sel = state.navRouterProvider == rp
                                DashActionButton(
                                    label = rp.name.replace("_MULTI", ""),
                                    accent = sel,
                                    height = 34.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { vm.setNavRouterProvider(rp) }
                                )
                            }
                        }
                        var neshanKeyInput by remember(state.neshanApiKey) { mutableStateOf(state.neshanApiKey) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = neshanKeyInput,
                                onValueChange = { neshanKeyInput = it },
                                label = { Text("کلید API رایگان نشان ایران (اختیاری — برای ترافیک و مسیریابی بومی ایران)", color = p.tx2, fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                                modifier = Modifier.weight(1f)
                            )
                            DashActionButton(label = "ذخیره", accent = true, height = 46.dp, onClick = { vm.setNeshanApiKey(neshanKeyInput) })
                        }
                    }
                }
            }
        }

        // 6 Bespoke Accent Swatches
        Text(tr("Accent Color Palette", "تم رنگی نئون داشبورد"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashAccentPreset.entries.forEach { preset ->
                val sel = state.accentPreset == preset
                val swatch = if (state.darkTheme) preset.darkAccent else preset.lightAccent
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) swatch.copy(alpha = 0.22f) else p.track.copy(alpha = 0.55f))
                        .border(if (sel) 2.dp else 0.dp, if (sel) swatch else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { vm.setAccentPreset(preset) }
                        .padding(vertical = 8.dp)
                ) {
                    Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(swatch))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (fa) preset.labelFa.substringBefore(" ") else preset.labelEn.substringAfter(" "),
                        color = if (sel) swatch else p.tx2,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // On-Screen Tactile Rotary Knobs Mode
        Text(tr("On-Screen Haptic Rotary Knobs", "نمایش ولوم‌های لمسی روی صفحه"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnScreenKnobsMode.entries.forEach { mode ->
                val sel = state.onScreenKnobsMode == mode
                DashActionButton(
                    label = if (fa) mode.labelFa else mode.labelEn,
                    accent = sel,
                    height = 40.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.setOnScreenKnobsMode(mode) }
                )
            }
        }

        // Speedometer Gauge Style
        Text(tr("Speedometer Cluster Style", "سبک کیلومترشمار داشبورد"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeedometerStyle.entries.forEach { style ->
                val sel = state.speedometerStyle == style
                DashActionButton(
                    label = if (fa) style.labelFa else style.labelEn,
                    accent = sel,
                    height = 40.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.setSpeedometerStyle(style) }
                )
            }
        }

        // Custom Vehicle Name
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = vehicleNameInput,
                onValueChange = { vehicleNameInput = it },
                label = { Text(tr("Vehicle Badge Name", "نام خودرو در داشبورد"), color = p.tx2, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                modifier = Modifier.weight(1f)
            )
            DashActionButton(label = tr("Save", "ذخیره"), accent = true, height = 46.dp, onClick = { vm.setVehicleName(vehicleNameInput); vm.showToast("Vehicle badge saved") })
        }

        // CARTO Basemaps API Key (pre-configured via BuildConfig, optionally overridable at runtime)
        var cartoKeyInput by remember(state.cartoApiKeyOverride) { mutableStateOf(state.cartoApiKeyOverride) }
        val builtInActive = ir.arsin.ultimatecardash.BuildConfig.CARTO_BASEMAPS_KEY.isNotBlank()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cartoKeyInput,
                onValueChange = { cartoKeyInput = it },
                label = {
                    Text(
                        text = if (builtInActive && cartoKeyInput.isBlank())
                            tr("CARTO Map API Key (Built-in Active ✓ · Optional Override)", "کلید نقشه CARTO (کلید داخلی فعال ✓ · جایگزینی اختیاری)")
                        else
                            tr("CARTO Basemaps API Key", "کلید API نقشه CARTO HD"),
                        color = if (builtInActive || cartoKeyInput.isNotBlank()) p.acc else p.tx2,
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                modifier = Modifier.weight(1f)
            )
            DashActionButton(label = tr("Save", "ذخیره"), accent = true, height = 46.dp, onClick = { vm.setCartoApiKey(cartoKeyInput) })
        }

        SettingSwitchRow(tr("OLED Night Theme (Pure Black)", "تم شب OLED (مشکی مطلق)"), state.darkTheme) { vm.setDarkTheme(it) }
        SettingSwitchRow(tr("Persian Language (فارسی)", "زبان فارسی (Persian / English)"), state.persian) { vm.setPersian(it) }
        SettingSwitchRow(tr("Metric Units (km/h, °C)", "واحد متریک (کیلومتر و سانتی‌گراد)"), state.metricUnits) { vm.setMetricUnits(it) }

        Column {
            Text("${tr("Night Dimmer Brightness", "روشنایی نمایشگر")}: ${state.screenDimPercent}%", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = state.screenDimPercent.toFloat(),
                onValueChange = { vm.setScreenDimPercent(it.toInt()) },
                valueRange = 25f..100f,
                colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.track)
            )
        }
    }
}

/**
 * Smart Automotive Automation Rules (Auto Night, SCV Speed Volume, Speed Limit Alert, Low-Volt Guard, Haptics).
 */
@Composable
private fun SmartCarRulesTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val r = state.smartRules

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(tr("Smart Car Automation & Safety Rules", "قوانین هوشمند و ایمنی رانندگی"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        // Astronomical GPS Sunrise / Sunset Auto Day/Night Mode (NOAA offline solar math!)
        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 16.dp, topAccentBar = p.cool) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تغییر خودکار تم شب و روز (طلوع و غروب خورشید GPS)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text("طلوع \u2066${r.sunriseLabel}\u2069 · غروب \u2066${r.sunsetLabel}\u2069", style = tabularNumberStyle(12f, FontWeight.Bold, p.cool))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoNightMode.entries.forEach { mode ->
                            DashActionButton(
                                label = mode.labelFa,
                                accent = r.autoNightMode == mode,
                                height = 38.dp,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.setAutoNightMode(mode) }
                            )
                        }
                    }
                }
            }
        }
        SettingSwitchRow(tr("Speed-Sensitive Volume (GALA / SCV above 60 & 100 km/h)", "افزایش خودکار صدا با بالا رفتن سرعت (SCV)"), r.speedSensitiveVolume) { vm.setSpeedSensitiveVolume(it) }
        SettingSwitchRow(tr("Low Car Battery Guard (Alert below 11.8V)", "هشدار افت ولتاژ باتری خودرو (زیر 11.8V)"), r.lowVoltageGuardEnabled) { vm.setLowVoltageGuard(it) }
        SettingSwitchRow(tr("Haptic Tick Feedback on On-Screen Rotary Dials", "لرزش هپتیک هنگام چرخاندن ولوم روی صفحه"), r.hapticOnScreenKnobs) { vm.setHapticOnScreenKnobs(it) }
        SettingSwitchRow(tr("Auto-Play Last Music on Head Unit Startup", "پخش خودکار آخرین آهنگ پس از روشن شدن"), r.autoPlayMediaOnBoot) { vm.setAutoPlayMediaOnBoot(it) }
        SettingSwitchRow(tr("Park Safety Lock (Pause Video while driving)", "قفل ایمنی ویدیو حین حرکت"), state.parkSafetyLockEnabled) { vm.setParkSafetyLock(it) }

        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("Speed Limit Visual Alert", "هشدار سقف سرعت مجاز"), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (r.speedLimitAlertKmh == 0) "OFF" else "${r.speedLimitAlertKmh} km/h",
                        style = tabularNumberStyle(15f, FontWeight.ExtraBold, if (r.speedLimitAlertKmh > 0) p.heat else p.tx2)
                    )
                }
                Slider(
                    value = r.speedLimitAlertKmh.toFloat(),
                    onValueChange = { vm.setSpeedLimitAlertKmh((it / 10f).toInt() * 10) },
                    valueRange = 0f..200f,
                    colors = SliderDefaults.colors(thumbColor = p.heat, activeTrackColor = p.heat, inactiveTrackColor = p.card)
                )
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr("Dedicated Car Lock (Kiosk Mode)", "قفل اختصاصی روی مانیتور خودرو"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("${tr("Detected Unit", "پلتفرم شناسایی‌شده")}: ${k.detectedHeadUnitPlatform}", color = p.cool, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            DashPill(
                text = if (k.kioskLockActive) tr("LOCKED", "قفل فعال") else tr("UNLOCKED", "آزاد"),
                backgroundColor = if (k.kioskLockActive) p.acc else p.track,
                foregroundColor = if (k.kioskLockActive) p.onAcc else p.tx2,
                icon = if (k.kioskLockActive) Icons.Rounded.Lock else Icons.Rounded.LockOpen
            )
        }

        DashCard(backgroundColor = p.track.copy(alpha = 0.7f), radius = 18.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, null, tint = p.acc, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RAM: ${k.availRamMb} MB Free / ${k.totalRamMb} MB Total", style = tabularNumberStyle(14f, FontWeight.Bold, p.tx))
                    }
                    DashActionButton(label = tr("Trim Background RAM", "آزادسازی رم"), icon = Icons.Rounded.CleaningServices, accent = true, height = 36.dp, onClick = { vm.trimRamNow() })
                }
                LinearProgressIndicator(
                    progress = { ramRatio.coerceIn(0.05f, 1f) },
                    color = if (ramRatio > 0.85f) p.heat else p.acc,
                    trackColor = p.card,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

        SettingSwitchRow(tr("Auto-Start on Cold Boot / ACC ON", "اجرای خودکار هنگام روشن شدن ماشین"), k.autoStartOnBoot) { vm.setAutoStartOnBoot(it) }
        SettingSwitchRow(tr("Keep Screen Awake (Never Auto-Sleep)", "روشن ماندن دائمی نمایشگر"), k.keepScreenOn) { vm.setKeepScreenOn(it) }
        SettingSwitchRow(tr("Immersive Fullscreen (Hide Android Bars)", "تمام‌صفحه (مخفی کردن نوارهای اندروید)"), k.immersiveFullscreen) { vm.setImmersiveFullscreen(it) }

        DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Device Owner: ${if (k.isDeviceOwner) "ACTIVE ✓" else "Not Set"} · Root: ${if (k.isRootAvailable) "Detected ✓" else "No"}", color = if (k.isDeviceOwner || k.isRootAvailable) p.acc else p.warn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(vm.kioskManager.generateAdbLockCommand(), color = p.cool, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SafeDebloatTurboTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val k = state.kiosk

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = p.acc, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Safe Android Service Optimizer", "بهینه‌ساز ایمن سرویس‌های اندروید"), color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Text(tr("MCU Safety Shield protects FYT/TS10/Allwinner/MTK audio, DSP, BT, CAN & reverse cam.", "سپر ایمنی MCU از صدا، بلوتوث، CAN و دوربین دنده عقب محافظت می‌کند."), color = p.acc, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(label = tr("Turbo Optimize", "سبک‌سازی کامل"), icon = Icons.Rounded.Bolt, accent = true, height = 38.dp, onClick = { vm.runFullDedicatedOptimize(true) })
                DashActionButton(label = tr("Restore All", "بازگردانی"), height = 38.dp, onClick = { vm.runFullDedicatedOptimize(false) })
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
                    Text(tr("System is clean! No heavy bloatware packages detected.", "سیستم اندروید شما سبک است و برنامه سنگین اضافه‌ای یافت نشد."), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(k.debloatCandidates) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.track).padding(horizontal = 14.dp, vertical = 10.dp),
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(tr("Head Unit MCU Bridge & Bench Simulator", "ارتباط MCU مانیتور و شبیه‌ساز تست"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Optional USB HID Dials (Waveshare 1.8\" / CrowPanel 1.28\")", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Module: ${if (AddonModuleId.USB_ROTARY_DIALS in state.enabledAddons) "ENABLED" else "DISABLED (Enable in Add-On Modules tab)"} · Left: ${if (state.leftDialConnected) "OK ✓" else "--"} · Right: ${if (state.rightDialConnected) "OK ✓" else "--"}",
                    color = if (state.leftDialConnected || state.rightDialConnected) p.acc else p.tx2,
                    fontSize = 12.sp
                )
            }
        }

        Text(tr("Native MCU Shortcuts (${state.kiosk.detectedHeadUnitPlatform})", "میان‌برهای بومی MCU مانیتور"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashActionButton(label = "MCU Radio", onClick = { vm.launchNativeRadio() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "MCU BT Phone", onClick = { vm.launchNativePhone() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "DSP EQ", onClick = { vm.launchNativeDsp() }, modifier = Modifier.weight(1f))
            DashActionButton(label = "360 / Cam", onClick = { vm.launchNativeCamera() }, modifier = Modifier.weight(1f))
        }

        Text(tr("Bench Gear Simulator (Test Reverse Camera & Park Lock)", "شبیه‌ساز دنده برای تست روی میز"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun VoiceAndMapsTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var tilesPath by remember(state.offlineTilesPath) { mutableStateOf(state.offlineTilesPath) }
    var llmUrl by remember(state.llmEndpointUrl) { mutableStateOf(state.llmEndpointUrl) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(tr("\"Hey Arsin\" Voice Assistant & Offline Maps", "دستیار صوتی «هی آرسین» و نقشه آفلاین"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        DashCard(radius = 18.dp, topAccentBar = if (state.assistantWakeActive) p.acc else p.cool) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingSwitchRow(
                    title = tr("Zero-Beep Offline \"Hey Arsin\" Wake Word (AudioRecord DSP)", "بیدارباش بی‌صدا «هی آرسین» (آفلاین · ۰ صدای دینگ‌دینگ)"),
                    checked = state.assistantWakeWordEnabled
                ) { vm.setHeyArsinWakeWordEnabled(it) }
                Text(
                    text = when {
                        state.assistantWakeActive -> "موتور آفلاین AudioRecord DSP فعال است (بدون هیچ صدای دینگ‌دینگ اندروید ✓)"
                        state.assistantWakeTrained -> "الگوی صوتی شخصی شما ذخیره شده — سوییچ بالا را روشن کنید تا بی‌صدا گوش دهد."
                        else -> "ابتدا ۱.۵ ثانیه صدای «هی آرسین» را ضبط کنید تا بدون هیچ صدای دینگ‌دینگ اندروید در پس‌زمینه عمل کند (دکمه میکروفون همیشه فوری کار می‌کند)."
                    },
                    color = if (state.assistantWakeActive) p.acc else p.tx2,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashActionButton(
                        label = if (state.assistantTrainingInProgress) "در حال ضبط..." else if (state.assistantWakeTrained) "بازآموزش صدا ✓" else "ضبط «هی آرسین» (۱.۵ث)",
                        icon = Icons.Rounded.Mic,
                        accent = !state.assistantWakeTrained,
                        height = 40.dp,
                        onClick = { vm.trainSilentWakeWord() }
                    )
                    DashActionButton(label = tr("Talk to Arsin Now", "صحبت با آرسین"), icon = Icons.Rounded.Mic, accent = state.assistantWakeTrained, height = 40.dp, onClick = { vm.startVoiceAssistant() })
                    DashActionButton(label = tr("Test \"Car Status\"", "تست وضعیت"), height = 40.dp, onClick = { vm.submitVoiceText("هی آرسین وضعیت ماشین") })
                }
            }
        }

        // Offline Iran & Regional Map Downloader Card (SQLite OSMDroid Cache)
        val om = state.offlineMap
        DashCard(radius = 18.dp, topAccentBar = p.warn) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("مدیر دانلود نقشه آفلاین ایران (بدون اینترنت)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text("حجم کش: \u2066${"%.1f".format(om.cacheSizeMb)} MB\u2069", style = tabularNumberStyle(12f, FontWeight.Bold, p.warn))
                    }
                    Text(om.statusText, color = if (om.downloading) p.warn else p.acc, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (om.downloading && om.totalTiles > 0) {
                        LinearProgressIndicator(
                            progress = { (om.downloadedTiles.toFloat() / om.totalTiles.toFloat()).coerceIn(0f, 1f) },
                            color = p.warn,
                            trackColor = p.track,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            DashPill("اطراف GPS فعلی", p.acc, p.onAcc, onClick = { vm.downloadCurrentGpsOfflineArea() })
                        }
                        items(OfflineTileMath.defaultIranPresets()) { preset ->
                            val done = preset.id in om.downloadedRegionIds
                            DashPill(
                                text = "${preset.nameFa}${if (done) " ✓" else ""}",
                                backgroundColor = if (done) p.accSoft else p.track,
                                foregroundColor = if (done) p.acc else p.tx,
                                onClick = { if (!om.downloading) vm.downloadOfflineRegion(preset) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (om.downloading) {
                            DashActionButton(label = "توقف دانلود", danger = true, height = 36.dp, onClick = { vm.cancelOfflineDownload() })
                        }
                        if (om.cacheSizeMb > 0.1f) {
                            DashActionButton(label = "پاکسازی کش آفلاین", danger = true, height = 36.dp, onClick = { vm.clearOfflineMapCache() })
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = tilesPath,
            onValueChange = { tilesPath = it },
            label = { Text("Offline MapLibre Style / PMTiles URI (optional)", color = p.tx2) },
            placeholder = { Text("file:///sdcard/godwit-maps/style.json", color = p.tx2) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
            modifier = Modifier.fillMaxWidth()
        )
        DashActionButton(label = tr("Save Offline Map URI", "ذخیره مسیر نقشه آفلاین"), accent = true, height = 40.dp, onClick = { vm.setOfflineTilesPath(tilesPath) })

        OutlinedTextField(
            value = llmUrl,
            onValueChange = { llmUrl = it },
            label = { Text("Optional Local/LAN OpenAI/Ollama LLM Endpoint", color = p.tx2) },
            placeholder = { Text("http://127.0.0.1:11434", color = p.tx2) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.cool, unfocusedBorderColor = p.line),
            modifier = Modifier.fillMaxWidth()
        )
        DashActionButton(label = tr("Save LLM Endpoint", "ذخیره آدرس LLM"), height = 40.dp, onClick = { vm.setLlmEndpoint(llmUrl); vm.showToast("LLM endpoint saved") })
    }
}

@Composable
private fun AppUpdatesOtaTab(state: DashUiState, vm: DashViewModel, activity: Activity) {
    val p = LocalDashPalette.current
    val upd = state.appUpdate
    var autoCheck by remember { mutableStateOf(vm.prefs.autoCheckUpdates) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("سیستم بروزرسانی خودکار (OTA GitHub Releases)", color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("نسخه فعلی: v${upd.currentVersion} · امضای یکپارچه (نصب مستقیم روی نسخه قبلی بدون پاک شدن تنظیمات ✓)", color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            DashActionButton(
                label = if (upd.checking) "در حال بررسی..." else "بررسی آپدیت جدید",
                icon = Icons.Rounded.SystemUpdate,
                accent = true,
                height = 42.dp,
                onClick = { vm.checkAppUpdates(manual = true) }
            )
        }

        SettingSwitchRow("بررسی خودکار نسخه جدید هنگام روشن شدن مانیتور (نصب فقط با تأیید شما)", autoCheck) {
            autoCheck = it
            vm.setAutoCheckUpdates(it)
        }

        DashCard(radius = 18.dp, topAccentBar = if (upd.updateAvailable) p.acc else p.cool) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(upd.statusText, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (upd.errorMessage.isNotBlank()) {
                    Text(upd.errorMessage, color = p.heat, fontSize = 12.sp)
                }
                if (upd.latestVersion.isNotBlank()) {
                    Text("جدیدترین نسخه گیت‌هاب: ${upd.latestVersion} · فایل متناسب CPU: ${upd.apkAssetName.ifBlank { "--" }} (${"%.1f".format(upd.apkSizeMb)} MB)", color = p.cool, fontSize = 12.sp)
                }
                if (upd.releaseNotes.isNotBlank()) {
                    Text(upd.releaseNotes, color = p.tx2, fontSize = 11.sp, maxLines = 6)
                }
                if (upd.downloading) {
                    LinearProgressIndicator(
                        progress = { upd.downloadProgressPct / 100f },
                        color = p.acc,
                        trackColor = p.track,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (upd.updateAvailable && !upd.downloading) {
                        DashActionButton(
                            label = "دانلود و نصب روی نسخه قبلی (${upd.latestVersion})",
                            icon = Icons.Rounded.SystemUpdate,
                            accent = true,
                            height = 44.dp,
                            onClick = { vm.downloadAndInstallAppUpdate(activity) }
                        )
                    }
                    if (upd.downloadedApkPath.isNotBlank() && !upd.downloading) {
                        DashActionButton(
                            label = "اجرای مجدد نصاب APK دانلودشده",
                            height = 44.dp,
                            onClick = { vm.installAlreadyDownloadedUpdate() }
                        )
                    }
                }
            }
        }

        // ابزار یک‌بار مصرف مهاجرت تمیز در صورت نصب نسخه خیلی قدیمی v1.x با کلید Debug
        DashCard(radius = 18.dp, topAccentBar = p.warn) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("رفع خطای تداخل امضا (فقط هنگام ارتقا از نسخه‌های قدیمی v1.x / v2.0)", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("از v2.1.0 به بعد همه بیلدها امضای واحد دارند و مستقیم روی هم نصب می‌شوند. اگر نسخه قدیمی دارید، این دکمه تنظیمات را بکاپ گرفته و نسخه قبلی را تمیز حذف می‌کند.", color = p.tx2, fontSize = 11.sp)
                }
                DashActionButton(
                    label = "بکاپ و حذف تمیز قبلی",
                    danger = true,
                    height = 40.dp,
                    onClick = { vm.backupAndMigrateLegacyApk() }
                )
            }
        }
    }
}

@Composable
private fun ThemeMiniPreviewCanvas(theme: CockpitLayoutTheme, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.padding(6.dp)) {
        val w = size.width; val h = size.height
        val cardCol = Color(0xFF1A222D)
        when (theme) {
            CockpitLayoutTheme.GODWIT_CNC -> {
                drawCircle(accent, radius = h * 0.36f, center = Offset(w * 0.16f, h * 0.5f), style = Stroke(3.2f))
                drawCircle(Color(0xFF48E6FE), radius = h * 0.36f, center = Offset(w * 0.84f, h * 0.5f), style = Stroke(3.2f))
                drawRoundRect(cardCol, Offset(w * 0.32f, h * 0.12f), Size(w * 0.36f, h * 0.76f), CornerRadius(8f, 8f))
                drawCircle(accent, radius = h * 0.22f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2.5f))
            }
            CockpitLayoutTheme.STRADA_ARCO -> {
                drawRoundRect(cardCol, Offset(w * 0.04f, h * 0.14f), Size(w * 0.26f, h * 0.72f), CornerRadius(8f, 8f))
                drawRoundRect(cardCol, Offset(w * 0.70f, h * 0.14f), Size(w * 0.26f, h * 0.72f), CornerRadius(8f, 8f))
                drawArc(accent, 140f, 260f, false, Offset(w * 0.36f, h * 0.10f), Size(w * 0.28f, h * 0.80f), style = Stroke(4f))
            }
            CockpitLayoutTheme.CRISTAL_GLASS -> {
                drawLine(accent, Offset(w * 0.5f, h), Offset(w * 0.5f, h * 0.45f), 4f)
                drawLine(accent, Offset(w * 0.5f, h * 0.45f), Offset(w * 0.65f, 0f), 4f)
                drawRoundRect(cardCol.copy(alpha = 0.85f), Offset(w * 0.05f, h * 0.15f), Size(w * 0.30f, h * 0.70f), CornerRadius(8f, 8f))
                drawRoundRect(cardCol.copy(alpha = 0.85f), Offset(w * 0.65f, h * 0.15f), Size(w * 0.30f, h * 0.70f), CornerRadius(8f, 8f))
            }
            CockpitLayoutTheme.CARBONO_CAR -> {
                drawRoundRect(cardCol, Offset(w * 0.04f, h * 0.12f), Size(w * 0.28f, h * 0.76f), CornerRadius(8f, 8f))
                drawRoundRect(accent.copy(alpha = 0.3f), Offset(w * 0.40f, h * 0.10f), Size(w * 0.20f, h * 0.80f), CornerRadius(12f, 12f))
                drawRoundRect(accent, Offset(w * 0.40f, h * 0.10f), Size(w * 0.20f, h * 0.80f), CornerRadius(12f, 12f), style = Stroke(2f))
                drawRoundRect(cardCol, Offset(w * 0.68f, h * 0.12f), Size(w * 0.28f, h * 0.76f), CornerRadius(8f, 8f))
            }
            CockpitLayoutTheme.AURORA_CLOCK -> {
                drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.38f), Color(0xFF0A0D14))))
                drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(w * 0.08f, h * 0.26f), Size(w * 0.34f, h * 0.42f), CornerRadius(6f, 6f))
                drawRoundRect(cardCol, Offset(w * 0.52f, h * 0.12f), Size(w * 0.42f, h * 0.34f), CornerRadius(6f, 6f))
                drawRoundRect(cardCol, Offset(w * 0.52f, h * 0.54f), Size(w * 0.42f, h * 0.34f), CornerRadius(6f, 6f))
            }
            CockpitLayoutTheme.EXECUTIVE_SPLIT -> {
                drawRoundRect(cardCol, Offset(w * 0.04f, h * 0.10f), Size(w * 0.44f, h * 0.80f), CornerRadius(10f, 10f))
                drawLine(accent, Offset(w * 0.08f, h * 0.16f), Offset(w * 0.44f, h * 0.16f), 3f)
                drawRoundRect(cardCol, Offset(w * 0.54f, h * 0.10f), Size(w * 0.42f, h * 0.36f), CornerRadius(8f, 8f))
                drawRoundRect(cardCol, Offset(w * 0.54f, h * 0.54f), Size(w * 0.42f, h * 0.36f), CornerRadius(8f, 8f))
            }
        }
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
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = p.onAcc, checkedTrackColor = p.acc)
        )
    }
}
