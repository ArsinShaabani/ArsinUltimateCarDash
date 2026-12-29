<p align="center">
  <img src="docs/images/brand_banner.jpg" alt="ArsinUltimateCarDash" width="100%" />
</p>

# ArsinUltimateCarDash

داشبورد، لانچر اختصاصی و سیستم مولتی‌مدیای فوق‌سبک و متن‌باز برای **مانیتورهای افترمارکت اندرویدی خودرو (Android 8.0+ / API 26+)** — پورت‌شده و توسعه‌یافته با الهام از طراحی [TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit) با **دو ولوم چرخان هپتیک مستقیم روی صفحه نمایش**، ۲۶ اپلیکیشن خودرویی، **دیاگ تخصصی خودرو (`Car Diag Pro`) با پشتیبانی مستقیم از `YMOBD B02-V` و تمام تیپ‌های پژو ۲۰۶ ایرانیزه (TU5/TU3)**، **اکولایزر ۵ بانده DSP**، **حالت HUD شب روی شیشه جلو**، ماژول‌های سخت‌افزاری اختیاری و **قفل کیوسک + سبک‌سازی ایمن اندروید**.

<p align="center">
  <a href="https://github.com/ArsinShaabani/ArsinUltimateCarDash/actions"><img src="https://img.shields.io/github/actions/workflow/status/ArsinShaabani/ArsinUltimateCarDash/android-ci.yml?label=Android%20CI&style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Version-v1.3.0%20Car%20Diag%20Pro-7BC96A?style=flat-square" alt="v1.3.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-48E6FE?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a-FFC107?style=flat-square" alt="ABI" />
  <img src="https://img.shields.io/badge/License-MIT-FFFFFF?style=flat-square" alt="MIT License" />
</p>

---

## پیش‌نمایش رابط کاربری (UI Previews)

<p align="center">
  <img src="docs/images/preview_cockpit_home.jpg" alt="داشبورد اصلی Home Cockpit با دو ولوم چرخان هپتیک روی صفحه" width="94%" />
</p>

| مسیریابی MapLibre و ولوم لمسی/USB | فشار باد لاستیک (TPMS)، دیاگ DTC و یادآور سرویس |
| :---: | :---: |
| ![مسیریابی MapLibre](docs/images/preview_navigation.jpg) | ![TPMS و دیاگ موتور](docs/images/preview_tpms_health.jpg) |

| دیاگ تخصصی Car Diag Pro (پشتیبانی YMOBD B02-V و انواع ۲۰۶) | اکولایزر دیجیتال ۵ بانده DSP + تقویت بیس و صدای ۳بعدی |
| :---: | :---: |
| ![دیاگ تخصصی Car Diag Pro](docs/images/preview_car_diag_pro.jpg) | ![اکولایزر DSP خودرو](docs/images/preview_dsp_eq.jpg) |

| دیاگ OBD-II، شیب‌سنج آفرود و تست شتاب 0–100 | حالت قفل کیوسک و بهینه‌ساز ایمن اندروید |
| :---: | :---: |
| ![دیاگ و تست شتاب](docs/images/preview_telemetry.jpg) | ![قفل کیوسک و سبک‌سازی](docs/images/preview_kiosk_optimizer.jpg) |

---

## ویژگی‌های کلیدی (`v1.3.0 Car Diag Pro`)

- **دیاگ تخصصی خودرو `Car Diag Pro` + پشتیبانی بومی از `YMOBD B02-V` (بلوتوث BLE 5.1 و Classic SPP):**
  - اسکن و اتصال مستقیم به دانگل‌های **BLE (`YMOBD B02-V`، `YMIOT`، `Vgate BLE`)** بدون نیاز به Pair در تنظیمات اندروید + پشتیبانی هم‌زمان از دانگل‌های **Classic SPP (`ELM327 v1.5 PIC18F25K80`)**.
  - **انتخابگر ۱۲ مدل خودرو و تمام نسخه‌های پژو ۲۰۶** (۷ تیپ و ایسیوی مختلف ۲۰۶: TU5 کروز، TU5 سازه‌پویش، ME17/7.4.9، ME7.4.4/5، TU3 اکوماکس CAN، TU3 بوش KWP، والئو J34P/S2000 + ۲۰۷i، پارس/سمند/دنا، سایپا و عمومی) + دکمه **تست خودکار پروتکل (`Auto-Probe 206`)**.
  - **خطایابی کامل تمام بانک‌ها (`Mode 01/02/03/07/0A/09`) و پاک‌سازی (`Mode 04`):** خواندن خطاهای قطعی، موقت (Pending) و دائمی (Permanent) با دیکشنری دوزبانه ۵۵+ خطای رایج پژو/ایران‌خودرو، نمایش وضعیت چراغ چک (MIL) و مانیتورهای آلایندگی، Freeze Frame، شماره شاسی (VIN)، ریست آداپتیشن سوخت و راهنمای تعریف دریچه گاز ۲۰۶ + کالیبراسیون دمای هشدار آب، حجم موتور، VE% و خطای کیلومتر.
- **همه چیز مستقیماً روی صفحه با ولوم‌های چرخان هپتیک (`On-Screen Rotary Dials`):** دو ولوم چرخان متالیک-مشکی با **رینگ ۵ عددی LED** روی صفحه قابل چرخاندن با انگشت و بازخورد لرزشی **Haptic Tick** (در ۳ حالت: *ثابت در داشبورد اصلی*، *شناور در همه صفحات*، یا *فقط با لمس نوار پایین*).
- **داشبورد مرکزی `Home Cockpit` + ۶ تم رنگی نئون + ۳ سبک کیلومترشمار:** نام دلخواه خودرو، کلاستر دوکمانی (`Modern Halo Arc` / `Dual Sport Tach` / `Minimal Digital`) و ۶ پالت رنگی زنده (**Emerald، Cyber Cyan، AMG Amber، Track Crimson، Polestar Ice، Hyper Violet**).
- **اکولایزر ۵ بانده داخلی (`Audio DSP EQ`) + حالت هداپ شب روی شیشه (`Windshield Night HUD`):**
  - اکولایزر بومی اندروید (`60Hz–14kHz`)، تقویت بیس، صدای فراگیر ۳بعدی و ۶ پریست صوتی + پل به اکولایزر MCU مانیتور.
  - حالت **HUD آینه‌ای شب** با پس‌زمینه OLED مشکی مطلق و چرخش افقی آینه‌ای برای انعکاس سرعت، نوار RPM، دنده، مصرف سوخت و جهت بعدی روی شیشه جلو.
- **مجموعه کامل ۲۶ اپلیکیشن خودرویی فوق‌سبک (مناسب رم 2GB تا 8GB):**
  - **مسیریابی و سفر:** نقشه برداری **MapLibre** (آفلاین PMTiles/MBTiles و آنلاین OpenFreeMap)، جستجو (Photon / Nominatim)، مسیریابی OSRM، **کامپیوتر سفر (`Trip A/B` و مصرف سوخت)** و ضبط‌کننده ایمن **GPX Trails**.
  - **دیاگ پیشرفته ۱۲ سنسوره OBD-II (آماده برای پژو ۲۰۶ ایرانیزه) + ترمینال زنده CAN Sniffer:** خواندن زنده RPM، سرعت، دمای آب، **فشار منیفولد MAP (`010B`)**، دمای هوا **IAT (`010F`)**، زاویه دریچه گاز **TPS**، بار موتور، آوانس جرقه، **STFT/LTFT**، ولتاژ سنسور اکسیژن **O2**، ولتاژ باتری، **محاسبه واقعی مصرف سوخت `L/100km` موتورهای TU3/TU5 (روش Speed-Density)**، خواندن و پاک‌کردن واقعی خطاهای **DTC (Mode 03/04)** و ترمینال تعاملی `ATMA`!
  - **سلامت، آفرود و مالتی‌مدیا:** **TPMS چهار چرخ**، یادآور سرویس‌های دوره‌ای، شیب‌سنج **Pitch/Roll**، تست شتاب **0–100 / 1/4 مایل**، پخش‌کننده سخت‌افزاری موزیک و ویدیو (**Media3 ExoPlayer**)، **دوربین‌ها + دش‌کم حلقه‌ای**، رادیو FM، رادار **ADS-B / AIS**، تهویه دو منطقه‌ای، چراغ‌های کمکی، چرخ رنگ **RGB کابین**، تلفن و **کشوی کامل اپ‌های اندروید**.
- **قوانین هوشمند رانندگی (`Smart Car Rules`):** تم شب/روز خودکار بر اساس ساعت، صدای حساس به سرعت (**SCV/GALA**)، هشدار سقف سرعت، هشدار دمای آب بالا (>103°C)، محافظ افت ولتاژ باتری (<11.8V) و قفل ایمنی ویدیو حین حرکت.

---

## راهنمای اختصاصی اتصال OBD-II و شبکه CAN پژو ۲۰۶ ایرانیزه

اگر خودروی شما **پژو ۲۰۶ ایرانیزه (اکوماکس کروز یا سازه‌پویش — موتور TU3 یا TU5)** است، مستندات فنی کامل شامل نقشه پین‌های سوکت ۱۶ پین، انتخاب دانگل **ELM327 v1.5 اصلی (`PIC18F25K80`)**، جدول ECUها (EasyU، SSAT، کروز، MAW، ME7.4.4/5/9، ME17)، رشته‌های AT Init، فرمول Speed-Density مصرف سوخت و روش اسنیف شبکه بدنه CAN در فایل زیر قرار دارد:

- **[docs/PEUGEOT_206_IRANIZE_OBD_CAN.md](docs/PEUGEOT_206_IRANIZE_OBD_CAN.md)**

---

## ماژول‌های سخت‌افزاری اختیاری (`Settings › Add-On Modules`)

تمام هسته داشبورد **به‌تنهایی روی هر مانیتور اندرویدی کار می‌کند**. هر سخت‌افزار جانبی به‌صورت پلاگین اختیاری پیاده‌سازی شده و در حالت خاموش **۰٪ CPU و ۰ MB RAM** مصرف می‌کند:

| ماژول اختیاری | سخت‌افزار پشتیبانی‌شده | جایگزین آماده روی صفحه |
|---|---|---|
| **ولوم‌های چرخان USB** | **Waveshare Knob 1.8"** و **Elecrow CrowPanel 1.28"** (HID گادویت) | ولوم‌های لمسی هپتیک روی صفحه + دکمه‌های فرمان (SWC) |
| **دیاگ OBD-II / CAN** | **YMOBD B02-V (BLE 5.1)**، **ELM327 v1.5 (`PIC18F25K80`)**، **Vgate vLinker** یا USB-CAN | سرعت، سفر و شتاب با GPS داخلی مانیتور |
| **سنسور باد لاستیک TPMS** | سنسورهای ۴ چرخ **BLE TPMS** | نمایشگر وضعیت + یادآور سرویس‌های دوره‌ای |
| **رادیو و رادار RTL-SDR** | دانگل **Nooelec NESDR / RTL2832U** | پل مستقیم به رادیو FM داخلی MCU مانیتور |
| **دش‌کم حلقه‌ای (Dashcam)** | دوربین جلو یا USB UVC (با CameraX) | پل مستقیم به دوربین دنده عقب و ۳۶۰ فابریک |
| **رله چراغ‌ها و RGB کابین** | کنترلرهای **TrailCurrent CAN / ESP32** (`0x6F0` / `0x310`) | کنترل کامل گرافیکی و سینک رنگ تم روی صفحه |
| **مدل زبانی محلی (LLM)** | سرور **Ollama / llama.cpp** | دستیار صوتی دوزبانه آفلاین (فارسی / انگلیسی) |

---

## حالت قفل اختصاصی (Kiosk Mode) و سبک‌سازی ایمن اندروید

1. در **Settings › Car Lock & Kiosk**، برنامه را **Default Car Launcher** کرده و **Lock Android to CarDash** را فعال کنید.
2. در **Debloat & Turbo** سرویس‌های اضافه پس‌زمینه را غیرفعال کنید؛ **سپر ایمنی MCU (`HeadUnitSafetyWhitelist`)** به‌صورت ۱۰۰٪ از پکیج‌های حیاتی مانیتورهای چینی (`com.syu.*`، `com.ts.*`، `com.forfan.*`، `com.xyauto.*`، `com.tw.*`، `com.atc.*`) محافظت می‌کند تا صدا، بلوتوث و دوربین دنده عقب سالم بمانند.
3. **اسکریپت ۱-کلیکه PC ADB (بدون روت + بازگردانی کامل `restore`):**
   ```powershell
   .\tools\arsin-car-optimizer.ps1 -Mode optimize -DeviceIp 192.168.1.50 -SetDeviceOwner
   .\tools\arsin-car-optimizer.ps1 -Mode restore  -DeviceIp 192.168.1.50
   ```

---

## دانلود و نصب

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) فایل متناسب با مانیتور خود را دریافت کنید:

| فایل APK | حجم تقریبی | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | ~14.7 MB | مانیتورهای ۶۴ بیتی (UIS7862، TS10، Qualcomm و...) — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | ~11.7 MB | مانیتورهای ۳۲ بیتی اقتصادی اندروید ۸ و ۹ (AC8227L، Allwinner T3 و...) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | ~44.8 MB | نسخه جامع (سازگار با تمام معماری‌ها) |

---

## بیلد از سورس

```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash
./gradlew testDebugUnitTest assembleRelease
```

---

## مجوز و منابع

منتشرشده تحت مجوز **MIT** (جزئیات در [LICENSE](LICENSE) و [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).  
طراحی رابط کاربری، منطق رینگ ۵-LED و پروتکل USB HID ولوم‌ها با الهام از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** برای مانیتورهای اندروید ۸ به بالا بازطراحی و توسعه داده شده است.
