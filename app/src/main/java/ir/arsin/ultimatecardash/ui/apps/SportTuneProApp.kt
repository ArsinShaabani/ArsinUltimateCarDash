package ir.arsin.ultimatecardash.ui.apps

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.SportDriveMode
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * اپلیکیشن تخصصی اسپرت، داینو و تیونینگ خودرو (`Sport & Tune Telemetry Pro` — DashAppId.SPORT):
 * - نوار LED شیفت‌لایت زنده مسابقه‌ای (Shift-Light Bar) در بالای صفحه
 * - ۴ حالت رانندگی و تیونینگ: ECO · STREET · SPORT · SPORT+ TUNED (مخصوص خودروهای ریمپ و تیون‌شده)
 * - داینوی مجازی مهندسی (WHP / BHP / Torque Nm + اصلاح چگالی هوای SAE J1349) با نمودار دوخطی زنده
 * - آزمایشگاه تیونینگ در سطح جهانی: نقشه حرارتی 2D به سبک WinOLS (`RPM × MAP`), AFR/Lambda، هشدار ناک (Knock Retard) و ضبط CSV DataLog!
 * - شتاب‌سنج کامل (0-60، 0-100، 60-100، 100-200، 1/4 مایل، تست ترمز 100-0 و رادار 2-Axis G-Force)
 */
@Composable
fun SportTuneProApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val sp = state.sport
    val modeAccent = Color(sp.driveMode.accentHex)
    var activeTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        Triple(0, Icons.Rounded.Speed, "کاکپیت پیست"),
        Triple(1, Icons.Rounded.AutoGraph, "داینوی مجازی"),
        Triple(2, Icons.Rounded.GridOn, "نقشه تیونینگ (AFR/ناک)"),
        Triple(3, Icons.Rounded.Tune, "تنظیمات تیون")
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
        // 1. نوار LED شیفت‌لایت مسابقه‌ای (۱۶ چراغ RGB حساس به RPM و Shift-Light)
        ShiftLightLedBar(
            rpm = state.obd.rpm,
            shiftRpm = sp.shiftLightRpm,
            redlineRpm = sp.redlineRpm,
            modeAccent = modeAccent
        )

        // 2. ردیف انتخابگر ۴ حالت رانندگی (ECO / STREET / SPORT / SPORT+ TUNED) + تب‌های بخش
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SportDriveMode.entries.forEach { m ->
                    val sel = sp.driveMode == m
                    val col = Color(m.accentHex)
                    DashPill(
                        text = "${m.labelEn} · ${m.labelFa.substringBefore(" ")}",
                        backgroundColor = if (sel) col else p.track,
                        foregroundColor = if (sel) Color.Black else p.tx,
                        borderColor = if (sel) col else Color.White.copy(alpha = 0.08f),
                        onClick = { vm.setSportDriveMode(m) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEach { (idx, icon, label) ->
                    val sel = activeTab == idx
                    DashPill(
                        text = label,
                        icon = icon,
                        backgroundColor = if (sel) modeAccent.copy(alpha = 0.25f) else p.card,
                        foregroundColor = if (sel) modeAccent else p.tx2,
                        borderColor = if (sel) modeAccent else Color.White.copy(alpha = 0.08f),
                        onClick = { activeTab = idx }
                    )
                }
            }
        }

        // 3. محتوای اصلی تب فعال
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                0 -> SportRaceCockpitTab(state, vm, modeAccent)
                1 -> VirtualDynoTab(state, vm, modeAccent)
                2 -> TuningLabHeatmapTab(state, vm, modeAccent)
                3 -> SportTuneSetupTab(state, vm, modeAccent)
            }
        }
        }
    }
}

@Composable
private fun ShiftLightLedBar(rpm: Int, shiftRpm: Int, redlineRpm: Int, modeAccent: Color) {
    val totalLeds = 16
    val frac = ((rpm - 1200f) / (redlineRpm - 1200f).coerceAtLeast(1000f)).coerceIn(0f, 1f)
    val litCount = (frac * totalLeds).roundToInt()
    val shiftNow = rpm >= shiftRpm

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D12))
            .border(1.dp, if (shiftNow) Color(0xFFFF3B5C) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalLeds) {
            val active = i < litCount
            val col = when {
                !active -> Color(0xFF1D222B)
                shiftNow -> Color(0xFFFF3B5C)
                i < 6 -> Color(0xFF7BC96A)
                i < 11 -> Color(0xFF48E6FE)
                i < 14 -> Color(0xFFFFC107)
                else -> Color(0xFFFF3B5C)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(col)
            )
        }
    }
}

/** تب ۱: کاکپیت پیست و شتاب (تاکومتر مسابقه‌ای، WHP/Nm زنده، G-Force 2D و تایمرهای شتاب و ترمز) */
@Composable
private fun SportRaceCockpitTab(state: DashUiState, vm: DashViewModel, modeAccent: Color) {
    val p = LocalDashPalette.current
    val sp = state.sport
    val obd = state.obd
    val trk = state.track
    val spd = if (obd.connected) obd.speedKmh else state.gps.speedKmh.roundToInt()

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // چپ: تاکومتر نئونی مسابقه‌ای + دنده + توان لحظه‌ای
        DashCard(modifier = Modifier.weight(1.05f).fillMaxHeight(), radius = 24.dp, topAccentBar = modeAccent) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sp.driveMode.subtitleFa, color = p.tx2, fontSize = 10.sp, maxLines = 1)
                    DashPill(
                        text = if (sp.driveMode == SportDriveMode.ECO) "ECO SCORE ${sp.ecoScore}" else "SHIFT ${sp.shiftLightRpm}",
                        backgroundColor = modeAccent.copy(alpha = 0.2f),
                        foregroundColor = modeAccent
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(218.dp)) {
                        val inset = 16f
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val rpmFrac = (obd.rpm / sp.redlineRpm.toFloat()).coerceIn(0.05f, 1f)
                        // Track
                        drawArc(Color(0xFF1E242E), 135f, 270f, false, Offset(inset, inset), arcSize, style = Stroke(18f, cap = StrokeCap.Round))
                        // Redline danger zone
                        drawArc(Color(0xFFFF3B5C).copy(alpha = 0.35f), 135f + 270f * 0.84f, 270f * 0.16f, false, Offset(inset, inset), arcSize, style = Stroke(18f, cap = StrokeCap.Round))
                        // Neon Bloom
                        drawArc(modeAccent.copy(alpha = 0.22f), 135f, 270f * rpmFrac, false, Offset(inset, inset), arcSize, style = Stroke(30f, cap = StrokeCap.Round))
                        // Active sweep
                        drawArc(
                            brush = Brush.sweepGradient(listOf(p.cool, modeAccent, Color(0xFFFF3B5C))),
                            startAngle = 135f,
                            sweepAngle = 270f * rpmFrac,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(16f, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$spd", style = tabularNumberStyle(58f, FontWeight.ExtraBold, p.tx))
                        Text("km/h · GEAR ${obd.gear}", color = modeAccent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${obd.rpm} RPM", style = tabularNumberStyle(15f, FontWeight.Bold, p.cool))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SportMiniStat("WHP زنده", "%.1f".format(sp.liveWhp), modeAccent)
                    SportMiniStat("گشتاور", "${sp.liveTorqueNm.roundToInt()} Nm", p.cool)
                    SportMiniStat("AFR", "%.2f".format(sp.estimatedAfr), p.acc)
                    SportMiniStat("آوانس", "%.1f°".format(obd.timingAdvanceDeg), p.warn)
                }
            }
        }

        // وسط: رادار 2-Axis G-Force + دکمه‌های تست شتاب و ضبط CSV
        Column(modifier = Modifier.weight(0.85f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 22.dp, topAccentBar = p.cool) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("رادار شتاب جانبی و طولی (G-METER)", color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Max ${"%.2f".format(maxOf(sp.peakAccelG, sp.peakLateralG))}G", style = tabularNumberStyle(11f, FontWeight.ExtraBold, p.cool))
                    }

                    Canvas(modifier = Modifier.size(154.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 6f
                        drawCircle(Color(0xFF0A0D12), r, c)
                        drawCircle(p.line, r, c, style = Stroke(1.5f))
                        drawCircle(p.line.copy(alpha = 0.55f), r * 0.66f, c, style = Stroke(1f))
                        drawCircle(p.line.copy(alpha = 0.4f), r * 0.33f, c, style = Stroke(1f))
                        drawLine(p.line.copy(alpha = 0.4f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
                        drawLine(p.line.copy(alpha = 0.4f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)

                        val gx = c.x + (sp.lateralG / 1.2f).coerceIn(-0.9f, 0.9f) * r
                        val gy = c.y - (sp.longitudinalG / 1.2f).coerceIn(-0.9f, 0.9f) * r
                        drawCircle(modeAccent.copy(alpha = 0.28f), 22f, Offset(gx, gy))
                        drawCircle(modeAccent, 9f, Offset(gx, gy))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("شتاب: ${"%.2f".format(sp.peakAccelG)}G", style = tabularNumberStyle(11f, FontWeight.Bold, p.acc))
                        Text("ترمز: ${"%.2f".format(sp.peakBrakeG)}G", style = tabularNumberStyle(11f, FontWeight.Bold, p.heat))
                        Text("پیچ: ${"%.2f".format(sp.peakLateralG)}G", style = tabularNumberStyle(11f, FontWeight.Bold, p.cool))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashActionButton(
                    label = if (trk.armed) "آماده لانچ..." else "تست شتاب 0-100",
                    icon = Icons.Rounded.Flag,
                    accent = true,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.armDragTimer() }
                )
                DashActionButton(
                    label = if (sp.csvLoggingActive) "توقف CSV (${sp.csvSamplesLogged})" else "ضبط CSV تیون",
                    icon = Icons.Rounded.FiberManualRecord,
                    danger = sp.csvLoggingActive,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.toggleSportCsvLogging() }
                )
            }
        }

        // راست: کارت‌های رکورد شتاب، ترمز و ریسک ناک
        Column(modifier = Modifier.weight(0.88f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportMetricCard("0–100 km/h", trk.zeroToHundredSec?.let { "%.2fs".format(it) } ?: "--", modeAccent, Modifier.weight(1f))
                SportMetricCard("60–100 رولینگ", sp.sixtyToHundredSec?.let { "%.2fs".format(it) } ?: "--", p.cool, Modifier.weight(1f))
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportMetricCard("100–200 km/h", sp.hundredToTwoHundredSec?.let { "%.2fs".format(it) } ?: "--", p.warn, Modifier.weight(1f))
                SportMetricCard("ترمز 100–0", sp.brake100To0Meters?.let { "%.1f m".format(it) } ?: "--", p.heat, Modifier.weight(1f))
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportMetricCard("حداکثر قدرت (BHP)", "${"%.1f".format(sp.peakBhp)} HP", p.acc, Modifier.weight(1f))
                SportMetricCard(
                    "ریسک ناک (Knock)",
                    "${sp.knockRetardRiskPct}%",
                    if (sp.knockRetardRiskPct > 35) p.heat else p.acc,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

/** تب ۲: داینوی مجازی (نمودار دوخطی WHP و گشتاور بر حسب RPM + اصلاح SAE J1349) */
@Composable
private fun VirtualDynoTab(state: DashUiState, vm: DashViewModel, modeAccent: Color) {
    val p = LocalDashPalette.current
    val sp = state.sport

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // نمودار اصلی داینو
        DashCard(modifier = Modifier.weight(1.45f).fillMaxHeight(), radius = 24.dp, topAccentBar = modeAccent) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("داینامومتر مجازی (نمودار WHP و گشتاور Nm بر حسب RPM)", color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("اصلاح چگالی هوای SAE J1349: ${"%.3f".format(sp.saeCorrectionFactor)} · وزن: ${sp.vehicleMassKg} kg · Cd: ${sp.dragCoeffCd}", color = p.tx2, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashPill("● WHP قدرت", modeAccent.copy(alpha = 0.22f), modeAccent)
                        DashPill("● Nm گشتاور", p.cool.copy(alpha = 0.22f), p.cool)
                    }
                }

                // Canvas نمودار دوخطی داینو با پرشدگی گرادیانت نئون و نقاط اوج
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp)) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..4) {
                        val y = h * (i / 4f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), 1f)
                    }
                    for (i in 0..5) {
                        val x = w * (i / 5f)
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), 1f)
                    }

                    val pts = if (sp.dynoCurve.size >= 2) sp.dynoCurve else return@Canvas
                    val minRpm = 1200f
                    val maxRpm = sp.redlineRpm.toFloat().coerceAtLeast(6500f)
                    val maxVal = maxOf(
                        pts.maxOfOrNull { it.whp } ?: 120f,
                        pts.maxOfOrNull { it.torqueNm } ?: 160f,
                        150f
                    ) * 1.15f

                    val hpPath = Path()
                    val tqPath = Path()
                    val hpFill = Path()
                    val tqFill = Path()
                    val hpCoords = mutableListOf<Offset>()
                    val tqCoords = mutableListOf<Offset>()
                    pts.forEachIndexed { idx, pt ->
                        val x = ((pt.rpm - minRpm) / (maxRpm - minRpm)).coerceIn(0f, 1f) * w
                        val yHp = h - (pt.whp / maxVal).coerceIn(0f, 1f) * (h - 14f)
                        val yTq = h - (pt.torqueNm / maxVal).coerceIn(0f, 1f) * (h - 14f)
                        hpCoords += Offset(x, yHp)
                        tqCoords += Offset(x, yTq)
                        if (idx == 0) {
                            hpPath.moveTo(x, yHp); hpFill.moveTo(x, h); hpFill.lineTo(x, yHp)
                            tqPath.moveTo(x, yTq); tqFill.moveTo(x, h); tqFill.lineTo(x, yTq)
                        } else {
                            hpPath.lineTo(x, yHp); hpFill.lineTo(x, yHp)
                            tqPath.lineTo(x, yTq); tqFill.lineTo(x, yTq)
                        }
                    }
                    hpCoords.lastOrNull()?.let { hpFill.lineTo(it.x, h); hpFill.close() }
                    tqCoords.lastOrNull()?.let { tqFill.lineTo(it.x, h); tqFill.close() }

                    // Translucent gradient fills under Torque & WHP curves
                    drawPath(tqFill, Brush.verticalGradient(listOf(p.cool.copy(alpha = 0.22f), Color.Transparent)))
                    drawPath(hpFill, Brush.verticalGradient(listOf(modeAccent.copy(alpha = 0.28f), Color.Transparent)))

                    // Torque curve (Cyan)
                    drawPath(tqPath, p.cool.copy(alpha = 0.25f), style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(tqPath, p.cool, style = Stroke(4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    tqCoords.forEach { pt -> drawCircle(p.cool, 4.5f, pt) }

                    // WHP Power curve (Mode Accent)
                    drawPath(hpPath, modeAccent.copy(alpha = 0.28f), style = Stroke(14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(hpPath, modeAccent, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    hpCoords.forEach { pt -> drawCircle(modeAccent, 5f, pt) }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("1500", "2500", "3500", "4500", "5500", "${sp.redlineRpm} RPM").forEach { lbl ->
                        Text(lbl, color = p.tx2, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // ستون نتایج پیک داینو
        Column(modifier = Modifier.weight(0.62f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SportMetricCard("حداکثر توان چرخ (Peak WHP)", "${"%.1f".format(sp.peakWhp)} WHP", modeAccent, Modifier.weight(1f).fillMaxWidth())
            SportMetricCard("حداکثر توان موتور (BHP)", "${"%.1f".format(sp.peakBhp)} BHP", p.acc, Modifier.weight(1f).fillMaxWidth())
            SportMetricCard("حداکثر گشتاور (Torque)", "${"%.1f".format(sp.peakTorqueNm)} Nm", p.cool, Modifier.weight(1f).fillMaxWidth())
            SportMetricCard("دور اوج قدرت (Peak RPM)", "${sp.peakHpRpm} RPM", p.warn, Modifier.weight(1f).fillMaxWidth())
            DashActionButton(
                label = "ریست تست داینو جدید",
                icon = Icons.Rounded.Refresh,
                accent = true,
                height = 42.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.resetSportDynoAndTuning() }
            )
        }
    }
}

/** تب ۳: آزمایشگاه تیونینگ در سطح WinOLS — جدول حرارتی زنده 2D (`6 RPM × 5 MAP`) + دیتالاگر CSV */
@Composable
private fun TuningLabHeatmapTab(state: DashUiState, vm: DashViewModel, modeAccent: Color) {
    val p = LocalDashPalette.current
    val sp = state.sport
    val obd = state.obd
    val rpmLabels = listOf("1.5k", "2.5k", "3.5k", "4.5k", "5.5k", "6.5k+")
    val mapLabels = listOf("30 kPa", "50 kPa", "70 kPa", "85 kPa", "100+ WOT")

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // جدول حرارتی ۳۰ سلولی RPM x MAP
        DashCard(modifier = Modifier.weight(1.4f).fillMaxHeight(), radius = 22.dp, topAccentBar = modeAccent) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("نقشه حرارتی تیونینگ ECU (جدول RPM × MAP — تصحیح سوخت و آوانس)", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        DashPill("سالم (±5%)", p.accSoft, p.acc)
                        DashPill("فقیر/غنی", p.heat.copy(alpha = 0.25f), p.heat)
                    }
                }

                // سرستون‌های RPM
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.width(68.dp)) { Text("MAP \\ RPM", color = p.tx2, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    rpmLabels.forEach { lbl ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(lbl, color = p.cool, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // ردیف‌های MAP (از بار کم تا تخته گاز WOT)
                for (mIdx in 0..4) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(68.dp)) {
                            Text(mapLabels[mIdx], color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        for (rIdx in 0..5) {
                            val cell = sp.tuningMap.firstOrNull { it.rpmBandIdx == rIdx && it.mapBandIdx == mIdx }
                            val trim = cell?.avgFuelTrimPct ?: 0f
                            val timing = cell?.avgTimingDeg ?: 14f
                            val samples = cell?.samples ?: 0
                            val cellColor = when {
                                samples == 0 -> Color(0xFF141820)
                                abs(trim) <= 5f -> Color(0xFF163622)
                                abs(trim) <= 10f -> Color(0xFF3E3111)
                                else -> Color(0xFF47161E)
                            }
                            val textCol = when {
                                samples == 0 -> p.tx2
                                abs(trim) <= 5f -> p.acc
                                abs(trim) <= 10f -> p.warn
                                else -> p.heat
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp)),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("%+.1f%%".format(trim), style = tabularNumberStyle(11f, FontWeight.ExtraBold, textCol))
                                Text("${"%.0f".format(timing)}°", color = p.tx2, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }

        // ستون سمت راست: AFR / Lambda / Knock / CSV DataLogger
        Column(modifier = Modifier.weight(0.66f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SportMetricCard("نسبت سوخت (AFR / λ)", "\u2066${"%.2f".format(sp.estimatedAfr)} · λ${"%.2f".format(sp.lambdaValue)}\u2069", p.acc, Modifier.weight(1f).fillMaxWidth())
            SportMetricCard("دمای هوای ورودی (IAT)", "\u2066${obd.iatC} °C\u2069 · ${if (obd.iatC > 52) "هشدار گرما!" else "خنک و نرمال"}", if (obd.iatC > 52) p.heat else p.cool, Modifier.weight(1f).fillMaxWidth())
            SportMetricCard("تصحیح STFT + LTFT", "\u2066%+.1f%%\u2069".format(obd.stftPct + obd.ltftPct), p.warn, Modifier.weight(1f).fillMaxWidth())
            DashCard(radius = 16.dp, topAccentBar = if (sp.csvLoggingActive) p.heat else p.acc) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("دیتالاگر CSV برای تیونر / ریمپ‌کار", color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (sp.csvLoggingActive) "در حال ثبت زنده: ${sp.csvSamplesLogged} سطر"
                        else if (sp.lastCsvPath.isNotBlank()) "آخرین فایل: ${sp.lastCsvPath.substringAfterLast('/')}"
                        else "ثبت ۱۷ کانال ECU و G-Force با فرمت CSV",
                        color = p.tx2,
                        fontSize = 10.sp,
                        maxLines = 2
                    )
                    DashActionButton(
                        label = if (sp.csvLoggingActive) "ذخیره و توقف Log" else "شروع ضبط CSV",
                        icon = Icons.Rounded.FiberManualRecord,
                        accent = !sp.csvLoggingActive,
                        danger = sp.csvLoggingActive,
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.toggleSportCsvLogging() }
                    )
                }
            }
        }
    }
}

/** تب ۴: تنظیمات تیون و مشخصات فیزیکی خودرو برای خودروهای ریمپ و تیون‌شده */
@Composable
private fun SportTuneSetupTab(state: DashUiState, vm: DashViewModel, modeAccent: Color) {
    val p = LocalDashPalette.current
    val sp = state.sport

    DashCard(modifier = Modifier.fillMaxSize(), radius = 22.dp, topAccentBar = modeAccent) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("کالیبراسیون فیزیکی خودرو و تنظیمات حالت تیونشده (SPORT+)", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("پیش‌فرض دقیق برای پژو ۲۰۶ تیپ ۵ (TU5) تنظیم شده است — برای خودروهای ریمپ، هدرز، مکش یا توربو قابل تغییر است.", color = p.tx2, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DashPill("پریست ۲۰۶ استوک", p.track, p.acc, onClick = {
                        vm.setVehicleMassKg(1125); vm.setRedlineRpm(6500); vm.setShiftLightRpm(5900); vm.setOctaneRon(92)
                    })
                    DashPill("پریست ۲۰۶ ریمپ/هدرز", modeAccent.copy(alpha = 0.25f), modeAccent, onClick = {
                        vm.setSportDriveMode(SportDriveMode.SPORT_PLUS_TUNED)
                        vm.setVehicleMassKg(1090); vm.setRedlineRpm(7200); vm.setShiftLightRpm(6700); vm.setOctaneRon(98)
                    })
                }
            }

            TuneSliderRow("وزن کل خودرو با راننده و سوخت (برای دقت داینو WHP)", "${sp.vehicleMassKg} kg", sp.vehicleMassKg.toFloat(), 850f..2400f, p.cool) {
                vm.setVehicleMassKg(it.roundToInt())
            }
            TuneSliderRow("ردلاین موتور (Redline RPM — خودروی ریمپ تا 7800)", "${sp.redlineRpm} RPM", sp.redlineRpm.toFloat(), 5500f..8000f, Color(0xFFFF3B5C)) {
                vm.setRedlineRpm((it / 100f).roundToInt() * 100)
            }
            TuneSliderRow("دور روشن شدن شیفت‌لایت (Shift-Light RPM)", "${sp.shiftLightRpm} RPM", sp.shiftLightRpm.toFloat(), 2400f..7600f, p.warn) {
                vm.setShiftLightRpm((it / 100f).roundToInt() * 100)
            }
            TuneSliderRow("افت انتقال قدرت گیربکس (FWD: 13–15%, RWD: 16%, AWD: 22%)", "${sp.drivetrainLossPct}%", sp.drivetrainLossPct.toFloat(), 10f..26f, p.acc) {
                vm.setDrivetrainLossPct(it.roundToInt())
            }
            TuneSliderRow("اکتان بنزین مصرفی (برای کالیبراسیون حساسیت ناک)", "RON ${sp.octaneRon}", sp.octaneRon.toFloat(), 87f..102f, modeAccent) {
                vm.setOctaneRon(it.roundToInt())
            }
        }
    }
}

@Composable
private fun TuneSliderRow(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, accent: Color, onChange: (Float) -> Unit) {
    val p = LocalDashPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = p.tx, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(valueText, style = tabularNumberStyle(14f, FontWeight.ExtraBold, accent))
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = p.track)
        )
    }
}

@Composable
private fun SportMetricCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(modifier = modifier, radius = 16.dp, topAccentBar = accent) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("\u2066$value\u2069", style = tabularNumberStyle(19f, FontWeight.ExtraBold, accent), maxLines = 1)
        }
    }
}

@Composable
private fun SportMiniStat(label: String, value: String, color: Color) {
    val p = LocalDashPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = p.tx2, fontSize = 9.sp)
        Text(value, style = tabularNumberStyle(13f, FontWeight.ExtraBold, color))
    }
}
