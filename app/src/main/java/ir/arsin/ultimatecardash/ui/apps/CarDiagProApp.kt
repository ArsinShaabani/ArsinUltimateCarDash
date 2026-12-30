package ir.arsin.ultimatecardash.ui.apps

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.BodyCanProfile
import ir.arsin.ultimatecardash.core.BtObdTransportType
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import ir.arsin.ultimatecardash.ui.chrome.VehicleBodySilhouetteCanvas
import kotlin.math.roundToInt

/**
 * دیاگ تخصصی کاملاً فارسی (RTL) با دسته‌بندی تمام پارامترها، دیکودر بدنه ۲۰۶ و دو حالت ایمن / ویرایش با تأیید دو مرحله‌ای:
 * 1) اتصال بلوتوث YMOBD B02-V (BLE 5.1) + Classic SPP + ۱۲ مدل خودرو (۷ نسخه پژو ۲۰۶) + تست خودکار پروتکل
 * 2) پارامترهای زنده دسته‌بندی‌شده (موتور و احتراق، سوخت و هوا Speed-Density، خنک‌کاری و برق، بدنه و مالتی‌پلکس)
 * 3) خطایابی کامل تمام بانک‌ها (Mode 03/07/0A + Freeze Frame 02 + MIL 0101 + VIN 0902) + پاک‌سازی ایمن
 * 4) دیکودر بدنه پژو ۲۰۶ (۴ درب + صندوق + کاپوت، دمای بیرون، کولر، کلیدهای فرمان + یادگیری زنده CAN)
 * 5) حالت ویرایش با پنجره تأیید دو مرحله‌ای + قفل سرعت (>3 km/h): ریست آداپتیشن، تعریف دریچه گاز، فرمان‌های UDS، کالیبراسیون و کنسول زنده
 */
@Composable
fun CarDiagProApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showEditConfirmDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        Triple(0, Icons.Rounded.Bluetooth, "اتصال و مدل خودرو"),
        Triple(1, Icons.Rounded.Sensors, "پارامترهای زنده"),
        Triple(2, Icons.Rounded.ErrorOutline, "خطایابی و پاکسازی"),
        Triple(3, Icons.Rounded.DirectionsCar, "بدنه ۲۰۶ و فرمان"),
        Triple(4, Icons.Rounded.Tune, "ویرایش و کنسول")
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // سایدبار سمت راست (در RTL) شامل انتخابگر تب‌ها + سوئیچ حالت ایمن / ویرایش + وضعیت ECU
                Column(modifier = Modifier.width(236.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    // بنر وضعیت حالت ایمن vs حالت ویرایش
                    val editOn = state.diag.editModeUnlocked
                    DashCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 18.dp,
                        topAccentBar = if (editOn) p.heat else p.acc,
                        borderColor = if (editOn) p.heat.copy(alpha = 0.7f) else p.acc.copy(alpha = 0.45f),
                        onClick = {
                            if (editOn) vm.setDiagEditMode(false) else showEditConfirmDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (editOn) Icons.Rounded.LockOpen else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (editOn) p.heat else p.acc,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (editOn) "حالت ویرایش فعال!" else "حالت نمایش ایمن",
                                        color = if (editOn) p.heat else p.acc,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (editOn) "لمس برای قفل مجدد" else "فقط خواندنی · لمس برای ویرایش",
                                        color = p.tx2,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Icon(Icons.Rounded.Edit, null, tint = if (editOn) p.heat else p.tx2, modifier = Modifier.size(16.dp))
                        }
                    }

                    // منوی تب‌های دیاگ فارسی
                    DashCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            tabs.forEach { (idx, icon, title) ->
                                val sel = activeTab == idx
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) p.acc else Color.Transparent)
                                        .clickable { activeTab = idx }
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, null, tint = if (sel) p.onAcc else p.tx2, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(title, color = if (sel) p.onAcc else p.tx, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // کارت خلاصه وضعیت آداپتور و ایسیو
                    DashCard(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        radius = 20.dp,
                        topAccentBar = if (state.obd.connected) p.acc else p.cool
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                DashPill(
                                    text = if (state.obd.connected) "ایسیو متصل ✓" else "آماده اتصال (آفلاین)",
                                    backgroundColor = if (state.obd.connected) p.acc else p.track,
                                    foregroundColor = if (state.obd.connected) p.onAcc else p.tx2
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(state.obd.profile.labelFa, color = p.tx, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                Text("چیپ: ${state.obd.adapterChipInfo}", color = p.tx2, fontSize = 10.sp)
                                Text("پروتکل: ${state.diag.activeProtocolDesc}", color = p.cool, fontSize = 10.sp, maxLines = 1)
                                Text("باتری: ${"%.1f".format(state.obd.batteryVolts)}V · PID: ${state.diag.supportedPidsCount}", style = tabularNumberStyle(11f, FontWeight.Bold, p.acc))
                            }

                            if (state.obd.connected) {
                                DashActionButton(
                                    label = "قطع اتصال دیاگ",
                                    danger = true,
                                    height = 36.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { vm.obdEngine.disconnect() }
                                )
                            } else {
                                DashActionButton(
                                    label = if (state.diag.bleScanning) "در حال جستجو..." else "اسکن YMOBD / بلوتوث",
                                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                                    accent = true,
                                    height = 36.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { vm.scanObdBluetoothDevices() }
                                )
                            }
                        }
                    }
                }

                // فضای اصلی دیاگ
                DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 24.dp) {
                    when (activeTab) {
                        0 -> PersianBluetoothAndCarTab(state, vm)
                        1 -> PersianCategorizedParametersTab(state, vm, onRequestEdit = { showEditConfirmDialog = true })
                        2 -> PersianFullFaultScannerTab(state, vm, onRequestEdit = { showEditConfirmDialog = true })
                        3 -> PersianBodyAndSwcDecoderTab(state, vm)
                        4 -> PersianEditAndConsoleTab(state, vm, onRequestEdit = { showEditConfirmDialog = true })
                    }
                }
            }

            // پنجره تأیید دو مرحله‌ای ایمن برای ورود به حالت ویرایش (جلوگیری از آسیب به خودرو)
            if (showEditConfirmDialog) {
                EditModeSafetyConfirmOverlay(
                    speedKmh = state.obd.speedKmh,
                    onCancel = { showEditConfirmDialog = false },
                    onConfirm = {
                        showEditConfirmDialog = false
                        vm.setDiagEditMode(true)
                    }
                )
            }
        }
    }
}

@Composable
private fun EditModeSafetyConfirmOverlay(
    speedKmh: Int,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = LocalDashPalette.current
    var ackChecked by remember { mutableStateOf(false) }
    val moving = speedKmh > 3

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        DashCard(
            modifier = Modifier.width(520.dp),
            radius = 24.dp,
            topAccentBar = p.heat,
            borderColor = p.heat.copy(alpha = 0.7f)
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Warning, null, tint = p.heat, modifier = Modifier.size(28.dp))
                    Text("هشدار ایمنی — ورود به حالت ویرایش و تنظیمات دیاگ", color = p.heat, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }

                Text(
                    text = "در حالت ویرایش می‌توانید خطاها را پاک کنید (Mode 04)، آداپتیشن سوخت را ریست کنید، تست عملگرهای استاندارد UDS بفرستید و کالیبراسیون‌های موتور/کیلومتر را تغییر دهید.\n" +
                        "• خودرو حتماً باید در حالت توقف کامل (ترمز دستی بالا) و با سوییچ باز باشد.\n" +
                        "• در صورت حرکت خودرو (بالای ۳ km/h)، حالت ویرایش به‌طور خودکار قفل می‌شود.\n" +
                        "• عملیات تغییر EEPROM/ایموبلایزر برای حفظ سلامت ECU شما مسدود است.",
                    color = p.tx,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )

                if (moving) {
                    DashPill("خطا: خودرو در حال حرکت است ($speedKmh km/h) — ابتدا کامل متوقف شوید!", p.heat, p.onAlert)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.track.copy(alpha = 0.7f))
                        .clickable { ackChecked = !ackChecked }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = ackChecked,
                        onCheckedChange = { ackChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = p.heat, uncheckedColor = p.tx2)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("موارد ایمنی را خواندم و خودرو کاملاً متوقف است (تأیید مرحله دوم)", color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashActionButton(
                        label = "انصراف (بمان در حالت ایمن)",
                        modifier = Modifier.weight(1f),
                        onClick = onCancel
                    )
                    DashActionButton(
                        label = "تأیید و باز کردن حالت ویرایش",
                        danger = true,
                        modifier = Modifier.weight(1.1f),
                        onClick = { if (ackChecked && !moving) onConfirm() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PersianBluetoothAndCarTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var selectedBrand by remember { mutableStateOf("Peugeot 206") }
    val brands = listOf(
        "Peugeot 206" to "پژو ۲۰۶ (۷ مدل)",
        "IKCO" to "ایران‌خودرو",
        "Saipa" to "سایپا",
        "Universal" to "عمومی",
        "All" to "همه"
    )
    val filteredProfiles = remember(selectedBrand) {
        if (selectedBrand == "All") ObdVehicleProfile.entries
        else ObdVehicleProfile.entries.filter { it.brand == selectedBrand }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("۱. اتصال به OBD بلوتوثی (پشتیبانی مستقیم YMOBD B02-V)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text("برای YMOBD B02-V در تنظیمات اندروید Pair نکنید — مستقیم همینجا دکمه اسکن را بزنید!", color = p.cool, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = if (state.diag.bleScanning) "در حال اسکن..." else "اسکن BLE + SPP",
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    accent = true,
                    height = 38.dp,
                    onClick = { vm.scanObdBluetoothDevices() }
                )
                DashActionButton(
                    label = if (state.diag.probingProtocol) "در حال تست..." else "تست خودکار ۲۰۶",
                    icon = Icons.Rounded.AutoFixHigh,
                    height = 38.dp,
                    onClick = { vm.autoProbe206Ecu() }
                )
            }
        }

        if (state.diag.lastProbeReport.isNotBlank()) {
            DashPill(state.diag.lastProbeReport, p.accSoft, p.acc)
        }

        if (state.diag.discoveredDevices.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.track.copy(alpha = 0.55f)).padding(11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bluetooth, null, tint = p.cool, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("سوییچ خودرو را باز کنید و «اسکن BLE + SPP» را بزنید تا دانگل YMOBD B02-V یا ELM327 ظاهر شود.", color = p.tx2, fontSize = 12.sp)
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.diag.discoveredDevices) { dev ->
                    DashCard(
                        radius = 15.dp,
                        topAccentBar = if (dev.isRecommendedObd) p.acc else p.cool,
                        borderColor = if (dev.isRecommendedObd) p.acc else null,
                        onClick = { vm.connectObdDevice(dev) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dev.name, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                DashPill(
                                    text = if (dev.transport == BtObdTransportType.BLE) "BLE 5.1" else "SPP",
                                    backgroundColor = p.track,
                                    foregroundColor = if (dev.transport == BtObdTransportType.BLE) p.cool else p.warn
                                )
                            }
                            Text("${dev.address}${if (dev.rssi != 0) " · ${dev.rssi} dBm" else ""}", color = p.tx2, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("۲. انتخاب مدل خودرو و نسخه ایسیوی پژو ۲۰۶", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                brands.forEach { (key, label) ->
                    DashPill(
                        text = label,
                        backgroundColor = if (selectedBrand == key) p.acc else p.track,
                        foregroundColor = if (selectedBrand == key) p.onAcc else p.tx,
                        onClick = { selectedBrand = key }
                    )
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
            items(filteredProfiles) { prof ->
                val sel = state.obd.profile == prof
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) p.accSoft else p.track.copy(alpha = 0.5f))
                        .border(1.dp, if (sel) p.acc.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                        .clickable { vm.setObdProfile(prof) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prof.labelFa, color = if (sel) p.acc else p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${prof.engineSpec} (${prof.displacementLiters}L) · ${prof.ecuHint}", color = p.tx2, fontSize = 11.sp)
                    }
                    DashPill(
                        text = if (sel) "انتخاب‌شده ✓" else prof.initCommands.firstOrNull { it.startsWith("ATSP") } ?: "AUTO",
                        backgroundColor = if (sel) p.acc else p.card,
                        foregroundColor = if (sel) p.onAcc else p.tx2
                    )
                }
            }
        }
    }
}

/** تب ۲: نمایش دسته‌بندی‌شده تمام پارامترهای زنده ECU و بدنه (۴ دسته کامل با استاندارد نرمال ۲۰۶) */
@Composable
private fun PersianCategorizedParametersTab(
    state: DashUiState,
    vm: DashViewModel,
    onRequestEdit: () -> Unit
) {
    val p = LocalDashPalette.current
    val obd = state.obd
    val body = state.body
    var catIdx by remember { mutableIntStateOf(0) }
    val categories = listOf("موتور و احتراق", "سوخت و هوا", "خنک‌کاری و برق", "بدنه و مالتی‌پلکس")

    data class ParamTile(val nameFa: String, val pid: String, val value: String, val normalRange: String, val accent: Color, val editableHint: String? = null)

    val params = when (catIdx) {
        0 -> listOf(
            ParamTile("دور موتور", "01 0C", "${obd.rpm} RPM", "درجا: 750–880", p.cool),
            ParamTile("سرعت خودرو", "01 0D", "${obd.speedKmh} km/h", "تصحیح: ${state.diag.speedCorrectionPct}%", p.acc, "قابل کالیبراسیون"),
            ParamTile("زاویه دریچه گاز (TPS)", "01 11", "${obd.throttlePct}%", "درجا: 10–18%", p.warn),
            ParamTile("بار محاسبه‌شده موتور", "01 04", "${obd.engineLoadPct}%", "درجا: 18–30%", p.acc),
            ParamTile("آوانس جرقه (Timing)", "01 0E", "${"%.1f".format(obd.timingAdvanceDeg)}°", "درجا: 8–16°", p.cool),
            ParamTile("دنده / سرعت نمونه‌برداری", "MODE", "دنده ${obd.gear} · ${if (state.diag.fastPollEnabled) "سریع" else "عادی"}", "Sport Hz", p.warn, "تغییر نرخ")
        )
        1 -> listOf(
            ParamTile("فشار منیفولد هوا (MAP)", "01 0B", "${obd.mapKpa} kPa", "درجا ۲۰۶: 28–38", if (obd.mapKpa in 24..42) p.acc else p.heat),
            ParamTile("دمای هوای ورودی (IAT)", "01 0F", "${obd.iatC} °C", "محیط + 10 تا 25°", p.cool),
            ParamTile("تصحیح کوتاه‌مدت (STFT)", "01 06", "%+.1f%%".format(obd.stftPct), "سالم: ±10%", if (kotlin.math.abs(obd.stftPct) <= 10f) p.acc else p.heat),
            ParamTile("تصحیح بلندمدت (LTFT)", "01 07", "%+.1f%%".format(obd.ltftPct), "سالم: ±8%", if (kotlin.math.abs(obd.ltftPct) <= 8f) p.acc else p.warn),
            ParamTile("ولتاژ سنسور اکسیژن بالا", "01 14", "${"%.2f".format(obd.o2Volts)} V", "نوسان 0.1–0.9V", p.cool),
            ParamTile("مصرف لحظه‌ای (Speed-Density)", "CALC", "${"%.1f".format(obd.instantFuelLPer100)} L/100", "${"%.1f".format(obd.instantFuelLh)} L/h · VE ${state.diag.volumetricEfficiencyPct}%", p.warn, "قابل کالیبراسیون")
        )
        2 -> listOf(
            ParamTile("دمای آب موتور (ECT)", "01 05", "${obd.coolantTempC} °C", "هشدار روی ${state.diag.coolantAlertC}°C", if (obd.coolantTempC >= state.diag.coolantAlertC) p.heat else p.acc, "تنظیم آستانه"),
            ParamTile("ولتاژ باتری / دینام", "01 42", "${"%.2f".format(obd.batteryVolts)} V", "روشن: 13.6–14.4V", if (obd.batteryVolts < 11.8f) p.heat else p.acc),
            ParamTile("سطح باک سوخت", "01 2F", "${obd.fuelPct}%", "تخمین برد: ${state.trip.estRangeKm} km", p.warn),
            ParamTile("وضعیت چراغ چک (MIL)", "01 01", if (state.diag.readiness.milOn) "روشن (خطا)" else "خاموش (سالم)", "خطاها: ${state.diag.confirmedDtcs.size}", if (state.diag.readiness.milOn) p.heat else p.acc),
            ParamTile("حجم موتور انتخابی", "CALIB", "${"%.3f".format(state.diag.customDisplacementL)} L", "TU3: 1.36 / TU5: 1.587", p.cool, "قابل ویرایش"),
            ParamTile("نسبت هوا به سوخت (AFR)", "EST", "${"%.2f".format(state.sport.estimatedAfr)}:1", "λ = ${"%.2f".format(state.sport.lambdaValue)}", p.acc)
        )
        else -> listOf(
            ParamTile("وضعیت درب‌ها و صندوق", "0x220", if (body.anyDoorOpen) "درب باز است!" else "همه بسته ✓", "۴ درب + صندوق + کاپوت", if (body.anyDoorOpen) p.heat else p.acc),
            ParamTile("دمای بیرون (آینه ۲۰۶)", "0x0F6", "${"%.1f".format(body.outsideTempC)} °C", "سنسور آینه شاگرد", p.cool),
            ParamTile("کمپرسور کولر و فن", "0x1D0", if (body.acCompressorOn) "A/C روشن · فن ${body.acBlowerLevel}" else "کولر خاموش", if (body.acAutoMode) "اتوماتیک" else "دستی", p.cool),
            ParamTile("آخرین کلید پشت فرمان", "0x21F", body.lastSwcCommand, "دسته کنترل صوتی ۲۰۶", p.acc),
            ParamTile("ترمز دستی و کمربند", "0x128", if (body.handbrakeEngaged) "ترمز دستی بالا" else "آزاد", if (body.seatbeltUnfastened) "کمربند باز!" else "کمربند بسته", p.warn),
            ParamTile("منبع دیکود بدنه", "BUS", body.sourceLabel, "فریم‌ها: ${body.decodedFramesCount}", p.acc)
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("پارامترهای زنده و دسته‌بندی‌شده خودرو", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEachIndexed { idx, title ->
                    DashPill(
                        text = title,
                        backgroundColor = if (catIdx == idx) p.acc else p.track,
                        foregroundColor = if (catIdx == idx) p.onAcc else p.tx,
                        onClick = { catIdx = idx }
                    )
                }
            }
        }

        // شبکه ۲ ستونه پارامترها با نوار نئون بالا
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            params.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item ->
                        DashCard(
                            modifier = Modifier.weight(1f).height(106.dp),
                            radius = 18.dp,
                            topAccentBar = item.accent,
                            onClick = {
                                if (item.editableHint != null && !state.diag.editModeUnlocked) {
                                    onRequestEdit()
                                } else if (item.pid == "MODE") {
                                    vm.setDiagFastPoll(!state.diag.fastPollEnabled)
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(13.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.nameFa, color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("\u2066${item.pid}\u2069", color = item.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                }
                                Text(
                                    text = "\u2066${item.value}\u2069",
                                    style = tabularNumberStyle(22f, FontWeight.ExtraBold, p.tx).copy(textDirection = TextDirection.Ltr)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.normalRange, color = p.tx2, fontSize = 10.sp)
                                    item.editableHint?.let {
                                        Text(
                                            text = if (state.diag.editModeUnlocked) "✎ $it" else "🔒 $it",
                                            color = if (state.diag.editModeUnlocked) p.warn else p.tx2,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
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
private fun PersianFullFaultScannerTab(
    state: DashUiState,
    vm: DashViewModel,
    onRequestEdit: () -> Unit
) {
    val p = LocalDashPalette.current
    val d = state.diag
    val allDtcs = d.confirmedDtcs + d.pendingDtcs + d.permanentDtcs

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("خطایابی کامل ECU (قطعی 03 · موقت 07 · دائمی 0A · فریز فریم)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "چراغ چک (MIL): ${if (d.readiness.milOn) "روشن" else "خاموش"} · شماره شاسی VIN: ${d.vin}",
                    color = if (d.readiness.milOn || allDtcs.isNotEmpty()) p.heat else p.acc,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = "اسکن کامل خطاها",
                    icon = Icons.Rounded.Search,
                    accent = true,
                    height = 38.dp,
                    onClick = { vm.runFullDiagScan() }
                )
                DashActionButton(
                    label = if (d.editModeUnlocked) "پاک‌کردن خطاها (04)" else "🔒 پاک‌سازی (نیاز به ویرایش)",
                    icon = Icons.Rounded.DeleteSweep,
                    danger = d.editModeUnlocked,
                    height = 38.dp,
                    onClick = {
                        if (d.editModeUnlocked) vm.clearAllDiagDtcs() else onRequestEdit()
                    }
                )
            }
        }

        // ۴ مانیتور آلایندگی Mode 0101
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PersianReadinessChip("میس‌فایر", d.readiness.misfireReady, Modifier.weight(1f))
            PersianReadinessChip("سیستم سوخت", d.readiness.fuelSystemReady, Modifier.weight(1f))
            PersianReadinessChip("کاتالیزور", d.readiness.catalystReady, Modifier.weight(1f))
            PersianReadinessChip("سنسور اکسیژن", d.readiness.o2SensorReady, Modifier.weight(1f))
        }

        d.freezeFrame?.let { ff ->
            DashCard(topAccentBar = p.warn, radius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("فریز فریم لحظه خطا (${ff.dtcTrigger})", color = p.warn, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text("دور: ${ff.rpm} · سرعت: ${ff.speedKmh} km/h · آب: ${ff.coolantC}°C · بار: ${ff.loadPct}%", style = tabularNumberStyle(11f, FontWeight.Bold, p.tx))
                }
            }
        }

        if (allDtcs.isEmpty()) {
            DashCard(radius = 18.dp, modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = p.acc, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("هیچ کد خطای فعالی یافت نشد — برای بررسی ایسیو «اسکن کامل خطاها» را بزنید", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(allDtcs) { dtc ->
                    val isCrit = dtc.severity == "CRITICAL"
                    DashCard(
                        radius = 15.dp,
                        topAccentBar = if (isCrit) p.heat else p.warn,
                        borderColor = if (isCrit) p.heat.copy(alpha = 0.5f) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = if (isCrit) p.heat else p.warn, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(dtc.code, color = if (isCrit) p.heat else p.warn, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    DashPill(
                                        when (dtc.category) {
                                            "Confirmed" -> "قطعی (03)"
                                            "Pending" -> "موقت (07)"
                                            else -> "دائمی (0A)"
                                        },
                                        p.track,
                                        p.tx2
                                    )
                                }
                                Text(dtc.descriptionFa.ifBlank { dtc.description }, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(dtc.description, color = p.tx2, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersianReadinessChip(label: String, ok: Boolean, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (ok) p.accSoft else p.warn.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = p.tx, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(if (ok) "سالم ✓" else "ناقص", color = if (ok) p.acc else p.warn, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** تب ۴: دیکودر بدنه پژو ۲۰۶ (درب‌ها، صندوق، کاپوت، دمای بیرون، کولر، کلید فرمان + یادگیری زنده CAN اکوماکس) */
@Composable
private fun PersianBodyAndSwcDecoderTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val body = state.body

    Row(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // نمای گرافیکی ۲بعدی خودرو با نمایش زنده ۴ درب + صندوق + کاپوت
        DashCard(
            modifier = Modifier.width(240.dp).fillMaxHeight(),
            radius = 20.dp,
            topAccentBar = if (body.anyDoorOpen) p.heat else p.acc
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("نمای زنده بدنه ۲۰۶", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                VehicleBodySilhouetteCanvas(body = body, modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DashPill("راننده", if (body.frontLeftDoorOpen) p.heat else p.track, if (body.frontLeftDoorOpen) p.onAlert else p.tx, onClick = { vm.toggleDemoDoor("FL") })
                    DashPill("شاگرد", if (body.frontRightDoorOpen) p.heat else p.track, if (body.frontRightDoorOpen) p.onAlert else p.tx, onClick = { vm.toggleDemoDoor("FR") })
                    DashPill("صندوق", if (body.trunkOpen) p.heat else p.track, if (body.trunkOpen) p.onAlert else p.tx, onClick = { vm.toggleDemoDoor("TRUNK") })
                }
            }
        }

        // تنظیمات دیکودر بدنه، کلید فرمان و یادگیری زنده CAN اکوماکس
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("دیکودر شبکه بدنه (درها، دمای بیرون، کولر و کلیدهای پشت فرمان)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)

            // انتخابگر نوع مالتی‌پلکس بدنه ۲۰۶
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BodyCanProfile.entries) { prof ->
                    val sel = body.profile == prof
                    DashPill(
                        text = prof.labelFa,
                        backgroundColor = if (sel) p.acc else p.track,
                        foregroundColor = if (sel) p.onAcc else p.tx,
                        onClick = { vm.setBodyCanProfile(prof) }
                    )
                }
            }

            // کارت وضعیت زنده کولر، دمای آینه و کلیدهای پشت فرمان
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashCard(modifier = Modifier.weight(1f), radius = 16.dp, topAccentBar = p.cool) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("دمای بیرون (0x0F6)", color = p.tx2, fontSize = 10.sp)
                        Text("\u2066${"%.1f".format(body.outsideTempC)} °C\u2069", style = tabularNumberStyle(20f, FontWeight.ExtraBold, p.cool))
                    }
                }
                DashCard(modifier = Modifier.weight(1f), radius = 16.dp, topAccentBar = p.acc) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("کولر و فن (0x1D0)", color = p.tx2, fontSize = 10.sp)
                        Text(if (body.acCompressorOn) "A/C روشن · فن ${body.acBlowerLevel}" else "خاموش", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                DashCard(modifier = Modifier.weight(1f), radius = 16.dp, topAccentBar = p.warn) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("دسته کنترل فرمان (0x21F)", color = p.tx2, fontSize = 10.sp)
                        Text(body.lastSwcCommand, color = p.warn, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }

            // تست فریم‌های مستند PSA CAN2004 (220 / 0F6 / 21F / 1D0)
            DashCard(radius = 16.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("شبیه‌ساز و تست دیکودر CAN 206 (آخرین فریم: ${body.lastDecodedFrame})", color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { DashPill("بازشدن درب راننده (220)", p.track, p.heat, onClick = { vm.simulateBodyCanFrame("220 80 00 00 00") }) }
                        item { DashPill("بستن همه درب‌ها (220)", p.track, p.acc, onClick = { vm.simulateBodyCanFrame("220 00 00 00 00") }) }
                        item { DashPill("دمای بیرون 28°C (0F6)", p.track, p.cool, onClick = { vm.simulateBodyCanFrame("0F6 8E 7F 00 00 00 88 00 00") }) }
                        item { DashPill("ولوم + فرمان (21F)", p.track, p.warn, onClick = { vm.simulateBodyCanFrame("21F 08 00 00") }) }
                        item { DashPill("کولر اتوماتیک (1D0)", p.track, p.cool, onClick = { vm.simulateBodyCanFrame("1D0 24 00 04 00") }) }
                    }
                }
            }

            // یادگیری زنده فریم‌های اختصاصی اکوماکس کروز و سازه‌پویش (Live Byte-Diff Learner)
            DashCard(radius = 16.dp, topAccentBar = p.warn) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("یادگیری زنده فریم‌های اکوماکس کروز / سازه‌پویش (Auto-Learner)", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                body.learningHint.ifBlank { "برای مپ کردن آیدی‌های اختصاصی BCM ماشین شما: ۱) ثبت پایه بزنید، ۲) درب را باز یا دکمه فرمان را بزنید، ۳) سیگنال را ذخیره کنید." },
                                color = p.tx2,
                                fontSize = 10.sp
                            )
                        }
                        DashActionButton(
                            label = if (body.learningActive) "در حال شنود..." else "۱. ثبت پایه CAN",
                            accent = !body.learningActive,
                            height = 34.dp,
                            onClick = { vm.startCanFrameLearning() }
                        )
                    }
                    if (body.learningActive) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DashPill("ذخیره درب راننده", p.accSoft, p.acc, onClick = { vm.finishCanFrameLearning("DOOR_FL", "درب راننده") })
                            DashPill("ذخیره صندوق", p.accSoft, p.acc, onClick = { vm.finishCanFrameLearning("TRUNK", "صندوق عقب") })
                            DashPill("ذخیره ولوم+ فرمان", p.accSoft, p.cool, onClick = { vm.finishCanFrameLearning("SWC_VOL_UP", "ولوم+ فرمان") })
                            DashPill("ذخیره کلید کولر", p.accSoft, p.warn, onClick = { vm.finishCanFrameLearning("AC_ON", "کولر A/C") })
                        }
                    }
                }
            }
        }
    }
}

/** تب ۵: حالت ویرایش، فرمان‌های سرویس UDS/OBD، کالیبراسیون و کنسول زنده (محافظت‌شده با تأیید دو مرحله‌ای) */
@Composable
private fun PersianEditAndConsoleTab(
    state: DashUiState,
    vm: DashViewModel,
    onRequestEdit: () -> Unit
) {
    val p = LocalDashPalette.current
    val d = state.diag
    val editOn = d.editModeUnlocked
    var cmd by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!editOn) {
            DashCard(radius = 18.dp, topAccentBar = p.heat, borderColor = p.heat.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Lock, null, tint = p.heat, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("حالت نمایش ایمن فعال است (ویرایش قفل شده)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text("برای تغییر کالیبراسیون، ریست آداپتیشن سوخت یا ارسال فرمان‌های UDS باید با تأیید دو مرحله‌ای وارد حالت ویرایش شوید.", color = p.tx2, fontSize = 11.sp)
                        }
                    }
                    DashActionButton(label = "باز کردن حالت ویرایش", danger = true, height = 38.dp, onClick = onRequestEdit)
                }
            }
        }

        // فرمان‌های استاندارد ECU / UDS و راهنمای تعریف دریچه گاز ۲۰۶
        DashCard(radius = 18.dp, topAccentBar = if (editOn) p.heat else p.line) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("فرمان‌های استاندارد ECU / UDS و ریست دریچه گاز ۲۰۶", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    DashActionButton(
                        label = "ریست آداپتیشن سوخت (04)",
                        icon = Icons.Rounded.RestartAlt,
                        danger = editOn,
                        height = 36.dp,
                        onClick = { if (editOn) vm.clearAllDiagDtcs() else onRequestEdit() }
                    )
                }
                Text(
                    "تعریف دریچه گاز برقی ۲۰۶: ۱) سوییچ باز (موتور خاموش) ← ریست آداپتیشن بزنید · ۲) ۳۰ ثانیه بدون لمس پدال گاز صبر کنید · ۳) استارت بزنید و ۲ دقیقه درجا بدون کولر کار کند.",
                    color = p.tx2,
                    fontSize = 11.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { DashPill("10 03 · سشن دیاگ پیشرفته", p.track, p.cool, onClick = { vm.sendDiagUdsCommand("1003", "سشن دیاگ UDS") }) }
                    item { DashPill("11 03 · ریست نرم ECU", p.track, p.warn, onClick = { vm.sendDiagUdsCommand("1103", "ریست نرم ECU") }) }
                    item { DashPill("22 F1 90 · خواندن VIN UDS", p.track, p.acc, onClick = { vm.sendDiagUdsCommand("22F190", "شماره شاسی UDS") }) }
                    item { DashPill("22 F1 87 · شماره قطعه ECU", p.track, p.acc, onClick = { vm.sendDiagUdsCommand("22F187", "پارت‌نامبر ECU") }) }
                    item { DashPill("1A 80 · شناسه PSA", p.track, p.cool, onClick = { vm.sendDiagUdsCommand("1A80", "شناسه PSA") }) }
                }
                if (d.lastUdsResponse.isNotBlank()) {
                    Text("پاسخ ECU: ${d.lastUdsResponse}", color = p.acc, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // ویرایش و کالیبراسیون پارامترهای موتور و داشبورد
        DashCard(radius = 18.dp, topAccentBar = p.cool) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ویرایش پارامترهای کالیبراسیون خودرو", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("نمونه‌برداری فوق‌سریع OBD (Fast-Poll برای اسپرت و تیون)", color = p.tx2, fontSize = 12.sp)
                    Switch(
                        checked = d.fastPollEnabled,
                        onCheckedChange = { if (editOn) vm.setDiagFastPoll(it) else onRequestEdit() },
                        colors = SwitchDefaults.colors(checkedThumbColor = p.onAcc, checkedTrackColor = p.acc)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("آستانه هشدار داغ شدن آب موتور (۲۰۰۶ نرمال 98°C)", color = p.tx2, fontSize = 12.sp)
                    Text("${d.coolantAlertC}°C", style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.heat))
                }
                Slider(
                    value = d.coolantAlertC.toFloat(),
                    onValueChange = { if (editOn) vm.setCoolantAlertC(it.roundToInt()) else onRequestEdit() },
                    valueRange = 92f..110f,
                    colors = SliderDefaults.colors(thumbColor = p.heat, activeTrackColor = p.heat, inactiveTrackColor = p.track)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حجم دقیق موتور: ${"%.3f".format(d.customDisplacementL)} لیتر", color = p.tx2, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashPill("TU3 1.36L", p.track, p.acc, onClick = { if (editOn) vm.setCustomDisplacementL(1.360f) else onRequestEdit() })
                        DashPill("TU5 1.587L", p.track, p.acc, onClick = { if (editOn) vm.setCustomDisplacementL(1.587f) else onRequestEdit() })
                        DashPill("EF7 1.645L", p.track, p.cool, onClick = { if (editOn) vm.setCustomDisplacementL(1.645f) else onRequestEdit() })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ضریب راندمان حجمی موتور (VE% برای مصرف سوخت)", color = p.tx2, fontSize = 12.sp)
                    Text("${d.volumetricEfficiencyPct}%", style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.acc))
                }
                Slider(
                    value = d.volumetricEfficiencyPct.toFloat(),
                    onValueChange = { if (editOn) vm.setVolumetricEfficiencyPct(it.roundToInt()) else onRequestEdit() },
                    valueRange = 65f..98f,
                    colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.track)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("اصلاح خطای کیلومترشمار (تغییر سایز رینگ و لاستیک)", color = p.tx2, fontSize = 12.sp)
                    Text("%+d%%".format(d.speedCorrectionPct), style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.cool))
                }
                Slider(
                    value = d.speedCorrectionPct.toFloat(),
                    onValueChange = { if (editOn) vm.setSpeedCorrectionPct(it.roundToInt()) else onRequestEdit() },
                    valueRange = -10f..10f,
                    colors = SliderDefaults.colors(thumbColor = p.cool, activeTrackColor = p.cool, inactiveTrackColor = p.track)
                )
            }
        }

        // ترمینال زنده AT / UDS / CAN Sniffer
        DashCard(radius = 18.dp) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ترمینال زنده AT / UDS و شنود CAN", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ATI", "ATRV", "ATDP", "ATSP6", "ATSP5", "0100", "03", "07", "0902", "ATH1", "ATMA")) { q ->
                        DashPill(q, p.track, p.cool, onClick = { vm.sendObdTerminalCmd(q) })
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    state.obdTerminalLines.takeLast(16).forEach { line ->
                        Text(line, color = p.acc, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cmd,
                        onValueChange = { cmd = it },
                        placeholder = { Text("دستور Hex یا AT (مثلاً 010C یا ATMA)...", color = p.tx2, fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                        modifier = Modifier.weight(1f)
                    )
                    DashActionButton(
                        label = "ارسال",
                        accent = true,
                        height = 44.dp,
                        onClick = {
                            vm.sendObdTerminalCmd(cmd)
                            cmd = ""
                        }
                    )
                }
            }
        }
    }
}
