# بیلد و نصب

## پیش‌نیازها
- **JDK 17** (تست‌شده با Temurin 17.0.21)
- **Android SDK** شامل:
  - `platforms/android-34/android.jar`
  - `build-tools/34.0.0` (شامل `aapt`، `d8`، `zipalign`، `apksigner`)
  - `platform-tools` (شامل `adb`) — برای نصب روی گوشی
- **PowerShell** (ویندوز) یا معادل دستی دستورها در لینوکس/مک
- گوشی اندروید با **USB Debugging** فعال و تأیید پنجره «Allow USB debugging» روی گوشی

## اسکریپت بیلد (`tools/build.ps1`)
این اسکریپت بدون Gradle و بدون هیچ وابستگی خارجی، APK را می‌سازد:

1. **آماده‌سازی:** پاک کردن `build/` و ساخت پوشه‌های `gen`، `classes`، `dex`.
2. **تولید `R.java`:** با `aapt package -m -J build/gen ...`
3. **کامپایل جاوا:** `javac -source 8 -target 8 -encoding UTF-8 -bootclasspath android.jar -d build/classes @sources.txt` (شامل فایل‌های تولیدشده `R.java`).
4. **Dex:** `d8 --lib android.jar --min-api 24 --output build/dex <همه classها>`
5. **بسته‌بندی منابع:** `aapt package -f -M AndroidManifest.xml -S res -A assets -I android.jar -F build/app.unsigned.apk`
6. **افزودن `classes.dex`** به APK با `aapt add`
7. **ترازبندی:** `zipalign -f 4`
8. **امضا:** ساخت کلید با `keytool` (در اولین اجرا، در `build/keystore/`) و امضا با `apksigner sign` (طرح‌های v1+v2+v3)
9. **نصب:** اگر گوشی متصل باشد: `adb install -r build/DebtManager-1.0.0.apk`

### اجرا
```powershell
$env:JAVA_HOME = "C:\dev\jdk\jdk-17.0.21.1+2"
$env:ANDROID_SDK_ROOT = "C:\dev\android-sdk"
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```
اگر مسیرهای دیگری دارید، `JAVA_HOME` و `ANDROID_SDK_ROOT` را متناسب تنظیم کنید. اسکریپت مسیر `build-tools` را خودش پیدا می‌کند (آخرین نسخه موجود).

### خروجی‌ها
- `build/DebtManager-1.0.0.apk` — فایل قابل نصب
- `build/app.unsigned.apk`، `build/dex/classes.dex` و ... فایل‌های میانی

## نصب دستی روی گوشی
```powershell
adb devices                 # باید وضعیت device باشد، نه unauthorized
adb install -r build\DebtManager-1.0.0.apk
```
یا فایل APK را به گوشی منتقل کرده و از فایل‌منیجر نصب کنید (نیاز به اجازه «نصب از منابع ناشناس»).

اگر گوشی `unauthorized` نشان می‌دهد، روی صفحه گوشی پنجره «Allow USB debugging?» را تأیید کنید.

## عیب‌یابی
| مشکل | راه‌حل |
|------|-------|
| `adb: device unauthorized` | تأیید پنجره RSA روی گوشی؛ در صورت نیاز `adb kill-server` و اتصال مجدد |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | نسخه قبلی با کلید دیگری نصب شده؛ ابتدا `adb uninstall com.debtmanager.app` |
| خطای `javac` درباره bootclasspath | مطمئن شوید `-source 8 -target 8` همراه با `-bootclasspath android.jar` است (نه `--release`) |
| پیدا نشدن `aapt`/`d8` | وجود `build-tools/34.0.0` را در `ANDROID_SDK_ROOT` بررسی کنید |
| اعلان‌ها نمایش داده نمی‌شوند | در اندروید ۱۳+ مجوز اعلان را از «تنظیمات ← اعلان‌های برنامه» فعال کنید؛ در برخی گوشی‌ها (شیائومی، هواوی و ...) «Alarms & reminders» و «Autostart» را نیز فعال کنید |

## ساختار خروجی APK
- `AndroidManifest.xml` (باینری)، `resources.arsc`، `res/`، `assets/fonts/`، `classes.dex`، `META-INF/` (امضا)
- نام پکیج: `com.debtmanager.app` • `versionCode=10` • `versionName=1.3.4` • `minSdk=24` • `targetSdk=34`
