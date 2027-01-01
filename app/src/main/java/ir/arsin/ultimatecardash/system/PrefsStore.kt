package ir.arsin.ultimatecardash.system

import android.content.Context
import android.content.SharedPreferences
import ir.arsin.ultimatecardash.core.AddonModuleId
import ir.arsin.ultimatecardash.core.AutoNightMode
import ir.arsin.ultimatecardash.core.BodyCanProfile
import ir.arsin.ultimatecardash.core.CockpitLayoutTheme
import ir.arsin.ultimatecardash.core.DashAccentPreset
import ir.arsin.ultimatecardash.core.NavMapStyle
import ir.arsin.ultimatecardash.core.NavRouterProvider
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.OnScreenKnobsMode
import ir.arsin.ultimatecardash.core.SpeedometerStyle
import ir.arsin.ultimatecardash.core.SportDriveMode

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("arsin_car_dash_prefs", Context.MODE_PRIVATE)

    var darkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", true)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var accentPreset: DashAccentPreset
        get() = DashAccentPreset.fromId(prefs.getString("accent_preset", "emerald") ?: "emerald")
        set(value) = prefs.edit().putString("accent_preset", value.id).apply()

    var onScreenKnobsMode: OnScreenKnobsMode
        get() = OnScreenKnobsMode.fromId(prefs.getString("onscreen_knobs", "cockpit") ?: "cockpit")
        set(value) = prefs.edit().putString("onscreen_knobs", value.id).apply()

    var speedometerStyle: SpeedometerStyle
        get() = SpeedometerStyle.fromId(prefs.getString("speedo_style", "arc") ?: "arc")
        set(value) = prefs.edit().putString("speedo_style", value.id).apply()

    var persian: Boolean
        get() = prefs.getBoolean("persian", false)
        set(value) = prefs.edit().putBoolean("persian", value).apply()

    var metricUnits: Boolean
        get() = prefs.getBoolean("metric_units", true)
        set(value) = prefs.edit().putBoolean("metric_units", value).apply()

    var vehicleName: String
        get() = prefs.getString("vehicle_name", "Peugeot 206") ?: "Peugeot 206"
        set(value) = prefs.edit().putString("vehicle_name", value).apply()

    var obdProfile: ObdVehicleProfile
        get() = ObdVehicleProfile.fromId(prefs.getString("obd_profile", "206_tu5_crouse") ?: "206_tu5_crouse")
        set(value) = prefs.edit().putString("obd_profile", value.id).apply()

    var coolantAlertC: Int
        get() = prefs.getInt("coolant_alert_c", 101)
        set(value) = prefs.edit().putInt("coolant_alert_c", value).apply()

    var customDisplacementL: Float
        get() = prefs.getFloat("custom_disp_l", 1.587f)
        set(value) = prefs.edit().putFloat("custom_disp_l", value).apply()

    var volumetricEfficiencyPct: Int
        get() = prefs.getInt("ve_pct", 82)
        set(value) = prefs.edit().putInt("ve_pct", value).apply()

    var speedCorrectionPct: Int
        get() = prefs.getInt("speed_corr_pct", 0)
        set(value) = prefs.edit().putInt("speed_corr_pct", value).apply()

    var bodyCanProfile: BodyCanProfile
        get() = BodyCanProfile.fromId(prefs.getString("body_can_profile", "ecomux_crouse") ?: "ecomux_crouse")
        set(value) = prefs.edit().putString("body_can_profile", value.id).apply()

    var sportDriveMode: SportDriveMode
        get() = SportDriveMode.fromId(prefs.getString("sport_drive_mode", "sport") ?: "sport")
        set(value) = prefs.edit().putString("sport_drive_mode", value.id).apply()

    var vehicleMassKg: Int
        get() = prefs.getInt("veh_mass_kg", 1125)
        set(value) = prefs.edit().putInt("veh_mass_kg", value).apply()

    var redlineRpm: Int
        get() = prefs.getInt("veh_redline_rpm", 6500)
        set(value) = prefs.edit().putInt("veh_redline_rpm", value).apply()

    var shiftLightRpm: Int
        get() = prefs.getInt("veh_shift_rpm", 5900)
        set(value) = prefs.edit().putInt("veh_shift_rpm", value).apply()

    var drivetrainLossPct: Int
        get() = prefs.getInt("veh_dt_loss", 14)
        set(value) = prefs.edit().putInt("veh_dt_loss", value).apply()

    var octaneRon: Int
        get() = prefs.getInt("veh_octane_ron", 95)
        set(value) = prefs.edit().putInt("veh_octane_ron", value).apply()

    // Default OFF so fresh installs NEVER emit unexpected microphone wake activity until user opts in!
    var wakeWordEnabled: Boolean
        get() = prefs.getBoolean("hey_arsin_wake", false)
        set(value) = prefs.edit().putBoolean("hey_arsin_wake", value).apply()

    var wakeTemplateCsv: String
        get() = prefs.getString("hey_arsin_wake_tpl", "") ?: ""
        set(value) = prefs.edit().putString("hey_arsin_wake_tpl", value).apply()

    var savedPlacesJson: String
        get() = prefs.getString("nav_saved_places", "") ?: ""
        set(value) = prefs.edit().putString("nav_saved_places", value).apply()

    var cartoApiKey: String
        get() = prefs.getString("carto_api_key", "") ?: ""
        set(value) = prefs.edit().putString("carto_api_key", value.trim()).apply()

    var navMapStyle: NavMapStyle
        get() = NavMapStyle.fromId(prefs.getString("nav_map_style", NavMapStyle.CARTO_DARK_3D.id) ?: NavMapStyle.CARTO_DARK_3D.id)
        set(value) = prefs.edit().putString("nav_map_style", value.id).apply()

    var nav3dBuildings: Boolean
        get() = prefs.getBoolean("nav_3d_buildings", true)
        set(value) = prefs.edit().putBoolean("nav_3d_buildings", value).apply()

    var navRouterProvider: NavRouterProvider
        get() = NavRouterProvider.fromId(prefs.getString("nav_router_provider", NavRouterProvider.AUTO_MULTI.id) ?: NavRouterProvider.AUTO_MULTI.id)
        set(value) = prefs.edit().putString("nav_router_provider", value.id).apply()

    var neshanApiKey: String
        get() = prefs.getString("neshan_api_key", "") ?: ""
        set(value) = prefs.edit().putString("neshan_api_key", value.trim()).apply()

    var cockpitTheme: CockpitLayoutTheme
        get() = CockpitLayoutTheme.fromId(prefs.getString("cockpit_theme", CockpitLayoutTheme.GODWIT_CNC.id) ?: CockpitLayoutTheme.GODWIT_CNC.id)
        set(value) = prefs.edit().putString("cockpit_theme", value.id).apply()

    var uiFontScale: Float
        get() = prefs.getFloat("ui_font_scale", 1.08f).coerceIn(0.85f, 1.40f)
        set(value) = prefs.edit().putFloat("ui_font_scale", value.coerceIn(0.85f, 1.40f)).apply()

    var uiTouchScale: Float
        get() = prefs.getFloat("ui_touch_scale", 1.0f).coerceIn(0.90f, 1.25f)
        set(value) = prefs.edit().putFloat("ui_touch_scale", value.coerceIn(0.90f, 1.25f)).apply()

    var statusBarObdPinsCsv: String
        get() = prefs.getString("statusbar_obd_pins", "rpm,volts,weather") ?: "rpm,volts,weather"
        set(value) = prefs.edit().putString("statusbar_obd_pins", value).apply()

    var autoCheckUpdates: Boolean
        get() = prefs.getBoolean("auto_check_updates", true)
        set(value) = prefs.edit().putBoolean("auto_check_updates", value).apply()

    var dspEnabled: Boolean
        get() = prefs.getBoolean("dsp_enabled", true)
        set(value) = prefs.edit().putBoolean("dsp_enabled", value).apply()

    var dspBassPct: Int
        get() = prefs.getInt("dsp_bass", 35)
        set(value) = prefs.edit().putInt("dsp_bass", value).apply()

    var dspVirtPct: Int
        get() = prefs.getInt("dsp_virt", 25)
        set(value) = prefs.edit().putInt("dsp_virt", value).apply()

    var autoNightByClock: Boolean
        get() = prefs.getBoolean("auto_night_clock", false)
        set(value) = prefs.edit().putBoolean("auto_night_clock", value).apply()

    var autoNightMode: AutoNightMode
        get() {
            val saved = prefs.getString("auto_night_mode", null)
            return if (saved != null) AutoNightMode.fromId(saved)
            else if (autoNightByClock) AutoNightMode.FIXED_CLOCK else AutoNightMode.MANUAL
        }
        set(value) {
            prefs.edit()
                .putString("auto_night_mode", value.id)
                .putBoolean("auto_night_clock", value != AutoNightMode.MANUAL)
                .apply()
        }

    var customDockSlotsJson: String
        get() = prefs.getString("custom_dock_slots_json", "") ?: ""
        set(value) = prefs.edit().putString("custom_dock_slots_json", value).apply()

    var customMaintenanceJson: String
        get() = prefs.getString("custom_maintenance_json", "") ?: ""
        set(value) = prefs.edit().putString("custom_maintenance_json", value).apply()

    var downloadedOfflineRegionsCsv: String
        get() = prefs.getString("offline_regions_csv", "") ?: ""
        set(value) = prefs.edit().putString("offline_regions_csv", value).apply()

    var speedSensitiveVolume: Boolean
        get() = prefs.getBoolean("scv_enabled", true)
        set(value) = prefs.edit().putBoolean("scv_enabled", value).apply()

    var speedLimitAlertKmh: Int
        get() = prefs.getInt("speed_limit_kmh", 120)
        set(value) = prefs.edit().putInt("speed_limit_kmh", value).apply()

    var lowVoltageGuard: Boolean
        get() = prefs.getBoolean("low_volt_guard", true)
        set(value) = prefs.edit().putBoolean("low_volt_guard", value).apply()

    var autoPlayMediaOnBoot: Boolean
        get() = prefs.getBoolean("auto_play_boot", false)
        set(value) = prefs.edit().putBoolean("auto_play_boot", value).apply()

    var hapticOnScreenKnobs: Boolean
        get() = prefs.getBoolean("haptic_knobs", true)
        set(value) = prefs.edit().putBoolean("haptic_knobs", value).apply()

    var tripAKm: Float
        get() = prefs.getFloat("trip_a_km", 0.0f)
        set(value) = prefs.edit().putFloat("trip_a_km", value).apply()

    var tripBKm: Float
        get() = prefs.getFloat("trip_b_km", 0.0f)
        set(value) = prefs.edit().putFloat("trip_b_km", value).apply()

    fun isAddonEnabled(addon: AddonModuleId): Boolean =
        prefs.getBoolean("addon_${addon.id}", addon.defaultEnabled)

    fun setAddonEnabled(addon: AddonModuleId, enabled: Boolean) {
        prefs.edit().putBoolean("addon_${addon.id}", enabled).apply()
    }

    fun getEnabledAddons(): Set<AddonModuleId> =
        AddonModuleId.entries.filter { isAddonEnabled(it) }.toSet()

    fun getMaintenanceRemainingKm(id: String, defaultKm: Int): Int =
        prefs.getInt("maint_$id", defaultKm)

    fun setMaintenanceRemainingKm(id: String, km: Int) {
        prefs.edit().putInt("maint_$id", km).apply()
    }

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

    fun exportBackupJson(): String {
        val obj = org.json.JSONObject()
        prefs.all.forEach { (k, v) ->
            when (v) {
                is Boolean, is Int, is Long, is Float, is Double, is String -> obj.put(k, v)
            }
        }
        return obj.toString(2)
    }

    fun importBackupJson(raw: String): Boolean = runCatching {
        val obj = org.json.JSONObject(raw)
        val ed = prefs.edit()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = obj.get(k)) {
                is Boolean -> ed.putBoolean(k, v)
                is Int -> ed.putInt(k, v)
                is Long -> ed.putLong(k, v)
                is Double -> ed.putFloat(k, v.toFloat())
                is String -> ed.putString(k, v)
            }
        }
        ed.apply()
        true
    }.getOrDefault(false)

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
