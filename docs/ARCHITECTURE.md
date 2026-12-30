# معماری نرم‌افزار و نقشه کد (System Architecture) — ArsinUltimateCarDash

این مستند معماری کامل، ساختار پکیج‌ها، الگوی جریان داده (`UDF / StateFlow`) و تصمیمات مهندسی عملکردی **ArsinUltimateCarDash v3.0.0 Commercial Flagship** را برای مهندسان نرم‌افزار **آونریکس (Avenrix)** تشریح می‌کند.

---

## ۱. نمودار معماری کلان سیستم

```mermaid
flowchart TD
    subgraph UI["لایه رابط کاربری (Jetpack Compose · 60 FPS · OLED Night/Day)"]
        HUD["HeadUnitScreen (Root Host & Overlays)"]
        CHROME["Chrome: StatusBar · BottomBar · CNC Rotary Dials · Door/Voice/OTA Overlays"]
        APPS["28 Automotive Apps (Cockpit · Persian Diag Pro · Sport & Tune · CarPlay Hub · Nav · DSP · HUD · Kiosk)"]
        HUD --> CHROME
        HUD --> APPS
    end

    subgraph CORE["لایه هسته و مدیریت وضعیت (Unidirectional Data Flow)"]
        VM["DashViewModel (StateFlow<DashUiState> + Coroutines SupervisorJob)"]
        MODELS["DashModels (Immutable Data Classes · 28 Apps · 12 Car Profiles)"]
        ENG["RingEngine (5-LED RGB Math) · IntentsEngine & WakeWordMatcher"]
        VM <--> MODELS
        VM --> ENG
    end

    subgraph HW["لایه درایورهای سخت‌افزاری و فیزیک (Modular · Zero-RAM when OFF)"]
        OBD["CanObdEngine (BLE 5.1 GATT + Classic SPP + Fast-Poll + UDS)"]
        BODY["VehicleBodyDecoderEngine (PSA/EcoMux CAN + HeadUnit Canbus Broadcasts)"]
        CP["CarPlayWirelessEngine (MFi · Carlinkit H.264 · AirPlay + HTTP-Safe Live Cast & 250MB Video)"]
        NAV["NavigationEngine (OSRM Routing · Road-Snapping · Photon/Nominatim · Auto-Reroute)"]
        LIVE["LiveServicesEngine (Open-Meteo Weather · OpenSky ADS-B · BLE TPMS · Android Contacts)"]
        SPORT["SportTuningController & Physics (Virtual Dyno · SAE J1349 · WinOLS Map · GPS+IMU Fusion)"]
        VOICE["VoiceAssistantEngine (Zero-Beep AudioRecord Goertzel/DTW Wake-Word + Single-Shot PTT + TTS)"]
        MEDIA["AudioAndMediaEngine (Media3 + HLS Live Radio + System Remote) · CameraX MP4 Dashcam · AudioDspEngine"]
        USB["GodwitDialUsbManager (64-Byte USB HID) · HeadUnitMcuBridge (FYT/TS10/Allwinner/MTK/KSW)"]
    end

    subgraph SYS["لایه سیستم‌عامل اندروید 8+ و استقرار"]
        PREFS["PrefsStore (SharedPreferences + JSON Backup)"]
        KIOSK["KioskAndDebloatManager + HeadUnitSafetyWhitelist"]
        OTA["AppUpdaterEngine (GitHub Releases + FileProvider + Unified Signing Key)"]
        BOOT["BootLaunchReceiver · CarDeviceAdminReceiver"]
    end

    UI <--> VM
    VM <--> HW
    VM <--> SYS
```

---

## ۲. ساختار کامل فایل‌ها و پکیج‌ها (`app/src/main/java/ir/arsin/ultimatecardash/`)

### الف) نقطه ورود (`Root`)
| فایل | مسئولیت کلیدی |
|---|---|
| `CarDashApplication.kt` | پیکربندی کش ۱۲۸ مگابایتی OSMDroid HD و چرخه حیات اپلیکیشن |
| `MainActivity.kt` | میزبان تک‌اکتیویتی Compose (`singleTask`, `sensorLandscape`, `lockTaskMode="if_whitelisted"`), مدیریت کلیدهای فرمان (`SWC KeyEvent`), Immersive Fullscreen و مجوزهای Runtime اندروید ۸ تا ۱۵ |

### ب) هسته (`core/`)
| فایل | مسئولیت کلیدی |
|---|---|
| `DashModels.kt` | تمام مدل‌های `@Immutable` وضعیت برنامه (`DashUiState`, `VehicleObdState`, `CarDiagState`, `VehicleBodyState`, `CarPlayHubState`, `SportTuneState`, `AppUpdateState`, `ObdVehicleProfile` و `DashAppId`) |
| `DashTheme.kt` | پالت‌های Day / OLED Night، ۶ تم نئون (`DashAccentPreset`), فونت عددی ثابت (`tabularNumberStyle`) و تابع دوزبانه `tr(en, fa)` |
| `DashViewModel.kt` | هماهنگ‌کننده مرکزی همه موتورها، آربیتراژ دو ولوم (لمسی + USB HID + SWC)، قفل ایمنی سرعت در حالت ویرایش دیاگ و اتصال دوطرفه `StateFlow` |
| `RingEngine.kt` | موتور محاسبات رنگ HSV و رینگ ۵-LED (پورت دقیق از Godwit) |
| `IntentsEngine.kt` | تشخیص کلمه بیدارباش (`WakeWordMatcher`: `Hey Arsin` / `هی آرسین`) + پارسر آفلاین دستورات دوزبانه فارسی و انگلیسی |

### پ) درایورهای سخت‌افزاری و موتورها (`hardware/`)
| فایل | مسئولیت کلیدی |
|---|---|
| `CanObdEngine.kt` | درایور دوحالته بلوتوث **BLE 5.1 GATT** (`YMOBD B02-V`) و **Classic SPP**، دیکودر SAE J1979 (مودهای `01/02/03/04/07/09/0A`)، دیکشنری ۵۵+ خطای فارسی/انگلیسی، Speed-Density و Fast-Poll |
| `VehicleBodyDecoderEngine.kt` | دیکود فریم‌های بدنه ۲۰۶ (`0x220`, `0x0F6`, `0x21F`, `0x1D0`, `0x128`) + یادگیرنده زنده `Byte-Diff Auto-Learner` + گیرنده Broadcastهای کنباس باکس مانیتور |
| `NavigationEngine.kt` | ریاضیات چسباندن به خیابان (`NavigationMath.snapToRoute`)، مسیریاب زنده OSRM + fallback، جستجوی دوزبانه Photon/Nominatim و POI یک‌لمسه |
| `LiveServicesEngine.kt` | کلاینت زنده هواشناسی Open-Meteo، رادار پرواز OpenSky ADS-B، اسکنر واقعی `BluetoothLeScanner` برای سنسورهای BLE TPMS و بارگذار مخاطبین اندروید |
| `CarPlayWirelessEngine.kt` | موتور ۳-لایه CarPlay: پل چیپ داخلی (`ZLINK/TLink/CarLink`)، درایور باینری USB **Carlinkit `0x55AA55AA` + MediaCodec H.264**، و سرور **AirPlay Bonjour (پورت 7000) + وب‌اپ بی‌خطای HTTP (پورت 8765) با آپلود استریم ویدیو تا ۲۵۰ MB** و اولویت‌بندی IP وای‌فای/هات‌اسپات |
| `SportTuningPhysicsEngine.kt` | محاسبات فیزیکی داینوی مجازی (`WHP/BHP/Nm`)، اصلاح `SAE J1349`، تخمین `AFR/Lambda`، ریسک ناک، جدول ۳۰ سلولی `RPM × MAP`، تلفیق زنده GPS+IMU و ضبط فایل CSV |
| `VoiceAssistantEngine.kt` | موتور ۱۰۰٪ بی‌بوق `SilentWakeWordDsp` (`AudioRecord` 16kHz + فیلتربانک Goertzel + DTW با آموزش صدای شخصی ۱.۵ ثانیه‌ای)، کلید تک‌ضرب Push-to-Talk بدون دینگ‌دینگ، سطح‌سنج `RMS` و پاسخ صوتی `TTS` |
| `GodwitDialUsbManager.kt` | ارتباط USB HID ۶۴ بایتی با ولوم‌های چرخان `Waveshare Knob 1.8"` و `CrowPanel 1.28"` |
| `HeadUnitMcuBridge.kt` | شناسایی خودکار پلتفرم مانیتور (FYT UIS7862، TS10، Allwinner، MTK AC8227L، Qualcomm KSW) و پل به رادیو/بلوتوث/DSP/دوربین ۳۶۰ کارخانه |
| `AudioAndMediaEngine.kt` · `AudioDspEngine.kt` | پخش سخت‌افزاری Media3 ExoPlayer + اکولایزر ۵ بانده بومی اندروید، BassBoost و Virtualizer |
| `LocationAndTrackEngine.kt` · `LevelSensorEngine.kt` | GPS، ضبط GPX، تایمر شتاب `0-100` و شیب‌سنج آفرود IMU |

### ت) لایه سیستم (`system/`)
| فایل | مسئولیت کلیدی |
|---|---|
| `AppUpdaterEngine.kt` | بررسی خودکار GitHub Releases، انتخاب دقیق ABI APK، دانلود با نوار پیشرفت، بکاپ JSON و نصب مستقیم روی نسخه قبلی با `FileProvider` / Root |
| `KioskAndDebloatManager.kt` | قفل کیوسک (`LockTask` / `Default Launcher`)، مدیریت حافظه و سپر ایمنی `HeadUnitSafetyWhitelist` |
| `PrefsStore.kt` | ذخیره‌سازی پایدار تمام تنظیمات، کالیبراسیون‌های ۲۰۶، تنظیمات تیون و مسافت‌های سفر |
| `BootLaunchReceiver.kt` · `CarDeviceAdminReceiver.kt` | اجرای خودکار هنگام باز کردن سوییچ (Boot) و گیرنده Device Admin / Device Owner |

### ث) لایه رابط کاربری (`ui/`)
- `ui/HeadUnitScreen.kt`: چیدمان ریشه و لایه‌بندی Overlays (اعلان درب باز، بنر آپدیت OTA، بنر «هی آرسین»، Volume HUD، دیمر نرم‌افزاری شب).
- `ui/chrome/`: `DashUiPrimitives.kt` (`DashCard` ابسیدین + نوار نئون بالا + `VehicleBodySilhouetteCanvas` پژو ۲۰۶)، `KnobPanelAndRing.kt` (ولوم CNC `216dp`)، `StatusBar.kt`، `BottomBar.kt`، `LauncherGrid.kt`، `Overlays.kt`.
- `ui/apps/`: `HomeCockpitApp.kt`، `CarDiagProApp.kt` (RTL فارسی دوحالته)، `CarPlayHubApp.kt` (QR + H.264 + سایدبار CarPlay)، `SportTuneProApp.kt` (شیفت‌لایت + داینو + WinOLS)، `SettingsAndOptimizerApp.kt` (۸ تب کامل از جمله OTA)، `DspAndHudApps.kt`، `NavAndTrailsApps.kt`، `TpmsAndTripApps.kt`، `OffroadAndTrackApps.kt` و بقیه اپلیکیشن‌ها.

---

## ۳. استراتژی مهندسی کارایی برای سخت‌افزارهای اقتصادی (2GB RAM / Android 8+)

1. **صفر GPU Blur سنگین:** تمام درخشش‌های نئون (`Bloom`) با لایه‌های ساده `Canvas` (`drawArc`/`drawCircle` با گرادیانت شعاعی) رندر می‌شوند و هیچ `RenderEffect` سنگینی که روی GPUهای Mali-400/G31 باعث افت فریم شود استفاده نشده است.
2. **ماژولار بودن واقعی (`AddonModuleId`):** ماژول‌های اختیاری (USB Dials، RTL-SDR، Dashcam، LLM) در حالت خاموش هیچ Thread، سرویس یا Socket باز نمی‌کنند (`0 MB RAM` و `0% CPU`).
3. **بهینه‌سازی بی‌نظیر APK (`3.75 MB` با حذف Native GL سنگین + R8 + Resource Shrinking):** جایگزینی موتور سنگین MapLibre (۱۱ مگابایت `.so` + ریسک کرش GL روی GPUهای قدیمی) با **OSMDroid HD + کش آفلاین ۱۲۸ مگابایتی** حجم کل APK را از `14.8 MB` به **`3.75 MB`** کاهش داده و پایداری ۱۰۰٪ روی اندروید ۸ تا ۱۵ ایجاد کرده است.
4. **مدیریت هم‌زمانی ایمن:** تمامی IOهای شبکه، بلوتوث BLE/SPP، دیسک و فایل CSV روی `Dispatchers.IO` اجرا شده و تنها به‌روزرسانی‌های `@Immutable` به `StateFlow` روی Main Thread منتقل می‌شوند.
