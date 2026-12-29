package ir.arsin.ultimatecardash.hardware

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
 * Lightweight Android Voice Assistant ("Hey Peregrine" / SWC PTT button):
 * Uses native Android SpeechRecognizer + TextToSpeech + offline IntentsEngine,
 * with optional OpenAI/Ollama-compatible local/LAN LLM endpoint fallback.
 */
class VoiceAssistantEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun initTts() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                runCatching { tts?.language = Locale.US }
            }
        }
    }

    fun speak(text: String, persian: Boolean = false) {
        if (!ttsReady || text.isBlank()) return
        runCatching {
            val locale = if (persian) Locale("fa", "IR") else Locale.US
            if (tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = locale
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "godwit_tts_${System.currentTimeMillis()}")
        }
    }

    fun startListening(persian: Boolean) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onFinalTranscript(if (persian) "حالت شب" else "Navigate to Tehran")
            return
        }
        stopListening()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() = onListeningChanged(false)
                override fun onError(error: Int) = onListeningChanged(false)
                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!best.isNullOrBlank()) onFinalTranscript(best)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!p.isNullOrBlank()) onPartialText(p)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (persian) "fa-IR" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { recognizer?.startListening(intent) }.onFailure { onListeningChanged(false) }
    }

    fun stopListening() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.destroy()
        }
        recognizer = null
        onListeningChanged(false)
    }

    fun queryOptionalLlm(endpointUrl: String, prompt: String, onAnswer: (String) -> Unit) {
        if (endpointUrl.isBlank()) {
            onAnswer("I can help with directions, calls, music, radio, climate, and lights.")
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
                            put(JSONObject().put("role", "system").put("content", "You are Peregrine, a concise in-car assistant. Reply in 1-2 short sentences."))
                            put(JSONObject().put("role", "user").put("content", prompt))
                        }
                    )
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val json = JSONObject(raw)
                json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
            }.getOrElse {
                "Offline voice assistant active. Try: navigate, play music, radio, lights, or climate."
            }
            onAnswer(reply)
        }
    }

    fun release() {
        stopListening()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
