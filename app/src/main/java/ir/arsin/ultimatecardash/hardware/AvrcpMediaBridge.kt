package ir.arsin.ultimatecardash.hardware

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import ir.arsin.ultimatecardash.core.ExternalMediaMetadata
import ir.arsin.ultimatecardash.system.CarNotificationListenerService
import java.io.ByteArrayOutputStream

/**
 * Dual-Path Real Bluetooth AVRCP & Android MediaSession Metadata Bridge (v3.3.0):
 * 1) Android `MediaSessionManager` active sessions listener (via `CarNotificationListenerService`):
 *    Captures REAL live song title, artist, album, album artwork bitmap, playback state, AND transport controls
 *    from Spotify, YouTube Music, Castbox, Bluetooth A2DP/AVRCP Sink, and any modern Android media player!
 * 2) Chinese Head Unit Factory Bluetooth Music Broadcasts (ZERO Notification Access required!):
 *    Listens to FYT/Syu (`com.syu.*`), Topway TS10/TS18 (`com.ts.bt.*`, `com.tw.bt.*`),
 *    NWD/NForetek (`com.nforetek.bt.*`), Goodocom, MTK/Autochips, and standard `com.android.music.metachanged`
 *    so Bluetooth music streamed from a driver's phone shows real song info right on the cockpit!
 */
class AvrcpMediaBridge(
    private val context: Context,
    private val onMetadataChanged: (ExternalMediaMetadata) -> Unit
) {
    private var started = false
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var current = ExternalMediaMetadata()

    private val sessionChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            activeController?.let { updateFromController(it) }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            activeController?.let { updateFromController(it) }
        }
    }

    private val btBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val action = intent.action.orEmpty()
            val title = firstNonBlank(
                intent.getStringExtra("track"),
                intent.getStringExtra("title"),
                intent.getStringExtra("music_name"),
                intent.getStringExtra("song_title"),
                intent.getStringExtra("bt_title"),
                intent.getStringExtra("name")
            )
            val artist = firstNonBlank(
                intent.getStringExtra("artist"),
                intent.getStringExtra("singer"),
                intent.getStringExtra("music_artist"),
                intent.getStringExtra("bt_artist")
            )
            val album = firstNonBlank(
                intent.getStringExtra("album"),
                intent.getStringExtra("music_album")
            )
            val playing = when {
                intent.hasExtra("playing") -> intent.getBooleanExtra("playing", true)
                intent.hasExtra("is_playing") -> intent.getBooleanExtra("is_playing", true)
                intent.hasExtra("playstate") -> intent.getBooleanExtra("playstate", true)
                intent.hasExtra("state") -> intent.getIntExtra("state", 1) == 1
                else -> true
            }
            if (title.isBlank() && artist.isBlank()) return

            val isBt = action.contains("bt", true) ||
                action.contains("avrcp", true) ||
                action.contains("syu", true) ||
                action.contains("nforetek", true) ||
                action.contains("goodocom", true) ||
                action.contains("autochips", true)
            val src = when {
                action.contains("spotify", true) -> "Spotify"
                isBt -> "Bluetooth AVRCP"
                else -> "Head Unit Audio"
            }
            current = current.copy(
                active = true,
                sourceLabel = src,
                packageName = action,
                title = title.ifBlank { current.title.ifBlank { "Bluetooth Audio" } },
                artist = artist.ifBlank { if (isBt) "پخش بلوتوث گوشی" else current.artist },
                album = album,
                isPlaying = playing,
                isBluetoothAvrcp = isBt
            )
            onMetadataChanged(current)
        }
    }

    fun start() {
        if (started) {
            refreshMediaSessions()
            return
        }
        started = true
        registerChineseMcuAndAvrcpBroadcasts()
        refreshMediaSessions()
    }

    fun refreshMediaSessions() {
        if (!CarNotificationListenerService.isPermissionGranted(context)) return
        runCatching {
            val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = mgr
            val comp = ComponentName(context, CarNotificationListenerService::class.java)
            runCatching { mgr.removeOnActiveSessionsChangedListener(sessionChangedListener) }
            mgr.addOnActiveSessionsChangedListener(sessionChangedListener, comp)
            val list = mgr.getActiveSessions(comp)
            bindBestController(list)
        }
    }

    private fun bindBestController(controllers: List<MediaController>) {
        // Ignore our own app's internal ExoPlayer session so we only bridge EXTERNAL apps & Bluetooth AVRCP!
        val external = controllers.filter { it.packageName != context.packageName }
        val chosen = external.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: external.firstOrNull { it.metadata != null }
            ?: external.firstOrNull()

        if (activeController?.sessionToken != chosen?.sessionToken) {
            runCatching { activeController?.unregisterCallback(controllerCallback) }
            activeController = chosen
            runCatching { chosen?.registerCallback(controllerCallback) }
        }
        if (chosen != null) {
            updateFromController(chosen)
        } else if (!current.isBluetoothAvrcp && current.active) {
            current = ExternalMediaMetadata()
            onMetadataChanged(current)
        }
    }

    private fun updateFromController(ctrl: MediaController) {
        val md = ctrl.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty().trim()
        val artist = firstNonBlank(
            md?.getString(MediaMetadata.METADATA_KEY_ARTIST),
            md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        )
        val album = md?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty().trim()
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING

        val pkg = ctrl.packageName.orEmpty()
        val isBt = pkg.contains("bluetooth", true) || pkg.contains("avrcp", true) || pkg.contains("bt", true)
        val appLabel = runCatching {
            val ai = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { if (isBt) "Bluetooth AVRCP" else pkg.substringAfterLast('.') }

        val artBmp = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artBytes = artBmp?.let { bmp ->
            runCatching {
                val scaled = Bitmap.createScaledBitmap(bmp, 220, 220, true)
                ByteArrayOutputStream().use { bos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 80, bos)
                    bos.toByteArray()
                }
            }.getOrNull()
        }

        if (title.isBlank() && artist.isBlank() && !playing) return

        current = current.copy(
            active = true,
            sourceLabel = if (isBt) "BT AVRCP · $appLabel" else appLabel,
            packageName = pkg,
            title = title.ifBlank { appLabel },
            artist = artist.ifBlank { if (isBt) "Bluetooth Audio" else appLabel },
            album = album,
            isPlaying = playing,
            isBluetoothAvrcp = isBt,
            albumArtBytes = artBytes ?: current.albumArtBytes,
            artSeq = if (artBytes != null) current.artSeq + 1 else current.artSeq
        )
        onMetadataChanged(current)
    }

    /** Sends real Play/Pause/Next/Prev to active external MediaController (Spotify / Bluetooth AVRCP). */
    fun dispatchTransport(cmd: String): Boolean {
        val ctrl = activeController ?: return false
        return runCatching {
            val tc = ctrl.transportControls
            when (cmd) {
                "toggle" -> if (ctrl.playbackState?.state == PlaybackState.STATE_PLAYING) tc.pause() else tc.play()
                "next" -> tc.skipToNext()
                "prev" -> tc.skipToPrevious()
                else -> return false
            }
            true
        }.getOrDefault(false)
    }

    private fun registerChineseMcuAndAvrcpBroadcasts() {
        val filter = IntentFilter().apply {
            // Standard Android & Spotify music metadata broadcasts
            addAction("com.android.music.metachanged")
            addAction("com.android.music.playstatechanged")
            addAction("com.spotify.music.metadatachanged")
            addAction("com.spotify.music.playbackstatechanged")
            // FYT / Syu / UIS7862 Chinese Head Unit Bluetooth Music
            addAction("com.syu.bt.music.info")
            addAction("com.syu.music.info")
            addAction("com.fyt.bt.music")
            // Topway TS10 / TS18 / T3L / T5 Head Units
            addAction("com.ts.bt.music.info")
            addAction("com.tw.bt.music")
            // NWD / NForetek / Goodocom / MTK / Autochips Bluetooth AVRCP
            addAction("com.nforetek.bt.intent.action.AVRCP_MEDIA_INFO")
            addAction("com.goodocom.gocsdk.MUSIC_INFO")
            addAction("com.autochips.bluetooth.AvrcpController")
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(btBroadcastReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(btBroadcastReceiver, filter)
            }
        }
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { context.unregisterReceiver(btBroadcastReceiver) }
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionChangedListener) }
        activeController = null
    }

    private fun firstNonBlank(vararg values: String?): String =
        values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
}
