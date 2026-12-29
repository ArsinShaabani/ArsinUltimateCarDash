package ir.arsin.ultimatecardash.core

/**
 * Port of TrailCurrent Godwit's `hmi/qml/Intents.js` with added Persian (FA) voice commands,
 * theme/climate/lights/kiosk commands, and offline zero-latency regex matching.
 */
sealed class VoiceIntent {
    data class Directions(val place: String) : VoiceIntent()
    data object EndRoute : VoiceIntent()
    data class Call(val contact: String) : VoiceIntent()
    data class Music(val query: String = "", val shuffle: Boolean = false) : VoiceIntent()
    data class Radio(val freqMhz: Float? = null, val preset: Int? = null) : VoiceIntent()
    data object Mute : VoiceIntent()
    data object Unmute : VoiceIntent()
    data class SetDarkTheme(val dark: Boolean) : VoiceIntent()
    data class OpenApp(val appId: String) : VoiceIntent()
    data class SetClimateTemp(val tempC: Int) : VoiceIntent()
    data class ToggleAllLights(val on: Boolean) : VoiceIntent()
}

object IntentsEngine {

    private val NAV_EN = listOf(
        Regex("^(?:directions?|route|navigation)\\s+(?:to|for)\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^(?:navigate|drive|take me|go|head)\\s+(?:to|towards?)\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^(?:find|search for|where is)\\s+(?:the\\s+)?(?:nearest\\s+)?(.+)$", RegexOption.IGNORE_CASE)
    )

    private val NAV_FA = listOf(
        Regex("^(?:مسیریابی|برو|مسیر|راهنمایی)\\s+(?:به|تا|سمت)?\\s*(.+)$")
    )

    private val CALL_EN = listOf(
        Regex("^(?:call|phone|dial|ring)\\s+(.+)$", RegexOption.IGNORE_CASE)
    )

    private val CALL_FA = listOf(
        Regex("^(?:زنگ بزن به|تماس با|تماس بگیر با)\\s+(.+)$")
    )

    private val FM_REGEX = Regex("(?:fm|radio|رادیو|موج)\\s*(\\d{2,3}(?:\\.\\d)?)", RegexOption.IGNORE_CASE)
    private val PRESET_REGEX = Regex("(?:preset|station|کانال|ایستگاه)\\s*(\\d)", RegexOption.IGNORE_CASE)
    private val TEMP_REGEX = Regex("(?:temp|temperature|climate|دما|کولر|بخاری).*?(\\d{2})", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): VoiceIntent? {
        val s = rawInput.trim()
            .removePrefix("hey peregrine").removePrefix("Hey Peregrine")
            .removePrefix("های پرگرین").removePrefix("سلام ماشین")
            .trim(',', '.', '!', '?', ' ')
        if (s.isEmpty()) return null
        val lower = s.lowercase()

        // Mute / Unmute
        if (lower in listOf("mute", "mute music", "mute the music", "silence", "سایلنت", "بیصدا", "بی صدا", "صدا رو قطع کن")) {
            return VoiceIntent.Mute
        }
        if (lower in listOf("unmute", "turn the sound back on", "sound on", "صدا رو وصل کن", "باصدا")) {
            return VoiceIntent.Unmute
        }

        // End navigation
        if (Regex("^(?:cancel|stop|end)\\s+(?:the\\s+)?(?:route|navigation)$", RegexOption.IGNORE_CASE).matches(s)
            || lower.contains("لغو مسیر") || lower.contains("توقف مسیریابی")
        ) {
            return VoiceIntent.EndRoute
        }

        // Theme switch
        if (lower.contains("dark mode") || lower.contains("night mode") || lower.contains("حالت شب") || lower.contains("تم تیره")) {
            return VoiceIntent.SetDarkTheme(true)
        }
        if (lower.contains("light mode") || lower.contains("day mode") || lower.contains("حالت روز") || lower.contains("تم روشن")) {
            return VoiceIntent.SetDarkTheme(false)
        }

        // Lights
        if (lower.contains("lights on") || lower.contains("turn on lights") || lower.contains("چراغ ها روشن") || lower.contains("چراغها روشن")) {
            return VoiceIntent.ToggleAllLights(true)
        }
        if (lower.contains("lights off") || lower.contains("turn off lights") || lower.contains("چراغ ها خاموش") || lower.contains("چراغها خاموش")) {
            return VoiceIntent.ToggleAllLights(false)
        }

        // Climate temp
        TEMP_REGEX.find(s)?.let { m ->
            val t = m.groupValues[1].toIntOrNull()
            if (t != null && t in 16..30) return VoiceIntent.SetClimateTemp(t)
        }

        // Radio
        FM_REGEX.find(s)?.let { m ->
            val f = m.groupValues[1].toFloatOrNull()
            if (f != null && f in 87.5f..108.0f) return VoiceIntent.Radio(freqMhz = f)
        }
        PRESET_REGEX.find(s)?.let { m ->
            val p = m.groupValues[1].toIntOrNull()
            if (p != null && p in 1..9) return VoiceIntent.Radio(preset = p)
        }
        if (lower == "radio" || lower == "play radio" || lower == "رادیو") {
            return VoiceIntent.Radio()
        }

        // Navigation
        for (rx in NAV_EN + NAV_FA) {
            rx.matchEntire(s)?.let { m ->
                val place = m.groupValues[1].trim()
                if (place.isNotEmpty()) return VoiceIntent.Directions(place)
            }
        }

        // Phone call
        for (rx in CALL_EN + CALL_FA) {
            rx.matchEntire(s)?.let { m ->
                val who = m.groupValues[1].trim()
                if (who.isNotEmpty()) return VoiceIntent.Call(who)
            }
        }

        // Music
        if (lower.startsWith("shuffle") || lower.startsWith("play") || lower.startsWith("پخش") || lower.startsWith("آهنگ")) {
            val shuffle = lower.contains("shuffle") || lower.contains("تصادفی")
            val cleaned = s
                .replace(Regex("^(?:shuffle|play|put on|پخش کن|پخش|آهنگ)\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*(?:on shuffle|shuffled|my library|my music|music|songs|تصادفی)$", RegexOption.IGNORE_CASE), "")
                .trim()
            return VoiceIntent.Music(query = cleaned, shuffle = shuffle)
        }

        // Quick open app commands
        val appKeywords = mapOf(
            "camera" to "cams", "دوربین" to "cams",
            "track" to "track", "شتاب" to "track",
            "level" to "level", "تراز" to "level",
            "energy" to "energy", "باتری" to "energy", "obd" to "energy",
            "weather" to "weather", "آب و هوا" to "weather",
            "settings" to "settings", "تنظیمات" to "settings",
            "ambient" to "ambient", "نورپردازی" to "ambient"
        )
        for ((kw, appId) in appKeywords) {
            if (lower.contains(kw)) return VoiceIntent.OpenApp(appId)
        }

        return null
    }
}
