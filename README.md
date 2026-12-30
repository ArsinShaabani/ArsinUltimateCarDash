<p align="center">
  <img src="docs/images/brand_banner.jpg" alt="ArsinUltimateCarDash" width="100%" />
</p>

# ArsinUltimateCarDash

داشبورد، لانچر اختصاصی، دیاگ تخصصی فارسی، سیستم اسپرت/تیونینگ و مرکز اپل کارپلی بی‌سیم فوق‌سبک و متن‌باز برای **مانیتورهای افترمارکت اندرویدی خودرو (Android 8.0+ / API 26+)** — با طراحی لوکس OLED نئون، **دو ولوم چرخان متالیک هپتیک روی صفحه**، **۲۸ اپلیکیشن خودرویی**، **دیکودر زنده بدنه پژو ۲۰۶ (درب‌ها، دمای بیرون، کولر و کلید فرمان)** و **قفل کیوسک + سبک‌سازی ایمن اندروید**.

<p align="center">
  <a href="https://github.com/ArsinShaabani/ArsinUltimateCarDash/actions"><img src="https://img.shields.io/github/actions/workflow/status/ArsinShaabani/ArsinUltimateCarDash/android-ci.yml?label=Android%20CI&style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Version-v2.1.0%20Ultimate%20Edition-7BC96A?style=flat-square" alt="v2.1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-48E6FE?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a%20%7C%20x86__64-FFC107?style=flat-square" alt="ABI" />
  <img src="https://img.shields.io/badge/License-MIT-FFFFFF?style=flat-square" alt="MIT License" />
</p>

---

## تصاویر واقعی اجرای زنده برنامه (Live Android 1280×720 Screenshots)

<p align="center">
  <img src="docs/images/real_home_cockpit.png" alt="تصویر واقعی داشبورد اصلی Home Cockpit با ولوم‌های شیاردار متالیک و مینی‌نقشه زنده" width="96%" />
</p>

| دیاگ تخصصی کاملاً فارسی (`YMOBD B02-V` + ۷ مدل ۲۰۶) | پارامترهای زنده دسته‌بندی‌شده (۴ دسته تخصصی) |
| :---: | :---: |
| ![دیاگ تخصصی فارسی و انتخابگر ۲۰۶](docs/images/real_diag_bt_cars.png) | ![پارامترهای دسته‌بندی‌شده ECU](docs/images/real_diag_params.png) |

| دیکودر زنده بدنه ۲۰۶ (درب‌ها، صندوق، دمای بیرون، کولر، کلید فرمان) | پنجره تأیید دو مرحله‌ای ایمن برای ورود به حالت ویرایش |
| :---: | :---: |
| ![دیکودر بدنه و درب‌های پژو ۲۰۶](docs/images/real_diag_body206_open.png) | ![تأیید دو مرحله‌ای حالت ویرایش دیاگ](docs/images/real_diag_edit_confirm.png) |

| مرکز اپل کارپلی بی‌سیم + **AirPlay Pro و QR Code زنده** | داینوی مجازی (`WHP / BHP / Nm`) در حالت `SPORT+ TUNED` |
| :---: | :---: |
| ![اپل کارپلی و AirPlay Pro با QR Code](docs/images/real_carplay_hub.png) | ![داینوی مجازی Sport+ Tuned](docs/images/real_sport_dyno.png) |

| نقشه حرارتی تیونینگ WinOLS (`RPM × MAP`) + دیتالاگر CSV | دستیار صوتی همیشه-شنونده **`Hey Arsin` (`هی آرسین`)** |
| :---: | :---: |
| ![نقشه حرارتی تیونینگ ECU](docs/images/real_sport_heatmap.png) | ![دستیار صوتی Hey Arsin](docs/images/real_hey_arsin.png) |

---

## ویژگی‌های کلیدی (`v2.1.0 Ultimate Edition`)

- **۰. ولوم‌های CNC متالیک روی صفحه + دستیار صوتی واقعی `Hey Arsin` + آپدیت خودکار OTA روی نسخه قبلی:**
  - **ولوم‌های چرخان CNC (`216dp`):** حاشیه فلزی شیاردار ۲۴ دندانه، ۶ LED نگینی داخل بدنه فلزی، شیشه OLED مشکی عمیق و رینگ نئون پیشرفت بدون تداخل با بازخورد هپتیک.
  - **دستیار صوتی همیشه-شنونده `Arsin` (`Hey Arsin` / `هی آرسین`):** گوش دادن پیوسته در پس‌زمینه، نوار اکولایزر ۹ بانده زنده، پاسخ صوتی TTS و اجرای تمام فرمان‌ها (*حالت اسپرت/اکو/اسپرت پلاس، خواندن زنده دمای آب و باتری ۲۰۶، خطایابی دیاگ، اپل کارپلی، صدا، کولر، نقشه، موزیک و چک آپدیت*).
  - **آپدیت خودکار OTA از GitHub Releases (با کلید امضای یکپارچه دائمی):** بررسی خودکار نسخه جدید، انتخاب خودکار APK متناسب با CPU مانیتور (`arm64-v8a` / `armeabi-v7a`)، دانلود با نوار پیشرفت و **نصب مستقیم روی نسخه قبلی بدون خطای تداخل و بدون پاک شدن تنظیمات** (با تأیید کاربر و خروج خودکار از قفل کیوسک هنگام نصب).

- **۱. دیاگ تخصصی کاملاً فارسی (RTL) با دو حالت ایمن / ویرایش (`Persian Diag Pro`):**
  - **پشتیبانی بومی از `YMOBD B02-V` (BLE 5.1 GATT)** بدون نیاز به Pair در تنظیمات اندروید + پشتیبانی هم‌زمان از **ELM327 Classic SPP**.
  - **انتخابگر ۱۲ مدل خودرو و تمام ۷ نسخه پژو ۲۰۶** (TU5 کروز، TU5 سازه‌پویش، ME17/7.4.9، ME7.4.4/5، TU3 اکوماکس CAN، TU3 بوش KWP، والئو J34P/S2000 + ۲۰۷i، پارس/سمند/دنا و سایپا) + دکمه **تست خودکار پروتکل (`Auto-Probe 206`)**.
  - **دسته‌بندی کامل پارامترهای زنده:** ۱) موتور و احتراق، ۲) سوخت و هوا (Speed-Density)، ۳) خنک‌کاری و برق، ۴) بدنه و مالتی‌پلکس.
  - **دو حالت ایمنی واقعی:** پیش‌فرض **«حالت نمایش ایمن (فقط خواندنی)»**؛ ورود به **«حالت ویرایش و تنظیمات»** فقط پس از **پنجره تأیید دو مرحله‌ای** و در توقف کامل خودرو (قفل خودکار بالای `3 km/h`!) برای پاک‌سازی خطاها (`Mode 04`)، ریست آداپتیشن سوخت، راهنمای تعریف دریچه گاز ۲۰۶، فرمان‌های استاندارد UDS و کالیبراسیون دمای آب/حجم موتور/VE%/کیلومتر.
  - **خطایابی تمام بانک‌ها (`Mode 01/02/03/07/0A/09`):** خطاهای قطعی، موقت، دائمی، Freeze Frame، مانیتور آلایندگی و شماره شاسی VIN با دیکشنری دوزبانه ۵۵+ خطای رایج پژو و ایران‌خودرو.

- **۲. دیکودر زنده بدنه خودرو (درب‌ها، دمای بیرون، کولر و کلیدهای پشت فرمان):**
  - **دیکود دوگانه (`Peugeot206BodyCanDecoder` + پل کنباس باکس مانیتور):** خواندن هم‌زمان فریم‌های مستند PSA CAN2004 (`0x220` درب‌ها و صندوق، `0x0F6` دمای آینه و دنده عقب، `0x21F` دسته کنترل فرمان زیر فرمان، `0x1D0` کولر اتوماتیک و فن، `0x128` ترمز دستی/کمربند/چراغ‌ها) + Broadcastهای کنباس باکس مانیتورهای چینی (`Raise / Hiworld / FYT / TS10`).
  - **یادگیری زنده CAN اکوماکس (`Live Byte-Diff Auto-Learner`)** برای شکار و ذخیره فریم‌های اختصاصی BCM کروز / CBM سازه‌پویش + **پاپ‌آپ گرافیکی لحظه‌ای بازشدن درب‌ها** با سیلوت اختصاصی پژو ۲۰۶ در تمام صفحات!

- **۳. مرکز اپل کارپلی بی‌سیم (`Wireless CarPlay Hub`) — هم برای مانیتورهای با چیپ و هم بدون چیپ:**
  - **حالت ۱ — مانیتور دارای چیپ MFi:** تشخیص و اجرای یک‌لمسی `ZLINK5` / `TLink5` / `CarLink 2.0` / `SpeedPlay` / `CarLetter`.
  - **حالت ۲ — مانیتور بدون چیپ + دانگل Carlinkit (`CPC200-CCPA`):** **درایور بومی USB باینری (`0x55AA55AA`) + دیکودر سخت‌افزاری `MediaCodec H.264` + ارسال لمس مستقیم** بدون نیاز به نصب اپ AutoKit!
  - **حالت ۳ — بدون چیپ و بدون دانگل (`AirPlay & Live Cast Pro` با QR Code):** انتشار واقعی **Apple Bonjour (`_airplay._tcp` پورت 7000)** برای دریافت مستقیم عکس و ویدیوی AirPlay + **QR Code قابل اسکن با دوربین آیفون** برای باز کردن وب‌اپ اختصاصی (استریم زنده دوربین/تصویر روی صفحه، ارسال فوری مقصد به نقشه MapLibre، پخش لینک MP4/HLS و ریموت کامل خودرو و «هی آرسین» + **نوار کناری شیشه‌ای Apple CarPlay**).

- **۴. اپلیکیشن تخصصی اسپرت و تیونینگ (`Sport & Tune Telemetry Pro`):**
  - **۴ حالت رانندگی و تیونینگ:** **`ECO`** (اکو و Eco Score)، **`STREET`** (شهری)، **`SPORT`** (نمونه‌برداری سریع Fast-Poll + شیفت‌لایت)، و **`SPORT+ TUNED`** (مخصوص خودروهای ریمپ و تیون‌شده با ردلاین قابل افزایش تا `8000 RPM`!).
  - **داینامومتر مجازی در سطح جهانی (`WHP / BHP / Torque Nm`):** محاسبه دقیق فیزیکی با در نظر گرفتن جرم، ضریب درگ `Cd`، سطح مقطع، مقاومت غلتش، شیب جاده و **ضریب اصلاح چگالی هوای SAE J1349** همراه با نمودار دوخطی نئون زنده.
  - **آزمایشگاه تیونینگ WinOLS-Style:** **نقشه حرارتی ۳۰ سلولی `6 RPM × 5 MAP`** برای بررسی مخلوط سوخت (`STFT+LTFT`) و آوانس جرقه در هر بار و دور، نمایش زنده **AFR / Lambda**، **تشخیص ریسک ناک (`Knock Retard Risk%`)** و **ضبط فایل CSV DataLog (۱۷ کانال)** برای ارسال مستقیم به تیونر/ریمپ‌کار.
  - **تایمرهای کامل پیست و ترمز:** `0–60`، `0–100`، `60–100 رولینگ`، `100–200`، `1/4 مایل`، **مسافت ترمز `100–0`** به متر و **رادار 2-Axis G-Force**.

- **۵. ۲۸ اپلیکیشن کامل + ولوم‌های شیاردار متالیک + قفل کیوسک و سبک‌سازی ایمن اندروید:**
  - نقشه برداری آفلاین/آنلاین **MapLibre**، اکولایزر ۵ بانده **DSP EQ**، حالت **HUD آینه‌ای شب**، **TPMS**، **GPX Trails**، شیب‌سنج آفرود، دش‌کم حلقه‌ای **CameraX**، پخش‌کننده سخت‌افزاری **Media3 ExoPlayer**، رادیو FM، رادار **ADS-B / AIS**، **قفل کیوسک (`Default Car Launcher + LockTask`)** و **سپر ایمنی MCU (`HeadUnitSafetyWhitelist`)** به همراه اسکریپت ۱-کلیکه ADB بدون روت (`tools/arsin-car-optimizer.ps1`).

---

## مستندات تخصصی پژو ۲۰۶ ایرانیزه و `YMOBD B02-V`

- **[docs/PEUGEOT_206_IRANIZE_OBD_CAN.md](docs/PEUGEOT_206_IRANIZE_OBD_CAN.md)** — نقشه پین‌ها، راهنمای اتصال `YMOBD B02-V`، لیست کامل ECUها، رشته‌های AT Init، فرمول Speed-Density و کدهای خطای رایج ۲۰۶.

---

## دانلود و نصب

از صفحه [GitHub Releases](https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest) نسخه مناسب مانیتور خود را دریافت کنید:

| فایل APK | حجم تقریبی | مناسب برای |
|---|---|---|
| `ArsinUltimateCarDash-android8plus-arm64-v8a.apk` | ~14.7 MB | مانیتورهای ۶۴ بیتی (UIS7862، TS10، Qualcomm و...) — **پیشنهادی** |
| `ArsinUltimateCarDash-android8plus-armeabi-v7a.apk` | ~11.8 MB | مانیتورهای ۳۲ بیتی اقتصادی اندروید ۸ و ۹ (AC8227L، Allwinner T3 و...) |
| `ArsinUltimateCarDash-android8plus-universal.apk` | ~44.9 MB | نسخه جامع (سازگار با تمام معماری‌ها شامل امولاتور `x86_64`) |

---

## بیلد از سورس

```bash
git clone https://github.com/ArsinShaabani/ArsinUltimateCarDash.git
cd ArsinUltimateCarDash
./gradlew testDebugUnitTest assembleRelease
```

---

## مجوز و منابع

منتشرشده تحت مجوز **MIT** ([LICENSE](LICENSE) و [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).  
طراحی کانسپت OLED، منطق رینگ ۵-LED و پروتکل USB HID ولوم‌ها با الهام از پروژه متن‌باز **[TrailCurrent Godwit](https://github.com/trailcurrentoss/TrailCurrentGodwit)** برای مانیتورهای اندروید ۸ به بالا بازطراحی و به‌طور کامل توسعه داده شده است.
