package ir.arsin.ultimatecardash.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Pure-Kotlin Zero-Beep On-Device DSP Acoustic Wake-Word Engine (`16 kHz PCM`):
 * - Uses 8 speech-formant Goertzel filterbank bands (250 Hz .. 4000 Hz) + CMVN normalization
 *   and Dynamic Time Warping (DTW) template matching against the driver's own recorded
 *   "Hey Arsin" / "هی آرسین" voice print.
 * - Runs completely silently on raw `AudioRecord` PCM — NEVER loops Android's `SpeechRecognizer`
 *   in the background, eliminating 100% of Android's annoying system "ding-ding" chimes!
 */
object SilentWakeWordDsp {
    const val SAMPLE_RATE = 16000
    const val FRAME_SAMPLES = 480 // 30 ms frames
    private val BAND_FREQS_HZ = floatArrayOf(250f, 450f, 720f, 1080f, 1520f, 2100f, 2900f, 3900f)
    private val GOERTZEL_COEFFS = FloatArray(BAND_FREQS_HZ.size) { i ->
        (2.0 * cos(2.0 * PI * BAND_FREQS_HZ[i] / SAMPLE_RATE)).toFloat()
    }

    /** Computes an 8-band log spectral energy vector + RMS amplitude for a 30ms PCM frame. */
    fun extractFrameFeatures(pcm: ShortArray, offset: Int = 0, length: Int = FRAME_SAMPLES): Pair<FloatArray, Float> {
        val n = minOf(length, pcm.size - offset).coerceAtLeast(1)
        var sumSq = 0.0
        for (i in 0 until n) {
            val s = pcm[offset + i] / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / n).toFloat()

        val bands = FloatArray(BAND_FREQS_HZ.size)
        for (b in BAND_FREQS_HZ.indices) {
            val coeff = GOERTZEL_COEFFS[b]
            var s0: Float
            var s1 = 0f
            var s2 = 0f
            for (i in 0 until n) {
                val sample = pcm[offset + i] / 32768f
                s0 = sample + coeff * s1 - s2
                s2 = s1
                s1 = s0
            }
            val power = (s1 * s1 + s2 * s2 - coeff * s1 * s2).coerceAtLeast(1e-8f)
            bands[b] = ln(1f + power * 64f)
        }
        return bands to rms
    }

    /** Cepstral/band mean-variance normalization so matching is robust to mic volume & cabin noise. */
    fun normalizeSequence(frames: List<FloatArray>): List<FloatArray> {
        if (frames.isEmpty()) return emptyList()
        val dim = frames.first().size
        val mean = FloatArray(dim)
        val std = FloatArray(dim)
        for (f in frames) for (d in 0 until dim) mean[d] += f[d]
        for (d in 0 until dim) mean[d] /= frames.size
        for (f in frames) for (d in 0 until dim) {
            val diff = f[d] - mean[d]
            std[d] += diff * diff
        }
        for (d in 0 until dim) std[d] = sqrt((std[d] / frames.size).coerceAtLeast(1e-5f))
        return frames.map { f ->
            FloatArray(dim) { d -> (f[d] - mean[d]) / std[d] }
        }
    }

    /** Banded Dynamic Time Warping distance between two normalized spectral sequences (lower = closer). */
    fun dtwDistance(seqA: List<FloatArray>, seqB: List<FloatArray>): Float {
        val n = seqA.size
        val m = seqB.size
        if (n < 4 || m < 4) return Float.POSITIVE_INFINITY
        val band = maxOf(6, abs(n - m) + maxOf(n, m) / 3)
        val dp = Array(n + 1) { FloatArray(m + 1) { Float.POSITIVE_INFINITY } }
        dp[0][0] = 0f
        for (i in 1..n) {
            val jStart = maxOf(1, i - band)
            val jEnd = minOf(m, i + band)
            val a = seqA[i - 1]
            for (j in jStart..jEnd) {
                val b = seqB[j - 1]
                var distSq = 0f
                for (d in a.indices) {
                    val diff = a[d] - b[d]
                    distSq += diff * diff
                }
                val cost = sqrt(distSq / a.size)
                val prev = minOf(dp[i - 1][j], dp[i][j - 1], dp[i - 1][j - 1])
                dp[i][j] = cost + prev
            }
        }
        return dp[n][m] / (n + m).toFloat()
    }

    fun serializeTemplate(frames: List<FloatArray>): String =
        frames.joinToString(";") { row -> row.joinToString(",") { "%.3f".format(Locale.US, it) } }

    fun deserializeTemplate(raw: String): List<FloatArray> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { row ->
            val parts = row.split(",").mapNotNull { it.toFloatOrNull() }
            if (parts.size == BAND_FREQS_HZ.size) parts.toFloatArray() else null
        }
    }
}

/**
 * Commercial Zero-Beep **"Hey Arsin" (`هی آرسین`)** In-Car Voice Assistant Engine (v3.0):
 * - **Zero Background Ding-Ding Chimes:** NEVER loops Android `SpeechRecognizer` when idle!
 * - **Instant Push-to-Talk:** 1-Tap Mic / Hold Left Knob / Steering Wheel Voice Key starts
 *   single-shot command recognition with live 9-bar RMS waveform and clean teardown.
 * - **Optional Silent Offline Acoustic Wake-Word:** Runs `SilentWakeWordDsp` on raw `AudioRecord`
 *   PCM (100% silent, zero OS chimes, zero music interruption) against the user's 1.5s recorded
 *   `"Hey Arsin"` / `"هی آرسین"` voice print, waking single-shot recognition ONLY on match!
 */
class VoiceAssistantEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onWakeStateChanged: (wakeActive: Boolean, commandListening: Boolean) -> Unit,
    private val onRmsLevel: (Float) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onWakeTriggered: (oneShotCommand: String?) -> Unit,
    private val onCommandTranscript: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile private var wakeEnabled = false
    @Volatile private var inCommandMode = false
    @Volatile private var preferPersian = true
    @Volatile private var destroyed = false
    @Volatile private var wakeTemplate: List<FloatArray> = emptyList()
    private var silentMonitorJob: Job? = null

    fun initTts() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) runCatching { tts?.language = Locale.US }
        }
    }

    fun loadSavedWakeTemplate(serialized: String): Boolean {
        wakeTemplate = SilentWakeWordDsp.deserializeTemplate(serialized)
        return wakeTemplate.size >= 8
    }

    fun hasTrainedWakeTemplate(): Boolean = wakeTemplate.size >= 8

    fun isSpeechRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Records a 1.5-second silent raw PCM sample of the user saying "Hey Arsin" / "هی آرسین",
     * trims silence, extracts normalized 8-band spectral features, and returns serialized template.
     */
    @SuppressLint("MissingPermission")
    fun recordWakeWordTemplate(onComplete: (serializedTemplate: String?, messageFa: String) -> Unit) {
        if (!hasMicPermission()) {
            onComplete(null, "مجوز میکروفون برای ضبط صدای «هی آرسین» داده نشده است.")
            return
        }
        stopSilentMonitor()
        destroyRecognizer()
        scope.launch(Dispatchers.IO) {
            val minBuf = AudioRecord.getMinBufferSize(
                SilentWakeWordDsp.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(SilentWakeWordDsp.FRAME_SAMPLES * 4)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SilentWakeWordDsp.SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder?.release() }
                mainHandler.post { onComplete(null, "میکروفون دستگاه در دسترس نیست.") }
                return@launch
            }

            val rawFrames = mutableListOf<Pair<FloatArray, Float>>()
            val frameBuf = ShortArray(SilentWakeWordDsp.FRAME_SAMPLES)
            try {
                recorder.startRecording()
                // Capture ~1.65 seconds (55 frames * 30ms)
                repeat(55) {
                    val read = recorder.read(frameBuf, 0, frameBuf.size)
                    if (read == frameBuf.size) {
                        val feat = SilentWakeWordDsp.extractFrameFeatures(frameBuf)
                        rawFrames += feat
                        mainHandler.post { onRmsLevel((feat.second * 6f).coerceIn(0f, 1f)) }
                    }
                }
            } finally {
                runCatching { recorder.stop(); recorder.release() }
                mainHandler.post { onRmsLevel(0f) }
            }

            val peakRms = rawFrames.maxOfOrNull { it.second } ?: 0f
            val speechThresh = (peakRms * 0.22f).coerceAtLeast(0.012f)
            val firstIdx = rawFrames.indexOfFirst { it.second >= speechThresh }
            val lastIdx = rawFrames.indexOfLast { it.second >= speechThresh }

            if (firstIdx < 0 || lastIdx - firstIdx < 7) {
                mainHandler.post {
                    onComplete(null, "صدایی شنیده نشد — واضح‌تر بگویید «هی آرسین» یا «Hey Arsin» و دوباره بزنید.")
                }
                return@launch
            }

            val trimmed = rawFrames.subList(firstIdx, lastIdx + 1).map { it.first }
            val normalized = SilentWakeWordDsp.normalizeSequence(trimmed)
            wakeTemplate = normalized
            val csv = SilentWakeWordDsp.serializeTemplate(normalized)
            mainHandler.post {
                onComplete(csv, "الگوی صوتی اختصاصی «هی آرسین» با موفقیت ذخیره شد (${normalized.size} فریم · بدون صدای دینگ‌دینگ!) ✓")
                if (wakeEnabled && !inCommandMode) startSilentMonitor()
            }
        }
    }

    /**
     * Enables or disables ZERO-BEEP silent background wake-word monitoring.
     * Uses raw `AudioRecord` PCM + DTW template matching — NEVER loops SpeechRecognizer!
     */
    fun setAlwaysOnWakeEnabled(enabled: Boolean, persian: Boolean) {
        preferPersian = persian
        wakeEnabled = enabled
        if (!enabled) {
            stopSilentMonitor()
            onWakeStateChanged(false, inCommandMode)
            return
        }
        if (!hasMicPermission() || !hasTrainedWakeTemplate()) {
            // Stay completely silent until user records their 1.5s voice print!
            stopSilentMonitor()
            onWakeStateChanged(false, inCommandMode)
            return
        }
        if (!inCommandMode) startSilentMonitor()
    }

    @SuppressLint("MissingPermission")
    private fun startSilentMonitor() {
        if (destroyed || !wakeEnabled || inCommandMode || !hasMicPermission() || !hasTrainedWakeTemplate()) return
        stopSilentMonitor()
        silentMonitorJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioRecord.getMinBufferSize(
                SilentWakeWordDsp.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(SilentWakeWordDsp.FRAME_SAMPLES * 4)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SilentWakeWordDsp.SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder?.release() }
                mainHandler.post { onWakeStateChanged(false, inCommandMode) }
                return@launch
            }

            mainHandler.post { onWakeStateChanged(true, false) }

            val buf = ShortArray(SilentWakeWordDsp.FRAME_SAMPLES)
            var noiseFloor = 0.015f
            var inSpeech = false
            var silenceCount = 0
            val activeFrames = mutableListOf<FloatArray>()
            var lastTriggerMs = 0L

            try {
                recorder.startRecording()
                while (isActive && wakeEnabled && !inCommandMode && !destroyed) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read != buf.size) continue
                    val (bands, rms) = SilentWakeWordDsp.extractFrameFeatures(buf)

                    if (!inSpeech) {
                        noiseFloor = (noiseFloor * 0.96f + rms * 0.04f).coerceIn(0.008f, 0.08f)
                        if (rms > noiseFloor * 2.8f && rms > 0.025f) {
                            inSpeech = true
                            silenceCount = 0
                            activeFrames.clear()
                            activeFrames += bands
                        }
                    } else {
                        activeFrames += bands
                        if (rms < noiseFloor * 1.8f) {
                            silenceCount++
                        } else {
                            silenceCount = 0
                        }
                        // Evaluate utterance once user pauses (~240ms) or max 1.4s reached
                        if (silenceCount >= 8 || activeFrames.size >= 48) {
                            val tpl = wakeTemplate
                            val speechOnly = if (activeFrames.size > silenceCount) {
                                activeFrames.dropLast(silenceCount)
                            } else emptyList()
                            inSpeech = false
                            silenceCount = 0
                            activeFrames.clear()

                            val now = System.currentTimeMillis()
                            if (speechOnly.size in 8..44 && tpl.size >= 8 && now - lastTriggerMs > 3000L) {
                                val norm = SilentWakeWordDsp.normalizeSequence(speechOnly)
                                val dist = SilentWakeWordDsp.dtwDistance(norm, tpl)
                                if (dist < 0.72f) {
                                    lastTriggerMs = now
                                    // Match found silently! Release AudioRecord cleanly BEFORE opening single-shot SpeechRecognizer
                                    runCatching { recorder.stop(); recorder.release() }
                                    mainHandler.post {
                                        if (!destroyed) {
                                            onWakeTriggered(null)
                                            startActiveCommandListening(preferPersian)
                                        }
                                    }
                                    return@launch
                                }
                            }
                        }
                    }
                }
            } finally {
                runCatching { recorder.stop(); recorder.release() }
            }
        }
    }

    private fun stopSilentMonitor() {
        silentMonitorJob?.cancel()
        silentMonitorJob = null
    }

    /**
     * Single-Shot Active Command Capture (Mic Tap / Left-Knob Hold / Steering Wheel Voice / After Silent Wake).
     * Runs ONCE and stops cleanly — NEVER loops or repeats chimes!
     */
    fun startActiveCommandListening(persian: Boolean) {
        preferPersian = persian
        stopSilentMonitor()
        playSubtleAckChime()
        if (!hasMicPermission() || !isSpeechRecognitionAvailable()) {
            onWakeStateChanged(false, false)
            return
        }
        mainHandler.post {
            beginSingleShotRecognition()
        }
    }

    fun stopAllListening() {
        inCommandMode = false
        destroyRecognizer()
        onRmsLevel(0f)
        onWakeStateChanged(wakeEnabled && hasTrainedWakeTemplate(), false)
        if (wakeEnabled && hasTrainedWakeTemplate() && !destroyed) {
            mainHandler.postDelayed({ startSilentMonitor() }, 500L)
        }
    }

    fun speak(text: String, persian: Boolean = false) {
        if (!ttsReady || text.isBlank()) return
        runCatching {
            val locale = if (persian) Locale("fa", "IR") else Locale.US
            val avail = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            tts?.language = if (avail >= TextToSpeech.LANG_AVAILABLE) locale else Locale.US
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "arsin_tts_${System.currentTimeMillis()}")
        }
    }

    private fun playSubtleAckChime() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 110)
            mainHandler.postDelayed({ runCatching { tg.release() } }, 180L)
        }
    }

    private fun beginSingleShotRecognition() {
        if (destroyed) return
        destroyRecognizer()
        inCommandMode = true
        onWakeStateChanged(false, true)

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() ?: run {
            inCommandMode = false
            onWakeStateChanged(false, false)
            return
        }
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onRmsLevel(norm)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { onRmsLevel(0f) }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onPartialText(text)
            }

            override fun onResults(results: Bundle?) {
                val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                finishCommandSession()
                if (best.isNotBlank()) onCommandTranscript(best)
            }

            override fun onError(error: Int) {
                finishCommandSession()
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val langTag = if (preferPersian) "fa-IR" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }
        runCatching { sr.startListening(intent) }.onFailure { finishCommandSession() }
    }

    private fun finishCommandSession() {
        inCommandMode = false
        onRmsLevel(0f)
        destroyRecognizer()
        onWakeStateChanged(wakeEnabled && hasTrainedWakeTemplate(), false)
        // Resume ZERO-BEEP silent AudioRecord monitor if user enabled it
        if (wakeEnabled && hasTrainedWakeTemplate() && !destroyed) {
            mainHandler.postDelayed({ startSilentMonitor() }, 800L)
        }
    }

    private fun destroyRecognizer() {
        runCatching {
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    fun queryOptionalLlm(endpointUrl: String, prompt: String, persian: Boolean, onAnswer: (String) -> Unit) {
        if (endpointUrl.isBlank()) {
            onAnswer(
                if (persian) "من آرسین هستم! بگویید: مسیریابی به میدان آزادی، حالت اسپرت، وضعیت ماشین، خطایابی کن، کارپلی یا پخش موزیک."
                else "I'm Arsin! Try: Navigate to Azadi Square, Sport mode, car status, scan faults, open CarPlay, or play music."
            )
            return
        }
        scope.launch(Dispatchers.IO) {
            val reply = runCatching {
                val url = URL(endpointUrl.trimEnd('/') + "/v1/chat/completions")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 4000
                    readTimeout = 10000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val body = JSONObject().apply {
                    put("model", "qwen3:1.7b")
                    put("max_tokens", 96)
                    put(
                        "messages",
                        JSONArray().apply {
                            put(JSONObject().put("role", "system").put("content", "You are Arsin, a smart, concise in-car AI assistant. Reply in 1-2 short sentences in the user's language."))
                            put(JSONObject().put("role", "user").put("content", prompt))
                        }
                    )
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val json = JSONObject(raw)
                json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
            }.getOrElse {
                if (persian) "آرسین آفلاین آماده است. بگویید: حالت اسپرت، وضعیت ماشین، دیاگ، موزیک یا کولر."
                else "Arsin offline assistant ready. Try: Sport mode, car status, diagnostics, music, or climate."
            }
            onAnswer(reply)
        }
    }

    fun release() {
        destroyed = true
        wakeEnabled = false
        inCommandMode = false
        stopSilentMonitor()
        mainHandler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
