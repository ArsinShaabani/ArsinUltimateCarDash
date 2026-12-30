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
  <img src="https://img.shields.io/badge/Release-v2.1.1%20Ultimate%20Edition-7BC96A?style=flat-square" alt="v2.1.1" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-48E6FE?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/APK%20Size-11.8--14.8%20MB-FFC107?style=flat-square" alt="APK Size" />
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

**ArsinUltimateCarDash** هر مانیتور افترمارکت اندرویدی اقتصادی (حتی با ۲ گیگابایت رم و اندروید ۸) را به یک **کاکپیت هوشمند یکپارچه در سطح خودروهای پرچمدار مدرن** تبدیل می‌کند — با **۲۸ اپلیکیشن بومی** در یک فایل فوق‌سبک (`14.8 MB`)، بدون نیاز اجباری به سخت‌افزار جانبی و آماده توسعه برای پروژه‌های خودرویی و ناوگانی **آونریکس (Avenrix)**.

| شاخص کلیدی محصول | مشخصات واقعی پیاده‌سازی‌شده (`v2.1.1`) |
|---|---|
| **گستره امکانات** | **۲۸ اپلیکیشن یکپارچه** (کاکپیت CNC، دیاگ فارسی دوحالته، اسپرت و داینو، کارپلی/AirPlay، نقشه MapLibre، DSP EQ، HUD شب، TPMS، دش‌کم و...) |
| **عملکرد و سازگاری** | `Android 8.0–15` · معماری‌های `arm64-v8a` (`14.8 MB`) و `armeabi-v7a` (`11.8 MB`) · صفر Blur سنگین GPU · ماژول‌های اختیاری با `0 MB RAM` در حالت خاموش |
| **دیاگ و شبکه خودرو** | پشتیبانی بومی **`YMOBD B02-V` (BLE 5.1)** + **ELM327 SPP** · ۱۲ پروفایل خودرو (۷ نسخه پژو ۲۰۶) · دیکود بدنه CAN + یادگیرنده زنده `Auto-Learner` |
| **ایمنی، کیوسک و OTA** | تأیید دو مرحله‌ای ویرایش ECU + قفل سرعت `>3 km/h` · سپر ایمنی MCU مانیتورهای چینی · **آپدیت خودکار OTA از گیت‌هاب با امضای یکپارچه** |

---

## گالری واقعی اجرای زنده اپلیکیشن (Live Android 1280×720 Showcase)

> تمام تصاویر زیر **اسکرین‌شات واقعی از اجرای زنده اپلیکیشن کامپایل‌شده** روی امولاتور `1280×720` هستند (نه ماکاپ گرافیکی!).

<p align="center">
  <img src="docs/images/real_home_cockpit.png" alt="تصویر واقعی داشبورد اصلی Home Cockpit — ولوم ۲۴ نگینه ۳۶۰ درجه (۵۵٪ صدا / ۱۰۰٪ روشنایی)" width="96%" />
</p>

| تغییر پویای بار دوار ۲۴ نگینه روی هر دو ولوم (`30%` صدا / `70%` روشنایی) | دیاگ تخصصی کاملاً فارسی (`YMOBD B02-V` + ۷ مدل ۲۰۶) |
| :---: | :---: |
| ![ولوم ۲۴ نگینه در حالت ۳۰٪ و ۷۰٪](docs/images/real_home_cockpit_30_70.png) | ![دیاگ تخصصی فارسی و انتخابگر ۲۰۶](docs/images/real_diag_bt_cars.png) |

| پارامترهای زنده دسته‌بندی‌شده (۴ دسته تخصصی) | دیکودر زنده بدنه ۲۰۶ (درب‌ها، صندوق، دمای بیرون، کولر، کلید فرمان) |
| :---: | :---: |
| ![پارامترهای دسته‌بندی‌شده ECU](docs/images/real_diag_params.png) | ![دیکودر بدنه و درب‌های پژو ۲۰۶](docs/images/real_diag_body206_open.png) |

| پنجره تأیید دو مرحله‌ای ایمن برای ورود به حالت ویرایش ECU | اپل کارپلی بی‌سیم + **AirPlay & Live Cast Pro (با QR Code)** |
| :---: | :---: |
| ![تأیید دو مرحله‌ای حالت ویرایش دیاگ](docs/images/real_diag_edit_confirm.png) | ![اپل کارپلی و AirPlay Pro با QR Code](docs/images/real_carplay_hub.png) |

| داینوی مجازی (`WHP / BHP / Nm`) در حالت `SPORT+ TUNED` | نقشه حرارتی تیونینگ WinOLS (`RPM × MAP`) + دیتالاگر CSV |
| :---: | :---: |
| ![داینوی مجازی Sport+ Tuned](docs/images/real_sport_dyno.png) | ![نقشه حرارتی تیونینگ ECU](docs/images/real_sport_heatmap.png) |

| دستیار صوتی همیشه-شنونده **`Hey Arsin` (`هی آرسین`)** | کانسپت پرچمدار اولیه (`Flagship Reference`) |
| :---: | :---: |
| ![دستیار صوتی Hey Arsin](docs/images/real_hey_arsin.png) | ![کانسپت طراحی کابین](docs/images/preview_cockpit_home.jpg) |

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

## شش قابلیت کلیدی محصول (`v2.1.1 Ultimate Edition`)

1. **کاکپیت OLED با دو ولوم CNC ۲۴-نگینه تمام‌دوار (`360° Dynamic Jewel-Bar Dials`):** ولوم‌های شیاردار تیتانیومی (`224dp`) با **۲۴ نگین LED تمام‌دوار ۳۶۰ درجه** که به‌عنوان بار زندهٔ واقعی، همگام با تغییر صدا، روشنایی، دما یا زوم به‌صورت ساعتگرد با انیمیشن نرم روشن و خاموش می‌شوند — همراه با رینگ نئون داخلی هم‌زاویه و هماهنگی کامل با ولوم‌های فیزیکی USB (`Waveshare Knob 1.8"` / `CrowPanel 1.28"`).
2. **دیاگ تخصصی کاملاً فارسی دوحالته + دیکودر بدنه خودرو (`Persian Diag Pro`):** پشتیبانی بومی `YMOBD B02-V (BLE 5.1)` و `ELM327 SPP`، ۱۲ مدل خودرو (۷ تیپ پژو ۲۰۶)، خطایابی تمام بانک‌ها (`01/02/03/04/07/09/0A`)، حالت نمایش ایمن در برابر حالت ویرایش با تأیید دو مرحله‌ای + دیکود زنده ۴ درب، صندوق، دمای بیرون، کولر و کلید فرمان (CAN مستقیم + `Auto-Learner` + کنباس باکس مانیتور).
3. **اپلیکیشن تخصصی اسپرت و تیونینگ (`Sport & Tune Telemetry Pro`):** ۴ حالت **`ECO / STREET / SPORT / SPORT+ TUNED`**، نوار ۱۶-LED شیفت‌لایت، داینوی مجازی واقعی (`WHP/BHP/Nm` + `SAE J1349`)، نقشه حرارتی ۳۰ سلولی **WinOLS (`RPM × MAP`)**، تشخیص ریسک ناک، تایمرهای شتاب و ترمز `100–0` و دیتالاگر CSV (۱۷ کانال).
4. **مرکز اپل کارپلی بی‌سیم ۳-لایه (`CarPlay & AirPlay Pro`):**
   - مانیتور با چیپ MFi ← اتصال مستقیم `ZLINK5 / TLink5 / CarLink / SpeedPlay`
   - مانیتور بدون چیپ + دانگل Carlinkit ← درایور بومی USB `0x55AA55AA` + دیکودر سخت‌افزاری `MediaCodec H.264`
   - بدون چیپ و بدون دانگل ← سرویس واقعی **Apple Bonjour AirPlay** + **QR Code قابل اسکن با دوربین آیفون** برای استریم زنده تصویر/عکس/ویدیو، ارسال مقصد به نقشه و ریموت خودرو کنار سایدبار CarPlay.
5. **دستیار صوتی همیشه-شنونده `Hey Arsin` (`هی آرسین`):** بیدارباش پیوسته فارسی/انگلیسی با پاسخ صوتی TTS، اکولایزر ۹ بانده زنده و اجرای تمام فرمان‌های خودرویی و خواندن زنده دمای آب/باتری/خطاها.
6. **قفل کیوسک اختصاصی، سبک‌سازی ایمن MCU و آپدیت خودکار OTA:** تبدیل کامل مانیتور به سیستم اختصاصی با سپر `HeadUnitSafetyWhitelist` + بروزرسانی مستقیم روی نسخه قبلی از GitHub Releases با کلید امضای یکپارچه.

---

## دانلود APK آماده و بیلد از سورس

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) نسخه مناسب را دریافت کنید (از `v2.1.0` به بعد آپدیت‌های بعدی مستقیم داخل خود برنامه نصب می‌شوند):

| فایل APK | حجم | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | `~14.8 MB` | مانیتورهای ۶۴ بیتی (UIS7862، TS10، Qualcomm و...) — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | `~11.8 MB` | مانیتورهای ۳۲ بیتی اقتصادی اندروید ۸ و ۹ (AC8227L، Allwinner T3 و...) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | `~44.9 MB` | نسخه جامع (شامل معماری امولاتور `x86_64`) |

```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash
./gradlew testDebugUnitTest assembleRelease
```

---

## مجوز و منابع

منتشرشده تحت مجوز **MIT** ([LICENSE](LICENSE) و [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).  
الهام‌گرفته در طراحی اولیه OLED و پروتکل رینگ ۵-LED از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** و به‌طور کامل بازمعماری و توسعه‌یافته برای مانیتورهای اندرویدی خودرو.
