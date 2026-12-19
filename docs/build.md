# بیلد و نصب

روش اصلی بیلد، **Gradle + Android Gradle Plugin** است که هر دو خروجی APK و AAB امضاشده را می‌سازد. اسکریپت `tools/build.ps1` به‌عنوان روش جایگزین (بدون Gradle) نیز به‌روز نگه داشته شده است.

## پیش‌نیازها
- **JDK 17** (تست‌شده با Temurin 17.0.21 در `C:\dev\jdk\jdk-17.0.21.1+2`)
- **Gradle 8.9** (در `C:\dev\gradle\gradle-8.9`)
- **Android SDK** با:
  - `platforms/android-36/android.jar`
  - `build-tools/36.0.0` (شامل `aapt`، `aapt2`، `d8`، `zipalign`، `apksigner`)
  - `platform-tools` (شامل `adb`) برای نصب
- **PowerShell** (ویندوز) — برای اسکریپت جایگزین
- گوشی اندروید با USB Debugging فعال (اختیاری، برای نصب مستقیم)

## بیلد اصلی با Gradle (توصیه‌شده و موردنیاز Google Play)

فایل‌های پیکربندی: `settings.gradle`، `build.gradle`، `gradle.properties`، `app/build.gradle`، `local.properties` (مسیر SDK، در git نیست).

- AGP `8.7.3`، التزام `compileSdk 36` و `targetSdk 36` (الزام Google Play برای برنامه‌های جدید/به‌روزرسانی از ۳۱ اوت ۲۰۲۶)، `minSdk 24`، `versionCode 11`، `versionName "1.4.0"`.
- مخازن Maven: Aliyun (`https://maven.aliyun.com/repository/google`، `/public`، `/gradle-plugin`) + `mavenCentral()` + `google()`.
- `android.useAndroidX=true` (به‌دلیل وابستگی Play Core)؛ `org.gradle.daemon=false`.
- وابستگی: `com.google.android.play:app-update:2.1.0` (Play In-App Updates).
- امضا: `signing/release.keystore` (alias `debtmanager`، رمزها در `app/build.gradle`؛ این فایل در git نیست).
- خروجی‌ها در `build-gradle/` (در `.gitignore`) ساخته می‌شوند.

```powershell
$env:JAVA_HOME  = 'C:\dev\jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\dev\android-sdk'
cd H:\Projects\DebtManager
C:\dev\gradle\gradle-8.9\bin\gradle.bat -p H:\Projects\DebtManager :app:assembleRelease :app:bundleRelease --console=plain
```
### خروجی‌ها
- `build-gradle\app\outputs\bundle\release\app-release.aab` — بسته Android App Bundle برای آپلود در Google Play
- `build-gradle\app\outputs\apk\release\app-release.apk` — APK امضاشده برای نصب مستقیم/تست
- `build-gradle\app\outputs\apk\release\output-metadata.json` — فایل metadata همراه خروجی‌های Gradle

> در صورت تغییر کد جاوا یا ترجمه‌ها، پیش از بیلد در صورت نیاز `powershell -ExecutionPolicy Bypass -File tools\i18n_build.ps1` را اجرا کنید تا `app/src/main/assets/i18n/{fa,ar,en}.txt` بازسازی شود.

### نصب روی گوشی
```powershell
C:\dev\android-sdk\platform-tools\adb.exe devices      # باید وضعیت device باشد
C:\dev\android-sdk\platform-tools\adb.exe install -r build-gradle\app\outputs\apk\release\app-release.apk
C:\dev\android-sdk\platform-tools\adb.exe shell am start -n com.debtmanager.app/.MainActivity
```

## اسکریپت بیلد جایگزین (`tools/build.ps1`) — بدون Gradle
این اسکریپت فقط با ابزارهای SDK کار می‌کند و برای مواردی مفید است که Gradle در دسترس نیست:

1. **آماده‌سازی:** پاک کردن `build/` و ساخت پوشه‌های `gen`، `classes`، `dex`.
2. **تولید `R.java`:** با `aapt package -m -J build/gen ...` (`--min-sdk-version 24 --target-sdk-version 36 --version-code 11 --version-name 1.4.0`).
3. **کامپایل جاوا:** `javac -source 8 -target 8 -encoding UTF-8 -bootclasspath android.jar -d build/classes @sources.txt` (شامل `R.java`).
4. **Dex:** `d8 --lib android.jar --min-api 24 --output build/dex classes.jar`.
5. **بسته‌بندی منابع:** `aapt package -f -M AndroidManifest.xml -S res -A assets -I android.jar -F build/app.unsigned.apk ...` (شامل `assets/i18n` و فونت‌ها).
6. **افزودن `classes.dex`** با `aapt add`.
7. **ترازبندی:** `zipalign -f 4`.
8. **امضا:** استفاده از `signing/release.keystore` (اگر نبود، ساخت با `keytool`) و امضا با `apksigner sign` (v1+v2+v3).
9. **نصب:** در صورت اتصال گوشی: `adb install -r build/DebtManager-1.4.0.apk`.

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1            # بیلد + نصب
powershell -ExecutionPolicy Bypass -File tools\build.ps1 -NoInstall # فقط بیلد
```
- خروجی: `build\DebtManager-1.4.0.apk`
- از آنجا که این روش `app-update` (Play Core) را بسته‌بندی نمی‌کند، `PlayUpdate` با بازتاب بی‌صدا غیرفعال می‌ماند و بررسی به‌روزرسانی از طریق `version.json` و اعلان/دیالوگ انجام می‌شود. **برای انتشار در Google Play همیشه از AAB ساخته‌شده با Gradle استفاده کنید.**

## عیب‌یابی
| مشکل | راه‌حل |
|------|-------|
| `adb: device unauthorized` | تأیید پنجره RSA روی گوشی؛ در صورت نیاز `adb kill-server` و اتصال مجدد |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | نسخه قبلی با کلید دیگری نصب شده؛ ابتدا `adb uninstall com.debtmanager.app` (داده‌ها پاک می‌شود) |
| خطای Gradle در دانلود وابستگی‌ها | اتصال به مخازن Aliyun/Google؛ در صورت نیاز `--refresh-dependencies` |
| خطای `android.useAndroidX` | مقدار `android.useAndroidX=true` در `gradle.properties` باشد |
| پیدا نشدن `aapt`/`d8` در اسکریپت جایگزین | وجود `build-tools/36.0.0` و `platforms/android-36` را بررسی کنید |
| اعلان‌ها نمایش داده نمی‌شوند | در اندروید ۱۳+ مجوز اعلان را از «تنظیمات ← اعلان‌های برنامه» فعال کنید؛ در شیائومی «Alarms & reminders» و «Autostart» را هم فعال کنید |
| بررسی به‌روزرسانی ناموفق | اتصال اینترنت و در دسترس بودن `https://raw.githubusercontent.com/jaliltoosi/DebtManager/main/version.json` را بررسی کنید |

## ساختار خروجی بسته
- `AndroidManifest.xml` (باینری)، `resources.arsc`، `res/`، `assets/fonts/`، `assets/i18n/`، `classes.dex` (در AAB: dexها و Play Core)، `META-INF/` (امضا)
- نام بسته: `com.debtmanager.app` • `versionCode=11` • `versionName=1.4.0` • `minSdk=24` • `targetSdk=36` • `compileSdk=36`
- امضا: `signing/release.keystore` (alias `debtmanager`) — برای Play به‌عنوان **upload key** در Play App Signing استفاده می‌شود. ([راهنمای Play Console](play-console-guide.md))
