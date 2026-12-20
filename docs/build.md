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

- AGP `8.7.3`، التزام `compileSdk 36` و `targetSdk 36` (الزام Google Play برای برنامه‌های جدید/به‌روزرسانی از ۳۱ اوت ۲۰۲۶)، `minSdk 24`، `versionCode 12`، `versionName "0.1"`.
- مخازن Maven: Aliyun (`https://maven.aliyun.com/repository/google`، `/public`، `/gradle-plugin`) + `mavenCentral()` + `google()`.
- `android.useAndroidX=true` (به‌دلیل وابستگی Play Core)؛ `org.gradle.daemon=false`.
- وابستگی‌ها: `com.google.android.play:app-update:2.1.0` (Play In-App Updates)، `com.google.android.gms:play-services-ads:25.6.0` (Google Mobile Ads / AdMob) و `com.google.android.ump:user-messaging-platform:3.2.0` (در عمل نسخه 4.0.0 توسط SDK تبلیغات انتخاب می‌شود) برای رضایت‌گیری UMP.
- شناسه‌های AdMob در `app/src/main/res/values/strings.xml` (`admob_app_id`، `admob_banner_home`، `admob_interstitial_save`) قرار دارند و مقادیر فعلی **شناسه‌های آزمایشی Google** هستند؛ پیش از انتشار، شناسه‌های واقعی AdMob را جایگزین کنید ([admob-setup.md](admob-setup.md)).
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

### بیلد خودکار در GitHub Actions
پروژه دارای Gradle Wrapper است (`gradlew`، `gradlew.bat`، `gradle/wrapper/gradle-wrapper.jar`، `gradle/wrapper/gradle-wrapper.properties` با Gradle 8.9).

- **`.github/workflows/build.yml` — Build APK & AAB:** با push روی `main`، Pull Request یا اجرای دستی فعال می‌شود. مراحل: JDK 17 (Temurin)، Android SDK + نصب `platforms;android-36` و `build-tools;36.0.0`، بازسازی `signing/release.keystore` از Secret مخزن `KEYSTORE_BASE64` (اگر تنظیم نشده باشد با کلید موقت CI امضا می‌شود و هشدار می‌دهد؛ آن خروجی برای Play معتبر نیست)، اجرای `./gradlew --no-daemon :app:assembleRelease :app:bundleRelease` و آپلود `app-release.apk` و `app-release.aab` به‌عنوان Artifact با نام‌های `qistly-apk-<run_number>` و `qistly-aab-<run_number>`.
- **`.github/workflows/publish-play.yml` — Publish to Google Play:** با `workflow_dispatch` (ورودی‌های `track`: production/beta/alpha/internal و `status`: completed/draft/halted/inProgress) یا Push تگ `v*` اجرا می‌شود؛ AAB را می‌سازد و با اکشن `r0adkll/upload-google-play` در Google Play بارگذاری می‌کند. به Secretهای `KEYSTORE_BASE64` و `PLAY_SERVICE_ACCOUNT_JSON` نیاز دارد.
- در `settings.gradle` اگر متغیر محیطی `GITHUB_ACTIONS=true` باشد، مخازن رسمی `google()` و `mavenCentral()` اولویت دارند؛ در غیر این صورت (بیلد محلی) مخازن Aliyun اول هستند.
- امضای CI: `app/build.gradle` رمزها و نام مستعار را در صورت وجود از متغیرهای محیطی `SIGNING_STORE_PASSWORD`، `SIGNING_KEY_ALIAS` و `SIGNING_KEY_PASSWORD` می‌خواند و در غیر این صورت مقادیر پیش‌فرض محلی (`debtmanager123` / `debtmanager`) را به کار می‌برد.

### نصب روی گوشی
```powershell
C:\dev\android-sdk\platform-tools\adb.exe devices      # باید وضعیت device باشد
C:\dev\android-sdk\platform-tools\adb.exe install -r build-gradle\app\outputs\apk\release\app-release.apk
C:\dev\android-sdk\platform-tools\adb.exe shell am start -n com.debtmanager.app/.MainActivity
```

## اسکریپت بیلد جایگزین (`tools/build.ps1`) — بدون Gradle
این اسکریپت فقط با ابزارهای SDK کار می‌کند و برای مواردی مفید است که Gradle در دسترس نیست:

1. **آماده‌سازی:** پاک کردن `build/` و ساخت پوشه‌های `gen`، `classes`، `dex`.
2. **تولید `R.java`:** با `aapt package -m -J build/gen ...` (`--min-sdk-version 24 --target-sdk-version 36 --version-code 11 --version-name 0.1`).
3. **کامپایل جاوا:** `javac -source 8 -target 8 -encoding UTF-8 -bootclasspath android.jar -d build/classes @sources.txt` (شامل `R.java`).
4. **Dex:** `d8 --lib android.jar --min-api 24 --output build/dex classes.jar`.
5. **بسته‌بندی منابع:** `aapt package -f -M AndroidManifest.xml -S res -A assets -I android.jar -F build/app.unsigned.apk ...` (شامل `assets/i18n` و فونت‌ها).
6. **افزودن `classes.dex`** با `aapt add`.
7. **ترازبندی:** `zipalign -f 4`.
8. **امضا:** استفاده از `signing/release.keystore` (اگر نبود، ساخت با `keytool`) و امضا با `apksigner sign` (v1+v2+v3).
9. **نصب:** در صورت اتصال گوشی: `adb install -r build/DebtManager-0.1.apk`.

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1            # بیلد + نصب
powershell -ExecutionPolicy Bypass -File tools\build.ps1 -NoInstall # فقط بیلد
```
- خروجی: `build\DebtManager-0.1.apk`
- از آنجا که این روش `app-update` (Play Core) و Google Mobile Ads (AdMob) را بسته‌بندی نمی‌کند، `PlayUpdate` بی‌صدا به `version.json` برمی‌گردد و فایل `Ads.java` با یک استاب خالی جایگزین می‌شود (نسخه جایگزین بدون تبلیغ است). **برای انتشار در Google Play همیشه از AAB ساخته‌شده با Gradle استفاده کنید.**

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
- نام بسته: `com.debtmanager.app` • `versionCode=12` • `versionName=0.1` • `minSdk=24` • `targetSdk=36` • `compileSdk=36`
- امضا: `signing/release.keystore` (alias `debtmanager`) — برای Play به‌عنوان **upload key** در Play App Signing استفاده می‌شود. ([راهنمای Play Console](play-console-guide.md))
