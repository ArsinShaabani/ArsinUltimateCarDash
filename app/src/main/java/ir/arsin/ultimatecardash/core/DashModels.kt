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
    DIAG("diag", "Persian Diag Pro", "دیاگ تخصصی فارسی", inDock = false),
    CARPLAY("carplay", "CarPlay Hub", "اپل کارپلی بی‌سیم", inDock = false),
    SPORT("sport", "Sport & Tune", "اسپرت و تیونینگ", inDock = false),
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
 * Built-in OBD-II Vehicle & ECU Profiles — comprehensive Iranian & French Peugeot 206 variants,
 * IKCO/Saipa models, and Generic OBD-II with exact displacement & ELM327 AT init sequences.
 */
enum class ObdVehicleProfile(
    val id: String,
    val brand: String,
    val shortName: String,
    val labelFa: String,
    val engineSpec: String,
    val ecuHint: String,
    val displacementLiters: Float,
    val initCommands: List<String>
) {
    PEUGEOT_206_TU5_CROUSE(
        id = "206_tu5_crouse",
        brand = "Peugeot 206",
        shortName = "206 T5/SD (TU5) · EcoMux Crouse",
        labelFa = "پژو ۲۰۶ تیپ ۵ / SD (TU5) · اکوماکس کروز CAN",
        engineSpec = "TU5 1.6L 16V",
        ecuHint = "EasyU 2.5/2.6 · Crouse · SSAT (CAN 500k)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATAT1", "ATAL", "ATST32")
    ),
    PEUGEOT_206_TU5_SP(
        id = "206_tu5_sp",
        brand = "Peugeot 206",
        shortName = "206 T5/SD (TU5) · Sazeh Pouyesh",
        labelFa = "پژو ۲۰۶ تیپ ۵ / SD (TU5) · سازه‌پویش CAN",
        engineSpec = "TU5 1.6L 16V",
        ecuHint = "SP-MUX · MAW / West · Bosch (CAN 500k)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATAT1", "ATAL", "ATST32")
    ),
    PEUGEOT_206_TU5_ME17(
        id = "206_tu5_me17",
        brand = "Peugeot 206",
        shortName = "206 / 207i (TU5) · Bosch ME17/7.4.9",
        labelFa = "پژو ۲۰۶ / ۲۰۷i (TU5) · بوش ME17 / ME7.4.9",
        engineSpec = "TU5 / TU5P 1.6L",
        ecuHint = "Bosch ME17.9.71 · ME7.4.9 (ISO 15765 CAN)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATST32")
    ),
    PEUGEOT_206_TU5_ME744(
        id = "206_tu5_me744",
        brand = "Peugeot 206",
        shortName = "206 T5/6 (TU5) · Bosch ME7.4.4/5",
        labelFa = "پژو ۲۰۶ تیپ ۵ / ۶ (TU5) · بوش ME7.4.4/5 (KWP)",
        engineSpec = "TU5 1.6L 16V",
        ecuHint = "Bosch ME7.4.4 · ME7.4.5 (KWP2000 Fast)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP5", "ATIIA13", "ATIB96", "ATST32")
    ),
    PEUGEOT_206_TU3_CAN(
        id = "206_tu3_can",
        brand = "Peugeot 206",
        shortName = "206 T2/3 (TU3) · EcoMux CAN",
        labelFa = "پژو ۲۰۶ تیپ ۲ / ۳ (TU3) · ایرانیزه اکوماکس CAN",
        engineSpec = "TU3 1.4L 8V",
        ecuHint = "EasyU · SSAT · Crouse · SP (CAN 500k)",
        displacementLiters = 1.360f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATAT1", "ATAL", "ATST32")
    ),
    PEUGEOT_206_TU3_ME744(
        id = "206_tu3_me744",
        brand = "Peugeot 206",
        shortName = "206 T2/3 (TU3) · Bosch ME7.4.4/5",
        labelFa = "پژو ۲۰۶ تیپ ۲ / ۳ (TU3) · بوش ME7.4.4/5 (KWP)",
        engineSpec = "TU3 1.4L 8V",
        ecuHint = "Bosch ME7.4.4 · ME7.4.5 (KWP2000 Fast)",
        displacementLiters = 1.360f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP5", "ATIIA13", "ATIB96", "ATST32")
    ),
    PEUGEOT_206_TU3_J34P(
        id = "206_tu3_j34p",
        brand = "Peugeot 206",
        shortName = "206 T2 (TU3) · J34P / S2000 / LZNF",
        labelFa = "پژو ۲۰۶ تیپ ۲ (TU3) · والئو J34P / ساژم S2000",
        engineSpec = "TU3 1.4L 8V",
        ecuHint = "Valeo J34P · Sagem S2000 · LZNF (KWP Slow)",
        displacementLiters = 1.360f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP4", "ATSH8110F1", "ATIIA13", "ATST32")
    ),
    PEUGEOT_207I(
        id = "peugeot_207i",
        brand = "IKCO",
        shortName = "Peugeot 207i (TU5 / TU5P) · CAN",
        labelFa = "پژو ۲۰۷i (TU5 / TU5P) · شبکه CAN",
        engineSpec = "TU5 / TU5P 1.6L",
        ecuHint = "EcoMux Crouse · Bosch ME17 (CAN 500k)",
        displacementLiters = 1.587f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATSH7E0", "ATAL", "ATST32")
    ),
    IKCO_PARS_DENA(
        id = "ikco_pars_dena",
        brand = "IKCO",
        shortName = "Pars / Samand / Dena (EF7 / XU7)",
        labelFa = "پارس / سمند / دنا (EF7 / XU7 / TU5)",
        engineSpec = "1.6L - 1.8L",
        ecuHint = "Bosch ME7.4.9 · EasyU · Siemens (Auto/CAN)",
        displacementLiters = 1.645f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP0", "ATAL", "ATST32")
    ),
    SAIPA_M15(
        id = "saipa_m15",
        brand = "Saipa",
        shortName = "Tiba / Quick / Saina / Shahin",
        labelFa = "تیبا / کوییک / ساینا / شاهین (سایپا)",
        engineSpec = "M15 1.5L",
        ecuHint = "Sazeh Pouyesh · Siemens · Bosch (CAN/KWP)",
        displacementLiters = 1.503f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP0", "ATAL", "ATST32")
    ),
    GENERIC_CAN_500(
        id = "generic_can_500",
        brand = "Universal",
        shortName = "Universal Modern CAN (500k)",
        labelFa = "خودروهای مدرن CAN 500k (عمومی)",
        engineSpec = "1.6L - 2.0L",
        ecuHint = "ISO 15765-4 CAN 11-bit 500 kbps",
        displacementLiters = 1.800f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP6", "ATAL")
    ),
    GENERIC_AUTO(
        id = "generic_auto",
        brand = "Universal",
        shortName = "Generic OBD-II Auto-Detect",
        labelFa = "شناسایی خودکار (همه خودروها)",
        engineSpec = "Any OBD-II",
        ecuHint = "Automatic Protocol Search (ATSP0)",
        displacementLiters = 1.600f,
        initCommands = listOf("ATZ", "ATE0", "ATL0", "ATSP0")
    );

    companion object {
        fun fromId(id: String): ObdVehicleProfile = entries.firstOrNull { it.id == id } ?: PEUGEOT_206_TU5_CROUSE
    }
}

enum class BtObdTransportType { BLE, CLASSIC_SPP }

@Immutable
data class BtObdDeviceItem(
    val name: String,
    val address: String,
    val transport: BtObdTransportType,
    val rssi: Int = 0,
    val isRecommendedObd: Boolean = false
)

@Immutable
data class DiagReadinessState(
    val milOn: Boolean = false,
    val dtcCountFromMil: Int = 0,
    val misfireReady: Boolean = true,
    val fuelSystemReady: Boolean = true,
    val catalystReady: Boolean = true,
    val o2SensorReady: Boolean = true
)

@Immutable
data class FreezeFrameSnapshot(
    val dtcTrigger: String = "--",
    val rpm: Int = 0,
    val speedKmh: Int = 0,
    val coolantC: Int = 0,
    val loadPct: Int = 0
)

@Immutable
data class CarDiagState(
    val bleScanning: Boolean = false,
    val discoveredDevices: List<BtObdDeviceItem> = emptyList(),
    val activeProtocolDesc: String = "Not Connected",
    val vin: String = "--",
    val calibrationId: String = "--",
    val supportedPidsCount: Int = 0,
    val confirmedDtcs: List<DtcFaultCode> = emptyList(),
    val pendingDtcs: List<DtcFaultCode> = emptyList(),
    val permanentDtcs: List<DtcFaultCode> = emptyList(),
    val readiness: DiagReadinessState = DiagReadinessState(),
    val freezeFrame: FreezeFrameSnapshot? = null,
    val probingProtocol: Boolean = false,
    val lastProbeReport: String = "",
    val coolantAlertC: Int = 101,
    val customDisplacementL: Float = 1.587f,
    val volumetricEfficiencyPct: Int = 82,
    val speedCorrectionPct: Int = 0,
    val editModeUnlocked: Boolean = false,
    val fastPollEnabled: Boolean = false,
    val lastUdsResponse: String = ""
)

enum class BodyCanProfile(val id: String, val labelFa: String, val labelEn: String) {
    PSA_CAN2004_206("psa_can2004", "پژو ۲۰۶ / ۲۰۷ شبکه PSA CAN2004 (BSI)", "PSA CAN2004 (206/207 BSI)"),
    ECOMUX_CROUSE_206("ecomux_crouse", "پژو ۲۰۶ ایرانیزه اکوماکس کروز (BCM)", "206 EcoMux Crouse (BCM)"),
    ECOMUX_SP_206("ecomux_sp", "پژو ۲۰۶ ایرانیزه سازه‌پویش (SP-MUX)", "206 Sazeh Pouyesh (CBM)"),
    HEADUNIT_CANBUS("headunit_box", "کنباس باکس مانیتور (Raise / Hiworld)", "Head Unit Canbus Box");

    companion object {
        fun fromId(id: String): BodyCanProfile = entries.firstOrNull { it.id == id } ?: ECOMUX_CROUSE_206
    }
}

@Immutable
data class LearnedCanRule(
    val signalKey: String, // e.g. "DOOR_FL", "DOOR_FR", "TRUNK", "OUTSIDE_TEMP", "AC_ON", "SWC_VOL_UP"
    val labelFa: String,
    val canIdHex: String,
    val byteIndex: Int,
    val bitMask: Int
)

@Immutable
data class VehicleBodyState(
    val profile: BodyCanProfile = BodyCanProfile.ECOMUX_CROUSE_206,
    val sourceLabel: String = "آماده دریافت (CAN + Canbus Box)",
    val frontLeftDoorOpen: Boolean = false,
    val frontRightDoorOpen: Boolean = false,
    val rearLeftDoorOpen: Boolean = false,
    val rearRightDoorOpen: Boolean = false,
    val trunkOpen: Boolean = false,
    val hoodOpen: Boolean = false,
    val outsideTempC: Float = 22.0f,
    val acCompressorOn: Boolean = true,
    val acAutoMode: Boolean = false,
    val acBlowerLevel: Int = 2,
    val handbrakeEngaged: Boolean = true,
    val seatbeltUnfastened: Boolean = false,
    val headlightsOn: Boolean = false,
    val highBeamOn: Boolean = false,
    val leftTurnOn: Boolean = false,
    val rightTurnOn: Boolean = false,
    val reverseActive: Boolean = false,
    val lastSwcCommand: String = "--",
    val lastDecodedFrame: String = "--",
    val decodedFramesCount: Int = 0,
    val learningActive: Boolean = false,
    val learningHint: String = "",
    val learnedRules: List<LearnedCanRule> = emptyList(),
    val doorPopupVisible: Boolean = false
) {
    val anyDoorOpen: Boolean
        get() = frontLeftDoorOpen || frontRightDoorOpen || rearLeftDoorOpen || rearRightDoorOpen || trunkOpen || hoodOpen
}

enum class CarPlayMode(val id: String, val labelFa: String, val labelEn: String) {
    ARSIN_CARPLAY("arsin_carplay", "ArsinCarPlay (بدون چیپ · اپ مکمل)", "ArsinCarPlay (Chip-less Companion)"),
    NATIVE_CHIP("native", "مانیتور دارای چیپ (ZLINK / TLink)", "Native MFi Chip (ZLINK / TLink)"),
    USB_CARLINKIT("carlinkit", "دانگل USB Carlinkit (H.264)", "Carlinkit USB Dongle (H.264)"),
    MIRACAST_MIRROR("miracast", "میرورکست و کست بی‌سیم", "Miracast & Wireless Cast")
}

/** Auto Day/Night theme policy (Manual, GPS Astronomical Sunrise/Sunset, or Fixed Clock 19:00-06:00) */
enum class AutoNightMode(val id: String, val labelFa: String, val labelEn: String) {
    MANUAL("manual", "دستی", "Manual"),
    SUNRISE_SUNSET_GPS("solar_gps", "طلوع و غروب خورشید (GPS)", "GPS Sunrise / Sunset"),
    FIXED_CLOCK("clock", "ساعتی (۱۹ تا ۶)", "Clock (19:00–06:00)");

    companion object {
        fun fromId(id: String): AutoNightMode = entries.firstOrNull { it.id == id } ?: MANUAL
    }
}

/** Customizable Bottom Dock Shortcut Slot (either built-in DashAppId or any installed Android package!) */
@Immutable
data class DockSlotItem(
    val type: String, // "builtin" | "android"
    val targetId: String, // DashAppId.id or Android packageName
    val labelFa: String,
    val labelEn: String
)

fun defaultDockSlots(): List<DockSlotItem> = listOf(
    DockSlotItem("builtin", DashAppId.HOME.id, DashAppId.HOME.labelFa, DashAppId.HOME.labelEn),
    DockSlotItem("builtin", DashAppId.NAV.id, DashAppId.NAV.labelFa, DashAppId.NAV.labelEn),
    DockSlotItem("builtin", DashAppId.MEDIA.id, DashAppId.MEDIA.labelFa, DashAppId.MEDIA.labelEn),
    DockSlotItem("builtin", DashAppId.CARPLAY.id, DashAppId.CARPLAY.labelFa, DashAppId.CARPLAY.labelEn),
    DockSlotItem("builtin", DashAppId.SPORT.id, DashAppId.SPORT.labelFa, DashAppId.SPORT.labelEn),
    DockSlotItem("builtin", DashAppId.DIAG.id, DashAppId.DIAG.labelFa, DashAppId.DIAG.labelEn)
)

/** Real-time OSM Road Hazard (speed camera, speed bump, toll booth) */
@Immutable
data class RoadHazard(
    val id: Long,
    val type: String, // "camera" | "bump" | "toll"
    val lat: Double,
    val lon: Double,
    val labelFa: String,
    val maxSpeedKmh: Int = 0
)

@Immutable
data class RoadSafetyState(
    val roadSpeedLimitKmh: Int = 0, // 0 = unknown
    val nearestHazard: RoadHazard? = null,
    val nearestHazardDistM: Int = 0,
    val cachedHazardsCount: Int = 0,
    val lastFetchLabel: String = ""
)

@Immutable
data class OfflineRegionPreset(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double,
    val minZoom: Int,
    val maxZoom: Int,
    val approxSizeMb: Int
)

@Immutable
data class OfflineMapState(
    val downloading: Boolean = false,
    val activeRegionId: String = "",
    val activeRegionName: String = "",
    val downloadedTiles: Int = 0,
    val totalTiles: Int = 0,
    val cacheSizeMb: Float = 0f,
    val downloadedRegionIds: Set<String> = emptySet(),
    val statusText: String = "آماده دانلود نقشه آفلاین شهرها و جاده‌های ایران"
)

/** Live External Media / Chinese Head Unit Bluetooth AVRCP Metadata */
@Immutable
data class ExternalMediaMetadata(
    val active: Boolean = false,
    val sourceLabel: String = "",
    val packageName: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val isBluetoothAvrcp: Boolean = false,
    val albumArtBytes: ByteArray? = null,
    val artSeq: Int = 0
)

/** StradaOS-inspired visual cockpit layout themes selectable from the live Theme Gallery */
enum class CockpitLayoutTheme(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val subtitleFa: String,
    val badgeColorHex: Long
) {
    GODWIT_CNC("godwit_cnc", "Godwit CNC Dials", "کاکپیت CNC ۲۴-نگینه", "دو ولوم چرخان ۲۴-نگینه + سرعت‌سنج + مینی‌مپ زنده", 0xFF7BC96A),
    STRADA_ARCO("strada_arco", "Arco Sport Trail", "آرکو اسپرت (الهام از StradaOS)", "سرعت‌سنج کمان نوری بزرگ در مرکز + کارت‌های شیشه‌ای", 0xFF48E6FE),
    CRISTAL_GLASS("cristal_glass", "Cristal Full-Map", "کریستال نقشه تمام‌صفحه", "مسیر زنده در پس‌زمینه زیر کارت‌های شیشه‌ای شناور", 0xFF38BDF8),
    CARBONO_CAR("carbono_car", "Carbono Telemetry", "کاربونو تله‌متری خودرو", "نمای زنده بدنه ۲۰۶ و سنسورهای موتور، باتری و باد", 0xFFFF9800),
    AURORA_CLOCK("aurora_clock", "Aurora Minimal", "شفق مینیمال و ساعت درشت", "پس‌زمینه شفق قطبی + ساعت بزرگ و موزیک خوانا در شب", 0xFFA855F7),
    EXECUTIVE_SPLIT("executive_split", "Executive Big-Font", "اسپلیت درشت رانندگی", "کارت‌های فوق‌درشت ۲-ستونه با حداقل حواس‌پرتی در جاده", 0xFF10B981);

    companion object {
        fun fromId(id: String): CockpitLayoutTheme = entries.firstOrNull { it.id == id } ?: GODWIT_CNC
    }
}

/** Selectable 5-Provider Automotive Routing Engine (never stuck on a single blocked OSRM server!) */
enum class NavRouterProvider(val id: String, val labelFa: String, val labelEn: String) {
    AUTO_MULTI("auto", "خودکار ۵-موتوره (Valhalla + BRouter + OSRM + نشان)", "Auto 5-Engine Fallback"),
    VALHALLA("valhalla", "Valhalla OSM (پیشنهادی · بدون نیاز به OSRM)", "Valhalla OSM"),
    BROUTER("brouter", "BRouter آلمان (بسیار پایدار)", "BRouter Fast Car"),
    OSRM("osrm", "OSRM کلاسیک + سرور آلمان", "OSRM Classic"),
    NESHAN("neshan", "نشان ایران (با کلید API رایگان نشان)", "Neshan Iran API");

    companion object {
        fun fromId(id: String): NavRouterProvider = entries.firstOrNull { it.id == id } ?: AUTO_MULTI
    }
}

@Immutable
data class CallLogEntry(
    val name: String,
    val number: String,
    val type: Int, // 1=Incoming, 2=Outgoing, 3=Missed
    val timeLabel: String,
    val durationSec: Int
)

@Immutable
data class LiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val postTimeMs: Long,
    val isCall: Boolean = false
)

@Immutable
data class CarPlayHubState(
    val mode: CarPlayMode = CarPlayMode.ARSIN_CARPLAY,
    val arsinCarPlayInstalled: Boolean = false,
    val arsinCarPlayPackage: String? = null,
    val arsinCarPlayLabel: String? = null,
    val nativeAppName: String? = null,
    val nativeAppPackage: String? = null,
    val externalAndroidAutoName: String? = null,
    val externalAndroidAutoPkg: String? = null,
    val miracastPeers: List<String> = emptyList(),
    val miracastScanning: Boolean = false,
    val miracastStatus: String = "آماده اتصال بی‌سیم Miracast / Wi-Fi Direct",
    val carlinkitConnected: Boolean = false,
    val carlinkitDeviceInfo: String = "دانگل متصل نیست (VID 0x1314)",
    val carlinkitStreaming: Boolean = false,
    val logs: List<String> = listOf(
        "مرکز اتصال CarPlay & Cast v3.3 آماده — ArsinCarPlay (بدون چیپ)، چیپ سخت‌افزاری ZLINK/TLink، دانگل USB Carlinkit و Miracast واقعی"
    )
)

@Immutable
data class AppUpdateState(
    val currentVersion: String = "3.0.0",
    val latestVersion: String = "",
    val updateAvailable: Boolean = false,
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgressPct: Int = 0,
    val apkAssetName: String = "",
    val apkDownloadUrl: String = "",
    val apkSizeMb: Float = 0f,
    val releaseNotes: String = "",
    val downloadedApkPath: String = "",
    val statusText: String = "آماده بررسی آپدیت از GitHub Releases",
    val errorMessage: String = "",
    val bannerDismissed: Boolean = false
)

enum class SportDriveMode(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val subtitleFa: String,
    val defaultShiftRpm: Int,
    val accentHex: Long
) {
    ECO("eco", "ECO", "اکو (اقتصادی)", "کمترین مصرف سوخت و تعویض دنده نرم", 2600, 0xFF7BC96A),
    STREET("street", "STREET", "شهری استاندارد", "تعادل کامل قدرت، مصرف و سلامت موتور", 4800, 0xFF48E6FE),
    SPORT("sport", "SPORT", "اسپرت", "واکنش سریع OBD، شیفت‌لایت و داینوی زنده", 5900, 0xFFFF9800),
    SPORT_PLUS_TUNED("sport_plus", "SPORT+ TUNED", "اسپرت پلاس (تیون)", "مخصوص خودروهای ریمپ و تیون‌شده · جدول AFR/ناک و ردلاین بالا", 6800, 0xFFFF3B5C);

    companion object {
        fun fromId(id: String): SportDriveMode = entries.firstOrNull { it.id == id } ?: SPORT
    }
}

@Immutable
data class DynoPoint(
    val rpm: Int,
    val whp: Float,
    val torqueNm: Float
)

@Immutable
data class TuningMapCell(
    val rpmBandIdx: Int, // 0..5 (1500, 2500, 3500, 4500, 5500, 6500+)
    val mapBandIdx: Int, // 0..4 (30, 50, 70, 85, 100+ kPa)
    val avgFuelTrimPct: Float = 0f,
    val avgTimingDeg: Float = 0f,
    val samples: Int = 0
)

@Immutable
data class SportTuneState(
    val driveMode: SportDriveMode = SportDriveMode.SPORT,
    val vehicleMassKg: Int = 1125, // Peugeot 206 TU5 + driver
    val dragCoeffCd: Float = 0.33f,
    val frontalAreaM2: Float = 2.01f,
    val drivetrainLossPct: Int = 14,
    val redlineRpm: Int = 6500,
    val shiftLightRpm: Int = 5900,
    val octaneRon: Int = 95,
    val finalDriveRatio: Float = 4.063f,
    val liveWhp: Float = 0f,
    val liveBhp: Float = 0f,
    val liveTorqueNm: Float = 0f,
    val peakWhp: Float = 94.2f,
    val peakBhp: Float = 109.5f,
    val peakTorqueNm: Float = 142.0f,
    val peakHpRpm: Int = 5800,
    val saeCorrectionFactor: Float = 1.01f,
    val estimatedAfr: Float = 14.6f,
    val lambdaValue: Float = 0.99f,
    val liveVePct: Float = 82.0f,
    val knockRetardRiskPct: Int = 0,
    val ecoScore: Int = 86,
    val longitudinalG: Float = 0f,
    val lateralG: Float = 0f,
    val peakAccelG: Float = 0.42f,
    val peakBrakeG: Float = 0.78f,
    val peakLateralG: Float = 0.56f,
    val sixtyToHundredSec: Float? = null,
    val hundredToTwoHundredSec: Float? = null,
    val eighthMileSec: Float? = null,
    val brake100To0Meters: Float? = null,
    val dynoCurve: List<DynoPoint> = defaultPeugeot206DynoBaseline(),
    val tuningMap: List<TuningMapCell> = defaultTuningMapCells(),
    val csvLoggingActive: Boolean = false,
    val csvSamplesLogged: Int = 0,
    val lastCsvPath: String = ""
)

fun defaultPeugeot206DynoBaseline(): List<DynoPoint> = listOf(
    DynoPoint(1500, 18f, 108f),
    DynoPoint(2500, 36f, 126f),
    DynoPoint(3500, 56f, 138f),
    DynoPoint(4200, 72f, 142f),
    DynoPoint(5000, 86f, 136f),
    DynoPoint(5800, 94.2f, 124f),
    DynoPoint(6400, 89f, 106f)
)

fun defaultTuningMapCells(): List<TuningMapCell> {
    val cells = mutableListOf<TuningMapCell>()
    val baselineTrims = arrayOf(
        floatArrayOf(-0.8f, 0.4f, 1.2f, 1.8f, 2.5f, 3.1f),
        floatArrayOf(-0.4f, 0.9f, 1.6f, 2.2f, 3.4f, 4.2f),
        floatArrayOf(0.6f, 1.4f, 2.1f, 3.2f, 5.4f, 6.2f),
        floatArrayOf(1.2f, 2.4f, 3.8f, 5.8f, 7.6f, 8.4f),
        floatArrayOf(2.0f, 3.5f, 5.2f, 7.4f, 10.6f, 11.4f)
    )
    for (r in 0..5) {
        for (m in 0..4) {
            cells.add(
                TuningMapCell(
                    rpmBandIdx = r,
                    mapBandIdx = m,
                    avgFuelTrimPct = baselineTrims[m][r],
                    avgTimingDeg = (12f + r * 3.8f - m * 2.4f).coerceIn(4f, 36f),
                    samples = 1
                )
            )
        }
    }
    return cells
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
    val progress: Float = 0.55f, // 0f..1f exact normalized level driving the 24 circular bezel LED gems & OLED arc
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
    val descriptionFa: String = "",
    val severity: String = "WARN", // WARN | CRITICAL
    val category: String = "Confirmed" // Confirmed (03) | Pending (07) | Permanent (0A)
)

@Immutable
data class MaintenanceItem(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val intervalKm: Int,
    val remainingKm: Int,
    val dueDateLabel: String = "",
    val isCustom: Boolean = false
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
    val lastBleMessage: String = "آماده اسکن واقعی سنسورهای BLE TPMS یا ثبت دستی فشار باد",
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
    val tripAKm: Float = 0.0f,
    val tripBKm: Float = 0.0f,
    val drivingMinutes: Int = 0,
    val avgSpeedKmh: Float = 0.0f,
    val maxSpeedKmh: Float = 0.0f,
    val elevationGainM: Int = 0,
    val avgFuelLPer100: Float = 7.4f,
    val estRangeKm: Int = 480,
    val speedSparkline: List<Float> = emptyList()
)

@Immutable
data class SmartAutomationState(
    val vehicleName: String = "Peugeot 206",
    val autoNightMode: AutoNightMode = AutoNightMode.MANUAL,
    val autoNightByClock: Boolean = false,
    val sunriseLabel: String = "--:--",
    val sunsetLabel: String = "--:--",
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
    val signal: Float,
    val streamUrl: String = ""
)

@Immutable
data class HourlyForecast(
    val hourLabel: String,
    val tempC: Int,
    val weatherCode: Int,
    val precipProbPct: Int
)

@Immutable
data class DailyForecast(
    val dayLabel: String,
    val minC: Int,
    val maxC: Int,
    val weatherCode: Int
)

@Immutable
data class WeatherState(
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val locationLabel: String = "Live GPS Weather",
    val tempC: Float = 22f,
    val feelsLikeC: Float = 22f,
    val humidityPct: Int = 0,
    val windKmh: Float = 0f,
    val windDirDeg: Int = 0,
    val pressureHpa: Int = 1013,
    val uvIndex: Float = 0f,
    val weatherCode: Int = 0,
    val conditionEn: String = "Tap Refresh for live GPS forecast",
    val conditionFa: String = "در حال دریافت آب‌وهوای زنده GPS...",
    val hourly: List<HourlyForecast> = emptyList(),
    val daily: List<DailyForecast> = emptyList(),
    val lastUpdatedLabel: String = "--",
    val error: String = ""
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
data class RouteStep(
    val instructionEn: String,
    val instructionFa: String,
    val streetName: String,
    val maneuverType: String, // turn, roundabout, depart, arrive, merge, fork, continue
    val maneuverModifier: String, // left, right, sharp left, slight right, straight, uturn
    val distanceMeters: Int,
    val durationSec: Int,
    val lat: Double,
    val lon: Double
)

/**
 * User-selectable Dual-Engine Automotive Map Styles:
 * - 5 Hardware-Accelerated 3D Vector GL styles with REAL 3D Extruded Buildings (MapLibre GL)
 * - 2 Ultra-Compatible Offline-Cached 2D HD styles (OSMDroid — zero GLES 3.0 dependency)
 */
enum class NavMapStyle(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val subtitleFa: String,
    val is3dVector: Boolean,
    val isDark: Boolean
) {
    CARTO_DARK_3D("carto_dark_3d", "CARTO Dark 3D", "سه‌بعدی شب CARTO", "برداری + ساختمان‌های سه‌بعدی (کلید API شما)", true, true),
    CARTO_VOYAGER_3D("carto_voyager_3d", "CARTO Day 3D", "سه‌بعدی روز CARTO", "نمای روز رنگارنگ + ساختمان‌های سه‌بعدی", true, false),
    OFM_FIORD_3D("ofm_fiord_3d", "MBUX Night 3D", "سه‌بعدی شب لوکس", "تم سرمه‌ای BMW/MBUX + ساختمان ۳بعدی رایگان", true, true),
    OFM_LIBERTY_3D("ofm_liberty_3d", "Liberty City 3D", "سه‌بعدی شهر واقعی", "ساختمان‌های سه‌بعدی واقعی Liberty 3D", true, false),
    OFM_DARK_3D("ofm_dark_3d", "OLED Black 3D", "سه‌بعدی مشکی OLED", "مشکی مطلق OLED + حجم ساختمان‌های سه‌بعدی", true, true),
    OSM_PERSIAN_2D("osm_persian_2d", "Persian Night 2D", "دوبعدی فارسی شب", "نام کامل خیابان‌های فارسی + کش آفلاین ۱۲۸MB", false, true),
    CARTO_DAY_2D("carto_day_2d", "CARTO Day 2D HD", "دوبعدی روز HD", "کارتو رتینا @2x + کش آفلاین ۱۲۸MB", false, false);

    companion object {
        fun fromId(id: String): NavMapStyle = entries.firstOrNull { it.id == id } ?: CARTO_DARK_3D
    }
}

@Immutable
data class RouteAlternative(
    val index: Int,
    val summaryLabel: String,
    val distanceKm: Float,
    val etaMinutes: Int,
    val coordinates: List<Pair<Double, Double>>,
    val steps: List<RouteStep>
)

@Immutable
data class SavedPlace(
    val id: String,
    val name: String,
    val category: String, // home, work, favorite
    val lat: Double,
    val lon: Double
)

@Immutable
data class RouteSummary(
    val destinationName: String,
    val distanceKm: Float,
    val etaMinutes: Int,
    val nextManeuver: String,
    val nextManeuverFa: String = "",
    val nextManeuverType: String = "straight",
    val nextManeuverModifier: String = "straight",
    val thenManeuverFa: String = "",
    val thenManeuverType: String = "",
    val thenManeuverModifier: String = "",
    val nextStreet: String,
    val nextDistMeters: Int,
    val coordinates: List<Pair<Double, Double>> = emptyList(),
    val altCoordinates: List<Pair<Double, Double>> = emptyList(),
    val alternatives: List<RouteAlternative> = emptyList(),
    val selectedAlternativeIndex: Int = 0,
    val steps: List<RouteStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val remainingDistanceKm: Float = distanceKm,
    val remainingEtaMinutes: Int = etaMinutes,
    val snappedLat: Double = 0.0,
    val snappedLon: Double = 0.0,
    val snappedBearingDeg: Float = 0f,
    val offRouteMeters: Float = 0f,
    val progressFraction: Float = 0f,
    val simulationActive: Boolean = false,
    val simulationSpeedKmh: Float = 54f,
    val isRealRoadRoute: Boolean = true,
    val voiceGuidanceEnabled: Boolean = true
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
    val profile: ObdVehicleProfile = ObdVehicleProfile.PEUGEOT_206_TU5_CROUSE,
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
    val satellites: Int = 0,
    val accuracyM: Float = 999f,
    val provider: String = "",
    val permissionGranted: Boolean = false,
    val locationEnabled: Boolean = true,
    val fixEpochMs: Long = 0L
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
    val cockpitTheme: CockpitLayoutTheme = CockpitLayoutTheme.GODWIT_CNC,
    val uiFontScale: Float = 1.08f,
    val uiTouchScale: Float = 1.0f,
    val statusBarObdPins: Set<String> = setOf("rpm", "volts", "weather"),
    val dockSlots: List<DockSlotItem> = defaultDockSlots(),
    val roadSafety: RoadSafetyState = RoadSafetyState(),
    val offlineMap: OfflineMapState = OfflineMapState(),
    val externalMedia: ExternalMediaMetadata = ExternalMediaMetadata(),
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
    val assistantWakeWordEnabled: Boolean = false,
    val assistantWakeActive: Boolean = false,
    val assistantWakeTrained: Boolean = false,
    val assistantTrainingInProgress: Boolean = false,
    val assistantListening: Boolean = false,
    val assistantRmsLevel: Float = 0f,
    val assistantTranscript: String = "",
    val assistantReply: String = "",
    val llmEndpointUrl: String = "",
    val appUpdate: AppUpdateState = AppUpdateState(),
    val parkSafetyLockEnabled: Boolean = false,
    val dashcamRecording: Boolean = false,
    val dashcamElapsedSec: Int = 0,
    val dashcamLastClipPath: String = "",
    val leftDialConnected: Boolean = false,
    val rightDialConnected: Boolean = false,
    val leftKnob: KnobState = KnobState(0, "Volume", "MEDIA", "55", "%", "Volume", "Press · Mute / Hold · Voice", progress = 0.55f),
    val rightKnob: KnobState = KnobState(1, "Cockpit", "BRIGHT", "100", "%", "ARC", "Press · Gauge / Hold · Theme", progress = 1.0f),
    val gps: GpsState = GpsState(),
    val weather: WeatherState = WeatherState(),
    val savedPlaces: List<SavedPlace> = emptyList(),
    val navSearching: Boolean = false,
    val navRouting: Boolean = false,
    val navVoiceMuted: Boolean = false,
    val obd: VehicleObdState = VehicleObdState(),
    val diag: CarDiagState = CarDiagState(),
    val body: VehicleBodyState = VehicleBodyState(),
    val carPlay: CarPlayHubState = CarPlayHubState(),
    val sport: SportTuneState = SportTuneState(),
    val obdTerminalLines: List<String> = listOf(
        "Arsin Car Diag Pro Ready · Supports YMOBD B02-V (BLE 5.1) & Classic ELM327 SPP",
        "Tip: For YMOBD B02-V, do NOT pair in Android Settings — tap 'Scan BLE / BT' right here!"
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
    val radioBuffering: Boolean = false,
    val radioStreamError: String = "",
    val radioActiveUrl: String = "",
    val radioStations: List<FmStation> = defaultFmStations(),
    val tracks: List<MediaTrack> = emptyList(),
    val currentTrackIndex: Int = 0,
    val isMusicPlaying: Boolean = false,
    val mediaPositionMs: Long = 0L,
    val mediaDurationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val photos: List<MediaFileItem> = emptyList(),
    val videos: List<MediaFileItem> = emptyList(),
    val activeVideoUri: String? = null,
    val videoFullscreen: Boolean = false,
    val mapZoom: Double = 16.5,
    val mapHeadingUp: Boolean = true,
    val map3dTilt: Boolean = true,
    val navMapStyle: NavMapStyle = NavMapStyle.CARTO_DARK_3D,
    val nav3dBuildingsEnabled: Boolean = true,
    val navRouterProvider: NavRouterProvider = NavRouterProvider.AUTO_MULTI,
    val neshanApiKey: String = "",
    val lastRouteProviderUsed: String = "",
    val mapStyleDarkAuto: Boolean = true,
    val offlineTilesPath: String = "",
    val cartoApiKeyOverride: String = "",
    val searchResults: List<NavPlaceResult> = emptyList(),
    val activeRoute: RouteSummary? = null,
    val gpxTrails: List<GpxTrail> = emptyList(),
    val recordingTrail: Boolean = false,
    val recordedTrailKm: Float = 0f,
    val aircraftTargets: List<RadarTarget> = emptyList(),
    val aircraftLiveSource: String = "OpenSky Live ADS-B",
    val aircraftLoading: Boolean = false,
    val shipTargets: List<RadarTarget> = emptyList(),
    val contacts: List<ContactEntry> = defaultContacts(),
    val contactsLoadedFromDevice: Boolean = false,
    val callLog: List<CallLogEntry> = emptyList(),
    val callLogLoaded: Boolean = false,
    val liveNotifications: List<LiveNotificationItem> = emptyList(),
    val incomingNotification: LiveNotificationItem? = null,
    val notificationAccessGranted: Boolean = false,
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
    FmStation(88.5f, "GROOVE SALAD", "Ambient / Drive", "SomaFM · Smooth Night Drive (Live Stream)", 0.96f, "https://ice2.somafm.com/groovesalad-128-mp3"),
    FmStation(91.3f, "SYNTHWAVE FM", "Outrun / Retro", "Nightride FM · Midnight Autobahn (Live Stream)", 0.94f, "https://stream.nightride.fm/nightride.m4a"),
    FmStation(94.7f, "CHILLSYNTH", "Chill / Highway", "Nightride ChillSynth · Deep OLED Drive", 0.98f, "https://stream.nightride.fm/chillsynth.m4a"),
    FmStation(97.1f, "DEF CON RADIO", "Electronic", "SomaFM · High-Energy Instrumental", 0.92f, "https://ice2.somafm.com/defcon-128-mp3"),
    FmStation(101.9f, "DEEP SPACE", "Space / Relax", "SomaFM · Deep Space One (Live Stream)", 0.90f, "https://ice2.somafm.com/deepspaceone-128-mp3"),
    FmStation(104.3f, "SONIC UNIVERSE", "Nu-Jazz / Lounge", "SomaFM · Modern Jazz & Lounge", 0.95f, "https://ice2.somafm.com/sonicuniverse-128-mp3"),
    FmStation(106.7f, "LUSH FM", "Vocal Chill", "SomaFM · Mellow Vocal & Electronic", 0.93f, "https://ice2.somafm.com/lush-128-mp3")
)

fun defaultContacts() = listOf(
    ContactEntry("امداد خودرو ایران (ایران‌خودرو)", "096440", favorite = true),
    ContactEntry("امداد خودرو سایپا", "096550", favorite = true),
    ContactEntry("پلیس ۱۱۰", "110", favorite = true),
    ContactEntry("اورژانس ۱۱۵", "115", favorite = true),
    ContactEntry("آتش‌نشانی ۱۲۵", "125", favorite = false)
)
