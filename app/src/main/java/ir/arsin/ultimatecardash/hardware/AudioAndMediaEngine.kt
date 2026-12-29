package ir.arsin.ultimatecardash.hardware

import android.content.ContentUris
import android.content.Context
import android.media.AudioManager
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import ir.arsin.ultimatecardash.core.MediaFileItem
import ir.arsin.ultimatecardash.core.MediaTrack

/**
 * Hardware-accelerated Media3 ExoPlayer audio engine + Android MediaStore scanner
 * for Local & USB flash drive Music, Videos, and Photos on Android 8+ head units.
 */
class AudioAndMediaEngine(
    private val context: Context,
    private val onPlaybackChanged: (playing: Boolean, trackIndex: Int) -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var player: ExoPlayer? = null
    private var currentTracks: List<MediaTrack> = emptyList()
    private var currentIndex: Int = 0

    fun initPlayer() {
        if (player != null) return
        player = ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    onPlaybackChanged(isPlaying, currentIndex)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && this@AudioAndMediaEngine.currentTracks.isNotEmpty()) {
                        nextTrack()
                    }
                }
            })
        }
    }

    fun release() {
        player?.release()
        player = null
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
        initPlayer()
        val idx = index.coerceIn(0, currentTracks.lastIndex)
        currentIndex = idx
        val track = currentTracks[idx]
        if (track.uriString.isBlank()) {
            onPlaybackChanged(true, idx)
            return
        }
        val p = player ?: return
        p.setMediaItem(MediaItem.fromUri(track.uriString))
        p.prepare()
        p.play()
        onPlaybackChanged(true, idx)
    }

    fun togglePlayPause() {
        val p = player
        if (p == null) {
            if (currentTracks.isNotEmpty()) playTrack(currentIndex)
            return
        }
        if (p.isPlaying) {
            p.pause()
            onPlaybackChanged(false, currentIndex)
        } else {
            if (p.playbackState == Player.STATE_IDLE && currentTracks.isNotEmpty()) {
                playTrack(currentIndex)
            } else {
                p.play()
                onPlaybackChanged(true, currentIndex)
            }
        }
    }

    fun nextTrack(shuffle: Boolean = false) {
        if (currentTracks.isEmpty()) return
        val next = if (shuffle && currentTracks.size > 1) {
            (currentTracks.indices - currentIndex).random()
        } else {
            (currentIndex + 1) % currentTracks.size
        }
        playTrack(next)
    }

    fun prevTrack() {
        if (currentTracks.isEmpty()) return
        val prev = if (currentIndex - 1 < 0) currentTracks.lastIndex else currentIndex - 1
        playTrack(prev)
    }

    fun scanMusic(): List<MediaTrack> {
        val out = mutableListOf<MediaTrack>()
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
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                while (c.moveToNext() && out.size < 400) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val path = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                    val isUsb = path.contains("usb", true) || path.contains("udisk", true) || path.contains("otg", true)
                    out.add(
                        MediaTrack(
                            id = id,
                            title = c.getString(titleCol) ?: "Unknown Track",
                            artist = c.getString(artistCol) ?: "Unknown Artist",
                            album = c.getString(albumCol) ?: "",
                            durationMs = c.getLong(durCol),
                            uriString = uri.toString(),
                            isUsb = isUsb
                        )
                    )
                }
            }
        }
        return out
    }

    fun scanVideos(): List<MediaFileItem> {
        val out = mutableListOf<MediaFileItem>()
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
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dataCol = c.getColumnIndex(MediaStore.Video.Media.DATA)
                while (c.moveToNext() && out.size < 120) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    val path = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                    out.add(
                        MediaFileItem(
                            id = id,
                            name = c.getString(nameCol) ?: "Video $id",
                            uriString = uri.toString(),
                            sizeMb = c.getLong(sizeCol) / (1024f * 1024f),
                            durationMs = c.getLong(durCol),
                            isUsb = path.contains("usb", true) || path.contains("udisk", true)
                        )
                    )
                }
            }
        }
        return out
    }

    fun scanPhotos(): List<MediaFileItem> {
        val out = mutableListOf<MediaFileItem>()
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
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dataCol = c.getColumnIndex(MediaStore.Images.Media.DATA)
                while (c.moveToNext() && out.size < 120) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val path = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                    out.add(
                        MediaFileItem(
                            id = id,
                            name = c.getString(nameCol) ?: "Photo $id",
                            uriString = uri.toString(),
                            sizeMb = c.getLong(sizeCol) / (1024f * 1024f),
                            isUsb = path.contains("usb", true) || path.contains("udisk", true)
                        )
                    )
                }
            }
        }
        return out
    }
}
