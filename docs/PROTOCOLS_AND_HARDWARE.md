# مشخصات فنی پروتکل‌ها، سخت‌افزار و الگوریتم‌ها (Protocols & Hardware Spec)

این سند مرجع فنی مهندسان **آونریکس (Avenrix)** برای تمامی پروتکل‌های ارتباطی (USB، BLE، CAN، AirPlay، REST API، OSRM، DSP) و فرمول‌های مهندسی پیاده‌سازی‌شده در **ArsinUltimateCarDash v3.0.0 Commercial Flagship** است.

---

## ۱. پروتکل OBD-II دوحالته (`BLE 5.1 GATT` + `Classic SPP`) و ایمنی UDS

پیاده‌سازی‌شده در [`CanObdEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/CanObdEngine.kt):

- **پشتیبانی بومی BLE 5.1 (`YMOBD B02-V` / `Vgate BLE` / `V-LINK`):**
  - کشف خودکار سرویس‌های UART-over-BLE به ترتیب اولویت: `0xFFF0` → `0xFFE0` → `0x18F0` → Nordic UART (`6E400001`) → هر سرویس دارای جفت `WRITE + NOTIFY`.
  - فعال‌سازی CCCD (`00002902-0000-1000-8000-00805f9b34fb`) و تقطیع خودکار بسته‌های خروجی به قطعات ۲۰ بایتی جهت سازگاری ۱۰۰٪ با چیپ‌های `BK3432` و `TLSR8253`.
- **حالت‌های نمونه‌برداری (Polling Rates):**
  - **استاندارد (`280 ms`):** خواندن PIDهای پرتکرار (`010C`, `010D`, `010B`, `0111`) در هر چرخه و چرخش Round-Robin روی PIDهای کم‌تغییر (`0105`, `010F`, `0104`, `010E`, `0106`, `0107`, `0114`, `012F`, `0142/ATRV`).
  - **فوق‌سریع (`Fast-Poll · 115 ms`):** فعال‌سازی خودکار در حالت‌های `SPORT` و `SPORT+ TUNED` جهت بالاترین دقت داینوی مجازی و دیتالاگ.
- **مدل ایمنی دوحالته در دیاگ فارسی (`Safe vs Two-Step Edit Mode`):**
  - ورود به حالت ویرایش نیازمند تأیید چک‌باکس ایمنی + توقف کامل خودرو است و با حرکت خودرو (`speedKmh > 3`) به‌صورت خودکار قفل می‌شود.
  - دستورات استاندارد مجاز: `Mode 01/02/03/04/07/09/0A` و سرویس‌های خواندنی/ریست استاندارد UDS (`10 03`, `11 03`, `22 F1 90`, `22 F1 87`, `1A 80`). دستورات نوشتن EEPROM یا Seed-Key ایموبلایزر (`27`/`3D`) برای حفاظت از ECU مسدود هستند.

---

## ۲. دیکودر شبکه بدنه پژو ۲۰۶ (`PSA CAN2004` + `EcoMux Auto-Learner` + کنباس باکس)

پیاده‌سازی‌شده در [`VehicleBodyDecoderEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/VehicleBodyDecoderEngine.kt):

### فریم‌های مستند PSA CAN2004
| CAN ID | سیگنال دیکودشده | نگاشت بایت و بیت |
|---|---|---|
| **`0x220`** | درب‌ها، صندوق و کاپوت | `byte[0]`: `0x80` راننده · `0x40` شاگرد · `0x20` عقب چپ · `0x10` عقب راست · `0x08` صندوق · `0x04` کاپوت |
| **`0x0F6`** | دمای بیرون آینه و دنده عقب | `outsideTempC = (byte[5] / 2.0f) - 40.0f` · دنده عقب: `(byte[7] & 0x80) != 0` |
| **`0x21F`** | دسته کنترل صوتی زیر فرمان (`SWC`) | `byte[0]`: `0x08` ولوم+ · `0x04` ولوم- · `0x0C` بی‌صدا · `0x80` بعدی · `0x40` قبلی · `0x02` منبع |
| **`0x1D0`** | کولر اتوماتیک (`A/C`) و سرعت فن | `byte[0]`: وضعیت A/C و Auto · `byte[2] & 0x0F`: سطح فن (`0..7`) |
| **`0x128`** | چراغ‌ها، ترمز دستی، کمربند و راهنما | `byte[0]`: ترمز دستی (`0x04`)، کمربند (`0x40`) · `byte[4]`: نور پایین/بالا و راهنمای چپ/راست |

### یادگیرنده زنده اکوماکس (`Live Byte-Diff Auto-Learner`)
برای ۲۰۶های ایرانیزه (**اکوماکس کروز / سازه‌پویش**) که آیدی‌های بدنه اختصاصی دارند، الگوریتم `detectChangedBit(baseline, afterAction)` با مقایسه `XOR` بین وضعیت پایه و لحظه باز شدن درب/فشار دکمه، آیدی و بیت دقیق (`<= 2 bits flipped`) را استخراج و ذخیره می‌کند. همچنین Broadcastهای کنباس باکس مانیتورهای چینی (`com.syu.canbus.*`, `com.ts.canbus.*`, `com.tw.canbus.*`, `com.hiworld.canbus.*`) به‌صورت هم‌زمان شنود می‌شوند.

---

## ۳. پروتکل ۳-لایه اپل کارپلی بی‌سیم و AirPlay Pro

پیاده‌سازی‌شده در [`CarPlayWirelessEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/CarPlayWirelessEngine.kt):

### الف) پروتکل باینری USB دانگل Carlinkit (`CPC200-CCPA` — مانیتورهای بدون چیپ)
- **شناسه USB:** `VID = 0x1314` (`4884`)، `PID = 0x1520 / 0x1521` (`5408 / 5409`) ثبت‌شده در `res/xml/usb_device_filter.xml`.
- **ساختار هدر ۱۶ بایتی (Little-Endian):**
  `[0..3] MAGIC = 0x55AA55AA` | `[4..7] payloadLength` | `[8..11] msgType` | `[12..15] ~msgType (bitwise NOT)`
- **بسته‌های کلیدی:** `0x01 OPEN (1280×720@60fps H.264)`، `0x08 COMMAND (1000 = Start Wi-Fi/BT, 5 = Siri)`، `0x05 TOUCH (14=DOWN, 15=MOVE, 16=UP, 0..10000)`، `0xAA HEARTBEAT (هر ۲ ثانیه)`، `0x06 VIDEO_DATA` (فید مستقیم NALUهای Annex-B به `MediaCodec video/avc` روی `SurfaceView`).

### ب) سرویس بومی AirPlay Bonjour (پورت `7000`) و وب‌اپ Companion با QR Code (پورت `8765`)
- **انتشار Bonjour (`NsdManager`):** ثبت `_airplay._tcp.` با رکوردهای TXT (`deviceid`, `features=0x5A7FFFF7,0x1E`, `model=AppleTV3,2`, `srcvers=220.68`) + `_http._tcp.`.
- **اندپوینت‌های AirPlay (پورت `7000`):** `GET /server-info` (XML Plist)، `PUT /photo` (نمایش تمام‌صفحه JPEG)، `POST /play` (استخراج `Content-Location` و پخش در ExoPlayer)، `POST /stop`.
- **اندپوینت‌های Companion Web App بی‌خطا روی HTTP LAN (پورت `8765` — متصل با QR Code ZXing و اولویت‌بندی IP وای‌فای/هات‌اسپات):**
  - `GET /` — وب‌اپ واکنش‌گرا (Dark OLED RTL) ایمن روی HTTP (بدون خطای `navigator.mediaDevices`، همراه با ثبت دوربین بومی و فشرده‌سازی Canvas JPEG در سمت مرورگر)
  - `POST /api/frame` — دریافت فریم زنده JPEG از دوربین یا گالری گوشی و رندر تمام‌صفحه روی Live Cast Studio
  - `POST /api/upload_video` — آپلود استریم مستقیم فایل ویدیوی گوشی تا **۲۵۰ مگابایت** روی حافظه کش و پخش فوری در Media3 ExoPlayer
  - `POST /api/nav` — دریافت مقصد و شروع مسیریابی واقعی خیابان‌به‌خیابان OSRM
  - `POST /api/video` — ارسال لینک مستقیم MP4/HLS به مدیاپلیر
  - `POST /api/cmd` — کنترل از راه دور (`play`, `next`, `prev`, `vol_up`, `vol_down`, `mute`, `eco`, `sport`, `sport_plus`, `siri`, `temp_up`, `temp_down`)
  - `GET /api/status` — تله‌متری JSON زنده سرعت، دور موتور، دمای آب، باتری و حالت رانندگی

---

## ۴. پروتکل USB HID ولوم‌های چرخان (`Godwit Dial Protocol v1`)

پیاده‌سازی‌شده در [`GodwitDialUsbManager.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/GodwitDialUsbManager.kt) (سازگار با **Waveshare ESP32-S3 Knob 1.8"** و **Elecrow CrowPanel 1.28"**):
- بسته ثابت **۶۴ بایتی** بر بستر USB Vendor HID (`0x303A` / `0xCAFE`):
  - `OUT_FACE (0x01)`: ارسال حالت تم، رنگ شاخص، روشنایی بک‌لایت، مقیاس و متن‌های مرکز ولوم
  - `OUT_RING (0x02)`: ارسال ۵ سه‌تایی `RGB` (۱۵ بایت) با نرخ ۲۰ هرتز از `RingEngine`
  - `OUT_HAPTIC (0x03)`: شدت لرزش هپتیک هنگام چرخش (`40..220`)
  - `IN_EVENT (0x81)`: دریافت چرخش (`EV_TURN`)، فشار (`EV_DOWN/UP`) و نگه‌داشتن (`>= 520 ms`)

---

## ۵. فرمول‌های مهندسی اسپرت، داینوی مجازی و آزمایشگاه تیونینگ

پیاده‌سازی‌شده در [`SportTuningPhysicsEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/SportTuningPhysicsEngine.kt):

- **ضریب اصلاح چگالی هوا (`SAE J1349`):**
  $$CF = 1.180 \times \left(\frac{99.0}{P_{\text{dry}}} \sqrt{\frac{T_{\text{IAT,K}}}{298.0}}\right) - 0.180$$
- **توان چرخ (`WHP`)، توان موتور (`BHP`) و گشتاور (`Nm`):**
  $$F_{\text{total}} = m \cdot a + \frac{1}{2}\rho C_d A v^2 + C_{rr} m g \cos\theta + m g \sin\theta$$
  $$\text{WHP} = \frac{F_{\text{total}} \cdot v}{745.7} \times CF, \quad \text{BHP} = \frac{\text{WHP}}{1 - \text{loss}}, \quad T(\text{Nm}) = \frac{\text{BHP} \times 745.7 \times 60}{2\pi \cdot \text{RPM}}$$
- **ساختار فایل خروجی CSV DataLog (۱۷ کانال در `ArsinTuneLogs/`):**
  `timestamp_ms,rpm,speed_kmh,map_kpa,iat_c,coolant_c,tps_pct,load_pct,timing_deg,stft_pct,ltft_pct,o2_v,afr,whp,torque_nm,g_long,g_lat`

---

## ۶. پایپ‌لاین دستیار صوتی بی‌بوق `Hey Arsin` (`Zero-Beep DSP`)

پیاده‌سازی‌شده در [`VoiceAssistantEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/hardware/VoiceAssistantEngine.kt) و [`IntentsEngine.kt`](../app/src/main/java/ir/arsin/ultimatecardash/core/IntentsEngine.kt):
- **صفر بوق دینگ‌دینگ اندروید:** برخلاف برنامه‌هایی که `SpeechRecognizer` را در حلقه پیوسته اجرا می‌کنند (و باعث صدای مکرر شروع/پایان اندروید می‌شوند)، در `v3.0.0` شنود پس‌زمینه تنها از طریق جریان خام **`AudioRecord` (16kHz PCM)** و موتور DSP بومی کاتلین **`SilentWakeWordDsp`** (فیلتربانک ۸-بانده Goertzel + نرمال‌سازی CMVN + تطبیق Banded DTW) با صدای شخصی ضبط‌شده کاربر (`۱.۵ ثانیه`) انجام می‌شود که **کاملاً بی‌صدا** است.
- **حالت پیش‌فرض ایمن + Push-to-Talk:** بیدارباش پس‌زمینه به‌صورت پیش‌فرض غیرفعال است تا زمانی که کاربر صدای خود را آموزش دهد؛ و کلید میکروفون (Push-to-Talk) دقیقاً یک بار `SpeechRecognizer` را برای دریافت فرمان فارسی/انگلیسی فعال کرده و با `TTS` پاسخ می‌دهد.
- **سطح صدای زنده (`RMS dB`):** نرمال‌سازی لحظه‌ای سطح صدا به بازه `0..1` برای انیمیشن اکولایزر ۹ بانده در `Overlays.kt`.
