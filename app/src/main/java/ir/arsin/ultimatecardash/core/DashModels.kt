package ir.arsin.ultimatecardash.core

import androidx.compose.runtime.Immutable

enum class DashAppId(val id: String, val labelEn: String, val labelFa: String, val inDock: Boolean = false) {
    HOME("home", "Cockpit", "داشبورد اصلی", inDock = true),
    NAV("nav", "Navigation", "مسیریابی", inDock = true),
    MEDIA("media", "Media", "موزیک", inDock = true),
    RADIO("radio", "Radio", "رادیو"),
    CLIMATE("climate", "Climate", "تهویه", inDock = true),
    PHONE("phone", "Phone", "تلفن", inDock = true),
    TPMS("tpms", "TPMS & Health", "لاستیک و سلامت"),
    TRIP("trip", "Trip & Fuel", "سفر و سوخت"),
    ENERGY("energy", "Energy & OBD", "انرژی و دیاگ"),
    DSP("dsp", "Audio DSP EQ", "اکولایزر DSP"),
    HUD("hud", "Night HUD", "هداپ شیشه (HUD)"),
    TRACK("track", "Track 0-100", "تست شتاب"),
    LEVEL("level", "Leveling", "شیب‌سنج"),
    TRAILS("trails", "GPX Trails", "مسیرهای GPX"),
    LIGHTS("lights", "Lighting", "چراغ‌ها"),
    AMBIENT("ambient", "Ambient RGB", "نور کابین"),
    CAMS("cams", "Cameras", "دوربین و دش‌کم"),
    WATER("water", "Water Tanks", "مخازن آب"),
    AIRCRAFT("aircraft", "Aircraft", "رادار پرواز"),
    SHIPS("ships", "Ships", "رادار دریایی"),
    WEATHER("weather", "Weather", "آب‌وهوا"),
    PICTURES("pictures", "Pictures", "گالری عکس"),
    VIDEOS("videos", "Videos", "ویدیو"),
    ANDROID_APPS("apps", "Android Apps", "اپ‌های اندروید"),
    SETTINGS("settings", "Settings", "تنظیمات")
}

enum class KnobScale { NONE, SPLIT, DOTS, SELECT, RAMP }

/** Controls how the tactile glowing rotary dials appear on the touchscreen */
enum class OnScreenKnobsMode(val id: String, val labelEn: String, val labelFa: String) {
    PINNED_COCKPIT("cockpit", "On-Screen in Cockpit", "ثابت در داشبورد اصلی"),
    ALWAYS_VISIBLE("always", "Floating Everywhere", "شناور در همه صفحات"),
    POPUP_ONLY("popup", "Tap Bottom Bar Only", "فقط با لمس نوار پایین");

    companion object {
        fun fromId(id: String): OnScreenKnobsMode = entries.firstOrNull { it.id == id } ?: PINNED_COCKPIT
    }
}

enum class SpeedometerStyle(val id: String, val labelEn: String, val labelFa: String) {
    MODERN_ARC("arc", "Modern Halo Arc", "کمان نئون مدرن"),
    DUAL_SPORT("sport", "Dual Sport Tach", "اسپرت دوگانه RPM"),
    MINIMAL_DIGITAL("digital", "Minimal Digital", "دیجیتال مینیمال");

    companion object {
        fun fromId(id: String): SpeedometerStyle = entries.firstOrNull { it.id == id } ?: MODERN_ARC
    }
}

/**
 * Built-in OBD-II Vehicle & ECU Profiles — includes dedicated Iranian Peugeot 206 (EcoMux) init strings
 * and exact TU5 (1.587L) / TU3 (1.360L) displacement for Speed-Density fuel consumption.
 */
enum class ObdVehicleProfile(
    val id: String,
    val shortName: String,
    val labelFa: String,
    val displacementLiters: Float,
    val initCommands: List<String>
) {
    PEUGEOT_206_TU5_CAN(
        id = "206_tu5_can",
        shortName = "206 Iranize TU5 · CAN",
        labelFa = "۲۰۶ ایرانیزه TU5 (اکوماکس CAN)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATAT1", "ATAL", "ATST32")
    ),
    PEUGEOT_206_TU3_CAN(
        id = "206_tu3_can",
        shortName = "206 Iranize TU3 · CAN",
        labelFa = "۲۰۶ ایرانیزه TU3 (اکوماکس CAN)",
        displacementLiters = 1.360f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATAT1", "ATAL", "ATST32")
    ),
    PEUGEOT_206_KWP_FAST(
        id = "206_kwp_fast",
        shortName = "206 ME7.4.4 / J34P · KWP",
        labelFa = "۲۰۶ بوش ME7.4.4/5 (KWP2000)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP5", "ATIIA13", "ATIB96", "ATST32")
    ),
    PEUGEOT_206_KWP_SLOW(
        id = "206_kwp_slow",
        shortName = "206 Legacy K-Line · Slow",
        labelFa = "۲۰۶ قدیمی خط K (Slow Init)",
        displacementLiters = 1.360f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP4", "ATSH8110F1", "ATIIA13")
    ),
    GENERIC_AUTO(
        id = "generic_auto",
        shortName = "Generic OBD-II Auto",
        labelFa = "عمومی خودکار (OBD-II Auto)",
        displacementLiters = 1.600f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP0")
    );

    companion object {
        fun fromId(id: String): ObdVehicleProfile = entries.firstOrNull { it.id == id } ?: PEUGEOT_206_TU5_CAN
    }
}

@Immutable
data class AudioDspState(
    val enabled: Boolean = true,
    val presetName: String = "Balanced",
    val bandsDb: List<Int> = listOf(2, 1, 0, 2, 3), // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val bassBoostPct: Int = 35,
    val virtualizerPct: Int = 25
)

@Immutable
data class HudMirrorState(
    val mirroredForWindshield: Boolean = true,
    val colorIndex: Int = 0, // 0=Emerald, 1=Cyan, 2=Amber, 3=Crimson
    val showRpmBar: Boolean = true,
    val showNavCue: Boolean = true
)

/** Optional plug-in hardware modules (0% CPU/RAM when disabled!) */
enum class AddonModuleId(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val hardwareEn: String,
    val hardwareFa: String,
    val defaultEnabled: Boolean
) {
    USB_ROTARY_DIALS(
        "usb_dials",
        "External USB Rotary Dials",
        "ولوم چرخان فیزیکی USB",
        "Waveshare Knob 1.8\" / Elecrow CrowPanel 1.28\" (Optional — On-Screen Haptic Knobs work standalone!)",
        "پشتیبانی از Waveshare Knob 1.8 و CrowPanel 1.28 (اختیاری — ولوم لمسی روی صفحه همیشه کار می‌کند)",
        false
    ),
    OBD_CAN_ADAPTER(
        "obd_can",
        "OBD-II Bluetooth / USB-CAN",
        "دیاگ بلوتوث OBD-II / CAN",
        "ELM327 Bluetooth SPP or CANable/ESP32 SLCAN (Optional — GPS speed & telemetry work standalone)",
        "اتصال به ELM327 بلوتوث یا مبدل USB-CAN (اختیاری — سرعت و تله‌متری با GPS داخلی کار می‌کند)",
        true
    ),
    BLE_TPMS(
        "ble_tpms",
        "TPMS Tire Pressure Sensors",
        "سنسور فشار باد لاستیک (TPMS)",
        "BLE 4-Wheel External/Internal TPMS Sensors (Optional — manual check & maintenance tracker included)",
        "سنسورهای بلوتوثی باد و دمای ۴ چرخ با هشدار کم‌بادی و داغ شدن لاستیک",
        true
    ),
    RTL_SDR_TUNER(
        "rtl_sdr",
        "RTL-SDR Radio / ADS-B / AIS",
        "دانگل رادیویی RTL-SDR",
        "Nooelec NESDR / RTL2832U USB Dongle (Optional — Native Head Unit MCU Radio works standalone)",
        "دانگل USB برای رادیو FM استریو، رادار هواپیما ADS-B و کشتی AIS (اختیاری)",
        false
    ),
    DASHCAM_LOOP(
        "dashcam",
        "Built-in Dashcam Loop Recorder",
        "دش‌کم (ضبط حلقه‌ای دوربین)",
        "Uses USB/Front camera via CameraX with emergency G-force clip lock (Optional)",
        "ضبط حلقه‌ای با دوربین جلو/USB و قفل خودکار فایل هنگام ضربه شدید",
        false
    ),
    CAN_AUX_AMBIENT(
        "can_aux",
        "External Aux Relays & RGB Bus",
        "ماژول رله چراغ‌ها و نورپردازی CAN",
        "TrailCurrent Torrent/Switchback/Tributary or ESP32 Relay Controller (Optional)",
        "کنترل رله چراغ‌های آفرود و نوار RGB کابین (کد 0x6F0) از طریق ESP32/CAN",
        false
    ),
    EXTERNAL_LLM(
        "ext_llm",
        "Local / LAN AI Voice LLM",
        "مدل زبانی هوش مصنوعی محلی",
        "Ollama / llama.cpp / OpenAI-compatible endpoint (Optional — offline voice commands work standalone)",
        "اتصال اختیاری به سرور LLM محلی (دستیار صوتی آفلاین بدون آن هم کار می‌کند)",
        false
    )
}

@Immutable
data class KnobState(
    val side: Int, // 0 = left, 1 = right
    val name: String,
    val label: String,
    val value: String,
    val unit: String = "",
    val sub: String = "",
    val hint: String = "",
    val colorName: String = "tx",
    val indicatorHex: Int = RingEngine.GREEN,
    val scale: KnobScale = KnobScale.NONE,
    val scaleSteps: Int = 0,
    val scalePos: Int = 0,
    val leds: List<RingEngine.Rgb> = List(5) { RingEngine.Rgb(0, 0, 0) }
)

@Immutable
data class TireReading(
    val position: String, // FL, FR, RL, RR
    val labelEn: String,
    val labelFa: String,
    val psi: Float,
    val tempC: Int,
    val batteryPct: Int = 92,
    val sensorBound: Boolean = false
)

@Immutable
data class DtcFaultCode(
    val code: String,
    val description: String,
    val severity: String // WARN | CRITICAL
)

@Immutable
data class MaintenanceItem(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val intervalKm: Int,
    val remainingKm: Int
)

@Immutable
data class TpmsAndHealthState(
    val tires: List<TireReading> = listOf(
        TireReading("FL", "Front Left", "جلو چپ", 33.2f, 29, 95),
        TireReading("FR", "Front Right", "جلو راست", 33.0f, 30, 91),
        TireReading("RL", "Rear Left", "عقب چپ", 32.5f, 28, 88),
        TireReading("RR", "Rear Right", "عقب راست", 32.8f, 28, 90)
    ),
    val useBarUnit: Boolean = false,
    val lowPsiThreshold: Float = 28.0f,
    val highTempThresholdC: Int = 65,
    val bleScanning: Boolean = false,
    val dtcCodes: List<DtcFaultCode> = emptyList(),
    val maintenance: List<MaintenanceItem> = listOf(
        MaintenanceItem("oil", "Engine Oil & Filter", "تعویض روغن و فیلتر", 8000, 3450),
        MaintenanceItem("brakes", "Brake Pads Check", "بازدید لنت ترمز", 25000, 11200),
        MaintenanceItem("air", "Air & Cabin Filter", "فیلتر هوا و کابین", 15000, 6800),
        MaintenanceItem("tires", "Tire Rotation & Balance", "جابجایی و بالانس لاستیک", 12000, 4900)
    )
)

@Immutable
data class TripComputerState(
    val tripAKm: Float = 142.6f,
    val tripBKm: Float = 1284.0f,
    val drivingMinutes: Int = 94,
    val avgSpeedKmh: Float = 54.2f,
    val maxSpeedKmh: Float = 112.0f,
    val elevationGainM: Int = 485,
    val avgFuelLPer100: Float = 7.8f,
    val estRangeKm: Int = 460,
    val speedSparkline: List<Float> = listOf(22f, 45f, 68f, 84f, 92f, 76f, 64f, 88f, 102f, 82f, 58f, 72f)
)

@Immutable
data class SmartAutomationState(
    val vehicleName: String = "Arsin GT",
    val autoNightByClock: Boolean = true,
    val nightStartHour: Int = 19,
    val nightEndHour: Int = 6,
    val speedSensitiveVolume: Boolean = true,
    val speedLimitAlertKmh: Int = 120, // 0 = off
    val lowVoltageGuardEnabled: Boolean = true,
    val lowVoltageThreshold: Float = 11.8f,
    val autoPlayMediaOnBoot: Boolean = false,
    val hapticOnScreenKnobs: Boolean = true
)

@Immutable
data class FmStation(
    val freqMhz: Float,
    val callSign: String,
    val genre: String,
    val radioText: String,
    val signal: Float
)

@Immutable
data class MediaTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uriString: String,
    val isUsb: Boolean = false
)

@Immutable
data class MediaFileItem(
    val id: Long,
    val name: String,
    val uriString: String,
    val sizeMb: Float,
    val durationMs: Long = 0L,
    val isUsb: Boolean = false
)

@Immutable
data class RadarTarget(
    val id: String,
    val callsign: String,
    val subtitle: String,
    val altitudeFt: Int,
    val speedKts: Int,
    val distanceNm: Float,
    val bearingDeg: Float
)

@Immutable
data class GpxTrail(
    val id: String,
    val name: String,
    val distanceKm: Float,
    val pointsCount: Int,
    val colorHex: Int,
    val visible: Boolean = true,
    val filePath: String = ""
)

@Immutable
data class NavPlaceResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val distanceKm: Float
)

@Immutable
data class RouteSummary(
    val destinationName: String,
    val distanceKm: Float,
    val etaMinutes: Int,
    val nextManeuver: String,
    val nextStreet: String,
    val nextDistMeters: Int,
    val coordinates: List<Pair<Double, Double>> = emptyList()
)

@Immutable
data class AuxLightChannel(
    val id: Int,
    val nameEn: String,
    val nameFa: String,
    val on: Boolean = false,
    val brightness: Int = 100, // 0..100
    val amps: Float = 0f
)

@Immutable
data class ClimateState(
    val leftTempC: Int = 21,
    val rightTempC: Int = 22,
    val syncZones: Boolean = true,
    val fanLevel: Int = 2, // 0=Off, 1=Auto, 2..6=1..5, 7=Max
    val airModeIndex: Int = 0, // 0=Face, 1=Bi, 2=Feet, 3=Defrost
    val acOn: Boolean = true,
    val recircOn: Boolean = false,
    val frontDefrost: Boolean = false,
    val rearDefrost: Boolean = false,
    val leftSeatHeat: Int = 0, // 0..3
    val rightSeatHeat: Int = 0,
    val outsideTempC: Int = 22,
    val camperSetpointC: Int = 20
)

@Immutable
data class VehicleObdState(
    val connected: Boolean = false,
    val transport: String = "Standby (GPS Active)",
    val adapterChipInfo: String = "Not Connected",
    val profile: ObdVehicleProfile = ObdVehicleProfile.PEUGEOT_206_TU5_CAN,
    val rpm: Int = 820,
    val speedKmh: Int = 0,
    val coolantTempC: Int = 88,
    val batteryVolts: Float = 13.8f,
    val throttlePct: Int = 14,
    val engineLoadPct: Int = 24,
    val mapKpa: Int = 34,
    val iatC: Int = 31,
    val timingAdvanceDeg: Float = 12.5f,
    val stftPct: Float = 1.6f,
    val ltftPct: Float = -0.8f,
    val o2Volts: Float = 0.45f,
    val instantFuelLh: Float = 0.8f,
    val instantFuelLPer100: Float = 7.4f,
    val fuelPct: Int = 74,
    val houseBatterySoc: Int = 86,
    val solarWatts: Int = 240,
    val loadWatts: Int = 115,
    val shorePower: Boolean = false,
    val freshWaterPct: Int = 78,
    val grayWaterPct: Int = 32,
    val blackWaterPct: Int = 18,
    val waterPumpOn: Boolean = false,
    val gear: String = "P" // P, R, N, D
)

@Immutable
data class LevelState(
    val pitchDeg: Float = 0.0f,
    val rollDeg: Float = 0.0f,
    val pitchOffset: Float = 0.0f,
    val rollOffset: Float = 0.0f,
    val usingRealSensor: Boolean = false
)

@Immutable
data class TrackTelemetryState(
    val armed: Boolean = false,
    val running: Boolean = false,
    val currentSpeedKmh: Float = 0f,
    val peakSpeedKmh: Float = 0f,
    val currentG: Float = 0f,
    val peakG: Float = 0f,
    val elapsedSec: Float = 0f,
    val zeroToSixtySec: Float? = null,
    val zeroToHundredSec: Float? = null,
    val quarterMileSec: Float? = null,
    val bestZeroToHundredSec: Float? = null,
    val speedHistory: List<Float> = emptyList()
)

@Immutable
data class GpsState(
    val hasFix: Boolean = false,
    val lat: Double = 35.6892,
    val lon: Double = 51.3890,
    val speedKmh: Float = 0f,
    val bearingDeg: Float = 0f,
    val altitudeM: Float = 1190f,
    val satellites: Int = 0
)

@Immutable
data class InstalledAndroidApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean
)

@Immutable
data class DebloatCandidate(
    val packageName: String,
    val label: String,
    val category: String,
    val isInstalled: Boolean,
    val isDisabled: Boolean,
    val isProtectedMcu: Boolean
)

@Immutable
data class KioskOptimizerState(
    val isDefaultHomeLauncher: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val isRootAvailable: Boolean = false,
    val kioskLockActive: Boolean = false,
    val autoStartOnBoot: Boolean = true,
    val keepScreenOn: Boolean = true,
    val immersiveFullscreen: Boolean = true,
    val detectedHeadUnitPlatform: String = "Generic Android",
    val totalRamMb: Int = 0,
    val availRamMb: Int = 0,
    val debloatCandidates: List<DebloatCandidate> = emptyList(),
    val lastActionMessage: String = ""
)

@Immutable
data class ContactEntry(
    val name: String,
    val number: String,
    val favorite: Boolean = false
)

@Immutable
data class DashUiState(
    val darkTheme: Boolean = true,
    val accentPreset: DashAccentPreset = DashAccentPreset.EMERALD,
    val persian: Boolean = false,
    val metricUnits: Boolean = true,
    val onScreenKnobsMode: OnScreenKnobsMode = OnScreenKnobsMode.PINNED_COCKPIT,
    val speedometerStyle: SpeedometerStyle = SpeedometerStyle.MODERN_ARC,
    val enabledAddons: Set<AddonModuleId> = AddonModuleId.entries.filter { it.defaultEnabled }.toSet(),
    val activeApp: DashAppId = DashAppId.HOME,
    val launcherOpen: Boolean = false,
    val launcherSelectedIndex: Int = 0,
    val safetyNoticeVisible: Boolean = false,
    val knobPanelSide: Int = -1, // -1 closed, 0 left, 1 right
    val screenDimPercent: Int = 100, // 25..100
    val screenBlackout: Boolean = false,
    val volumeLevel: Int = 55, // 0..100
    val muted: Boolean = false,
    val volumeHudVisible: Boolean = false,
    val activeAudioSource: String = "Media",
    val toastMessage: String = "",
    val alertMessage: String = "",
    val speedWarningActive: Boolean = false,
    val assistantListening: Boolean = false,
    val assistantTranscript: String = "",
    val assistantReply: String = "",
    val llmEndpointUrl: String = "",
    val parkSafetyLockEnabled: Boolean = false,
    val dashcamRecording: Boolean = false,
    val leftDialConnected: Boolean = false,
    val rightDialConnected: Boolean = false,
    val leftKnob: KnobState = KnobState(0, "Volume", "VOLUME", "55", "%", "Media", "Press · Mute / Hold · Voice"),
    val rightKnob: KnobState = KnobState(1, "Cockpit", "GAUGE", "ARC", "", "Style", "Press · Gauge / Hold · Theme"),
    val gps: GpsState = GpsState(),
    val obd: VehicleObdState = VehicleObdState(),
    val obdTerminalLines: List<String> = listOf(
        "Arsin OBD-II Terminal Ready · Select Peugeot 206 Iranize profile & connect ELM327 v1.5 (PIC18F25K80)",
        "Quick Sniffer commands: ATI · ATSP6 · ATH1 · ATCAF0 · ATMA"
    ),
    val dsp: AudioDspState = AudioDspState(),
    val hud: HudMirrorState = HudMirrorState(),
    val tpms: TpmsAndHealthState = TpmsAndHealthState(),
    val trip: TripComputerState = TripComputerState(),
    val smartRules: SmartAutomationState = SmartAutomationState(),
    val climate: ClimateState = ClimateState(),
    val level: LevelState = LevelState(),
    val track: TrackTelemetryState = TrackTelemetryState(),
    val ambientHue: Float = 132f,
    val ambientSat: Float = 0.8f,
    val ambientBrightness: Int = 80,
    val ambientOn: Boolean = true,
    val auxLights: List<AuxLightChannel> = listOf(
        AuxLightChannel(0, "Roof Light Bar", "لایت‌بار سقف", false, 100, 0f),
        AuxLightChannel(1, "Camp Flood", "پروژکتور کمپ", false, 80, 0f),
        AuxLightChannel(2, "Rock Lights", "نور زیرشاسی", true, 65, 1.8f),
        AuxLightChannel(3, "Awning Strip", "نور سایبان", false, 70, 0f),
        AuxLightChannel(4, "Cabin Dome", "چراغ سقفی", true, 90, 0.9f),
        AuxLightChannel(5, "Air Compressor", "کمپرسور باد", false, 100, 0f)
    ),
    val radioFreqMhz: Float = 94.7f,
    val radioPlaying: Boolean = false,
    val radioStations: List<FmStation> = defaultFmStations(),
    val tracks: List<MediaTrack> = emptyList(),
    val currentTrackIndex: Int = 0,
    val isMusicPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val photos: List<MediaFileItem> = emptyList(),
    val videos: List<MediaFileItem> = emptyList(),
    val activeVideoUri: String? = null,
    val videoFullscreen: Boolean = false,
    val mapZoom: Double = 14.5,
    val mapHeadingUp: Boolean = true,
    val map3dTilt: Boolean = false,
    val mapStyleDarkAuto: Boolean = true,
    val offlineTilesPath: String = "",
    val searchResults: List<NavPlaceResult> = emptyList(),
    val activeRoute: RouteSummary? = null,
    val gpxTrails: List<GpxTrail> = emptyList(),
    val recordingTrail: Boolean = false,
    val recordedTrailKm: Float = 0f,
    val aircraftTargets: List<RadarTarget> = defaultAircraftTargets(),
    val shipTargets: List<RadarTarget> = defaultShipTargets(),
    val contacts: List<ContactEntry> = defaultContacts(),
    val inCallName: String? = null,
    val inCallSeconds: Int = 0,
    val activeCameraSlot: Int = 0, // 0=Rear, 1=Front, 2=Left, 3=Right
    val showParkingLines: Boolean = true,
    val androidApps: List<InstalledAndroidApp> = emptyList(),
    val kiosk: KioskOptimizerState = KioskOptimizerState(),
    val wifiSsid: String = "",
    val btConnectedDevice: String = ""
)

fun defaultFmStations() = listOf(
    FmStation(88.5f, "RADIO 1", "News / Talk", "Live Traffic & City Update", 0.92f),
    FmStation(91.3f, "CLASSIC", "Classical", "Symphony No. 9 · Dvořák", 0.78f),
    FmStation(94.7f, "GODWIT FM", "Road Trip", "Long Haul Home · Stereo RDS", 1.00f),
    FmStation(97.1f, "METRO", "News", "Weather & Highway Report", 0.65f),
    FmStation(101.9f, "ROCK FM", "Rock", "Canyon Lines · Red Mesa", 0.95f),
    FmStation(104.3f, "AVAL FM", "Pop / Hits", "Drive Time Mix", 0.84f),
    FmStation(106.7f, "NIGHT FM", "Electronic", "Midnight Highway", 0.71f)
)

fun defaultAircraftTargets() = listOf(
    RadarTarget("730A1B", "IRA712", "A320 · THR → MHD", 14200, 312, 8.4f, 42f),
    RadarTarget("731C22", "QSM1204", "B738 · SYZ → THR", 11800, 275, 12.1f, 165f),
    RadarTarget("734F09", "EP-ARS", "C172 · Local VFR", 6200, 108, 5.3f, 290f),
    RadarTarget("8964B1", "UAE971", "B77W · DXB → IKA", 26000, 448, 22.8f, 198f),
    RadarTarget("4BA9E0", "THY874", "A321 · IST → IKA", 19500, 385, 18.6f, 318f)
)

fun defaultShipTargets() = listOf(
    RadarTarget("422019001", "PERSIAN STAR", "Cargo · 142 m", 0, 13, 4.2f, 210f),
    RadarTarget("422084210", "HORMUZ PILOT", "Pilot Vessel · 24 m", 0, 19, 1.9f, 128f),
    RadarTarget("422110455", "CASPIAN WIND", "Tanker · 180 m", 0, 11, 7.6f, 340f),
    RadarTarget("422900112", "MARINA ONE", "Pleasure Craft · 18 m", 0, 8, 3.1f, 75f)
)

fun defaultContacts() = listOf(
    ContactEntry("Home", "+982100000000", favorite = true),
    ContactEntry("Roadside Assist", "112", favorite = true),
    ContactEntry("Ali", "+989120000001", favorite = true),
    ContactEntry("Sara", "+989120000002", favorite = false)
)
