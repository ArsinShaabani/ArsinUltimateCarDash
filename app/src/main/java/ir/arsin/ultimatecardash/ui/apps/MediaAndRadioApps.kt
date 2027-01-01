package ir.arsin.ultimatecardash.ui.apps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Hardware-accelerated Local & USB Music Player (Media3 ExoPlayer) with:
 * - Real embedded album artwork extraction
 * - Interactive live seekbar & elapsed/duration timer
 * - Automatic System Media Controller mode (controls Spotify / YouTube Music / Castbox when local storage has no MP3s!)
 */
@Composable
fun MediaMusicApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val context = LocalContext.current
        val cur = state.tracks.getOrNull(state.currentTrackIndex)
    val ext = state.externalMedia
    val showExternalAvrcp = !state.isMusicPlaying && (cur == null || ext.isPlaying) && ext.active
    val hasLocalFiles = state.tracks.any { it.uriString.isNotBlank() }

    var albumArt by remember(cur?.uriString, ext.artSeq, showExternalAvrcp) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cur?.uriString, ext.artSeq, showExternalAvrcp) {
        if (showExternalAvrcp && ext.albumArtBytes != null) {
            albumArt = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeByteArray(ext.albumArtBytes, 0, ext.albumArtBytes.size) }.getOrNull()
            }
            return@LaunchedEffect
        }
        val uriStr = cur?.uriString.orEmpty()
        if (uriStr.isBlank()) {
            albumArt = null
            return@LaunchedEffect
        }
        albumArt = withContext(Dispatchers.IO) {
            runCatching {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, Uri.parse(uriStr))
                    mmr.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                } finally {
                    runCatching { mmr.release() }
                }
            }.getOrNull()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Now Playing Card
        DashCard(modifier = Modifier.weight(0.95f).fillMaxHeight(), radius = 24.dp, topAccentBar = p.acc) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashPill(
                        text = when {
                            showExternalAvrcp && ext.isBluetoothAvrcp -> "BT AVRCP · LIVE"
                            showExternalAvrcp -> "${ext.sourceLabel.uppercase()} · LIVE"
                            cur?.isUsb == true -> "USB AUDIO"
                            hasLocalFiles -> "LOCAL LIBRARY"
                            else -> "BT / SYSTEM MEDIA"
                        },
                        backgroundColor = if (showExternalAvrcp) p.cool.copy(alpha = 0.22f) else p.accSoft,
                        foregroundColor = if (showExternalAvrcp) p.cool else p.acc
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
                        .size(112.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(p.accSoft),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = albumArt
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Album Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.MusicNote, null, tint = p.acc, modifier = Modifier.size(54.dp))
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            showExternalAvrcp -> ext.title.ifBlank { ext.sourceLabel }
                            cur != null -> cur.title
                            else -> tr("Bluetooth / Spotify Audio Controller", "کنترل موزیک بلوتوث و اسپاتیفای")
                        },
                        color = p.tx,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            showExternalAvrcp -> ext.artist.ifBlank { ext.album.ifBlank { ext.sourceLabel } }
                            cur != null -> cur.artist
                            else -> tr("Auto-syncs Bluetooth AVRCP & phone music metadata", "نمایش خودکار نام آهنگ بلوتوث (FYT/Topway/AVRCP) و گوشی")
                        },
                        color = p.tx2,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }

                // Live Interactive Seek Bar (when playing real local/USB audio)
                val dur = state.mediaDurationMs.coerceAtLeast(cur?.durationMs ?: 0L)
                if (hasLocalFiles && dur > 0L) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Slider(
                            value = (state.mediaPositionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac -> vm.seekMediaTo((frac * dur).toLong()) },
                            colors = SliderDefaults.colors(
                                thumbColor = p.acc,
                                activeTrackColor = p.acc,
                                inactiveTrackColor = p.track
                            ),
                            modifier = Modifier.height(26.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatDurationMs(state.mediaPositionMs), style = tabularNumberStyle(11f, FontWeight.SemiBold, p.tx2))
                            Text(formatDurationMs(dur), style = tabularNumberStyle(11f, FontWeight.SemiBold, p.tx2))
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (state.shuffleEnabled) p.accSoft else p.track)
                            .clickable { vm.toggleShuffle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = if (state.shuffleEnabled) p.acc else p.tx2, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(p.track).clickable { vm.prevTrack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = p.tx, modifier = Modifier.size(26.dp))
                    }
                    Box(
                        modifier = Modifier.size(60.dp).clip(CircleShape).background(p.acc).clickable { vm.togglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (state.isMusicPlaying || (showExternalAvrcp && ext.isPlaying)) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = p.onAcc,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(p.track).clickable { vm.nextTrack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipNext, null, tint = p.tx, modifier = Modifier.size(26.dp))
                    }
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(p.track).clickable { vm.refreshMediaLibraries() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = p.tx2, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Right Playlist (Real Local/USB MP3s or Quick Switch to Live Radio)
        DashCard(modifier = Modifier.weight(1.05f).fillMaxHeight(), radius = 24.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Tracks (${state.tracks.size})", "فهرست آهنگ‌های واقعی (${state.tracks.size})"),
                        color = p.tx,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DashPill("رادیو زنده آنلاین", p.warn.copy(alpha = 0.2f), p.warn, icon = Icons.Rounded.Radio, onClick = { vm.openApp(DashAppId.RADIO) })
                }
                Spacer(Modifier.height(10.dp))
                if (state.tracks.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = p.tx2, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("فایل MP3 روی حافظه یا فلش USB پیدا نشد", color = p.tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("دکمه‌های پخش/بعدی به‌صورت خودکار اسپاتیفای، کست‌باکس یا پلیر فعال گوشی را کنترل می‌کنند!", color = p.tx2, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        DashActionButton(label = "اسکن مجدد حافظه / USB", accent = true, height = 40.dp, onClick = { vm.refreshMediaLibraries() })
                    }
                } else {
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
                                    Text("${track.artist} · ${formatDurationMs(track.durationMs)}", color = p.tx2, fontSize = 11.sp, maxLines = 1)
                                }
                                if (track.isUsb) DashPill("USB", p.card, p.acc)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

/**
 * REAL Live Internet FM Radio Streamer (Media3 ExoPlayer MP3/AAC/M4A/HLS) + Custom Stream URL + Native MCU FM Tuner!
 */
@Composable
fun RadioApp(state: DashUiState, vm: DashViewModel) {
    val p = LocalDashPalette.current
    val nearest = state.radioStations.minByOrNull { abs(it.freqMhz - state.radioFreqMhz) }
        ?.takeIf { abs(it.freqMhz - state.radioFreqMhz) < 0.25f }
    var customUrl by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DashCard(modifier = Modifier.fillMaxWidth().weight(1f), radius = 24.dp, topAccentBar = p.warn) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashPill(
                            text = when {
                                state.radioBuffering -> "BUFFERING..."
                                state.radioPlaying -> "LIVE ON AIR ●"
                                else -> "INTERNET FM · READY"
                            },
                            backgroundColor = if (state.radioPlaying) p.acc else p.warn.copy(alpha = 0.22f),
                            foregroundColor = if (state.radioPlaying) p.onAcc else p.warn,
                            icon = Icons.Rounded.Radio
                        )
                        if (state.radioBuffering) {
                            CircularProgressIndicator(color = p.warn, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        }
                        if (state.radioStreamError.isNotBlank()) {
                            Text(state.radioStreamError, color = p.heat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashActionButton(
                            label = if (state.radioPlaying) "توقف پخش" else "پخش ایستگاه",
                            icon = if (state.radioPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            accent = !state.radioPlaying,
                            danger = state.radioPlaying,
                            height = 40.dp,
                            onClick = {
                                if (state.radioPlaying) vm.stopRadioPlayback()
                                else nearest?.let { vm.playRadioStation(it) }
                            }
                        )
                        DashActionButton(
                            label = tr("MCU FM Tuner", "رادیو داخلی مانیتور"),
                            icon = Icons.Rounded.Radio,
                            height = 40.dp,
                            onClick = { vm.launchNativeRadio() }
                        )
                    }
                }

                // Crisp frequency & live station readout
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "%.1f".format(state.radioFreqMhz),
                        style = tabularNumberStyle(58f, FontWeight.ExtraBold, p.tx)
                    )
                    Column(modifier = Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("MHz · LIVE STREAM", color = p.warn, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text(nearest?.callSign ?: "CUSTOM STREAM", color = p.tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(nearest?.radioText ?: "روی هر ایستگاه پایین بزنید تا پخش زنده شروع شود", color = p.tx2, fontSize = 12.sp)
                    }
                }

                // Analog tick-mark dial scale + Custom live stream URL input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                        val steps = 41
                        for (i in 0..steps) {
                            val x = size.width * (i / steps.toFloat())
                            val major = i % 5 == 0
                            drawLine(
                                color = if (major) p.tx2 else p.line,
                                start = Offset(x, if (major) 2f else 9f),
                                end = Offset(x, size.height),
                                strokeWidth = if (major) 2.2f else 1.3f
                            )
                        }
                        val pos = ((state.radioFreqMhz - 87.5f) / 20.5f).coerceIn(0f, 1f) * size.width
                        drawLine(color = p.warn, start = Offset(pos, 0f), end = Offset(pos, size.height), strokeWidth = 4.5f)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            placeholder = { Text("لینک مستقیم رادیو آنلاین (MP3 / AAC / .m3u8)...", color = p.tx2, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.tx, unfocusedTextColor = p.tx, focusedBorderColor = p.warn, unfocusedBorderColor = p.line),
                            modifier = Modifier.weight(1f)
                        )
                        DashActionButton(
                            label = "پخش لینک",
                            accent = true,
                            height = 46.dp,
                            onClick = { if (customUrl.startsWith("http")) vm.playCustomRadioUrl(customUrl) }
                        )
                    }
                }
            }
        }

        // Preset LIVE Internet Stations Strip (Tap = Plays Real Audio Instantly!)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.radioStations) { st ->
                val selected = abs(st.freqMhz - state.radioFreqMhz) < 0.15f
                DashCard(
                    radius = 18.dp,
                    backgroundColor = if (selected) p.warn else p.card,
                    borderColor = if (selected) p.warn else p.line,
                    onClick = { vm.playRadioStation(st) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            "%.1f".format(st.freqMhz),
                            style = tabularNumberStyle(17f, FontWeight.ExtraBold, if (selected) p.onAlert else p.tx)
                        )
                        Text(
                            st.callSign,
                            color = if (selected) p.onAlert.copy(alpha = 0.9f) else p.tx,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            st.genre,
                            color = if (selected) p.onAlert.copy(alpha = 0.75f) else p.tx2,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
