# مرکز جامع مستندات فنی — ArsinUltimateCarDash (تیم آونریکس / Avenrix)

به مستندات رسمی و مهندسی پروژه **ArsinUltimateCarDash** خوش آمدید. این مجموعه طوری سازمان‌دهی شده است که تمام همکاران در **آونریکس (Avenrix)** — از مدیران و تیم محصول گرفته تا مهندسان اندروید، خودرو/CAN، سخت‌افزار و QA — بتوانند در چند دقیقه به اطلاعات دقیق و مستندات فنی بخش مرتبط با خود دسترسی داشته باشند.

---

## نقشه دسترسی سریع بر اساس نقش شما در آونریکس

| نقش / تیم | مستند پیشنهادی | آنچه در این سند می‌خوانید |
|---|---|---|
| **مدیران، تیم محصول و کسب‌وکار** | **[معرفی اجرایی محصول (Product Pitch)](PRODUCT_PITCH_AVENRIX.md)** | چشم‌انداز محصول، ارزش پیشنهادی، مزیت رقابتی، شاخص‌های فنی (`KPI`) و نقشه راه تجاری‌سازی |
| **مهندسان اندروید و رابط کاربری (UI/UX)** | **[معماری نرم‌افزار و نقشه سورس (Architecture)](ARCHITECTURE.md)** | نمودار معماری لایه‌ها، نقشه کامل پکیج‌ها و فایل‌های Kotlin/Compose، مدیریت `StateFlow` و بهینه‌سازی رم ۲ گیگ |
| **مهندسان سخت‌افزار، پروتکل و IoT** | **[مشخصات پروتکل‌ها و سخت‌افزار (Protocols)](PROTOCOLS_AND_HARDWARE.md)** | پروتکل باینری ۶۴ بایتی ولوم USB HID، درایور بومی Carlinkit H.264، سرویس Bonjour AirPlay + REST API، فیزیک داینوی مجازی و پایپ‌لاین صوتی «هی آرسین» |
| **تیم خودرو، عیب‌یابی و شبکه CAN** | **[مستندات تخصصی OBD-II و CAN پژو ۲۰۶ ایرانیزه](PEUGEOT_206_IRANIZE_OBD_CAN.md)** | پین‌اوت سوکت ۱۶ پین، راه‌اندازی دانگل `YMOBD B02-V (BLE 5.1)`، جدول کامل ECUها، رشته‌های AT Init، فرمول Speed-Density و دیکود شبکه بدنه |
| **تیم QA، استقرار و DevOps** | **[استقرار، قفل کیوسک، OTA و آنبوردینگ تیم](KIOSK_OTA_AND_DEPLOYMENT.md)** | راه‌اندازی محیط توسعه و امولاتور سبک `1280×720`، کلید امضای یکپارچه OTA، لیست سفید ایمنی MCU، اسکریپت‌های ADB و چرخه انتشار CI/CD |

---

## خلاصه وضعیت فعلی محصول (`v3.0.0 Commercial Flagship Edition`)

- **پلتفرم هدف:** مانیتورهای افترمارکت اندرویدی خودرو (`Android 8.0 Oreo / API 26` تا `Android 15 / API 35`) و گوشی‌های اندرویدی — سازگار با معماری‌های `arm64-v8a`، `armeabi-v7a` و `x86_64`.
- **حجم خروجی فوق‌سبک (R8 Minified):** فقط **`3.74 MB`** (نسخه ۳۲ بیتی اقتصادی) و **`3.75 MB`** (نسخه ۶۴ بیتی پیشنهادی) برای کل مجموعه **۲۸ اپلیکیشن ۱۰۰٪ واقعی خودرویی** (بدون کتابخانه‌های سنگین Native GL!).
- **تست و تحویل پیوسته (CI/CD):** مجموعه **۱۶ تست واحد خودکار JVM** (مسیریاب OSRM و Road-Snapping، موتور صوتی بی‌بوق Goertzel/DTW، هواشناسی Open-Meteo، نگین‌های ۳۶۰ درجه ولوم، دیکودرهای OBD/DTC، بدنه CAN، پروتکل HID ولوم، پروتکل باینری Carlinkit، موتور فیزیک داینو، سپر ایمنی MCU و مقایسه‌گر OTA) + ساخت و انتشار خودکار ریلیز در **GitHub Actions**.
- **بروزرسانی درون‌برنامه‌ای (OTA):** امضای یکپارچه (`app/arsin-release.keystore`) جهت نصب روان و مستقیم آپدیت‌های جدید روی نسخه قبلی با حفظ کامل تنظیمات کاربر.

---

## گالری تصاویر زنده اجراشده روی امولاتور `1280×720`

تمام تصاویر در مسیر [`docs/images/`](images/) نگهداری می‌شوند و مستقیماً از اجرای زنده اپلیکیشن ثبت شده‌اند:
- داشبورد اصلی با ولوم‌های ۲۴-نگینه و مینی‌مپ زنده مسیر: [real_home_cockpit.png](images/real_home_cockpit.png)
- مسیریاب واقعی خیابان‌به‌خیابان فارسی تهران (OSRM): [real_nav_tehran_route.png](images/real_nav_tehran_route.png)
- استریم زنده بی‌خطای تصویر روی Live Cast Studio: [real_livecast_received.png](images/real_livecast_received.png)
- دستیار صوتی بی‌بوق `Hey Arsin` (آموزش صدای DSP): [real_hey_arsin.png](images/real_hey_arsin.png)
- هواشناسی زنده GPS (Open-Meteo): [real_weather_live.png](images/real_weather_live.png) · رادیو اینترنتی زنده: [real_radio_live.png](images/real_radio_live.png) · TPMS بلوتوث واقعی: [real_tpms_live.png](images/real_tpms_live.png)
- دیاگ تخصصی کاملاً فارسی و انتخابگر ۲۰۶: [real_diag_bt_cars.png](images/real_diag_bt_cars.png) · [real_diag_params.png](images/real_diag_params.png)
- دیکودر زنده بدنه ۲۰۶ (درب‌ها، صندوق، کولر و فرمان): [real_diag_body206_open.png](images/real_diag_body206_open.png) · پنجره ایمنی ویرایش: [real_diag_edit_confirm.png](images/real_diag_edit_confirm.png)
- داینوی مجازی و نقشه حرارتی تیونینگ (`SPORT+ TUNED`): [real_sport_dyno.png](images/real_sport_dyno.png) · [real_sport_heatmap.png](images/real_sport_heatmap.png)
