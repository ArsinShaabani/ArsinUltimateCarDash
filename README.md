<p align="center">
  <img src="docs/images/brand_banner.jpg" alt="ArsinUltimateCarDash — Flagship Automotive OS" width="100%" />
</p>

<h1 align="center">ArsinUltimateCarDash</h1>

<p align="center">
  <strong>سیستم‌عامل کابین، لانچر پرچمدار، دیاگ تخصصی فارسی، آزمایشگاه اسپرت/تیونینگ و مرکز اپل کارپلی بی‌سیم برای مانیتورهای اندرویدی خودرو (Android 8.0+)</strong><br/>
  <sub>ارائه‌شده برای معرفی محصول و دسترسی کامل همکاران و تیم فنی <strong>آونریکس (Avenrix)</strong></sub>
</p>

<p align="center">
  <a href="https://github.com/ArsinShaabani/ArsinUltimateCarDash/actions"><img src="https://img.shields.io/github/actions/workflow/status/ArsinShaabani/ArsinUltimateCarDash/android-ci.yml?label=Android%20CI&style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Release-v3.0.0%20Commercial%20Flagship-7BC96A?style=flat-square" alt="v3.0.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-48E6FE?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/APK%20Size-3.7%20MB%20Ultra--Light-FFC107?style=flat-square" alt="APK Size 3.7 MB" />
  <img src="https://img.shields.io/badge/Avenrix-Product%20%26%20Tech%20Portal-A855F7?style=flat-square" alt="Avenrix" />
  <img src="https://img.shields.io/badge/License-MIT-FFFFFF?style=flat-square" alt="MIT License" />
</p>

<p align="center">
  <a href="docs/PRODUCT_PITCH_AVENRIX.md"><strong>معرفی اجرایی محصول (آونریکس)</strong></a> ·
  <a href="docs/README.md"><strong>مرکز مستندات فنی</strong></a> ·
  <a href="docs/ARCHITECTURE.md"><strong>معماری سیستم</strong></a> ·
  <a href="docs/PROTOCOLS_AND_HARDWARE.md"><strong>پروتکل‌ها و سخت‌افزار</strong></a> ·
  <a href="docs/PEUGEOT_206_IRANIZE_OBD_CAN.md"><strong>مستندات OBD/CAN ۲۰۶</strong></a> ·
  <a href="docs/KIOSK_OTA_AND_DEPLOYMENT.md"><strong>کیوسک، OTA و آنبوردینگ</strong></a>
</p>

---

## معرفی کوتاه برای تیم و مدیران آونریکس (Executive Snapshot)

**ArsinUltimateCarDash** هر مانیتور افترمارکت اندرویدی اقتصادی (حتی با ۲ گیگابایت رم و اندروید ۸) و هر گوشی اندرویدی را به یک **سیستم‌عامل کابین هوشمند تجاری و پرچمدار** تبدیل می‌کند — با **۲۸ اپلیکیشن کاملاً واقعی و عملیاتی** (صفر دکمه نمایشی یا فیک!) در یک فایل فوق‌سبک (**فقط `3.75 MB`**!) و آماده عرضه تجاری و ناوگانی برای **آونریکس (Avenrix)**.

| شاخص کلیدی محصول | مشخصات واقعی پیاده‌سازی‌شده (`v3.0.0 Commercial Flagship`) |
|---|---|
| **گستره امکانات واقعی** | **۲۸ اپلیکیشن ۱۰۰٪ عملیاتی**: کاکپیت CNC با ۲۴ نگین ۳۶۰°، مسیریاب خیابان‌به‌خیابان فارسی (OSRM + OSMDroid)، دستیار صوتی بی‌صدا DSP، استریم زنده بی‌خطا (تا ۲۵۰ MB ویدیو)، دیاگ فارسی، داینو/تیونینگ، هواشناسی زنده، رادار پرواز ADS-B، رادیو اینترنتی زنده، دش‌کم MP4، مخاطبین گوشی، TPMS بلوتوث واقعی |
| **عملکرد و سازگاری** | `Android 8.0–15` · حجم فوق‌سبک **`3.75 MB`** (`arm64-v8a` / `armeabi-v7a`) · صفر کرش Native GL · کش آفلاین ۱۲۸ مگابایتی نقشه · ماژول‌های اختیاری با `0 MB RAM` در حالت خاموش |
| **دیاگ و شبکه خودرو** | پشتیبانی بومی **`YMOBD B02-V` (BLE 5.1)** + **ELM327 SPP** · ۱۲ پروفایل خودرو (۷ نسخه پژو ۲۰۶) · دیکود بدنه CAN + یادگیرنده زنده `Auto-Learner` · حسگرهای زنده GPS+IMU گوشی پیش از اتصال OBD |
| **ایمنی، کیوسک و OTA** | تأیید دو مرحله‌ای ویرایش ECU + قفل سرعت `>3 km/h` · سپر ایمنی MCU مانیتورهای چینی · **آپدیت خودکار OTA از گیت‌هاب با امضای یکپارچه** |

---

## گالری واقعی اجرای زنده اپلیکیشن (Live Android 1280×720 Showcase)

> تمام تصاویر زیر **اسکرین‌شات واقعی از اجرای زنده اپلیکیشن کامپایل‌شده** روی امولاتور `1280×720` هستند (نه ماکاپ گرافیکی!).

<p align="center">
  <img src="docs/images/real_home_cockpit.png" alt="تصویر واقعی داشبورد اصلی v3.0.0 — ولوم ۲۴ نگینه ۳۶۰ درجه، مینی‌مپ زنده مسیر تهران و دمای واقعی GPS" width="96%" />
</p>

| مسیریاب واقعی خیابان‌به‌خیابان فارسی تهران (OSRM + چرخش نقشه + ETA زنده) | استریم زنده بدون خطا روی HTTP LAN + آپلود ویدیو تا ۲۵۰ MB + Miracast |
| :---: | :---: |
| ![مسیریاب واقعی فارسی خیابان به خیابان](docs/images/real_nav_tehran_route.png) | ![استریم زنده بی‌خطای تصویر روی Live Cast Studio](docs/images/real_livecast_received.png) |

| دستیار صوتی بی‌بوق **`Hey Arsin`** (آموزش صدای شخصی DSP بدون دینگ‌دینگ) | هواشناسی زنده GPS (فعلی + ۱۰ ساعته + ۵ روزه از Open-Meteo) |
| :---: | :---: |
| ![دستیار صوتی بی‌بوق Hey Arsin DSP](docs/images/real_hey_arsin.png) | ![هواشناسی زنده GPS](docs/images/real_weather_live.png) |

| رادیو اینترنتی FM زنده (پخش واقعی Media3 ExoPlayer + استریم دلخواه) | پایش واقعی TPMS بلوتوث (BLE Scanner + ثبت دستی PSI + خطاهای ECU) |
| :---: | :---: |
| ![رادیو اینترنتی زنده](docs/images/real_radio_live.png) | ![پایش واقعی باد لاستیک و سلامت ECU](docs/images/real_tpms_live.png) |

| تغییر پویای بار دوار ۲۴ نگینه روی هر دو ولوم (`30%` صدا / `70%` روشنایی) | دیاگ تخصصی کاملاً فارسی (`YMOBD B02-V` + ۷ مدل ۲۰۶) |
| :---: | :---: |
| ![ولوم ۲۴ نگینه در حالت ۳۰٪ و ۷۰٪](docs/images/real_home_cockpit_30_70.png) | ![دیاگ تخصصی فارسی و انتخابگر ۲۰۶](docs/images/real_diag_bt_cars.png) |

| پارامترهای زنده دسته‌بندی‌شده (۴ دسته تخصصی) | دیکودر زنده بدنه ۲۰۶ (درب‌ها، صندوق، دمای بیرون، کولر، کلید فرمان) |
| :---: | :---: |
| ![پارامترهای دسته‌بندی‌شده ECU](docs/images/real_diag_params.png) | ![دیکودر بدنه و درب‌های پژو ۲۰۶](docs/images/real_diag_body206_open.png) |

| پنجره تأیید دو مرحله‌ای ایمن برای ورود به حالت ویرایش ECU | داینوی مجازی (`WHP / BHP / Nm`) در حالت `SPORT+ TUNED` |
| :---: | :---: |
| ![تأیید دو مرحله‌ای حالت ویرایش دیاگ](docs/images/real_diag_edit_confirm.png) | ![داینوی مجازی Sport+ Tuned](docs/images/real_sport_dyno.png) |

| نقشه حرارتی تیونینگ WinOLS (`RPM × MAP`) + دیتالاگر CSV | کانسپت پرچمدار اولیه (`Flagship Reference`) |
| :---: | :---: |
| ![نقشه حرارتی تیونینگ ECU](docs/images/real_sport_heatmap.png) | ![کانسپت طراحی کابین](docs/images/preview_cockpit_home.jpg) |

---

## مرکز مستندات فنی تیم آونریکس (Technical Documentation Hub)

برای همکاران فنی، مدیران محصول و تیم QA در **آونریکس** تمام مستندات به‌صورت ساختاریافته و جداگانه در پوشه `docs/` آماده شده است:

| سند | مخاطب اصلی | محتوای کلیدی |
|---|---|---|
| **[`docs/PRODUCT_PITCH_AVENRIX.md`](docs/PRODUCT_PITCH_AVENRIX.md)** | مدیران، تیم محصول و کسب‌وکار | معرفی اجرایی، ارزش پیشنهادی، جدول مقایسه با بازار، شاخص‌های KPI و نقشه راه OEM |
| **[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)** | مهندسان اندروید و UI/UX | نمودار معماری Mermaid، نقشه کامل تمام فایل‌های Kotlin/Compose و مهندسی کارایی روی رم ۲ گیگ |
| **[`docs/PROTOCOLS_AND_HARDWARE.md`](docs/PROTOCOLS_AND_HARDWARE.md)** | مهندسان سخت‌افزار، پروتکل و IoT | پروتکل USB HID ۶۴ بایتی ولوم‌ها، BLE `YMOBD B02-V`، باینری Carlinkit H.264، AirPlay/REST API، فیزیک داینو و «هی آرسین» |
| **[`docs/PEUGEOT_206_IRANIZE_OBD_CAN.md`](docs/PEUGEOT_206_IRANIZE_OBD_CAN.md)** | تیم خودرو، دیاگ و شبکه CAN | پین‌اوت سوکت، اتصال `YMOBD B02-V`، جدول کامل ECUهای ۲۰۶، فرمول Speed-Density و دیکود بدنه |
| **[`docs/KIOSK_OTA_AND_DEPLOYMENT.md`](docs/KIOSK_OTA_AND_DEPLOYMENT.md)** | تیم استقرار، QA و DevOps | قفل کیوسک، سپر MCU، نمودار سیستم OTA با امضای یکپارچه، آنبوردینگ توسعه‌دهنده و امولاتور `1280×720` |
| **[`docs/README.md`](docs/README.md)** | کل تیم آونریکس | صفحه فهرست کامل و نقشه راهبری مستندات پروژه |

---

## هفت ستون کلیدی نسخه تجاری (`v3.0.0 Commercial Flagship`)

1. **کاکپیت OLED واکنش‌گرا با دو ولوم CNC ۲۴-نگینه تمام‌دوار (`360° Dynamic Jewel-Bar Dials`):** ولوم‌های شیاردار تیتانیومی با **۲۴ نگین LED تمام‌دوار ۳۶۰ درجه** که به‌عنوان بار زندهٔ واقعی، همگام با تغییر صدا، روشنایی، دما یا زوم به‌صورت ساعتگرد روشن و خاموش می‌شوند، همراه با مینی‌مپ زنده مسیر فعال روی صفحه اصلی و تطبیق کامل با گوشی‌ها و مانیتورهای `1024×600` و `1280×720`.
2. **مسیریاب واقعی خیابان‌به‌خیابان فارسی (`OSRM + OSMDroid HD`):** نقشه ۳-حالته (خیابان‌های فارسی شب OLED، دارک HD، روز HD) با **کش آفلاین ۱۲۸ مگابایتی** و **صفر کرش Native GL**؛ مسیریابی واقعی خیابان‌به‌خیابان با چسباندن نشانگر خودرو داخل معابر (`Road-Snapping`)، چرخش خودکار نقشه در جهت حرکت (`Heading-Up`)، مسیر جایگزین، جستجوی دوزبانه + ۱-لمسه پمپ بنزین/پارکینگ/تعمیرگاه/بیمارستان/کافه، لمس طولانی روی هر خیابان، ساعت دقیق رسیدن (ETA)، لیست کامل پیچ‌ها، اعلام صوتی فارسی، مسیریابی مجدد خودکار (`Auto-Reroute`) و شبیه‌ساز حرکت واقعی روی خیابان‌ها.
3. **دستیار صوتی ۱۰۰٪ بی‌بوق `Hey Arsin` (`Zero-Beep DSP Engine`):** حذف کامل حلقه پس‌زمینه `SpeechRecognizer` اندروید (صفر صدای «دینگ‌دینگ» قطع و وصل روی گوشی و مانیتور!)؛ مجهز به موتور پردازش صوتی خام **Goertzel/DTW (`AudioRecord` 16kHz)** با آموزش صدای شخصی ۱.۵ ثانیه‌ای کاربر برای بیدارباش آفلاین و کاملاً بی‌صدا + حالت لمسی Push-to-Talk.
4. **مرکز کارپلی بی‌سیم و استریم زنده بی‌خطا (`AirPlay & Live Cast Studio`):** رفع کامل خطای `navigator.mediaDevices` روی مرورگرهای HTTP LAN با ثبت دوربین بومی، ارسال عکس گالری، **آپلود استریم مستقیم ویدیو تا ۲۵۰ مگابایت** روی صفحه خودرو (پخش با ExoPlayer)، ارسال لینک HLS/MP4، اولویت‌بندی هوشمند IP وای‌فای/هات‌اسپات + پل ۱-لمسه Miracast اندروید در کنار پشتیبانی بومی `ZLINK5/TLink5` و دانگل `Carlinkit H.264`.
5. **دیاگ تخصصی فارسی + آزمایشگاه اسپرت و داینو (`Persian Diag + Sport Pro`):** پشتیبانی بومی `YMOBD B02-V (BLE 5.1)` و `ELM327 SPP`، ۱۲ مدل خودرو (۷ تیپ پژو ۲۰۶)، تأیید دو مرحله‌ای ویرایش ECU، دیکود بدنه ۲۰۶ + `Auto-Learner`، و کارکرد زنده آزمایشگاه اسپرت/داینو حتی روی گوشی از طریق تلفیق GPS+IMU پیش از اتصال OBD.
6. **تبدیل تمام ماژول‌های باقی‌مانده به سرویس‌های ۱۰۰٪ واقعی:** هواشناسی زنده GPS (Open-Meteo ساعتی و ۵ روزه)، رادار پروازهای واقعی اطراف (OpenSky ADS-B)، رادیو اینترنتی زنده (Media3 ExoPlayer)، موزیک‌پلیر با کاور آلبوم و کنترل مستقیم Spotify/YouTube Music، ضبط واقعی ویدیوی MP4 دش‌کم با CameraX و تغییر لنز، گالری واقعی تصاویر گوشی، اسکنر واقعی `BluetoothLeScanner` برای سنسورهای TPMS + ثبت دستی PSI و خواندن مخاطبین واقعی گوشی با شماره‌گیری مستقیم.
7. **قفل کیوسک اختصاصی، سبک‌سازی ایمن MCU و آپدیت خودکار OTA:** تبدیل کامل مانیتور به سیستم اختصاصی با سپر `HeadUnitSafetyWhitelist` + بروزرسانی مستقیم روی نسخه قبلی از GitHub Releases با کلید امضای یکپارچه در حجم باورنکردنی **`3.75 MB`**.

---

## دانلود APK آماده و بیلد از سورس

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) نسخه مناسب را دریافت کنید (کاربران نسخه‌های `v2.1.x` می‌توانند مستقیماً از داخل بخش «آپدیت برنامه» روی نسخه فعلی بروزرسانی کنند):

| فایل APK | حجم | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | **`~3.75 MB`** | مانیتورهای ۶۴ بیتی (UIS7862، TS10، Qualcomm) و گوشی‌های مدرن — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | **`~3.74 MB`** | مانیتورهای ۳۲ بیتی اقتصادی اندروید ۸ و ۹ (AC8227L، Allwinner T3 و...) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | **`~3.92 MB`** | نسخه جامع سازگار با تمام معماری‌ها (شامل امولاتور `x86_64`) |

```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash
./gradlew testDebugUnitTest assembleRelease
```

---

## مجوز و منابع

منتشرشده تحت مجوز **MIT** ([LICENSE](LICENSE) و [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).  
الهام‌گرفته در طراحی اولیه OLED و پروتکل رینگ ۵-LED از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** و به‌طور کامل بازمعماری و توسعه‌یافته برای مانیتورهای اندرویدی خودرو.
