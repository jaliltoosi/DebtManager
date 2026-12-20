# Qistly — مدیریت بدهی و اقساط

یک اپلیکیشن اندروید بومی (Java) برای ثبت، پیگیری و مدیریت بدهی‌ها و اقساط با تقویم شمسی و میلادی، یادآوری (آلارم/پیامک)، گزارش‌های ماهانه و تجمعی، نمایش مبلغ به حروف، خروجی و بارگذاری کامل JSON، قفل با رمز عبور و ورود بیومتریک.

- **نام برنامه:** Qistly (بسته `com.debtmanager.app` — بدون تغییر نسبت به نسخه‌های قبلی)
- **نسخه:** `0.1` (versionCode 12) — رایگان
- **حداقل نسخه اندروید:** 7.0 (API 24) — **هدف:** Android 16 (API 36)
- **زبان‌ها:** فارسی، عربی، انگلیسی (راست‌به‌چپ برای فارسی/عربی، چپ‌به‌راست برای انگلیسی) با انتخاب زبان از تنظیمات
- **تقویم:** شمسی (جلالی) یا میلادی (پیش‌فرض بر اساس زبان؛ قابل تغییر از تنظیمات)
- **واحد پولی نمایشی:** تومان، ریال، دلار، یورو، درهم، دینار (فقط برچسب؛ مبالغ تبدیل نمی‌شوند)
- **ذخیره‌سازی:** SQLite محلی (داده‌های بدهی‌ها کاملاً آفلاین)
- **بیلد:** Gradle 8.9 + Android Gradle Plugin 8.7.3 (APK و AAB امضاشده)؛ اسکریپت جایگزین `tools\build.ps1` بدون Gradle

---

## امکانات

| # | نیازمندی | پیاده‌سازی |
|---|----------|------------|
| ۱ | تعریف انواع سرفصل بدهی | جدول `categories` + «تنظیمات ← سرفصل‌های بدهی» (افزودن/ویرایش/حذف با رنگ و **نوع بدهی**). سرفصل‌های پیش‌فرض: «قسط یک‌جا»، «قسط ماهانه»، «قسط بانکی ماهانه»، «قسط اقساط متفاوت» (در هر زبان به زبان همان زبان ساخته می‌شوند و با تغییر زبان نامشان به‌روز می‌شود) |
| ۲ | تعریف بدهی + آلارم قبل از سررسید | فرم «ثبت بدهی» با چهار نوع: یک‌جا، ماهانه (مبلغ ماهانه × تعداد ماه + روز پرداخت قسط ۱ تا ۳۱)، بانکی ماهانه (کل وام، درصد وام اختیاری، تعداد و فاصله اقساط، محاسبه خودکار قسط) و اقساط متفاوت. نوع بدهی از روی نوع سرفصل تعیین می‌شود. در همه انواع: یادآوری در تاریخ/ساعت دلخواه، متن دلخواه و پیامک اختیاری. **نمایش زنده مبلغ به حروف** زیر کادر مبلغ |
| ۳ | تنظیمات زبان، تقویم و واحد پولی | «تنظیمات ← زبان، تقویم و واحد پولی»: تغییر زبان (فارسی/العربية/English) با راست‌چین/چپ‌چین شدن خودکار رابط، تغییر تقویم شمسی/میلادی و انتخاب واحد پولی |
| ۴ | تنظیمات رمز و بیومتریک | رمز عددی ۴ تا ۶ رقمی (SHA-256 + Salt)، ورود با اثر انگشت/چهره (BiometricPrompt)، قفل خودکار هنگام خروج |
| ۵ | گزارش‌ها | گزارش ماهانه به تفکیک سرفصل، گزارش «جمع کل تا تاریخ دلخواه»، جمع کل تا پایان هر ماه، نمودار ۶ ماه اخیر، فیلتر سرفصل |
| ۶ | خروجی، اشتراک‌گذاری و بارگذاری | «تنظیمات ← داده‌ها» فقط سه گزینه: ۱) خروجی کامل همه بدهی‌ها و سرفصل‌ها به‌صورت فایل JSON **نسخه ۴** (ذخیره در گوشی: `Download/DebtManager`، شامل جزییات کامل سرفصل‌ها، تعداد ماه‌ها، خلاصه وضعیت و همه اقساط هر بدهی)، ۲) بارگذاری بدهی‌ها از فایل JSON با مدیریت تکراری‌ها، ۳) اشتراک‌گذاری کل بدهی‌ها به‌صورت متن |
| ۷ | به‌روزرسانی و اطلاع‌رسانی | بررسی نسخه جدید از `version.json` (اعلان محلی + بررسی دستی)، Google Play In-App Updates (Play Core)، تنظیم «اعلان نسخه جدید» و رضایت «اطلاع‌رسانی نصب نسخه جدید» (ذخیره محلی، بدون ارسال) |
| ۸ | راهنما و آموزش | آیکون راهنما (؟) در سربرگ همه صفحه‌ها و کنار بخش‌ها، دیالوگ‌های سفارشی سازگار با RTL/LTR، تور معرفی ۸ مرحله‌ای |
| ۹ | درباره ما و بازخورد | معرفی برنامه، فهرست امکانات، ارسال ایمیل بازخورد و اشتراک‌گذاری برنامه |
| ۱۰ | درآمدزایی از تبلیغات (Google AdMob) | بنر تطبیقی در پایین صفحه اصلی + تبلیغ میان‌برنامه‌ای پس از ذخیره بدهی (هر ۲ ذخیره، حداقل ۶۰ ثانیه فاصله)؛ رضایت‌گیری UMP و «تنظیمات ← تبلیغات و حریم خصوصی» برای تغییر رضایت — راهنما: [admob-setup.md](docs/admob-setup.md) |

امکانات تکمیلی: صفحه اصلی با خلاصه وضعیت و اقساط پیش‌رو، ثبت پرداخت هر قسط با محاسبه خودکار باقی‌مانده و درصد پیشرفت، جستجو و فیلتر بدهی‌ها، اعلان سررسید و پیامک یادآوری (با پشتیبانی از بوت مجدد دستگاه)، انتخابگر تاریخ درشت و خوانا (۲۷sp برای اعداد سال/روز و ۲۱sp برای نام ماه)، نمایش مبلغ به حروف در سه زبان.

---

## ساختار پروژه

```
DebtManager/
├── settings.gradle / build.gradle / gradle.properties   # Gradle 8.9 + AGP 8.7.3 (مخازن Aliyun)
├── version.json                     # اطلاعات آخرین نسخه برای بررسی به‌روزرسانی (خوانده‌شده از GitHub raw)
├── app/
│   ├── build.gradle                 # versionCode 12 / versionName 0.1 / targetSdk 36 / Play Core / امضا
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── fonts/               # فونت وزیرمتن
│       │   └── i18n/{fa,ar,en}.txt  # دیکشنری ترجمه‌ها (ساخته‌شده با tools/i18n_build.ps1)
│       ├── java/com/debtmanager/app/
│       │   ├── App.java             # Application: اعمال زبان/جهت/تقویم/واحد پولی
│       │   ├── T.java               # چندزبانگی (T.t)، جهت RTL/LTR، ارقام، تقویم، واحد پولی، سرفصل‌های پیش‌فرض
│       │   ├── Words.java           # تبدیل مبلغ به حروف (فارسی/عربی/انگلیسی)
│       │   ├── MainActivity.java    # میزبان اصلی، نوار پایین، صفحه قفل، دیالوگ جزئیات بدهی، هوک‌های به‌روزرسانی
│       │   ├── HomeScreen.java      # صفحه اصلی (خلاصه + اقساط پیش‌رو)
│       │   ├── DebtsScreen.java     # فهرست بدهی‌ها، جستجو و فیلتر سرفصل
│       │   ├── ReportsScreen.java   # گزارش ماهانه و تجمعی + نمودار
│       │   ├── SettingsScreen.java  # زبان/تقویم/واحد پولی، امنیت، یادآوری، به‌روزرسانی، سرفصل‌ها، داده‌ها
│       │   ├── AboutScreen.java     # درباره ما و ارسال بازخورد
│       │   ├── DebtFormActivity.java# فرم ثبت/ویرایش بدهی + مبلغ به حروف
│       │   ├── Help.java            # متن راهنماها و دکمه آیکون راهنما (؟)
│       │   ├── Tour.java            # تور معرفی بخش‌های برنامه
│       │   ├── Jalali.java          # تبدیل و قالب‌بندی تاریخ شمسی/میلادی بر اساس تنظیمات
│       │   ├── JalaliPicker.java    # انتخابگر تاریخ (شمسی/میلادی) با اعداد درشت
│       │   ├── Fmt.java             # قالب‌بندی مبلغ و اعداد بر اساس زبان و واحد پولی
│       │   ├── Db.java              # SQLiteOpenHelper و تمام کوئری‌ها
│       │   ├── Models.java          # مدل‌های داده
│       │   ├── Reminders.java       # زمان‌بندی آلارم‌ها
│       │   ├── ReminderReceiver.java# دریافت آلارم، اعلان و پیامک یادآوری
│       │   ├── Sms.java             # اعتبارسنجی شماره و ارسال پیامک
│       │   ├── Export.java          # خروجی متن/CSV/JSON (نسخه ۴) و بارگذاری پشتیبان
│       │   ├── Updater.java         # بررسی نسخه جدید از version.json، اعلان و دیالوگ به‌روزرسانی
│       │   ├── PlayUpdate.java      # Play In-App Updates (با بازتاب؛ سازگار با بیلد بدون Gradle)
│       │   ├── InstallReport.java   # رضایت و صف محلی اطلاع‌رسانی نصب نسخه جدید
│       │   ├── BootReceiver.java    # زمان‌بندی مجدد پس از ری‌استارت
│       │   ├── LockManager.java / BiometricHelper.java # رمز عبور و بیومتریک
│       │   ├── Dialogs.java / Ui.java / Col.java # دیالوگ‌های سفارشی، ابزارها و پالت رنگ
│       │   └── BarChartView.java    # نمودار میله‌ای سفارشی
│       └── res/                     # drawable (آیکون‌های برداری)، mipmap، values
├── docs/                            # مستندات (به‌روزرسانی‌شده برای ۰.۱ + مستندات Play)
├── signing/                         # release.keystore (در git نیست)
└── tools/
    ├── build.ps1                    # بیلد جایگزین APK بدون Gradle (aapt + javac + d8 + apksigner)
    ├── i18n_apply.ps1 / i18n_build.ps1 / i18n/ # ابزار و منابع ترجمه‌ها
    ├── make-icons.ps1 / make-launcher-icon.ps1
    └── push-github.ps1
```

---

## مستندات

- [معماری برنامه](docs/architecture.md)
- [پایگاه داده و مدل داده](docs/database.md)
- [امکانات و صفحات](docs/features.md)
- [امنیت، رمز عبور و بیومتریک](docs/security.md)
- [یادآوری‌ها و اعلان‌ها](docs/reminders.md)
- [گزارش‌ها و نمودار](docs/reports.md)
- [خروجی و بارگذاری JSON (نسخه ۴)](docs/backup.md)
- [به‌روزرسانی و اطلاع‌رسانی نصب](docs/updates.md)
- [راه‌اندازی Google AdMob (تبلیغات و درآمدزایی)](docs/admob-setup.md)
- [بیلد و نصب](docs/build.md)
- **انتشار در Google Play:**
  - [سیاست حفظ حریم خصوصی (سه‌زبانه)](docs/privacy-policy.md) — نسخه آماده وب: [docs/privacy.html](docs/privacy.html)
  - [متن‌های صفحه فروشگاه (فارسی/عربی/انگلیسی)](docs/play-store-listing.md)
  - [پاسخ‌های Data Safety](docs/data-safety.md)
  - [راهنمای گام‌به‌گام Play Console](docs/play-console-guide.md)
  - [چک‌لیست انتشار](docs/release-checklist.md)

---

## بیلد و نصب

پیش‌نیازها: JDK 17، Android SDK (Platform 36 و Build-Tools 36.0.0)، Gradle 8.9 (در `C:\dev\gradle\gradle-8.9`).

```powershell
$env:JAVA_HOME='C:\dev\jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME='C:\dev\android-sdk'
# ساخت APK و AAB امضاشده (خروجی در build-gradle\app\outputs)
C:\dev\gradle\gradle-8.9\bin\gradle.bat -p H:\Projects\DebtManager :app:assembleRelease :app:bundleRelease --console=plain
# نصب APK روی گوشی متصل
C:\dev\android-sdk\platform-tools\adb.exe install -r build-gradle\app\outputs\apk\release\app-release.apk
```
- **برای Google Play:** `build-gradle\app\outputs\bundle\release\app-release.aab`
- **نصب مستقیم:** `build-gradle\app\outputs\apk\release\app-release.apk`
- **بیلد جایگزین بدون Gradle:** `powershell -ExecutionPolicy Bypass -File tools\build.ps1` → `build\DebtManager-0.1.apk`

### بیلد و انتشار خودکار در GitHub Actions
- `.github/workflows/build.yml` — با هر push روی `main` (و PR / اجرای دستی) روی `ubuntu-latest` با JDK 17 و Android SDK 36 اجرا می‌شود، `KEYSTORE_BASE64` را به `signing/release.keystore` بازسازی می‌کند و APK و AAB را می‌سازد و به‌عنوان Artifact آپلود می‌کند (`qistly-apk-<شماره اجرا>` و `qistly-aab-<شماره اجرا>`).
- `.github/workflows/publish-play.yml` — انتشار در Google Play با اجرای دستی (انتخاب Track و وضعیت Release) یا Push تگ `v*` (مثلاً `git tag v0.1 && git push origin v0.1`). به Secret `KEYSTORE_BASE64` (تنظیم‌شده) و `PLAY_SERVICE_ACCOUNT_JSON` (کلید حساب سرویس Play Console) نیاز دارد. جزئیات در [play-console-guide.md](play-console-guide.md#۹-انتشار-خودکار-از-github-actions).
- پروژه دارای Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) است؛ در CI از `./gradlew` استفاده می‌شود. در `settings.gradle` روی GitHub Actions مخازن رسمی `google()`/`mavenCentral()` اولویت دارند و در سیستم محلی مخازن Aliyun.

جزئیات بیشتر در [docs/build.md](docs/build.md) و [docs/release-checklist.md](docs/release-checklist.md).

### GitHub Actions
- **Build APK & AAB** (`.github/workflows/build.yml`): با هر push روی `main` به‌طور خودکار APK و AAB را می‌سازد و Artifactها را در صفحه Actions قرار می‌دهد.
- **Publish to Google Play** (`.github/workflows/publish-play.yml`): انتشار خودکار AAB در Play با اجرای دستی (انتخاب Track) یا Push تگ `v0.1`. نیازمند Secret مخزن `PLAY_SERVICE_ACCOUNT_JSON` (کلید حساب سرویس Play Console) است؛ `KEYSTORE_BASE64` از قبل تنظیم شده است. راهنمای ساخت حساب سرویس و تنظیم Secret در [docs/play-console-guide.md](docs/play-console-guide.md) آمده است.

---

## مجوزهای برنامه

| مجوز | دلیل |
|------|------|
| `INTERNET` | بررسی نسخه جدید از `version.json`، Play In-App Updates و نمایش تبلیغات Google AdMob |
| `ACCESS_NETWORK_STATE` | بررسی وضعیت اتصال برای بارگذاری بهینه تبلیغات (AdMob) |
| `com.google.android.gms.permission.AD_ID` | شناسه تبلیغاتی برای Google Mobile Ads SDK (اندروید ۱۳+) |
| `POST_NOTIFICATIONS` | نمایش اعلان یادآوری و اعلان نسخه جدید (اندروید ۱۳+) |
| `SCHEDULE_EXACT_ALARM` | زمان‌بندی دقیق آلارم سررسید |
| `RECEIVE_BOOT_COMPLETED` | زمان‌بندی مجدد یادآوری‌ها پس از روشن شدن گوشی |
| `USE_BIOMETRIC` / `USE_FINGERPRINT` | ورود با اثر انگشت یا چهره |
| `VIBRATE` | لرزش اعلان یادآوری |
| `SEND_SMS` | ارسال پیامک یادآوری به شماره انتخابی کاربر (فقط در صورت فعال بودن گزینه پیامک) |

داده‌های بدهی‌ها فقط روی دستگاه ذخیره می‌شود و برنامه هیچ اطلاعات بدهی یا حسابی را به سرور ما ارسال نمی‌کند. برنامه برای بررسی نسخه جدید، Play In-App Updates و نمایش تبلیغات از Google AdMob از اینترنت استفاده می‌کند؛ اطلاعات دستگاه/تبلیغات توسط SDK تبلیغات Google برای نمایش و اندازه‌گیری تبلیغات پردازش می‌شود. سیاست کامل: [docs/privacy-policy.md](docs/privacy-policy.md).
