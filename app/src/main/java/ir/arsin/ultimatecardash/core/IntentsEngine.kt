package ir.arsin.ultimatecardash.core

/**
 * Wake-Word & Bilingual (Persian + English) Voice Intent Engine for **"Hey Arsin" (`هی آرسین`)**.
 * Supports:
 * - Natural wake phrases ("Hey Arsin", "Arsin", "هی آرسین", "آرسین", "سلام آرسین")
 * - One-shot commands ("Hey Arsin open sport mode" / "هی آرسین برو حالت اسپرت")
 * - Two-step dialogue ("Hey Arsin" -> "Yes, I'm listening" -> command)
 * - Live car telemetry readout, full 28-app navigation, drive modes, diagnostics, volume, climate, lights, & OTA updates!
 */
sealed class VoiceIntent {
    data class Directions(val place: String) : VoiceIntent()
    data object EndRoute : VoiceIntent()
    data class Call(val contact: String) : VoiceIntent()
    data class Music(val query: String = "", val shuffle: Boolean = false) : VoiceIntent()
    data class Radio(val freqMhz: Float? = null, val preset: Int? = null) : VoiceIntent()
    data object Mute : VoiceIntent()
    data object Unmute : VoiceIntent()
    data class VolumeDelta(val deltaPct: Int) : VoiceIntent()
    data class VolumeSet(val levelPct: Int) : VoiceIntent()
    data class SetDarkTheme(val dark: Boolean) : VoiceIntent()
    data class OpenApp(val appId: String) : VoiceIntent()
    data class SetClimateTemp(val tempC: Int) : VoiceIntent()
    data class ToggleAllLights(val on: Boolean) : VoiceIntent()
    data class SetDriveMode(val modeId: String) : VoiceIntent()
    data object ReadVehicleStatus : VoiceIntent()
    data object ScanDiagnostics : VoiceIntent()
    data object CheckUpdates : VoiceIntent()
}

/**
 * Detects "Hey Arsin" / "هی آرسین" wake phrases (including common ASR phonetic variants of "Arsin")
 * and splits out any trailing one-shot command cleanly.
 */
object WakeWordMatcher {
    data class MatchResult(val triggered: Boolean, val remainingCommand: String)

    private val WAKE_PREFIXES = listOf(
        // English & ASR phonetic variations of "Arsin"
        Regex("^(?:hey|hi|ok|okay|hello|yo)?\\s*(?:arsin|arseen|arsine|arson|arsen|arcene|arscene|arcin|arsing)[,\\s:!?-]*", RegexOption.IGNORE_CASE),
        // Legacy Godwit compatibility
        Regex("^(?:hey|hi|ok)?\\s*peregrine[,\\s:!?-]*", RegexOption.IGNORE_CASE),
        // Persian wake phrases
        Regex("^(?:هی|های|سلام|اوکی|بگو|ای)?\\s*(?:آرسین|ارسین|آرسن|ارسن|ماشین)[،,\\s:!?-]*")
    )

    private val WAKE_ANYWHERE = Regex(
        "(?:hey\\s+arsin|hi\\s+arsin|ok\\s+arsin|hey\\s+arson|hey\\s+arsine|\\barsin\\b|هی\\s*آرسین|های\\s*آرسین|سلام\\s*آرسین|آرسین|ارسین)",
        RegexOption.IGNORE_CASE
    )

    fun match(rawSpeech: String): MatchResult {
        val text = rawSpeech.trim()
        if (text.isEmpty()) return MatchResult(false, "")
        for (rx in WAKE_PREFIXES) {
            val m = rx.find(text)
            if (m != null && m.value.isNotBlank()) {
                val remainder = text.substring(m.range.last + 1).trim(',', '،', '.', '!', '?', ' ')
                return MatchResult(true, remainder)
            }
        }
        val any = WAKE_ANYWHERE.find(text)
        if (any != null) {
            val remainder = text.substring(any.range.last + 1).trim(',', '،', '.', '!', '?', ' ')
            return MatchResult(true, remainder)
        }
        return MatchResult(false, "")
    }
}

object IntentsEngine {

    private val NAV_EN = listOf(
        Regex("^(?:directions?|route|navigation)\\s+(?:to|for)\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^(?:navigate|drive|take me|go|head)\\s+(?:to|towards?)\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^(?:find|search for|where is)\\s+(?:the\\s+)?(?:nearest\\s+)?(.+)$", RegexOption.IGNORE_CASE)
    )

    private val NAV_FA = listOf(
        Regex("^(?:مسیریابی|مسیریاب|برو|مسیر|راهنمایی)\\s+(?:به|تا|سمت)?\\s*(.+)$")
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
    private val VOL_NUM_REGEX = Regex("(?:volume|صدا|ولوم).*?(\\d{1,3})", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): VoiceIntent? {
        val wake = WakeWordMatcher.match(rawInput)
        val s = (if (wake.triggered) wake.remainingCommand else rawInput)
            .trim(',', '،', '.', '!', '?', ' ')
        if (s.isEmpty()) return null
        val lower = s.lowercase()

        // Volume controls
        if (lower.contains("volume up") || lower.contains("louder") || lower.contains("صدا رو زیاد") || lower.contains("صدا زیاد") || lower.contains("ولوم بالا")) {
            return VoiceIntent.VolumeDelta(+12)
        }
        if (lower.contains("volume down") || lower.contains("quieter") || lower.contains("صدا رو کم") || lower.contains("صدا کم") || lower.contains("ولوم پایین")) {
            return VoiceIntent.VolumeDelta(-12)
        }
        VOL_NUM_REGEX.find(s)?.let { m ->
            val v = m.groupValues[1].toIntOrNull()
            if (v != null && v in 0..100) return VoiceIntent.VolumeSet(v)
        }

        // Mute / Unmute
        if (lower in listOf("mute", "mute music", "mute the music", "silence", "سایلنت", "بیصدا", "بی صدا", "صدا رو قطع کن", "خفه")) {
            return VoiceIntent.Mute
        }
        if (lower in listOf("unmute", "turn the sound back on", "sound on", "صدا رو وصل کن", "باصدا")) {
            return VoiceIntent.Unmute
        }

        // Drive Modes (ECO / STREET / SPORT / SPORT+ TUNED)
        if (lower.contains("sport plus") || lower.contains("sport+") || lower.contains("اسپرت پلاس") || lower.contains("تیون") || lower.contains("tuned mode")) {
            return VoiceIntent.SetDriveMode("sport_plus")
        }
        if (lower.contains("sport mode") || lower.contains("حالت اسپرت") || lower == "اسپرت" || lower == "sport") {
            return VoiceIntent.SetDriveMode("sport")
        }
        if (lower.contains("eco mode") || lower.contains("حالت اکو") || lower.contains("اقتصادی")) {
            return VoiceIntent.SetDriveMode("eco")
        }
        if (lower.contains("street mode") || lower.contains("normal mode") || lower.contains("حالت شهری") || lower.contains("حالت عادی")) {
            return VoiceIntent.SetDriveMode("street")
        }

        // Live Car Status & Diagnostics Voice Queries
        if (lower.contains("car status") || lower.contains("engine temp") || lower.contains("coolant") ||
            lower.contains("وضعیت ماشین") || lower.contains("دمای آب") || lower.contains("ولتاژ باتری") || lower.contains("سلامت ماشین")
        ) {
            return VoiceIntent.ReadVehicleStatus
        }
        if (lower.contains("scan fault") || lower.contains("scan dtc") || lower.contains("check engine") ||
            lower.contains("خطایابی") || lower.contains("اسکن خطا") || lower.contains("دیاگ بزن")
        ) {
            return VoiceIntent.ScanDiagnostics
        }
        if (lower.contains("check update") || lower.contains("update app") || lower.contains("آپدیت") || lower.contains("بروزرسانی")) {
            return VoiceIntent.CheckUpdates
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

        // Phone call
        for (rx in CALL_EN + CALL_FA) {
            rx.matchEntire(s)?.let { m ->
                val who = m.groupValues[1].trim()
                if (who.isNotEmpty()) return VoiceIntent.Call(who)
            }
        }

        // Quick open app commands (checked before generic "برو به" navigation!)
        val appKeywords = mapOf(
            "carplay" to "carplay", "کارپلی" to "carplay", "ایرپلی" to "carplay", "airplay" to "carplay",
            "diag" to "diag", "دیاگ" to "diag", "عیب یابی" to "diag",
            "dyno" to "sport", "داینو" to "sport", "اسپرت" to "sport",
            "hud" to "hud", "هداپ" to "hud",
            "equalizer" to "dsp", "اکولایزر" to "dsp", "dsp" to "dsp",
            "tpms" to "tpms", "باد لاستیک" to "tpms",
            "camera" to "cams", "دوربین" to "cams",
            "track" to "track", "شتاب" to "track",
            "level" to "level", "تراز" to "level",
            "energy" to "energy", "انرژی" to "energy", "obd" to "energy",
            "weather" to "weather", "آب و هوا" to "weather",
            "settings" to "settings", "تنظیمات" to "settings",
            "ambient" to "ambient", "نورپردازی" to "ambient",
            "home" to "home", "داشبورد" to "home", "خانه" to "home"
        )
        for ((kw, appId) in appKeywords) {
            if (lower.contains(kw)) return VoiceIntent.OpenApp(appId)
        }

        // Navigation
        for (rx in NAV_EN + NAV_FA) {
            rx.matchEntire(s)?.let { m ->
                val place = m.groupValues[1].trim()
                if (place.isNotEmpty()) return VoiceIntent.Directions(place)
            }
        }

        // Music
        if (lower.startsWith("shuffle") || lower.startsWith("play") || lower.startsWith("پخش") || lower.startsWith("آهنگ") || lower.startsWith("موزیک")) {
            val shuffle = lower.contains("shuffle") || lower.contains("تصادفی")
            val cleaned = s
                .replace(Regex("^(?:shuffle|play|put on|پخش کن|پخش|آهنگ|موزیک)\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*(?:on shuffle|shuffled|my library|my music|music|songs|تصادفی)$", RegexOption.IGNORE_CASE), "")
                .trim()
            return VoiceIntent.Music(query = cleaned, shuffle = shuffle)
        }

        return null
    }
}
