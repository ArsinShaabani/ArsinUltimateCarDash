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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import ir.arsin.ultimatecardash.core.tr
import ir.arsin.ultimatecardash.ui.chrome.DashActionButton
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import kotlin.math.abs

/** Hardware-accelerated Local & USB Music Player (Media3 ExoPlayer) */
@Composable
fun MediaMusicApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val cur = state.tracks.getOrNull(state.currentTrackIndex)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Left Now Playing Card
        DashCard(modifier = Modifier.weight(0.95f).fillMaxHeight(), radius = 24.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashPill(
                        text = if (cur?.isUsb == true) "USB AUDIO" else "LOCAL LIBRARY",
                        backgroundColor = p.accSoft,
                        foregroundColor = p.acc
                    )
                    DashPill(
                        text = tr("DSP EQ", "اکولایزر DSP"),
                        backgroundColor = p.track,
                        foregroundColor = p.tx,
                        icon = Icons.Rounded.Equalizer,
                        onClick = { vm.openApp(DashAppId.DSP) }
                    )
                }

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(p.accSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = p.acc, modifier = Modifier.size(58.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = cur?.title ?: tr("No Tracks Found", "آهنگی یافت نشد"),
                        color = p.tx,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cur?.artist ?: "--",
                        color = p.tx2,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (state.shuffleEnabled) p.accSoft else p.track)
                            .clickable { vm.toggleShuffle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = if (state.shuffleEnabled) p.acc else p.tx2, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(p.track).clickable { vm.prevTrack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = p.tx, modifier = Modifier.size(28.dp))
                    }
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(p.acc).clickable { vm.togglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (state.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = p.onAcc,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Box(
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(p.track).clickable { vm.nextTrack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipNext, null, tint = p.tx, modifier = Modifier.size(28.dp))
                    }
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(p.track).clickable { vm.refreshMediaLibraries() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = p.tx2, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Right Playlist
        DashCard(modifier = Modifier.weight(1.05f).fillMaxHeight(), radius = 24.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(
                    text = tr("Tracks (${state.tracks.size})", "فهرست آهنگ‌ها (${state.tracks.size})"),
                    color = p.tx,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(state.tracks) { idx, track ->
                        val active = idx == state.currentTrackIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) p.accSoft else p.track.copy(alpha = 0.6f))
                                .clickable { vm.playTrack(idx) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    color = if (active) p.acc else p.tx,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(track.artist, color = p.tx2, fontSize = 12.sp, maxLines = 1)
                            }
                            if (track.isUsb) {
                                DashPill("USB", p.card, p.acc)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Godwit-style FM Radio Tuner + Native Head Unit MCU Radio Bridge */
@Composable
fun RadioApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val nearest = state.radioStations.minByOrNull { abs(it.freqMhz - state.radioFreqMhz) }
        ?.takeIf { abs(it.freqMhz - state.radioFreqMhz) < 0.25f }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 26.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashPill("FM STEREO · RDS", p.warn.copy(alpha = 0.2f), p.warn, icon = Icons.Rounded.Radio)
                        Text(nearest?.genre ?: "Manual Tune", color = p.tx2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    DashActionButton(
                        label = tr("Open Native MCU Radio", "باز کردن رادیو داخلی مانیتور"),
                        icon = Icons.Rounded.Radio,
                        accent = true,
                        onClick = { vm.launchNativeRadio() }
                    )
                }

                // Giant crisp tabular frequency readout
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "%.1f".format(state.radioFreqMhz),
                        style = tabularNumberStyle(66f, FontWeight.ExtraBold, p.tx)
                    )
                    Column(modifier = Modifier.padding(bottom = 10.dp)) {
                        Text("MHz", color = p.warn, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(nearest?.callSign ?: "FM TUNER", color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(nearest?.radioText ?: "Turn right knob or slide dial to tune", color = p.tx2, fontSize = 13.sp)
                    }
                }

                // Analog tick-mark dial scale + Slider
                Column {
                    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                        val steps = 41
                        for (i in 0..steps) {
                            val x = size.width * (i / steps.toFloat())
                            val major = i % 5 == 0
                            drawLine(
                                color = if (major) p.tx2 else p.line,
                                start = Offset(x, if (major) 2f else 10f),
                                end = Offset(x, size.height),
                                strokeWidth = if (major) 2.5f else 1.5f
                            )
                        }
                        val pos = ((state.radioFreqMhz - 87.5f) / 20.5f).coerceIn(0f, 1f) * size.width
                        drawLine(color = p.warn, start = Offset(pos, 0f), end = Offset(pos, size.height), strokeWidth = 5f)
                    }
                    Slider(
                        value = state.radioFreqMhz,
                        onValueChange = { vm.tuneRadio(it) },
                        valueRange = 87.5f..108.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = p.warn,
                            activeTrackColor = p.warn,
                            inactiveTrackColor = p.track
                        )
                    )
                }
            }
        }

        // Preset stations strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.radioStations) { st ->
                val selected = abs(st.freqMhz - state.radioFreqMhz) < 0.15f
                DashCard(
                    radius = 18.dp,
                    backgroundColor = if (selected) p.warn else p.card,
                    borderColor = if (selected) p.warn else p.line,
                    onClick = { vm.tuneRadio(st.freqMhz) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Text(
                            "%.1f".format(st.freqMhz),
                            style = tabularNumberStyle(18f, FontWeight.ExtraBold, if (selected) p.onAlert else p.tx)
                        )
                        Text(
                            st.callSign,
                            color = if (selected) p.onAlert.copy(alpha = 0.85f) else p.tx2,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
