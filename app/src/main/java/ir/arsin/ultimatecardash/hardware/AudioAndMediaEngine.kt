package ir.arsin.ultimatecardash.hardware

import android.content.ContentUris
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import ir.arsin.ultimatecardash.core.MediaFileItem
import ir.arsin.ultimatecardash.core.MediaTrack

/**
 * Hardware-accelerated Media3 ExoPlayer engine supporting:
 * 1) Local & USB flash drive Music playback with real position/duration seek
 * 2) REAL Live Internet FM Radio streaming (MP3 / AAC / M4A / HLS .m3u8)
 * 3) System Media Key Dispatch fallback so Play/Pause/Next/Prev ALSO control Spotify,
 *    YouTube Music, Castbox, or Telegram audio when no local files are queued!
 */
class AudioAndMediaEngine(
    private val context: Context,
    private val onPlaybackChanged: (playing: Boolean, trackIndex: Int) -> Unit,
    private val onRadioStatusChanged: (playing: Boolean, buffering: Boolean, error: String) -> Unit = { _, _, _ -> }
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var player: ExoPlayer? = null
    private var currentTracks: List<MediaTrack> = emptyList()
    private var currentIndex: Int = 0
    private var playingRadioStream = false

    fun initPlayer() {
        if (player != null) return
        player = ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (playingRadioStream) {
                        onRadioStatusChanged(isPlaying, playbackState == Player.STATE_BUFFERING, "")
                    } else {
                        onPlaybackChanged(isPlaying, currentIndex)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playingRadioStream) {
                        val buf = playbackState == Player.STATE_BUFFERING
                        onRadioStatusChanged(isPlaying, buf, "")
                    } else if (playbackState == Player.STATE_ENDED && this@AudioAndMediaEngine.currentTracks.isNotEmpty()) {
                        nextTrack()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (playingRadioStream) {
                        onRadioStatusChanged(false, false, "خطای استریم رادیو: ${error.errorCodeName}")
                    }
                }
            })
        }
    }

    fun release() {
        player?.release()
        player = null
    }

    fun getPositionAndDuration(): Pair<Long, Long> {
        val p = player ?: return 0L to 0L
        if (playingRadioStream) return 0L to 0L
        val pos = p.currentPosition.coerceAtLeast(0L)
        val dur = p.duration.coerceAtLeast(0L)
        return pos to dur
    }

    fun seekTo(ms: Long) {
        val p = player ?: return
        if (!playingRadioStream && p.duration > 0) {
            p.seekTo(ms.coerceIn(0L, p.duration))
        }
    }

    /** Streams a REAL live internet FM radio station (MP3/AAC/M4A/HLS) via hardware Media3 ExoPlayer! */
    fun playRadioStream(url: String) {
        if (url.isBlank()) return
        initPlayer()
        val p = player ?: return
        playingRadioStream = true
        onRadioStatusChanged(false, true, "")
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        p.play()
    }

    fun stopRadioStream() {
        if (playingRadioStream) {
            playingRadioStream = false
            player?.stop()
            onRadioStatusChanged(false, false, "")
        }
    }

    fun getSystemVolumePercent(): Int {
        val am = audioManager ?: return 55
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur * 100 / max).coerceIn(0, 100)
    }

    fun setSystemVolumePercent(pct: Int) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (pct.coerceIn(0, 100) * max + 50) / 100
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
    }

    fun setMuted(muted: Boolean) {
        val am = audioManager ?: return
        runCatching {
            val dir = if (muted) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
        }
    }

    fun setTracks(tracks: List<MediaTrack>) {
        currentTracks = tracks
    }

    fun playTrack(index: Int) {
        if (currentTracks.isEmpty()) return
        val idx = index.coerceIn(0, currentTracks.lastIndex)
        currentIndex = idx
        val track = currentTracks[idx]
        if (track.uriString.isBlank()) {
            dispatchExternalMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return
        }
        initPlayer()
        playingRadioStream = false
        onRadioStatusChanged(false, false, "")
        val p = player ?: return
        p.setMediaItem(MediaItem.fromUri(track.uriString))
        p.prepare()
        p.play()
        onPlaybackChanged(true, idx)
    }

    fun togglePlayPause() {
        // If no local music files exist on device, control active system media player (Spotify / YouTube Music / Castbox)!
        if (currentTracks.isEmpty() || currentTracks.getOrNull(currentIndex)?.uriString.isNullOrBlank()) {
            if (playingRadioStream) {
                val p = player
                if (p != null && p.isPlaying) p.pause() else p?.play()
                return
            }
            dispatchExternalMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return
        }
        val p = player
        if (p == null || playingRadioStream) {
            playTrack(currentIndex)
            return
        }
        if (p.isPlaying) {
            p.pause()
            onPlaybackChanged(false, currentIndex)
        } else {
            if (p.playbackState == Player.STATE_IDLE) playTrack(currentIndex) else p.play()
            onPlaybackChanged(true, currentIndex)
        }
    }

    fun nextTrack(shuffle: Boolean = false) {
        if (currentTracks.isEmpty() || currentTracks.first().uriString.isBlank()) {
            dispatchExternalMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            return
        }
        val next = if (shuffle && currentTracks.size > 1) {
            (currentTracks.indices - currentIndex).random()
        } else {
            (currentIndex + 1) % currentTracks.size
        }
        playTrack(next)
    }

    fun prevTrack() {
        if (currentTracks.isEmpty() || currentTracks.first().uriString.isBlank()) {
            dispatchExternalMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            return
        }
        val prev = (currentIndex - 1 + currentTracks.size) % currentTracks.size
        playTrack(prev)
    }

    /** Sends standard Android Media Key events so Arsin controls Spotify / Castbox / YouTube Music seamlessly! */
    private fun dispatchExternalMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now + 20, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    fun scanMusic(): List<MediaTrack> {
        val result = mutableListOf<MediaTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                while (cursor.moveToNext() && result.size < 250) {
                    val id = cursor.getLong(idCol)
                    val dur = cursor.getLong(durCol)
                    if (dur < 5_000L) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val isUsb = path.contains("usb", ignoreCase = true) || path.contains("udisk", ignoreCase = true)
                    result += MediaTrack(
                        id = id,
                        title = cursor.getString(titleCol)?.ifBlank { "Track $id" } ?: "Track $id",
                        artist = cursor.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Unknown Artist",
                        album = cursor.getString(albumCol) ?: "",
                        durationMs = dur,
                        uriString = uri,
                        isUsb = isUsb
                    )
                }
            }
        }
        return result
    }

    fun scanVideos(): List<MediaFileItem> {
        val result = mutableListOf<MediaFileItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATA
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                while (cursor.moveToNext() && result.size < 120) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id).toString()
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    result += MediaFileItem(
                        id = id,
                        name = cursor.getString(nameCol) ?: "Video $id",
                        uriString = uri,
                        sizeMb = cursor.getLong(sizeCol) / (1024f * 1024f),
                        durationMs = cursor.getLong(durCol),
                        isUsb = path.contains("usb", ignoreCase = true) || path.contains("udisk", ignoreCase = true)
                    )
                }
            }
        }
        return result
    }

    fun scanPhotos(): List<MediaFileItem> {
        val result = mutableListOf<MediaFileItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATA
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dataCol = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                while (cursor.moveToNext() && result.size < 160) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString()
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    result += MediaFileItem(
                        id = id,
                        name = cursor.getString(nameCol) ?: "Photo $id",
                        uriString = uri,
                        sizeMb = cursor.getLong(sizeCol) / (1024f * 1024f),
                        isUsb = path.contains("usb", ignoreCase = true) || path.contains("udisk", ignoreCase = true)
                    )
                }
            }
        }
        return result
    }
}
