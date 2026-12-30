package ir.arsin.ultimatecardash.hardware

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.content.ContextCompat
import ir.arsin.ultimatecardash.core.WakeWordMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Real Always-Listening **"Hey Arsin" (`هی آرسین`)** In-Car Voice Assistant Engine:
 *
 * - **Stage 1 (Background Wake-Word Guard):** Continuously listens via native Android SpeechRecognizer
 *   in low-overhead wake mode (auto-restarting cleanly on timeout/silence with backoff).
 *   Detects `"Hey Arsin"` / `"هی آرسین"` / `"آرسین"` (including one-shot commands!).
 * - **Stage 2 (Active Command Capture):** Plays a crisp acoustic chime, illuminates the live RMS
 *   waveform HUD, optionally speaks `"بله؟ گوش می‌کنم"` / `"Yes, listening"`, captures the command,
 *   executes it via `IntentsEngine`, and speaks confirmation via TTS!
 * - Also supports manual 1-tap Mic button / Steering Wheel Voice Key (`KEYCODE_VOICE_ASSIST`).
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
    private var consecutiveErrors = 0

    private val restartRunnable = Runnable {
        if (!destroyed && wakeEnabled && !inCommandMode) {
            beginRecognizerSession(commandMode = false)
        }
    }

    fun initTts() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                runCatching { tts?.language = Locale.US }
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Enables or disables continuous "Hey Arsin" hands-free background wake-word listening */
    fun setAlwaysOnWakeEnabled(enabled: Boolean, persian: Boolean) {
        preferPersian = persian
        wakeEnabled = enabled
        mainHandler.removeCallbacks(restartRunnable)
        if (!enabled) {
            if (!inCommandMode) destroyRecognizer()
            onWakeStateChanged(false, inCommandMode)
            return
        }
        if (!hasMicPermission() || !isSpeechRecognitionAvailable()) {
            onWakeStateChanged(false, false)
            return
        }
        consecutiveErrors = 0
        mainHandler.post {
            if (!inCommandMode) beginRecognizerSession(commandMode = false)
        }
    }

    /** Manually triggers Arsin active command listening (Mic tap / SWC button / after "Hey Arsin" wake) */
    fun startActiveCommandListening(persian: Boolean) {
        preferPersian = persian
        mainHandler.removeCallbacks(restartRunnable)
        playWakeChime()
        if (!hasMicPermission() || !isSpeechRecognitionAvailable()) {
            onWakeStateChanged(wakeEnabled, false)
            return
        }
        mainHandler.post {
            beginRecognizerSession(commandMode = true)
        }
    }

    fun stopAllListening() {
        mainHandler.removeCallbacks(restartRunnable)
        inCommandMode = false
        destroyRecognizer()
        onRmsLevel(0f)
        onWakeStateChanged(wakeEnabled, false)
        if (wakeEnabled && !destroyed) {
            mainHandler.postDelayed(restartRunnable, 900L)
        }
    }

    fun speak(text: String, persian: Boolean = false) {
        if (!ttsReady || text.isBlank()) return
        runCatching {
            val locale = if (persian) Locale("fa", "IR") else Locale.US
            val avail = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = locale
            } else {
                tts?.language = Locale.US
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "arsin_tts_${System.currentTimeMillis()}")
        }
    }

    private fun playWakeChime() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 140)
            mainHandler.postDelayed({ runCatching { tg.release() } }, 220L)
        }
    }

    private fun beginRecognizerSession(commandMode: Boolean) {
        if (destroyed) return
        destroyRecognizer()
        inCommandMode = commandMode
        onWakeStateChanged(wakeEnabled, commandMode)

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() ?: run {
            inCommandMode = false
            onWakeStateChanged(false, false)
            return
        }
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                consecutiveErrors = 0
                onWakeStateChanged(wakeEnabled, inCommandMode)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onRmsLevel(norm)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onRmsLevel(0f)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val text = matches.firstOrNull().orEmpty()
                if (text.isBlank()) return
                if (inCommandMode) {
                    onPartialText(text)
                } else {
                    // Instant wake-word check on partial hypotheses so "Hey Arsin" responds immediately!
                    val m = matches.asSequence().map { WakeWordMatcher.match(it) }.firstOrNull { it.triggered }
                    if (m != null && m.remainingCommand.isBlank()) {
                        // Wake word detected early; wait briefly for possible one-shot continuation in onResults
                        onPartialText("Hey Arsin...")
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = matches.firstOrNull().orEmpty()
                onRmsLevel(0f)
                if (inCommandMode) {
                    inCommandMode = false
                    onWakeStateChanged(wakeEnabled, false)
                    if (best.isNotBlank()) {
                        onCommandTranscript(best)
                    }
                    scheduleWakeRestart(1100L)
                } else {
                    // Check ALL recognition candidates for "Hey Arsin" / "هی آرسین"
                    val wakeMatch = matches.asSequence().map { WakeWordMatcher.match(it) }.firstOrNull { it.triggered }
                    if (wakeMatch != null) {
                        playWakeChime()
                        if (wakeMatch.remainingCommand.isNotBlank()) {
                            // One-shot command! Execute immediately without asking again
                            onWakeTriggered(wakeMatch.remainingCommand)
                            scheduleWakeRestart(1400L)
                        } else {
                            // Pure wake word ("Hey Arsin") -> announce & open active command capture!
                            onWakeTriggered(null)
                            mainHandler.postDelayed({
                                if (!destroyed) beginRecognizerSession(commandMode = true)
                            }, 450L)
                        }
                    } else {
                        scheduleWakeRestart(350L)
                    }
                }
            }

            override fun onError(error: Int) {
                onRmsLevel(0f)
                if (inCommandMode) {
                    inCommandMode = false
                    onWakeStateChanged(wakeEnabled, false)
                    scheduleWakeRestart(900L)
                } else {
                    // Normal silence/no-match errors restart quickly; recognizer busy/network backs off gently
                    val delayMs = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            consecutiveErrors = 0
                            350L
                        }
                        else -> {
                            consecutiveErrors = (consecutiveErrors + 1).coerceAtMost(8)
                            (800L * consecutiveErrors).coerceAtMost(6000L)
                        }
                    }
                    scheduleWakeRestart(delayMs)
                }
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
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, if (commandMode) 1500L else 1000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, if (commandMode) 1200L else 800L)
        }
        runCatching { sr.startListening(intent) }.onFailure {
            inCommandMode = false
            scheduleWakeRestart(2500L)
        }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (!destroyed && wakeEnabled && !inCommandMode) {
            mainHandler.postDelayed(restartRunnable, delayMs)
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
                if (persian) "من آرسین هستم! می‌توانید بگویید: حالت اسپرت، وضعیت ماشین، خطایابی کن، کارپلی، دما ۲۱ یا پخش موزیک."
                else "I'm Arsin! Try: Sport mode, car status, scan faults, open CarPlay, set temp 21, or play music."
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
        mainHandler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
