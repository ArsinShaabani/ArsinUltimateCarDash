<p align="center">
  <img src="docs/images/brand_banner.jpg" alt="ArsinUltimateCarDash" width="100%" />
</p>

# ArsinUltimateCarDash

داشبورد، لانچر اختصاصی و سیستم مولتی‌مدیای فوق‌سبک و متن‌باز برای **مانیتورهای افترمارکت اندرویدی خودرو (Android 8.0+ / API 26+)** — پورت‌شده و توسعه‌یافته با الهام از طراحی [TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit) با پشتیبانی از دو ولوم چرخان USB، نقشه MapLibre، دیاگ OBD-II/CAN، پل MCU مانیتورهای چینی و حالت **قفل کیوسک + سبک‌سازی ایمن سیستم‌عامل اندروید**.

<p align="center">
  <a href="https://github.com/ArsinShaabani/ArsinUltimateCarDash/actions"><img src="https://img.shields.io/github/actions/workflow/status/ArsinShaabani/ArsinUltimateCarDash/android-ci.yml?label=Android%20CI&style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-7BC96A?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a-48E6FE?style=flat-square" alt="ABI" />
  <img src="https://img.shields.io/badge/License-MIT-FFC107?style=flat-square" alt="MIT License" />
</p>

---

## پیش‌نمایش رابط کاربری (UI Previews)

| مسیریابی MapLibre و ولوم چرخان لمسی/USB | دیاگ OBD-II، شیب‌سنج آفرود و تست شتاب 0–100 |
| :---: | :---: |
| ![مسیریابی و ولوم چرخان](docs/images/preview_navigation.jpg) | ![دیاگ OBD-II و تله‌متری](docs/images/preview_telemetry.jpg) |

<p align="center">
  <img src="docs/images/preview_kiosk_optimizer.jpg" alt="حالت قفل کیوسک و بهینه‌ساز ایمن اندروید" width="88%" />
</p>

---

## ویژگی‌های کلیدی

- **فوق‌سبک و سازگار با اکثر مانیتورهای چینی (Android 8.0 به بالا):** بهینه‌سازی شده برای مانیتورهای با رم **2GB تا 8GB**، پردازنده‌های 32 و 64 بیتی (`armeabi-v7a` و `arm64-v8a`) و رزولوشن‌های `1024×600`، `1280×720` و واید؛ با تم شب **OLED مشکی مطلق** و مصرف GPU نزدیک به صفر.
- **مجموعه کامل ۲۰ اپلیکیشن خودرویی در یک رابط یکپارچه:**
  - **مسیریابی و آفرود:** نقشه برداری **MapLibre** (آفلاین PMTiles/MBTiles و آنلاین OpenFreeMap)، جستجوی مقصد (Photon محلی / Nominatim)، مسیریابی OSRM و ضبط‌کننده ایمن مسیرهای **GPX** (مقاوم در برابر قطع ناگهانی برق خودرو).
  - **دیاگ OBD-II و انرژی:** خواندن زنده دور موتور (RPM)، دمای آب، ولتاژ باتری، دریچه گاز و سوخت از طریق **ELM327 بلوتوث** + نمایش باتری کمکی/سولار و مخازن آب.
  - **آفرود و پرفورمنس:** شیب‌سنج زنده طولی/عرضی (**Pitch & Roll**) با سنسور شتاب‌سنج و دکمه صفر کردن تراز، تایمر **تست شتاب GPS (0–100، 0–60 و 1/4 مایل)** با نمودار سرعت و شتاب G.
  - **مالتی‌مدیا و رادار:** پخش‌کننده سخت‌افزاری موزیک و ویدیو (**Media3 ExoPlayer**) از حافظه داخلی و فلش USB، رادیو FM با تیونر لمسی، رادار پرواز (**ADS-B**) و کشتی (**AIS**)، آب‌وهوا، تهویه دو منطقه‌ای، کنترل چراغ‌های کمکی/رله و چرخ رنگ **نورپردازی کابین RGB** (`CAN 0x6F0`).
  - **دوربین‌ها و اپ‌های اندروید:** نمایش دوربین با خطوط کمکی پارک (CameraX + پل دوربین فابریک/۳۶۰) و **کشوی کامل اپلیکیشن‌های اندروید** (اجرای مستقیم نشان، بلد، ویز، اسپاتیفای و...).
- **درایور بومی دو ولوم چرخان USB (پروتکل رسمی Godwit v1):** اتصال مستقیم ولوم‌های **Elecrow CrowPanel 1.28"** و **Waveshare ESP32-S3 Knob 1.8"** به پورت USB مانیتور بدون نیاز به روت (با سینک رینگ ۵ عددی LED و بازخورد لرزشی)، به‌علاوه نگاشت خودکار **دکمه‌های فرمان خودرو (SWC)**.
- **پل هوشمند MCU مانیتورهای چینی:** شناسایی خودکار پلتفرم‌های **FYT (UIS7862/Mekede/Teyes)**، **Topway (TS10/TS18/Forfan)**، **Allwinner (T3/T5)**، **XYAuto/MTK (AC8227L)** و **Qualcomm KSW** برای دسترسی سریع به رادیو بومی، بلوتوث هندزفری، اکولایزر DSP و دوربین دنده عقب/۳۶۰.
- **دستیار صوتی دوزبانه (فارسی / انگلیسی):** اجرای دستورات آفلاین مسیریابی، موزیک، رادیو، دما، چراغ‌ها و تغییر تم + قابلیت اتصال اختیاری به مدل زبانی محلی (Ollama / OpenAI-compatible).

---

## حالت قفل اختصاصی (Kiosk Mode) و سبک‌سازی ایمن اندروید

وقتی از امکانات داشبورد راضی بودید و خواستید کل مانیتور خودرو **به‌صورت یکپارچه و فوق‌سریع روی ArsinUltimateCarDash قفل شود**:

1. از بخش **Settings › Car Lock & Kiosk**، برنامه را به‌عنوان **Default Car Launcher** تنظیم کنید، **Auto-Start on Boot** و **Immersive Fullscreen** را روشن کنید و **Lock Android to CarDash** را فعال نمایید.
2. از تب **Debloat & Turbo** می‌توانید سرویس‌ها و برنامه‌های سنگین پس‌زمینه (مثل YouTube، Chrome، Google Photos/Drive/Maps Sync، PrintSpooler و...) را غیرفعال کرده و رم آزاد مانیتور را به حداکثر برسانید.
3. **سپر ایمنی MCU (`HeadUnitSafetyWhitelist`):** سرویس‌های حیاتی مانیتورهای چینی (`com.syu.*`، `com.ts.*`، `com.forfan.*`، `com.xyauto.*`، `com.tw.*`، `com.atc.*`، بلوتوث، SystemUI و DSP) در لیست محافظت‌شده هستند و **هرگز غیرفعال نمی‌شوند** تا صدا، کنترل فرمان و دوربین دنده عقب سالم بمانند.
4. **اسکریپت ۱-کلیکه ADB بدون نیاز به روت (با بازگشت کامل به حالت کارخانه):**
   ```powershell
   # قفل کیوسک + تنظیم لانچر + غیرفعال‌سازی ایمن سرویس‌های اضافه (از طریق Wi-Fi یا USB ADB)
   .\tools\arsin-car-optimizer.ps1 -Mode optimize -DeviceIp 192.168.1.50 -SetDeviceOwner

   # بازگردانی ۱۰۰٪ تمام سرویس‌ها، انیمیشن‌ها و خروج از قفل کیوسک در هر زمان
   .\tools\arsin-car-optimizer.ps1 -Mode restore -DeviceIp 192.168.1.50
   ```
   *(نسخه لینوکس/مک در `tools/arsin-car-optimizer.sh` نیز موجود است.)*

---

## دانلود و نصب

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) فایل متناسب با مانیتور خود را دریافت و نصب کنید:

| فایل APK | حجم | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | ~14.5 MB | مانیتورهای ۶۴ بیتی جدیدتر (UIS7862، TS10، Qualcomm و...) — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | ~11.6 MB | مانیتورهای ۳۲ بیتی اقتصادی (AC8227L، Allwinner T3 و اندروید ۸/۹) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | ~44.7 MB | نسخه جامع (سازگار با تمام معماری‌ها) |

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
طراحی رابط کاربری، منطق رینگ ۵-LED و پروتکل USB HID ولوم‌ها با الهام از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** برای پلتفرم اندروید ۸ به بالا بازطراحی و پیاده‌سازی شده است.
