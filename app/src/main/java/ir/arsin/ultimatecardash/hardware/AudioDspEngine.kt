@file:Suppress("DEPRECATION")

package ir.arsin.ultimatecardash.hardware

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer

/**
 * Native Android 8.0+ (API 26+) 5-Band Car Audio DSP Equalizer, Bass Boost & 3D Virtualizer.
 * Attaches to audio session 0 (global output mix) when permitted, gracefully falling back
 * to UI-only state on locked head unit ROMs while offering direct MCU DSP launch.
 */
@Suppress("DEPRECATION")
class AudioDspEngine {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var bandCount: Int = 5
    private var minLevelMb: Short = -1500
    private var maxLevelMb: Short = 1500

    fun attach(audioSessionId: Int = 0): Boolean {
        release()
        return runCatching {
            val eq = Equalizer(0, audioSessionId).apply { enabled = true }
            bandCount = eq.numberOfBands.toInt().coerceAtLeast(5)
            val range = eq.bandLevelRange
            minLevelMb = range[0]
            maxLevelMb = range[1]
            equalizer = eq

            bassBoost = runCatching { BassBoost(0, audioSessionId).apply { enabled = true } }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId).apply { enabled = true } }.getOrNull()
            true
        }.getOrDefault(false)
    }

    fun applyState(enabled: Boolean, bandDb: List<Int>, bassPct: Int, virtPct: Int) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = enabled
                if (enabled) {
                    val count = minOf(eq.numberOfBands.toInt(), bandDb.size)
                    for (i in 0 until count) {
                        val mb = (bandDb[i] * 100).coerceIn(minLevelMb.toInt(), maxLevelMb.toInt()).toShort()
                        eq.setBandLevel(i.toShort(), mb)
                    }
                }
            }
            bassBoost?.let { bb ->
                bb.enabled = enabled && bassPct > 0
                if (bb.strengthSupported) {
                    bb.setStrength((bassPct.coerceIn(0, 100) * 10).toShort())
                }
            }
            virtualizer?.let { v ->
                v.enabled = enabled && virtPct > 0
                if (v.strengthSupported) {
                    v.setStrength((virtPct.coerceIn(0, 100) * 10).toShort())
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }
}
