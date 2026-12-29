package ir.arsin.ultimatecardash.core

import androidx.compose.runtime.Immutable

enum class DashAppId(val id: String, val labelEn: String, val labelFa: String, val inDock: Boolean = false) {
    NAV("nav", "Navigation", "مسیریابی", inDock = true),
    TRAILS("trails", "Trails", "مسیرهای GPX"),
    MEDIA("media", "Media", "موزیک", inDock = true),
    RADIO("radio", "Radio", "رادیو", inDock = true),
    AIRCRAFT("aircraft", "Aircraft", "رادار پرواز"),
    SHIPS("ships", "Ships", "رادار دریایی"),
    WEATHER("weather", "Weather", "آب‌وهوا"),
    CLIMATE("climate", "Climate", "تهویه", inDock = true),
    PHONE("phone", "Phone", "تلفن", inDock = true),
    ENERGY("energy", "Energy & OBD", "انرژی و دیاگ"),
    WATER("water", "Water Tanks", "مخازن آب"),
    LEVEL("level", "Leveling", "تراز شیب"),
    TRACK("track", "Track", "تست شتاب"),
    LIGHTS("lights", "Lighting", "چراغ‌ها"),
    AMBIENT("ambient", "Ambient", "نور کابین"),
    CAMS("cams", "Cameras", "دوربین‌ها"),
    PICTURES("pictures", "Pictures", "گالری عکس"),
    VIDEOS("videos", "Videos", "ویدیو"),
    ANDROID_APPS("apps", "Android Apps", "اپ‌های اندروید"),
    SETTINGS("settings", "Settings", "تنظیمات")
}

enum class KnobScale { NONE, SPLIT, DOTS, SELECT, RAMP }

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
    val transport: String = "Demo", // Demo | Bluetooth ELM327 | USB CAN/SLCAN
    val rpm: Int = 820,
    val speedKmh: Int = 0,
    val coolantTempC: Int = 88,
    val batteryVolts: Float = 13.8f,
    val throttlePct: Int = 14,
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
    val lat: Double = 35.6892, // Default Tehran (overridden immediately on GPS fix)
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
    val persian: Boolean = false,
    val metricUnits: Boolean = true,
    val activeApp: DashAppId = DashAppId.NAV,
    val launcherOpen: Boolean = false,
    val launcherSelectedIndex: Int = 0,
    val safetyNoticeVisible: Boolean = false,
    val knobPanelSide: Int = -1, // -1 closed, 0 left, 1 right
    val screenDimPercent: Int = 100, // 20..100
    val screenBlackout: Boolean = false,
    val volumeLevel: Int = 55, // 0..100
    val muted: Boolean = false,
    val volumeHudVisible: Boolean = false,
    val activeAudioSource: String = "Media",
    val toastMessage: String = "",
    val alertMessage: String = "",
    val assistantListening: Boolean = false,
    val assistantTranscript: String = "",
    val assistantReply: String = "",
    val llmEndpointUrl: String = "",
    val parkSafetyLockEnabled: Boolean = false,
    val leftDialConnected: Boolean = false,
    val rightDialConnected: Boolean = false,
    val leftKnob: KnobState = KnobState(0, "Volume", "VOLUME", "55", "%", "Media", "Press · Mute / Hold · Voice"),
    val rightKnob: KnobState = KnobState(1, "Map Zoom", "ZOOM", "15", "", "North Up", "Press · Recenter / Hold · 3D"),
    val gps: GpsState = GpsState(),
    val obd: VehicleObdState = VehicleObdState(),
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
