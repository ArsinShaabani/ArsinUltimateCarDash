package ir.arsin.ultimatecardash.ui.apps

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.LocalPersianMode
import ir.arsin.ultimatecardash.core.TireReading
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

/**
 * TPMS 4-Wheel Tire Pressure & Temp Monitor + OBD-II DTC Fault Scanner + Maintenance Countdown.
 */
@Composable
fun TpmsAndHealthApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    val tpms = state.tpms

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left: Visual 4-Wheel TPMS Chassis Panel
        DashCard(modifier = Modifier.weight(1.05f).fillMaxHeight(), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("TPMS Tire Monitor", "فشار و دمای ۴ لاستیک"), color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = tpms.lastBleMessage.replace("BLE TPMS", "\u2066BLE TPMS\u2069"),
                                color = p.tx2,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashPill(if (tpms.useBarUnit) "BAR" else "PSI", p.track, p.acc, onClick = { vm.toggleTpmsUnit() })
                        DashPill(
                            text = if (tpms.bleScanning) tr("Scanning...", "جستجوی BLE...") else tr("Scan Real BLE", "اسکن سنسور BLE"),
                            backgroundColor = p.accSoft,
                            foregroundColor = p.acc,
                            icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                            onClick = { vm.scanBleTpmsSensors() }
                        )
                    }
                }

                // 4 Tire Pods surrounding glowing minimalist top-down car silhouette (Tap +/- to log checked tire pressure!)
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TirePod(tpms.tires[0], tpms.useBarUnit, tpms.lowPsiThreshold, tpms.highTempThresholdC, fa, { vm.adjustManualTirePsi(0, -0.5f) }, { vm.adjustManualTirePsi(0, +0.5f) })
                        TirePod(tpms.tires[2], tpms.useBarUnit, tpms.lowPsiThreshold, tpms.highTempThresholdC, fa, { vm.adjustManualTirePsi(2, -0.5f) }, { vm.adjustManualTirePsi(2, +0.5f) })
                    }

                    // Sculpted automotive top-down chassis silhouette with glowing wheels, glass & lights
                    Canvas(modifier = Modifier.width(136.dp).height(272.dp).padding(horizontal = 4.dp)) {
                        val w = size.width
                        val h = size.height

                        // 4 Wheel Pods protruding cleanly from wheel arches
                        val wheelPositions = listOf(
                            Offset(w * 0.04f, h * 0.17f),
                            Offset(w * 0.84f, h * 0.17f),
                            Offset(w * 0.04f, h * 0.67f),
                            Offset(w * 0.84f, h * 0.67f)
                        )
                        wheelPositions.forEachIndexed { idx, off ->
                            val ok = tpms.tires[idx].psi >= tpms.lowPsiThreshold
                            val wc = if (ok) p.acc else p.heat
                            drawRoundRect(
                                color = wc.copy(alpha = 0.25f),
                                topLeft = Offset(off.x - 3f, off.y - 3f),
                                size = Size(w * 0.12f + 6f, h * 0.16f + 6f),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            drawRoundRect(
                                color = wc,
                                topLeft = off,
                                size = Size(w * 0.12f, h * 0.16f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                        }

                        // Sculpted aerodynamic body contour
                        val bodyPath = Path().apply {
                            moveTo(w * 0.30f, h * 0.04f)
                            cubicTo(w * 0.44f, h * 0.015f, w * 0.56f, h * 0.015f, w * 0.70f, h * 0.04f)
                            cubicTo(w * 0.82f, h * 0.08f, w * 0.85f, h * 0.16f, w * 0.85f, h * 0.28f)
                            lineTo(w * 0.85f, h * 0.74f)
                            cubicTo(w * 0.85f, h * 0.87f, w * 0.80f, h * 0.94f, w * 0.68f, h * 0.965f)
                            cubicTo(w * 0.56f, h * 0.985f, w * 0.44f, h * 0.985f, w * 0.32f, h * 0.965f)
                            cubicTo(w * 0.20f, h * 0.94f, w * 0.15f, h * 0.87f, w * 0.15f, h * 0.74f)
                            lineTo(w * 0.15f, h * 0.28f)
                            cubicTo(w * 0.15f, h * 0.16f, w * 0.18f, h * 0.08f, w * 0.30f, h * 0.04f)
                            close()
                        }
                        drawPath(
                            path = bodyPath,
                            brush = Brush.verticalGradient(
                                listOf(p.acc.copy(alpha = 0.20f), p.cool.copy(alpha = 0.10f), p.acc.copy(alpha = 0.16f))
                            )
                        )
                        drawPath(bodyPath, color = p.acc, style = Stroke(width = 3f))

                        // Side mirrors
                        drawRoundRect(p.acc.copy(alpha = 0.85f), Offset(w * 0.08f, h * 0.30f), Size(w * 0.08f, h * 0.045f), CornerRadius(6f, 6f))
                        drawRoundRect(p.acc.copy(alpha = 0.85f), Offset(w * 0.84f, h * 0.30f), Size(w * 0.08f, h * 0.045f), CornerRadius(6f, 6f))

                        // Swept front windshield
                        val frontGlass = Path().apply {
                            moveTo(w * 0.24f, h * 0.27f)
                            quadraticTo(w * 0.50f, h * 0.21f, w * 0.76f, h * 0.27f)
                            lineTo(w * 0.71f, h * 0.41f)
                            quadraticTo(w * 0.50f, h * 0.38f, w * 0.29f, h * 0.41f)
                            close()
                        }
                        drawPath(frontGlass, color = p.cool.copy(alpha = 0.42f))
                        drawPath(frontGlass, color = p.cool.copy(alpha = 0.85f), style = Stroke(width = 1.6f))

                        // Panoramic roof & rear hatch glass
                        drawRoundRect(
                            color = p.bg.copy(alpha = 0.45f),
                            topLeft = Offset(w * 0.29f, h * 0.44f),
                            size = Size(w * 0.42f, h * 0.22f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        val rearGlass = Path().apply {
                            moveTo(w * 0.29f, h * 0.69f)
                            lineTo(w * 0.71f, h * 0.69f)
                            lineTo(w * 0.75f, h * 0.82f)
                            quadraticTo(w * 0.50f, h * 0.86f, w * 0.25f, h * 0.82f)
                            close()
                        }
                        drawPath(rearGlass, color = p.cool.copy(alpha = 0.30f))

                        // LED Headlight & Taillight signatures
                        drawLine(Color(0xFFCCFBF1), Offset(w * 0.22f, h * 0.08f), Offset(w * 0.36f, h * 0.055f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFCCFBF1), Offset(w * 0.78f, h * 0.08f), Offset(w * 0.64f, h * 0.055f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                        drawLine(p.heat.copy(alpha = 0.9f), Offset(w * 0.25f, h * 0.94f), Offset(w * 0.75f, h * 0.94f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                    }

                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TirePod(tpms.tires[1], tpms.useBarUnit, tpms.lowPsiThreshold, tpms.highTempThresholdC, fa, { vm.adjustManualTirePsi(1, -0.5f) }, { vm.adjustManualTirePsi(1, +0.5f) })
                        TirePod(tpms.tires[3], tpms.useBarUnit, tpms.lowPsiThreshold, tpms.highTempThresholdC, fa, { vm.adjustManualTirePsi(3, -0.5f) }, { vm.adjustManualTirePsi(3, +0.5f) })
                    }
                }
            }
        }

        // Right: OBD-II Diagnostic Trouble Codes (DTC) + Maintenance Service Tracker
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(0.9f), radius = 22.dp) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("OBD-II ECU Fault Codes (DTC)", "خطاهای دیاگ موتور (DTC)"), color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DashPill(tr("Scan", "اسکن"), p.acc, p.onAcc, icon = Icons.Rounded.Search, onClick = { vm.scanDtcFaultCodes() })
                            if (tpms.dtcCodes.isNotEmpty()) {
                                DashPill(tr("Clear", "پاکسازی"), p.heat, p.onAlert, icon = Icons.Rounded.DeleteSweep, onClick = { vm.clearDtcFaultCodes() })
                            }
                        }
                    }

                    if (tpms.dtcCodes.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = p.acc, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("ECU Healthy · 0 Active Fault Codes", "موتور سالم · بدون خطای ثبت‌شده"), color = p.acc, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(tpms.dtcCodes) { code ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.track).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Warning, null, tint = p.warn, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(code.code, color = p.warn, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(code.description, color = p.tx2, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom & Periodic Service Maintenance Tracker (Add / Reset / Delete + Due Date or KM!)
            var showAddForm by remember { mutableStateOf(false) }
            var newTitle by remember { mutableStateOf("") }
            var newKm by remember { mutableStateOf("10000") }
            var newDueDate by remember { mutableStateOf("") }

            DashCard(modifier = Modifier.fillMaxWidth().weight(1.15f), radius = 22.dp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Build, null, tint = p.cool, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Service & Maintenance Tracker", "یادآور سرویس و بیمه‌ها (${tpms.maintenance.size})"), color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            DashPill(
                                text = if (showAddForm) "بستن" else "افزودن یادآور",
                                backgroundColor = if (showAddForm) p.track else p.accSoft,
                                foregroundColor = if (showAddForm) p.tx2 else p.acc,
                                icon = if (showAddForm) Icons.Rounded.Close else Icons.Rounded.Add,
                                onClick = { showAddForm = !showAddForm }
                            )
                        }

                        if (showAddForm) {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.track.copy(alpha = 0.85f)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val presets = listOf(
                                        Triple("بیمه شخص ثالث", "0", "1405/06/01"),
                                        Triple("معاینه فنی", "0", "1405/08/15"),
                                        Triple("تسمه تایم", "50000", ""),
                                        Triple("شمع و وایر", "30000", ""),
                                        Triple("روغن گیربکس", "45000", "")
                                    )
                                    items(presets) { (t, km, dt) ->
                                        DashPill(t, p.card, p.cool, onClick = { newTitle = t; newKm = km; newDueDate = dt })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newTitle,
                                        onValueChange = { newTitle = it },
                                        placeholder = { Text("عنوان (مثلاً تسمه تایم)", color = p.tx2, fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = newKm,
                                        onValueChange = { newKm = it.filter { ch -> ch.isDigit() }.take(6) },
                                        placeholder = { Text("کیلومتر", color = p.tx2, fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.cool, unfocusedBorderColor = p.line),
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    OutlinedTextField(
                                        value = newDueDate,
                                        onValueChange = { newDueDate = it.take(16) },
                                        placeholder = { Text("تاریخ (اختیاری)", color = p.tx2, fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.warn, unfocusedBorderColor = p.line),
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    DashActionButton(
                                        label = "ثبت",
                                        accent = true,
                                        height = 46.dp,
                                        onClick = {
                                            if (newTitle.isNotBlank()) {
                                                vm.addCustomMaintenanceItem(newTitle, newKm.toIntOrNull() ?: 0, newDueDate)
                                                newTitle = ""
                                                newKm = "10000"
                                                newDueDate = ""
                                                showAddForm = false
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tpms.maintenance, key = { it.id }) { item ->
                                val hasKm = item.intervalKm > 0
                                val frac = if (hasKm) (item.remainingKm.toFloat() / item.intervalKm.toFloat()).coerceIn(0f, 1f) else 0.75f
                                val col = if (!hasKm) p.cool else if (frac < 0.2f) p.heat else if (frac < 0.4f) p.warn else p.acc
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.track.copy(alpha = 0.7f))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (fa || item.isCustom) item.titleFa else item.titleEn, color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            val sub = buildString {
                                                if (hasKm) append("\u2066${item.remainingKm} / ${item.intervalKm} km\u2069")
                                                if (item.dueDateLabel.isNotBlank()) {
                                                    if (isNotEmpty()) append(" · ")
                                                    append("سررسید: \u2066${item.dueDateLabel}\u2069")
                                                }
                                            }
                                            if (sub.isNotBlank()) {
                                                Text(sub, color = col, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (hasKm) {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    contentDescription = "Reset",
                                                    tint = p.acc,
                                                    modifier = Modifier.size(20.dp).clickable { vm.resetMaintenanceItem(item.id) }
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete",
                                                tint = p.heat.copy(alpha = 0.85f),
                                                modifier = Modifier.size(20.dp).clickable { vm.deleteMaintenanceItem(item.id) }
                                            )
                                        }
                                    }
                                    if (hasKm) {
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            color = col,
                                            trackColor = p.card,
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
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
private fun TirePod(
    tire: TireReading,
    useBar: Boolean,
    lowPsi: Float,
    highTemp: Int,
    fa: Boolean,
    onDecPsi: () -> Unit,
    onIncPsi: () -> Unit
) {
    val p = LocalDashPalette.current
    val ok = tire.psi >= lowPsi && tire.tempC < highTemp
    val col = if (ok) p.acc else p.heat
    val valueStr = if (useBar) "${"%.2f".format(tire.psi * 0.0689476f)} bar" else "${"%.1f".format(tire.psi)} PSI"
    DashCard(
        backgroundColor = p.track.copy(alpha = 0.75f),
        borderColor = if (ok) p.line else p.heat,
        radius = 16.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (fa) tire.labelFa else tire.labelEn, color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (tire.sensorBound) "LIVE BLE" else "MANUAL", color = if (tire.sensorBound) p.acc else p.tx2, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Text(valueStr, style = tabularNumberStyle(19f, FontWeight.ExtraBold, col))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${tire.tempC}°C", color = p.tx2, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("−", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(p.card).clickable { onDecPsi() }.padding(horizontal = 7.dp, vertical = 1.dp))
                    Text("+", color = p.acc, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(p.card).clickable { onIncPsi() }.padding(horizontal = 7.dp, vertical = 1.dp))
                }
            }
        }
    }
}

/**
 * GPS Trip Computer & Fuel Economy Screen (Trip A, Trip B, Range, L/100km, Speed Sparkline).
 */
@Composable
fun TripComputerApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val trip = state.trip

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.LocalGasStation, null, tint = p.acc, modifier = Modifier.size(26.dp))
                Column {
                    Text(tr("Trip Computer & Fuel Economy", "کامپیوتر سفر و مصرف سوخت"), color = p.tx, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(tr("Live GPS Odometer, Efficiency & Speed Profile", "کیلومترشمار زنده GPS، راندمان و نمودار سرعت"), color = p.tx2, fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashActionButton(label = tr("Reset Trip A", "صفر کردن سفر A"), icon = Icons.Rounded.Refresh, accent = true, height = 40.dp, onClick = { vm.resetTripA() })
                DashActionButton(label = tr("Reset Trip B", "صفر کردن سفر B"), height = 40.dp, onClick = { vm.resetTripB() })
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TripMetricCard("TRIP A", "${"%.1f".format(trip.tripAKm)} km", "${trip.drivingMinutes} min drive", p.acc, Modifier.weight(1f))
            TripMetricCard("TRIP B", "${"%.1f".format(trip.tripBKm)} km", "Cumulative", p.cool, Modifier.weight(1f))
            TripMetricCard("FUEL AVG", "${"%.1f".format(trip.avgFuelLPer100)} L", "per 100 km · ${trip.estRangeKm} km range", p.warn, Modifier.weight(1f))
            TripMetricCard("AVG / MAX", "${trip.avgSpeedKmh.toInt()} km/h", "Peak ${trip.maxSpeedKmh.toInt()} km/h · +${trip.elevationGainM}m", p.tx, Modifier.weight(1f))
        }

        DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 24.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("RECENT DRIVE SPEED PROFILE", "نمودار سرعت سفر اخیر"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Live GPS ${"%.0f".format(state.gps.speedKmh)} km/h", style = tabularNumberStyle(13f, FontWeight.Bold, p.acc))
                }
                Spacer(Modifier.height(10.dp))
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (i in 0..3) {
                        val y = size.height * (i / 3f)
                        drawLine(p.line.copy(alpha = 0.4f), Offset(0f, y), Offset(size.width, y), 1f)
                    }
                    val pts = trip.speedSparkline
                    if (pts.size >= 2) {
                        val maxV = (pts.maxOrNull() ?: 120f).coerceAtLeast(100f)
                        val path = Path()
                        pts.forEachIndexed { idx, v ->
                            val x = size.width * (idx / (pts.size - 1).toFloat())
                            val y = size.height - (v / maxV) * (size.height - 10f)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = p.cool, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

@Composable
private fun TripMetricCard(title: String, value: String, sub: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, style = tabularNumberStyle(26f, FontWeight.ExtraBold, color))
            Text(sub, color = p.tx2, fontSize = 11.sp)
        }
    }
}
