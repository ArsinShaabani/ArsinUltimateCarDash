<p align="center">
  <img src="docs/images/brand_banner.jpg" alt="ArsinUltimateCarDash" width="100%" />
</p>

# ArsinUltimateCarDash

داشبورد، لانچر اختصاصی و سیستم مولتی‌مدیای فوق‌سبک و متن‌باز برای **مانیتورهای افترمارکت اندرویدی خودرو (Android 8.0+ / API 26+)** — پورت‌شده و توسعه‌یافته با الهام از طراحی [TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit) با **دو ولوم چرخان هپتیک مستقیم روی صفحه نمایش**، ۲۳ اپلیکیشن خودرویی، ماژول‌های سخت‌افزاری اختیاری (مانند **Waveshare Knob 1.8"** و **ELM327**)، پل MCU مانیتورهای چینی و **قفل کیوسک + سبک‌سازی ایمن اندروید**.

<p align="center">
  <a href="https://github.com/ArsinShaabani/ArsinUltimateCarDash/actions"><img src="https://img.shields.io/github/actions/workflow/status/ArsinShaabani/ArsinUltimateCarDash/android-ci.yml?label=Android%20CI&style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Version-v1.1.0%20Cockpit%20Pro-7BC96A?style=flat-square" alt="v1.1.0" />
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

| دیاگ زنده OBD-II، شیب‌سنج آفرود و تست شتاب 0–100 | حالت قفل کیوسک و بهینه‌ساز ایمن اندروید |
| :---: | :---: |
| ![دیاگ و تست شتاب](docs/images/preview_telemetry.jpg) | ![قفل کیوسک و سبک‌سازی](docs/images/preview_kiosk_optimizer.jpg) |

---

## ویژگی‌های کلیدی (`v1.1.0 Cockpit Pro`)

- **همه چیز مستقیماً روی صفحه با ولوم‌های چرخان هپتیک (`On-Screen Rotary Dials`):** بدون نیاز به خرید هیچ سخت‌افزار اضافه، دو ولوم چرخان با طراحی متالیک-مشکی و **رینگ ۵ عددی LED** روی صفحه نمایش قابل چرخاندن با انگشت هستند (با بازخورد لرزشی **Haptic Tick** در هر ۲۲ درجه، لمس مرکز برای Press و نگه داشتن برای Hold). در ۳ حالت قابل تنظیم است: *ثابت در داشبورد اصلی*، *شناور در تمام صفحات*، یا *فقط با لمس نوار پایین*.
- **داشبورد مرکزی `Home Cockpit` + ۶ تم رنگی نئون و ۳ سبک کیلومترشمار:** کیلومترشمار و دورموتور دوکمانی (`Modern Halo Arc` / `Dual Sport Tach` / `Minimal Digital`)، نام دلخواه خودرو روی صفحه، و ۶ پالت رنگی زنده (**Godwit Emerald، Cyber Cyan، AMG Amber، Track Crimson، Polestar Ice، Hyper Violet**).
- **مجموعه کامل ۲۳ اپلیکیشن خودرویی در یک رابط فوق‌سبک (مناسب رم 2GB تا 8GB):**
  - **مسیریابی و سفر:** نقشه برداری **MapLibre** (آفلاین PMTiles/MBTiles و آنلاین OpenFreeMap)، جستجو (Photon / Nominatim)، مسیریابی OSRM، **کامپیوتر سفر (`Trip A/B` و مصرف سوخت + نمودار سرعت)** و ضبط‌کننده ایمن **GPX Trails**.
  - **سلامت خودرو و پرفورمنس:** **TPMS چهار چرخ** (فشار PSI/Bar و دما)، **اسکنر و پاک‌کننده خطاهای موتور (OBD-II DTC)**، **یادآور سرویس‌های دوره‌ای** (روغن، لنت، فیلتر، لاستیک)، **تله‌متری زنده OBD-II**، **شیب‌سنج زنده Pitch/Roll** و **تست شتاب GPS (0–100، 0–60 و 1/4 مایل)**.
  - **مالتی‌مدیا، دوربین و ابزارها:** موزیک و ویدیو سخت‌افزاری (**Media3 ExoPlayer** داخلی و USB)، **دوربین‌ها + حالت ضبط حلقه‌ای Dashcam** و خطوط پارک، رادیو FM، رادار پرواز **ADS-B** و کشتی **AIS**، آب‌وهوا، تهویه دو منطقه‌ای، چراغ‌های کمکی، چرخ رنگ **نورپردازی کابین RGB**، تلفن و **کشوی کامل اپ‌های اندروید** (نشان، بلد، ویز، اسپاتیفای و...).
- **قوانین هوشمند رانندگی (`Smart Car Rules`):** تغییر خودکار تم شب/روز بر اساس ساعت، افزایش خودکار صدا با سرعت (**GALA / SCV**)، هشدار سقف سرعت مجاز، محافظ افت ولتاژ باتری خودرو (زیر 11.8V)، پخش خودکار موزیک در بوت و قفل ایمنی ویدیو حین حرکت.
- **پل هوشمند MCU مانیتورهای چینی:** شناسایی خودکار **FYT (UIS7862/Mekede/Teyes)**، **Topway (TS10/TS18/Forfan)**، **Allwinner (T3/T5)**، **XYAuto/MTK (AC8227L)** و **Qualcomm KSW** + نگاشت خودکار دکمه‌های فرمان (**SWC**).

---

## ماژول‌های سخت‌افزاری اختیاری (`Settings › Add-On Modules`)

تمام هسته داشبورد **به‌تنهایی روی هر مانیتور اندرویدی کار می‌کند**. هر سخت‌افزار جانبی به‌صورت یک **ماژول اختیاری (پلاگین)** پیاده‌سازی شده که در حالت خاموش **۰٪ CPU و ۰ MB RAM** مصرف می‌کند و هر زمان خواستید می‌توانید اضافه‌اش کنید:

| ماژول اختیاری | سخت‌افزار پشتیبانی‌شده | جایگزین آماده روی صفحه (بدون سخت‌افزار) |
|---|---|---|
| **ولوم‌های چرخان USB** | **Waveshare Knob 1.8"** و **Elecrow CrowPanel 1.28"** (پروتکل HID گادویت) | ولوم‌های لمسی هپتیک روی صفحه + دکمه‌های فرمان (SWC) |
| **دیاگ OBD-II / CAN** | دانگل بلوتوث **ELM327** یا مبدل USB-CAN (`SLCAN`) | سرعت، ارتفاع، سفر و شتاب با GPS داخلی مانیتور |
| **سنسور باد لاستیک TPMS** | سنسورهای ۴ چرخ **BLE TPMS** | نمایشگر وضعیت + یادآور سرویس‌های دوره‌ای |
| **رادیو و رادار RTL-SDR** | دانگل **Nooelec NESDR / RTL2832U** | پل مستقیم به رادیو FM داخلی MCU مانیتور |
| **دش‌کم حلقه‌ای (Dashcam)** | دوربین جلو یا USB UVC (با CameraX) | پل مستقیم به دوربین دنده عقب و ۳۶۰ فابریک |
| **رله چراغ‌ها و RGB کابین** | کنترلرهای **TrailCurrent CAN / ESP32** (کد `0x6F0` / `0x310`) | کنترل کامل گرافیکی و سینک رنگ تم روی صفحه |
| **مدل زبانی محلی (LLM)** | سرور **Ollama / llama.cpp** (OpenAI-compatible) | دستیار صوتی دوزبانه آفلاین (فارسی / انگلیسی) |

---

## حالت قفل اختصاصی (Kiosk Mode) و سبک‌سازی ایمن اندروید

وقتی از تمام امکانات داشبورد راضی بودید و خواستید سیستم‌عامل اندروید مانیتور را **کاملاً سبک و روی ArsinUltimateCarDash قفل کنید**:

1. در **Settings › Car Lock & Kiosk**، برنامه را **Default Car Launcher** کنید، **Auto-Start on Boot** و **Immersive Fullscreen** را روشن کنید و **Lock Android to CarDash** را بزنید.
2. در تب **Debloat & Turbo** می‌توانید برنامه‌ها و سرویس‌های سنگین پس‌زمینه را غیرفعال کنید تا رم بیشتری آزاد بماند. **سپر ایمنی MCU (`HeadUnitSafetyWhitelist`)** اجازه نمی‌دهد سرویس‌های حیاتی صدا، بلوتوث، CAN و دوربین دنده عقب (`com.syu.*`، `com.ts.*`، `com.forfan.*`، `com.xyauto.*`، `com.tw.*`، `com.atc.*`) غیرفعال شوند.
3. **اسکریپت ۱-کلیکه PC ADB (بدون روت + بازگردانی کامل `restore`):**
   ```powershell
   # قفل کیوسک + لانچر پیش‌فرض + غیرفعال‌سازی ایمن سرویس‌های اضافه
   .\tools\arsin-car-optimizer.ps1 -Mode optimize -DeviceIp 192.168.1.50 -SetDeviceOwner

   # بازگردانی ۱۰۰٪ به حالت عادی در هر زمان
   .\tools\arsin-car-optimizer.ps1 -Mode restore -DeviceIp 192.168.1.50
   ```
   *(نسخه لینوکس/مک در `tools/arsin-car-optimizer.sh` نیز موجود است.)*

---

## دانلود و نصب

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) فایل متناسب با مانیتور خود را دریافت و نصب کنید:

| فایل APK | حجم تقریبی | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | ~14.6 MB | مانیتورهای ۶۴ بیتی (UIS7862، TS10، Qualcomm و...) — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | ~11.6 MB | مانیتورهای ۳۲ بیتی اقتصادی اندروید ۸ و ۹ (AC8227L، Allwinner T3 و...) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | ~44.8 MB | نسخه جامع (سازگار با تمام معماری‌ها) |

---

## بیلد از سورس

پیش‌نیازها: **JDK 17** و **Android SDK (API 35)**

```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash
./gradlew testDebugUnitTest assembleRelease
```

---

## مجوز و منابع

منتشرشده تحت مجوز **MIT** (جزئیات در [LICENSE](LICENSE) و [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).  
طراحی رابط کاربری، منطق رینگ ۵-LED و پروتکل USB HID ولوم‌ها با الهام از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** برای مانیتورهای اندروید ۸ به بالا بازطراحی و توسعه داده شده است.
