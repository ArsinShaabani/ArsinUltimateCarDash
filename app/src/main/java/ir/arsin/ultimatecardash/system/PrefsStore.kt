package ir.arsin.ultimatecardash.system

import android.content.Context
import android.content.SharedPreferences

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("arsin_car_dash_prefs", Context.MODE_PRIVATE)

    var darkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", true)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var persian: Boolean
        get() = prefs.getBoolean("persian", false)
        set(value) = prefs.edit().putBoolean("persian", value).apply()

    var metricUnits: Boolean
        get() = prefs.getBoolean("metric_units", true)
        set(value) = prefs.edit().putBoolean("metric_units", value).apply()

    var kioskLockRequested: Boolean
        get() = prefs.getBoolean("kiosk_lock", false)
        set(value) = prefs.edit().putBoolean("kiosk_lock", value).apply()

    var autoStartOnBoot: Boolean
        get() = prefs.getBoolean("auto_start_boot", true)
        set(value) = prefs.edit().putBoolean("auto_start_boot", value).apply()

    var keepScreenOn: Boolean
        get() = prefs.getBoolean("keep_screen_on", true)
        set(value) = prefs.edit().putBoolean("keep_screen_on", value).apply()

    var immersiveFullscreen: Boolean
        get() = prefs.getBoolean("immersive_fullscreen", true)
        set(value) = prefs.edit().putBoolean("immersive_fullscreen", value).apply()

    var showSafetyNoticeOnBoot: Boolean
        get() = prefs.getBoolean("safety_notice", false)
        set(value) = prefs.edit().putBoolean("safety_notice", value).apply()

    var parkSafetyLock: Boolean
        get() = prefs.getBoolean("park_safety_lock", false)
        set(value) = prefs.edit().putBoolean("park_safety_lock", value).apply()

    var pitchZeroOffset: Float
        get() = prefs.getFloat("pitch_zero", 0f)
        set(value) = prefs.edit().putFloat("pitch_zero", value).apply()

    var rollZeroOffset: Float
        get() = prefs.getFloat("roll_zero", 0f)
        set(value) = prefs.edit().putFloat("roll_zero", value).apply()

    var bestZeroToHundredSec: Float
        get() = prefs.getFloat("best_0_100", -1f)
        set(value) = prefs.edit().putFloat("best_0_100", value).apply()

    var llmEndpointUrl: String
        get() = prefs.getString("llm_endpoint", "") ?: ""
        set(value) = prefs.edit().putString("llm_endpoint", value).apply()

    var offlineTilesPath: String
        get() = prefs.getString("offline_tiles_path", "") ?: ""
        set(value) = prefs.edit().putString("offline_tiles_path", value).apply()

    var kioskEscapePin: String
        get() = prefs.getString("kiosk_pin", "1234") ?: "1234"
        set(value) = prefs.edit().putString("kiosk_pin", value).apply()

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
