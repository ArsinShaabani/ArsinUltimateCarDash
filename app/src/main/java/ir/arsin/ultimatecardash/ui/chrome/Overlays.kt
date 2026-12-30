package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr

@Composable
fun VolumeHudOverlay(state: DashUiState, modifier: Modifier = Modifier) {
    val p = LocalDashPalette.current
    DashCard(
        modifier = modifier.width(300.dp),
        radius = 22.dp,
        topAccentBar = if (state.muted) p.heat else p.acc
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (state.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = if (state.muted) p.heat else p.acc,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.muted) "${state.activeAudioSource} · MUTED" else "${state.activeAudioSource} Volume",
                    color = p.tx2,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { if (state.muted) 0f else state.volumeLevel / 100f },
                    color = if (state.muted) p.heat else p.acc,
                    trackColor = p.track,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
            Text(
                text = if (state.muted) "0%" else "${state.volumeLevel}%",
                style = tabularNumberStyle(16f, FontWeight.Bold, p.tx)
            )
        }
    }
}

/**
 * Live **"Hey Arsin" (`هی آرسین`)** Voice Assistant Overlay with 9-bar real-time RMS audio waveform
 * and bilingual Persian + English 1-tap voice command test pills!
 */
@Composable
fun AssistantBannerOverlay(
    state: DashUiState,
    onQuickVoiceCommand: (String) -> Unit,
    onTrainWakeWord: () -> Unit,
    onToggleSilentWake: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val rms = state.assistantRmsLevel.coerceIn(0.08f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DashCard(
            modifier = modifier.fillMaxWidth(0.78f),
            radius = 24.dp,
            topAccentBar = p.cool,
            borderColor = p.cool.copy(alpha = 0.75f)
        ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = p.cool, modifier = Modifier.size(24.dp))
                    Text(
                        text = when {
                            state.assistantTrainingInProgress -> "در حال ضبط الگوی صوتی «هی آرسین» (۱.۵ ثانیه صحبت کنید...)"
                            state.assistantListening -> "Arsin · در حال شنیدن فرمان شما..."
                            else -> "دستیار صوتی آرسین (بدون دینگ‌دینگ · Zero-Beep)"
                        },
                        color = p.cool,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (state.assistantListening || state.assistantTrainingInProgress) {
                        Canvas(modifier = Modifier.size(width = 76.dp, height = 22.dp)) {
                            val weights = floatArrayOf(0.35f, 0.65f, 0.90f, 0.55f, 1.0f, 0.60f, 0.85f, 0.50f, 0.32f)
                            val gap = size.width / weights.size
                            weights.forEachIndexed { idx, w ->
                                val h = (size.height * (0.22f + rms * 0.78f * w)).coerceIn(4f, size.height)
                                val x = gap * idx + gap / 2f
                                drawLine(
                                    brush = Brush.verticalGradient(listOf(p.cool, p.acc)),
                                    start = Offset(x, (size.height - h) / 2f),
                                    end = Offset(x, (size.height + h) / 2f),
                                    strokeWidth = 4.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = p.tx2,
                    modifier = Modifier.size(22.dp).clickable { onDismiss() }
                )
            }
            if (state.assistantTranscript.isNotBlank()) {
                Text(text = "\"${state.assistantTranscript}\"", color = p.tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (state.assistantReply.isNotBlank()) {
                Text(text = state.assistantReply, color = p.acc, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            // Zero-Beep Offline Acoustic Wake-Word Training & Toggle Strip
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DashPill(
                    text = if (state.assistantTrainingInProgress) "در حال ضبط..."
                    else if (state.assistantWakeTrained) "بازآموزش صدای «هی آرسین» ✓"
                    else "ضبط صدای «هی آرسین» (۱.۵ ثانیه)",
                    backgroundColor = p.accSoft,
                    foregroundColor = p.acc,
                    icon = Icons.Rounded.Mic,
                    onClick = onTrainWakeWord
                )
                DashPill(
                    text = if (state.assistantWakeWordEnabled && state.assistantWakeTrained) "بیدارباش بی‌صدا: روشن ✓"
                    else "بیدارباش بی‌صدا: خاموش",
                    backgroundColor = if (state.assistantWakeWordEnabled && state.assistantWakeTrained) p.cool.copy(alpha = 0.25f) else p.track,
                    foregroundColor = if (state.assistantWakeWordEnabled && state.assistantWakeTrained) p.cool else p.tx2,
                    onClick = { onToggleSilentWake(!state.assistantWakeWordEnabled) }
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickCmds = listOf(
                    "مسیریابی به میدان آزادی" to "مسیر آزادی",
                    "هی آرسین وضعیت ماشین" to "وضعیت ماشین",
                    "هی آرسین حالت اسپرت" to "حالت اسپرت",
                    "هی آرسین خطایابی کن" to "خطایابی دیاگ",
                    "Hey Arsin open CarPlay" to "اپل کارپلی",
                    "دما ۲۱" to "کولر ۲۱°"
                )
                items(quickCmds) { (cmd, label) ->
                    DashPill(label, p.track, p.tx, onClick = { onQuickVoiceCommand(cmd) })
                }
            }
        }
        }
    }
}

/**
 * Unobtrusive OTA Update Prompt Banner (only shown when GitHub Releases has a newer version,
 * and NEVER installs without explicit user tap!).
 */
@Composable
fun AppUpdateBannerOverlay(
    state: DashUiState,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val upd = state.appUpdate
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DashCard(
            modifier = modifier.fillMaxWidth(0.72f),
            radius = 20.dp,
            topAccentBar = p.acc,
            borderColor = p.acc.copy(alpha = 0.7f)
        ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = p.acc, modifier = Modifier.size(24.dp))
                    Column {
                        Text(
                            text = "آپدیت جدید ArsinUltimateCarDash (${upd.latestVersion}) آماده است!",
                            color = p.tx,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (upd.downloading) upd.statusText
                            else "نصب مستقیم روی نسخه فعلی بدون پاک شدن تنظیمات (${"%.1f".format(upd.apkSizeMb)} MB)",
                            color = p.tx2,
                            fontSize = 11.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!upd.downloading) {
                        DashActionButton(
                            label = "دانلود و نصب",
                            accent = true,
                            height = 36.dp,
                            onClick = onInstallClick
                        )
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = p.tx2,
                        modifier = Modifier.size(20.dp).clickable { onDismiss() }
                    )
                }
            }
            if (upd.downloading) {
                LinearProgressIndicator(
                    progress = { upd.downloadProgressPct / 100f },
                    color = p.acc,
                    trackColor = p.track,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }
        }
    }
}

@Composable
fun SafetyNoticeOverlay(onAccept: () -> Unit) {
    val p = LocalDashPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        DashCard(modifier = Modifier.width(520.dp), radius = 28.dp) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = p.warn, modifier = Modifier.size(44.dp))
                Text(
                    text = tr("Drive Safely · ArsinUltimateCarDash", "رانندگی ایمن · ArsinUltimateCarDash"),
                    color = p.tx,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tr(
                        "Always keep your eyes on the road and obey local traffic laws. Use steering wheel controls or \"Hey Arsin\" voice commands while driving.",
                        "همواره توجه خود را به جاده معطوف کنید و حین رانندگی از دکمه‌های فرمان یا دستیار صوتی «هی آرسین» استفاده نمایید."
                    ),
                    color = p.tx2,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                DashActionButton(
                    label = tr("Accept & Continue", "تایید و شروع"),
                    onClick = onAccept,
                    accent = true,
                    modifier = Modifier.width(240.dp)
                )
            }
        }
    }
}
