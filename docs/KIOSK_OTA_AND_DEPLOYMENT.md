# راهنمای استقرار، قفل کیوسک، سیستم OTA و آنبوردینگ مهندسان آونریکس (Avenrix)

این مستند راهنمای عملی نصب، سبک‌سازی ایمن مانیتور، بروزرسانی خودکار درون‌برنامه‌ای (OTA)، راه‌اندازی محیط توسعه و اجرای تست‌ها روی امولاتور `1280×720` برای تیم فنی **آونریکس (Avenrix)** است.

---

## ۱. جریان آپدیت خودکار OTA و نصب مستقیم روی نسخه قبلی

```mermaid
sequenceDiagram
    participant App as ArsinUltimateCarDash (v2.1+)
    participant GH as GitHub Releases API
    participant User as کاربر / راننده
    participant OS as Android PackageInstaller / Root

    App->>GH: GET /repos/.../releases/latest (Background Check)
    GH-->>App: tag_name + Assets (arm64-v8a / armeabi-v7a / universal)
    App->>App: AppVersionComparator.isRemoteNewer() + pickBestApkAsset(Build.SUPPORTED_ABIS)
    App->>User: نمایش بنر «آپدیت جدید موجود است» (نصب هرگز بدون اجازه انجام نمی‌شود)
    User->>App: لمس «دانلود و نصب روی نسخه قبلی»
    App->>App: Export Prefs JSON Backup + دانلود با نوار پیشرفت در cache/updates/
    App->>OS: خروج موقت از Kiosk LockTask (stopLockTask)
    alt Root Available
        App->>OS: su -c "pm install -r -d <apk> && am start ..."
    else Standard Android 8+ (API 26+)
        App->>OS: FileProvider URI -> ACTION_VIEW (application/vnd.android.package-archive)
    end
    OS-->>App: نصب مستقیم (Overwrite) با امضای واحد arsin-release.keystore و حفظ کامل تنظیمات ✓
```

### چرا نصب مستقیم روی نسخه قبلی هیچ‌گاه خطای تداخل امضا نمی‌دهد؟
در [`app/build.gradle.kts`](../app/build.gradle.kts)، تمام بیلدهای محلی و GitHub Actions از یک کلید امضای یکپارچه (**`app/arsin-release.keystore`**، با امکان Override امن از طریق متغیرهای محیطی `ARSIN_KEYSTORE_PATH` / `ARSIN_STORE_PASS` / `ARSIN_KEY_ALIAS` / `ARSIN_KEY_PASS`) استفاده می‌کنند. بنابراین هر نسخه جدید (`versionCode` صعودی) مستقیماً روی نسخه قبلی نوشته می‌شود و تنظیمات کالیبراسیون ۲۰۶، Trip A/B و وضعیت Default Launcher حفظ می‌گردند.

---

## ۲. قفل کیوسک (Kiosk Mode) و سپر ایمنی MCU مانیتورهای چینی

در [`KioskAndDebloatManager.kt`](../app/src/main/java/ir/arsin/ultimatecardash/system/KioskAndDebloatManager.kt)، لیست سفید سخت‌افزاری **`HeadUnitSafetyWhitelist`** به‌صورت دائمی از سرویس‌های حیاتی مانیتورهای چینی محافظت می‌کند تا در هنگام سبک‌سازی اندروید، صدا، رادیو FM، بلوتوث تماس، کلیدهای فرمان و دوربین دنده عقب هرگز از کار نیفتند:

| پلتفرم مانیتور | پکیج‌های محافظت‌شده (هرگز غیرفعال نمی‌شوند) |
|---|---|
| **FYT / UIS7862 / Mekede / Teyes** | `com.syu.*` (`com.syu.ms`, `com.syu.canbus`, `com.syu.radio`, `com.syu.bt`, `com.syu.avm`) |
| **Topway TS10 / TS18 / Forfan** | `com.ts.*`, `com.forfan.*` |
| **XYAuto / MTK AC8227L / Jitu** | `com.xyauto.*`, `com.atc.*` |
| **Allwinner T3 / T5 / T8** | `com.tw.*` |
| **Qualcomm Snapdragon / KSW** | `com.wits.ksw*` |
| **هسته سیستم اندروید** | `com.android.systemui`, `com.android.bluetooth`, `com.android.settings`, `ir.arsin.ultimatecardash` |

### اسکریپت‌های ۱-کلیکه بهینه‌سازی و بازگردانی کامل (بدون نیاز به روت)
```powershell
# فعال‌سازی Device Owner + کیوسک + سبک‌سازی ایمن از طریق ADB روی Wi-Fi یا USB
.\tools\arsin-car-optimizer.ps1 -Mode optimize -DeviceIp 192.168.1.50 -SetDeviceOwner

# بازگردانی ۱۰۰٪ تمام پکیج‌ها به حالت کارخانه
.\tools\arsin-car-optimizer.ps1 -Mode restore -DeviceIp 192.168.1.50
```
*(نسخه لینوکس و مک نیز در [`tools/arsin-car-optimizer.sh`](../tools/arsin-car-optimizer.sh) موجود است.)*

---

## ۳. راهنمای شروع سریع برای مهندسان آونریکس (Developer Onboarding)

### پیش‌نیازها
- **JDK 17** (Temurin / Adoptium)
- **Android SDK** (`compileSdk = 35`, `build-tools 35.0.0`, `platform-tools`)

### کلون، تست و بیلد محلی
```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash

# اجرای کل مجموعه تست‌های واحد JVM (OBD/DTC, CAN 206, Carlinkit, Dyno, Hey Arsin, OTA, MCU Safety)
./gradlew testDebugUnitTest

# بیلد نهایی Release Split APKs (arm64-v8a, armeabi-v7a, x86_64, universal)
./gradlew assembleRelease
```
خروجی‌ها در `app/build/outputs/apk/release/` ساخته می‌شوند.

### تست بصری روی امولاتور سبک مانیتور خودرو (`1280×720 Landscape`)
برای بررسی UI روی کامپیوتر با کمترین مصرف رم (`1.5 GB RAM`، بدون Google Play):
1. ایمیج سبک `system-images/android-30/default/x86_64` را نصب و یک AVD افقی با مشخصات `hw.lcd.width=1280`, `hw.lcd.height=720`, `hw.lcd.density=160` ایجاد کنید.
2. فایل `app-x86_64-release.apk` را نصب کنید:
   ```bash
   adb install -r -g app/build/outputs/apk/release/app-x86_64-release.apk
   adb shell am start -n ir.arsin.ultimatecardash/.MainActivity
   ```
3. **میان‌برهای کیبورد تست روی میز (Bench Simulator در `MainActivity.kt`):**
   - چرخاندن/فشار ولوم چپ: `A` / `D` / `S` (`Shift+S` برای Hold)
   - چرخاندن/فشار ولوم راست: `J` / `L` / `K` (`Shift+K` برای Hold)

---

## ۴. چرخه انتشار خودکار (`GitHub Actions CI/CD`)

ورک‌فلو [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) روی هر پوش به `main` و هر تگ `v*`:
1. تمامی تست‌های واحد `testDebugUnitTest` را اجرا می‌کند.
2. نسخه `assembleRelease` را با امضای یکپارچه می‌سازد و خروجی‌های `arm64-v8a`، `armeabi-v7a` و `universal` را نام‌گذاری می‌کند.
3. هنگام پوش تگ جدید (مثلاً `git tag v2.2.0 && git push origin v2.2.0`) به‌صورت خودکار **GitHub Release** منتشر می‌کند تا سیستم **OTA درون‌برنامه‌ای** تمام خودروها بلافاصله نسخه جدید را شناسایی و به کاربر پیشنهاد دهد.
