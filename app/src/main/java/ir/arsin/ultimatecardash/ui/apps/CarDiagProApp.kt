package ir.arsin.ultimatecardash.ui.apps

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import ir.arsin.ultimatecardash.core.BtObdTransportType
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.LocalPersianMode
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.roundToInt

/**
 * Full-Featured Car Diag Pro App (`DashAppId.DIAG`):
 * - Dual-Mode BLE (YMOBD B02-V!) & Classic SPP Bluetooth Scanner + 12 Vehicle & Peugeot 206 Profiles
 * - 1-Tap Auto-Probe 206 ECU Protocol Tester
 * - Multi-Mode DTC Scanner (Mode 03 Confirmed, Mode 07 Pending, Mode 0A Permanent, Mode 02 Freeze Frame, Mode 0101 MIL/Readiness) + Mode 04 Clear
 * - ECU Adaptive Reset, 206 Throttle/Idle Relearn Wizard, Custom Calibrations & Safe UDS/KWP Command Deck
 * - Live AT / OBD / CAN Sniffer Console
 */
@Composable
fun CarDiagProApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var activeTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        Triple(0, Icons.Rounded.Bluetooth, tr("BT & Car Model", "بلوتوث و مدل خودرو")),
        Triple(1, Icons.Rounded.ErrorOutline, tr("Faults & Clear", "خطایابی و پاکسازی")),
        Triple(2, Icons.Rounded.Tune, tr("ECU & Calibrate", "تنظیمات و کالیبراسیون")),
        Triple(3, Icons.Rounded.Terminal, tr("AT / CAN Console", "ترمینال دیاگ"))
    )

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Sidebar + Live Connection Summary
        Column(modifier = Modifier.width(232.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DashCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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

            // Live Adapter & ECU Status Card
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 20.dp) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DashPill(
                            text = if (state.obd.connected) "ECU ONLINE ✓" else "OFFLINE",
                            backgroundColor = if (state.obd.connected) p.acc else p.track,
                            foregroundColor = if (state.obd.connected) p.onAcc else p.tx2
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(state.obd.profile.shortName, color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Chip: ${state.obd.adapterChipInfo}", color = p.tx2, fontSize = 11.sp)
                        Text("Proto: ${state.diag.activeProtocolDesc}", color = p.cool, fontSize = 10.sp)
                        Text("VIN: ${state.diag.vin}", color = p.tx2, fontSize = 10.sp)
                        Text("PIDs: ${state.diag.supportedPidsCount} · ${"%.1f".format(state.obd.batteryVolts)}V", style = tabularNumberStyle(11f, FontWeight.Bold, p.acc))
                    }

                    if (state.obd.connected) {
                        DashActionButton(
                            label = tr("Disconnect", "قطع اتصال"),
                            danger = true,
                            height = 38.dp,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.obdEngine.disconnect() }
                        )
                    } else {
                        DashActionButton(
                            label = if (state.diag.bleScanning) tr("Scanning...", "در حال جستجو...") else tr("Scan BLE / BT", "جستجوی بلوتوث"),
                            icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                            accent = true,
                            height = 38.dp,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.scanObdBluetoothDevices() }
                        )
                    }
                }
            }
        }

        // Right Main Diagnostic Workspace
        DashCard(modifier = Modifier.weight(1f).fillMaxHeight(), radius = 24.dp) {
            when (activeTab) {
                0 -> BluetoothAndCarSelectorTab(state, vm)
                1 -> FullFaultScannerTab(state, vm)
                2 -> EcuAdjustmentsAndCalibTab(state, vm)
                3 -> DiagTerminalTab(state, vm)
            }
        }
    }
}

@Composable
private fun BluetoothAndCarSelectorTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    var selectedBrand by remember { mutableStateOf("Peugeot 206") }
    val brands = listOf("Peugeot 206", "IKCO", "Saipa", "Universal", "All")
    val filteredProfiles = remember(selectedBrand) {
        if (selectedBrand == "All") ObdVehicleProfile.entries
        else ObdVehicleProfile.entries.filter { it.brand == selectedBrand }
    }

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Section 1: Dual-Mode BLE (YMOBD B02-V) & Classic SPP Scanner
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("1. Connect Bluetooth OBD (YMOBD B02-V / ELM327)", "۱. اتصال به OBD بلوتوثی (YMOBD B02-V و ELM327)"), color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    tr(
                        "YMOBD B02-V uses BLE 5.1 — tap Scan directly here (no OS Bluetooth PIN pairing needed!)",
                        "دانگل YMOBD B02-V از BLE استفاده می‌کند — بدون نیاز به Pair در تنظیمات اندروید، همینجا Scan بزنید!"
                    ),
                    color = p.cool,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = if (state.diag.bleScanning) tr("Scanning...", "در حال اسکن...") else tr("Scan BLE + SPP", "اسکن بلوتوث"),
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    accent = true,
                    height = 38.dp,
                    onClick = { vm.scanObdBluetoothDevices() }
                )
                DashActionButton(
                    label = if (state.diag.probingProtocol) tr("Probing...", "تست پروتکل...") else tr("Auto-Probe 206", "تست خودکار ۲۰۶"),
                    icon = Icons.Rounded.AutoFixHigh,
                    height = 38.dp,
                    onClick = { vm.autoProbe206Ecu() }
                )
            }
        }

        if (state.diag.lastProbeReport.isNotBlank()) {
            Text(state.diag.lastProbeReport, color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        // Discovered BLE & Paired SPP Adapters List
        if (state.diag.discoveredDevices.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.track.copy(alpha = 0.6f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bluetooth, null, tint = p.tx2, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    tr("Tap 'Scan BLE + SPP' with ignition ON to discover your YMOBD B02-V or ELM327 adapter.", "سوییچ خودرو را باز کنید و دکمه «اسکن بلوتوث» را بزنید تا دانگل YMOBD B02-V پیدا شود."),
                    color = p.tx2,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.diag.discoveredDevices) { dev ->
                    DashCard(
                        radius = 16.dp,
                        backgroundColor = if (dev.isRecommendedObd) p.accSoft else p.track,
                        borderColor = if (dev.isRecommendedObd) p.acc else p.line,
                        onClick = { vm.connectObdDevice(dev) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dev.name, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = if (dev.transport == BtObdTransportType.BLE) "BLE" else "SPP",
                                    color = if (dev.transport == BtObdTransportType.BLE) p.cool else p.warn,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "${dev.address}${if (dev.rssi != 0) " · ${dev.rssi} dBm" else ""}",
                                color = p.tx2,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Vehicle & All Peugeot 206 Variants Selector
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = p.acc, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("2. Select Vehicle Model & ECU Variant", "۲. انتخاب مدل خودرو و نوع ۲۰۶ / ECU"), color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                brands.forEach { b ->
                    DashPill(
                        text = b,
                        backgroundColor = if (selectedBrand == b) p.acc else p.track,
                        foregroundColor = if (selectedBrand == b) p.onAcc else p.tx,
                        onClick = { selectedBrand = b }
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
                        .background(if (sel) p.accSoft else p.track.copy(alpha = 0.65f))
                        .clickable { vm.setObdProfile(prof) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (fa) prof.labelFa else prof.shortName, color = if (sel) p.acc else p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${prof.engineSpec} (${prof.displacementLiters}L) · ${prof.ecuHint}", color = p.tx2, fontSize = 11.sp)
                    }
                    DashPill(
                        text = if (sel) tr("SELECTED", "انتخاب‌شده") else prof.initCommands.firstOrNull { it.startsWith("ATSP") } ?: "AUTO",
                        backgroundColor = if (sel) p.acc else p.card,
                        foregroundColor = if (sel) p.onAcc else p.tx2
                    )
                }
            }
        }
    }
}

@Composable
private fun FullFaultScannerTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    val d = state.diag
    val allDtcs = d.confirmedDtcs + d.pendingDtcs + d.permanentDtcs
    var confirmClear by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr("Full ECU Fault Scanner (Modes 01 / 02 / 03 / 07 / 0A)", "اسکن کامل خطاهای موتور و پاکسازی (Mode 03/07/0A)"), color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "MIL Check Engine: ${if (d.readiness.milOn) "ON (Fault Active)" else "OFF"} · Confirmed: ${d.confirmedDtcs.size} · Pending: ${d.pendingDtcs.size} · Permanent: ${d.permanentDtcs.size}",
                    color = if (d.readiness.milOn || allDtcs.isNotEmpty()) p.heat else p.acc,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = tr("Full Scan", "اسکن کامل"),
                    icon = Icons.Rounded.Search,
                    accent = true,
                    height = 40.dp,
                    onClick = { vm.runFullDiagScan() }
                )
                DashActionButton(
                    label = if (confirmClear) tr("Tap Again to Clear!", "تایید پاکسازی؟") else tr("Clear DTCs", "پاک‌کردن خطا"),
                    icon = Icons.Rounded.DeleteSweep,
                    danger = true,
                    height = 40.dp,
                    onClick = {
                        if (confirmClear) {
                            vm.clearAllDiagDtcs()
                            confirmClear = false
                        } else {
                            confirmClear = true
                            vm.showToast("Keep Ignition ON (Engine OFF recommended) — tap again to send Mode 04 Clear")
                        }
                    }
                )
            }
        }

        // I/M Readiness Monitors Row (Mode 01 PID 01)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadinessBadge("MISFIRE", d.readiness.misfireReady, Modifier.weight(1f))
            ReadinessBadge("FUEL SYS", d.readiness.fuelSystemReady, Modifier.weight(1f))
            ReadinessBadge("CATALYST", d.readiness.catalystReady, Modifier.weight(1f))
            ReadinessBadge("O2 SENSOR", d.readiness.o2SensorReady, Modifier.weight(1f))
        }

        // Mode 02 Freeze Frame Snapshot (if present)
        d.freezeFrame?.let { ff ->
            DashCard(backgroundColor = p.track.copy(alpha = 0.7f), radius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("FREEZE FRAME (${ff.dtcTrigger})", color = p.warn, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text("RPM: ${ff.rpm} · Speed: ${ff.speedKmh} km/h · Coolant: ${ff.coolantC}°C · Load: ${ff.loadPct}%", style = tabularNumberStyle(12f, FontWeight.Bold, p.tx))
                }
            }
        }

        if (allDtcs.isEmpty()) {
            DashCard(backgroundColor = p.track.copy(alpha = 0.55f), radius = 18.dp, modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = p.acc, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("No Active Fault Codes Detected — Tap 'Full Scan' to read ECU", "کد خطای فعالی یافت نشد — برای بررسی دکمه «اسکن کامل» را بزنید"), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(allDtcs) { dtc ->
                    val isCrit = dtc.severity == "CRITICAL"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCrit) p.heat.copy(alpha = 0.16f) else p.track)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, null, tint = if (isCrit) p.heat else p.warn, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(dtc.code, color = if (isCrit) p.heat else p.warn, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                DashPill(dtc.category, p.card, p.tx2)
                            }
                            Text(if (fa && dtc.descriptionFa.isNotBlank()) dtc.descriptionFa else dtc.description, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (fa && dtc.descriptionFa.isNotBlank()) {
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
private fun ReadinessBadge(name: String, ok: Boolean, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (ok) p.accSoft else p.warn.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = p.tx, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(if (ok) "OK" else "INC", color = if (ok) p.acc else p.warn, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun EcuAdjustmentsAndCalibTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val d = state.diag
    val obd = state.obd
    val idleMapHealthy = obd.mapKpa in 24..40

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(tr("ECU Service Resets, Relearn & Vehicle Calibration", "تنظیمات دیاگ، ریست آداپتیشن و کالیبراسیون ۲۰۶"), color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)

        // Live Peugeot 206 Idle & Mixture Health Check
        DashCard(backgroundColor = p.track.copy(alpha = 0.7f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Peugeot 206 Live Engine Health Check", "بررسی سلامت موتور ۲۰۶ (درجا)"), color = p.cool, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "MAP Idle Vacuum: ${obd.mapKpa} kPa (${if (idleMapHealthy) "Healthy 28–38 kPa ✓" else "Check intake vacuum leak!"}) · STFT: %+.1f%% · LTFT: %+.1f%% · O2: %.2fV".format(obd.stftPct, obd.ltftPct, obd.o2Volts),
                    color = if (idleMapHealthy) p.acc else p.warn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Safe ECU Service Actions & Peugeot 206 Throttle Relearn Wizard
        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("ECU Fuel Trim Reset & 206 Throttle Relearn", "ریست آداپتیشن سوخت و تعریف دریچه گاز ۲۰۶"), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            tr(
                                "1) Tap Reset (Mode 04) with Ignition ON · 2) Wait 30s without touching pedal · 3) Start & idle 2 min.",
                                "۱) سوییچ باز: دکمه ریست را بزنید · ۲) ۳۰ ثانیه بدون فشردن پدال صبر کنید · ۳) استارت و ۲ دقیقه درجا کار کند."
                            ),
                            color = p.tx2,
                            fontSize = 11.sp
                        )
                    }
                    DashActionButton(
                        label = tr("Reset ECU Trims", "ریست آداپتیشن"),
                        icon = Icons.Rounded.RestartAlt,
                        accent = true,
                        height = 40.dp,
                        onClick = { vm.clearAllDiagDtcs() }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DashPill("0902 · Read VIN", p.card, p.cool, onClick = { vm.sendObdTerminalCmd("0902") })
                    DashPill("0904 · Cal ID", p.card, p.cool, onClick = { vm.sendObdTerminalCmd("0904") })
                    DashPill("0100 · PIDs", p.card, p.acc, onClick = { vm.sendObdTerminalCmd("0100") })
                    DashPill("22F190 · UDS VIN", p.card, p.warn, onClick = { vm.sendObdTerminalCmd("22F190") })
                    DashPill("1A80 · PSA ID", p.card, p.warn, onClick = { vm.sendObdTerminalCmd("1A80") })
                }
            }
        }

        // Customizable Vehicle Calibration Sliders
        DashCard(backgroundColor = p.track.copy(alpha = 0.65f), radius = 16.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Custom Alert & Fuel/Speed Calibrations", "کالیبراسیون هشدار دما، حجم موتور و کیلومتر"), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("Coolant Overheat Warning Threshold", "آستانه هشدار داغ شدن آب موتور"), color = p.tx2, fontSize = 12.sp)
                    Text("${d.coolantAlertC}°C", style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.heat))
                }
                Slider(
                    value = d.coolantAlertC.toFloat(),
                    onValueChange = { vm.setCoolantAlertC(it.roundToInt()) },
                    valueRange = 92f..110f,
                    colors = SliderDefaults.colors(thumbColor = p.heat, activeTrackColor = p.heat, inactiveTrackColor = p.card)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${tr("Engine Displacement (Fuel Calc)", "حجم موتور (مصرف سوخت)")}: ${"%.3f".format(d.customDisplacementL)} L", color = p.tx2, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashPill("TU3 1.360L", p.card, p.acc, onClick = { vm.setCustomDisplacementL(1.360f) })
                        DashPill("TU5 1.587L", p.card, p.acc, onClick = { vm.setCustomDisplacementL(1.587f) })
                        DashPill("EF7 1.645L", p.card, p.cool, onClick = { vm.setCustomDisplacementL(1.645f) })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("Volumetric Efficiency (VE% Fuel Fine-Tune)", "ضریب راندمان حجمی برای دقت مصرف سوخت"), color = p.tx2, fontSize = 12.sp)
                    Text("${d.volumetricEfficiencyPct}%", style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.acc))
                }
                Slider(
                    value = d.volumetricEfficiencyPct.toFloat(),
                    onValueChange = { vm.setVolumetricEfficiencyPct(it.roundToInt()) },
                    valueRange = 65f..98f,
                    colors = SliderDefaults.colors(thumbColor = p.acc, activeTrackColor = p.acc, inactiveTrackColor = p.card)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("OBD Speedometer Correction (Tire Size)", "کالیبراسیون خطای کیلومتر (سایز رینگ/لاستیک)"), color = p.tx2, fontSize = 12.sp)
                    Text("%+d%%".format(d.speedCorrectionPct), style = tabularNumberStyle(14f, FontWeight.ExtraBold, p.cool))
                }
                Slider(
                    value = d.speedCorrectionPct.toFloat(),
                    onValueChange = { vm.setSpeedCorrectionPct(it.roundToInt()) },
                    valueRange = -10f..10f,
                    colors = SliderDefaults.colors(thumbColor = p.cool, activeTrackColor = p.cool, inactiveTrackColor = p.card)
                )
            }
        }
    }
}

@Composable
private fun DiagTerminalTab(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var cmd by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Live ELM327 / UDS / CAN Sniffer Console", "کنسول زنده AT / UDS و شنود CAN"), color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("ATI", "ATRV", "ATDP", "ATSP6", "ATSP5", "0100", "0101", "03", "07", "0902", "ATH1", "ATMA")) { quick ->
                DashPill(quick, p.track, p.cool, onClick = { vm.sendObdTerminalCmd(quick) })
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(state.obdTerminalLines) { line ->
                Text(line, color = p.acc, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                placeholder = { Text("Enter AT / OBD / UDS hex command (e.g. 010C, ATSH7E0, ATMA)...", color = p.tx2, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                modifier = Modifier.weight(1f)
            )
            DashActionButton(
                label = tr("Send", "ارسال"),
                accent = true,
                height = 46.dp,
                onClick = {
                    vm.sendObdTerminalCmd(cmd)
                    cmd = ""
                }
            )
        }
    }
}
