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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.font.FontFamily
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill

@Composable
fun ClimateApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val c = state.climate
    val fanLabels = listOf("Off", "Auto", "1", "2", "3", "4", "5", "Max")
    val airLabels = listOf("Face", "Bi-Level", "Feet", "Defrost")

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ZoneCard(
                title = tr("DRIVER ZONE", "سمت راننده"),
                tempC = c.leftTempC,
                seatHeat = c.leftSeatHeat,
                onDec = { vm.adjustClimateLeft(-1) },
                onInc = { vm.adjustClimateLeft(+1) },
                onSeatCycle = { vm.cycleLeftSeatHeat() },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            // Center Fan & Airflow
            DashCard(modifier = Modifier.weight(1.1f).fillMaxHeight(), radius = 24.dp) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(tr("AIRFLOW & FAN", "فن و جهت باد"), color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        airLabels.forEachIndexed { idx, lbl ->
                            val sel = c.airModeIndex == idx
                            DashPill(
                                text = lbl,
                                backgroundColor = if (sel) p.acc else p.track,
                                foregroundColor = if (sel) p.onAcc else p.tx,
                                onClick = { vm.setAirMode(idx) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(p.track).clickable { vm.setFanSpeed(c.fanLevel - 1) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Remove, null, tint = p.tx) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(fanLabels[c.fanLevel], style = tabularNumberStyle(28f, FontWeight.ExtraBold, p.tx))
                            Text("FAN", color = p.tx2, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(p.track).clickable { vm.setFanSpeed(c.fanLevel + 1) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Add, null, tint = p.tx) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashPill("A/C", if (c.acOn) p.cool else p.track, if (c.acOn) Color.Black else p.tx, onClick = { vm.toggleAc() })
                        DashPill("SYNC", if (c.syncZones) p.acc else p.track, if (c.syncZones) p.onAcc else p.tx, onClick = { vm.toggleClimateSync() })
                        DashPill("RECIRC", if (c.recircOn) p.acc else p.track, if (c.recircOn) p.onAcc else p.tx, onClick = { vm.toggleRecirc() })
                        DashPill("FRONT", if (c.frontDefrost) p.heat else p.track, if (c.frontDefrost) p.onAlert else p.tx, onClick = { vm.toggleFrontDefrost() })
                        DashPill("REAR", if (c.rearDefrost) p.heat else p.track, if (c.rearDefrost) p.onAlert else p.tx, onClick = { vm.toggleRearDefrost() })
                    }
                }
            }

            ZoneCard(
                title = tr("PASSENGER ZONE", "سمت سرنشین"),
                tempC = c.rightTempC,
                seatHeat = c.rightSeatHeat,
                onDec = { vm.adjustClimateRight(-1) },
                onInc = { vm.adjustClimateRight(+1) },
                onSeatCycle = { vm.cycleRightSeatHeat() },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ZoneCard(
    title: String,
    tempC: Int,
    seatHeat: Int,
    onDec: () -> Unit,
    onInc: () -> Unit,
    onSeatCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val col = if (tempC >= 24) p.heat else if (tempC <= 19) p.cool else p.tx
    DashCard(modifier = modifier, radius = 24.dp) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = p.tx2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(p.track).clickable { onDec() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, null, tint = p.tx)
                }
                Text("$tempC°", style = tabularNumberStyle(46f, FontWeight.ExtraBold, col))
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(p.track).clickable { onInc() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, tint = p.tx)
                }
            }
            DashActionButton(
                label = if (seatHeat == 0) tr("Seat Heat: Off", "گرمکن صندلی: خاموش") else "Seat Heat · ${"●".repeat(seatHeat)}",
                accent = seatHeat > 0,
                danger = seatHeat == 3,
                height = 42.dp,
                onClick = onSeatCycle
            )
        }
    }
}

@Composable
fun PhoneApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    var dialNumber by remember { mutableStateOf("") }
    var searchContact by remember { mutableStateOf("") }
    val filteredContacts = remember(state.contacts, searchContact) {
        val q = searchContact.trim().lowercase()
        if (q.isBlank()) state.contacts
        else state.contacts.filter { it.name.lowercase().contains(q) || it.number.contains(q) }
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Real Device Contacts + Roadside Emergency + Native Head Unit Bluetooth Phone Bridge
        DashCard(modifier = Modifier.weight(1.1f).fillMaxHeight(), radius = 24.dp, topAccentBar = p.acc) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(tr("Phone & Contacts", "تلفن و مخاطبین واقعی"), color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (state.contactsLoadedFromDevice) "${state.contacts.size} مخاطب از گوشی همگام شد ✓"
                            else "شماره‌های امداد + برای مخاطبین گوشی مجوز Contacts بدهید",
                            color = if (state.contactsLoadedFromDevice) p.acc else p.tx2,
                            fontSize = 10.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashActionButton(
                            label = "بروزرسانی",
                            height = 38.dp,
                            onClick = { vm.refreshDeviceContacts() }
                        )
                        DashActionButton(
                            label = tr("MCU BT", "بلوتوث مانیتور"),
                            icon = Icons.Rounded.Bluetooth,
                            accent = true,
                            height = 38.dp,
                            onClick = { vm.launchNativePhone() }
                        )
                    }
                }

                OutlinedTextField(
                    value = searchContact,
                    onValueChange = { searchContact = it },
                    placeholder = { Text("جستجوی نام یا شماره مخاطب...", color = p.tx2, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    items(filteredContacts) { ct ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.track)
                                .clickable { vm.startPhoneCall(ct.name, ct.number) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ct.name, color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(ct.number, color = p.tx2, fontSize = 12.sp)
                            }
                            Icon(Icons.Rounded.Call, null, tint = p.acc)
                        }
                    }
                }
            }
        }

        // Automotive Large-Button Keypad (dials REAL Android Phone / BT HFP!)
        DashCard(modifier = Modifier.weight(0.9f).fillMaxHeight(), radius = 24.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dialNumber.ifBlank { tr("Enter Number", "شماره‌گیری واقعی") },
                    style = tabularNumberStyle(22f, FontWeight.Bold, if (dialNumber.isBlank()) p.tx2 else p.tx)
                )
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "⌫"))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 78.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(p.track)
                                        .clickable {
                                            dialNumber = if (key == "⌫") dialNumber.dropLast(1) else (dialNumber + key).take(15)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(key, style = tabularNumberStyle(20f, FontWeight.Bold, p.tx))
                                }
                            }
                        }
                    }
                }
                DashActionButton(
                    label = tr("Dial", "برقراری تماس واقعی"),
                    icon = Icons.Rounded.Call,
                    accent = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { if (dialNumber.isNotBlank()) vm.startPhoneCall(dialNumber, dialNumber) }
                )
            }
        }
    }
}

/** Energy, Solar, House Battery & Live Peugeot 206 Iranize OBD-II Pro Telemetry + CAN Sniffer Terminal */
@Composable
fun EnergyObdApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val obd = state.obd
    var showTerminal by remember { mutableStateOf(false) }
    var customCmd by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr("OBD-II Pro (Peugeot 206 Ready) & Energy", "دیاگ پیشرفته OBD-II (پژو ۲۰۶ ایرانیزه) و انرژی"), color = p.tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("${obd.transport} · Chip: ${obd.adapterChipInfo}", color = if (obd.connected) p.acc else p.tx2, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = tr("Car Diag Pro", "دیاگ تخصصی"),
                    icon = Icons.Rounded.Build,
                    accent = true,
                    height = 40.dp,
                    onClick = { vm.openApp(DashAppId.DIAG) }
                )
                DashActionButton(
                    label = if (showTerminal) tr("Live Gauges", "نمای گیج‌ها") else tr("AT / CAN Sniffer", "ترمینال CAN"),
                    icon = Icons.Rounded.Terminal,
                    accent = showTerminal,
                    height = 40.dp,
                    onClick = { showTerminal = !showTerminal }
                )
                if (obd.connected) {
                    DashActionButton(label = tr("Disconnect", "قطع اتصال"), danger = true, height = 40.dp, onClick = { vm.obdEngine.disconnect() })
                }
            }
        }

        // Peugeot 206 Iranize & Generic OBD Profile Selector Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ObdVehicleProfile.entries) { prof ->
                val sel = obd.profile == prof
                DashPill(
                    text = prof.shortName,
                    backgroundColor = if (sel) p.acc else p.track,
                    foregroundColor = if (sel) p.onAcc else p.tx,
                    onClick = { vm.setObdProfile(prof) }
                )
            }
        }

        if (showTerminal) {
            // Live Interactive ELM327 AT / CAN Sniffer Terminal (for reverse-engineering 206 EcoMux Body CAN!)
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 20.dp) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ATI", "ATRV", "ATSP6", "ATH1", "010B", "03", "ATMA").forEach { quick ->
                            DashPill(quick, p.track, p.cool, onClick = { vm.sendObdTerminalCmd(quick) })
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        items(state.obdTerminalLines) { line ->
                            Text(line, color = p.acc, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customCmd,
                            onValueChange = { customCmd = it },
                            placeholder = { Text("AT command or OBD PID (e.g. ATSH7E0, 010C, ATMA)...", color = p.tx2, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.acc, unfocusedBorderColor = p.line),
                            modifier = Modifier.weight(1f)
                        )
                        DashActionButton(
                            label = "Send",
                            accent = true,
                            height = 46.dp,
                            onClick = {
                                vm.sendObdTerminalCmd(customCmd)
                                customCmd = ""
                            }
                        )
                    }
                }
            }
        } else {
            // Primary 4 OBD-II Live Gauges
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ObdGaugeCard("ENGINE RPM", "${obd.rpm}", "Load ${obd.engineLoadPct}%", obd.rpm / 6800f, p.cool, Modifier.weight(1f).fillMaxHeight())
                ObdGaugeCard("COOLANT", "${obd.coolantTempC}°", "IAT ${obd.iatC}°C", (obd.coolantTempC / 120f).coerceIn(0f, 1f), if (obd.coolantTempC > 100) p.heat else p.acc, Modifier.weight(1f).fillMaxHeight())
                ObdGaugeCard("BATTERY", "%.1fV".format(obd.batteryVolts), "O2 ${"%.2f".format(obd.o2Volts)}V", ((obd.batteryVolts - 10f) / 5f).coerceIn(0f, 1f), if (obd.batteryVolts < 11.8f) p.heat else p.acc, Modifier.weight(1f).fillMaxHeight())
                ObdGaugeCard("FUEL (${obd.profile.displacementLiters}L)", "%.1f".format(obd.instantFuelLPer100), "L/100 · ${"%.1f".format(obd.instantFuelLh)} L/h", (obd.instantFuelLPer100 / 18f).coerceIn(0f, 1f), p.warn, Modifier.weight(1f).fillMaxHeight())
            }

            // Extended 206 ECU Sensor Strip (MAP, Timing, STFT/LTFT, TPS, Solar/House)
            DashCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("MAP (010B)", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${obd.mapKpa} kPa", style = tabularNumberStyle(18f, FontWeight.ExtraBold, p.cool))
                    }
                    Column {
                        Text("TPS (0111)", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${obd.throttlePct}%", style = tabularNumberStyle(18f, FontWeight.ExtraBold, p.acc))
                    }
                    Column {
                        Text("TIMING (010E)", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${"%.1f".format(obd.timingAdvanceDeg)}°", style = tabularNumberStyle(18f, FontWeight.ExtraBold, p.tx))
                    }
                    Column {
                        Text("STFT / LTFT", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("%+.1f / %+.1f%%".format(obd.stftPct, obd.ltftPct), style = tabularNumberStyle(15f, FontWeight.Bold, p.warn))
                    }
                    Column {
                        Text("HOUSE / SOLAR", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${obd.houseBatterySoc}% · +${obd.solarWatts}W", style = tabularNumberStyle(15f, FontWeight.Bold, p.acc))
                    }
                }
            }
        }
    }
}

@Composable
private fun ObdGaugeCard(title: String, value: String, unit: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 22.dp) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = p.tx2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Column {
                Text(value, style = tabularNumberStyle(34f, FontWeight.ExtraBold, color))
                Text(unit, color = p.tx2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = color,
                trackColor = p.track,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun WaterTanksApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val obd = state.obd
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Water Tanks & Pump Control", "مخازن آب و پمپ"), color = p.tx, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            DashActionButton(
                label = if (obd.waterPumpOn) tr("Water Pump: ON", "پمپ آب: روشن") else tr("Water Pump: OFF", "پمپ آب: خاموش"),
                icon = Icons.Rounded.WaterDrop,
                accent = obd.waterPumpOn,
                onClick = { vm.toggleWaterPump() }
            )
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TankColumn(tr("FRESH WATER", "آب شیرین"), obd.freshWaterPct, p.cool, Modifier.weight(1f).fillMaxHeight())
            TankColumn(tr("GRAY WATER", "آب خاکستری"), obd.grayWaterPct, p.warn, Modifier.weight(1f).fillMaxHeight())
            TankColumn(tr("BLACK WATER", "مخزن فاضلاب"), obd.blackWaterPct, p.heat, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun TankColumn(label: String, pct: Int, color: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 24.dp) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = p.tx2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .weight(1f)
                    .padding(vertical = 14.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.track),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight((pct / 100f).coerceIn(0.04f, 1f))
                        .background(color.copy(alpha = 0.85f))
                )
            }
            Text("$pct%", style = tabularNumberStyle(30f, FontWeight.ExtraBold, color))
        }
    }
}
