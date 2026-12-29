package ir.arsin.ultimatecardash.ui.chrome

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
        modifier = modifier.width(290.dp),
        radius = 22.dp,
        backgroundColor = p.card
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

@Composable
fun AssistantBannerOverlay(
    state: DashUiState,
    onQuickVoiceCommand: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    DashCard(
        modifier = modifier.fillMaxWidth(0.75f),
        radius = 24.dp,
        backgroundColor = p.card,
        borderColor = p.cool
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = p.cool, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.assistantListening) tr("Listening · \"Hey Peregrine\"", "در حال شنیدن · دستور بدهید")
                        else tr("Peregrine Voice Assistant", "دستیار صوتی پرگرین"),
                        color = p.cool,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = p.tx2,
                    modifier = Modifier.size(22.dp).clickable { onDismiss() }
                )
            }
            if (state.assistantTranscript.isNotBlank()) {
                Text(text = "\"${state.assistantTranscript}\"", color = p.tx, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            if (state.assistantReply.isNotBlank()) {
                Text(text = state.assistantReply, color = p.acc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashPill("Play music", p.track, p.tx, onClick = { onQuickVoiceCommand("Play music") })
                DashPill("Radio 94.7", p.track, p.tx, onClick = { onQuickVoiceCommand("FM 94.7") })
                DashPill("Temp 21", p.track, p.tx, onClick = { onQuickVoiceCommand("Set temperature 21") })
                DashPill("Lights On", p.track, p.tx, onClick = { onQuickVoiceCommand("Turn on lights") })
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
                        "Always keep your eyes on the road and obey local traffic laws. Use steering wheel controls or voice commands while driving.",
                        "همواره توجه خود را به جاده معطوف کنید و از دکمه‌های فرمان یا دستورات صوتی حین حرکت استفاده نمایید."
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
