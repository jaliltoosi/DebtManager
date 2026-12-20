# راه‌اندازی Google AdMob (درآمدزایی از تبلیغات) — Qistly

تبلیغات با **Google Mobile Ads SDK** و رضایت‌گیری **UMP (User Messaging Platform)** پیاده‌سازی شده است. کد مربوطه: `Ads.java` (بنر تطبیقی، تبلیغ میان‌برنامه‌ای، رضایت و تنظیمات حریم خصوصی) و اتصال‌ها در `MainActivity`، `HomeScreen` و `SettingsScreen`.

> ⚠️ در کد فعلی از **شناسه‌های آزمایشی رسمی Google** استفاده شده است (در `app/src/main/res/values/strings.xml`). با این شناسه‌ها تبلیغ واقعی نمایش داده نمی‌شود و درآمدی ایجاد نمی‌شود؛ پیش از انتشار نهایی باید شناسه‌های حساب AdMob خودتان را جایگزین کنید.

## ۱) ساخت حساب AdMob و ثبت برنامه
1. وارد <https://admob.google.com> شوید و با حساب Google خود ثبت‌نام کنید (در صورت درخواست، اطلاعات پرداخت/مالیاتی و آدرس را تکمیل کنید).
2. **Apps → Add app**:
   - Platform: `Android`
   - App status: اگر هنوز در Google Play منتشر نشده، گزینه «No» را انتخاب و نام برنامه `Qistly` را وارد کنید (بعداً می‌توانید آن را به برنامه Play متصل کنید).
   - Package name / App ID: `com.debtmanager.app`
3. پس از ساخت برنامه، **App ID** به شکل `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY` نمایش داده می‌شود.

## ۲) ساخت واحدهای تبلیغاتی (Ad units)
در برنامه ساخته‌شده در AdMob → **Ad units → Add ad unit**:
| کاربرد در برنامه | نوع واحد در AdMob | نام پیشنهادی |
|-------------------|-------------------|--------------|
| بنر پایین صفحه اصلی | **Banner** (Adaptive Banner به‌صورت خودکار در کد درخواست می‌شود) | `Home Banner` |
| تبلیغ پس از ذخیره بدهی | **Interstitial** | `Save Interstitial` |

برای هر واحد، **Ad unit ID** به شکل `ca-app-pub-XXXXXXXXXXXXXXXX/NNNNNNNNNN` می‌گیرید.

## ۳) جایگزینی شناسه‌ها در کد
فایل `app/src/main/res/values/strings.xml` را ویرایش کنید:
```xml
<string name="admob_app_id" translatable="false">ca-app-pub-شما~شناسه</string>
<string name="admob_banner_home" translatable="false">ca-app-pub-شما/شناسه‌بنر</string>
<string name="admob_interstitial_save" translatable="false">ca-app-pub-شما/شناسه‌میان‌برنامه‌ای</string>
```
- `admob_app_id` در `AndroidManifest.xml` به‌صورت meta-data (`com.google.android.gms.ads.APPLICATION_ID`) استفاده می‌شود.
- برای تست در حین توسعه می‌توانید شناسه‌های تستی Google را نگه دارید (مقادیر پیش‌فرض فعلی) یا دستگاه تست را در AdMob → **Settings → Test devices** ثبت کنید.

## ۴) رضایت‌گیری (Consent / UMP)
کد در `Ads.init(Activity)`:
1. `ConsentInformation.requestConsentInfoUpdate` را صدا می‌زند.
2. در صورت نیاز `UserMessagingPlatform.loadAndShowConsentFormIfRequired` فرم رضایت را نشان می‌دهد.
3. فقط اگر `canRequestAds()` برابر true باشد، `MobileAds.initialize` و سپس بنر/میان‌برنامه‌ای بارگذاری می‌شوند.
4. در «تنظیمات ← تبلیغات و حریم خصوصی» دکمه «تنظیمات حریم خصوصی» فرم تغییر رضایت را باز می‌کند (`showPrivacyOptionsForm`) — این فرم فقط در مناطقی که AdMob برای آنها پیام Privacy & messaging ساخته و الزام قانونی وجود دارد نمایش داده می‌شود.

**در AdMob → Privacy & messaging:**
- برای **GDPR** (EEA/UK) یک پیام GDPR بسازید و منتشر کنید (در صورت نیاز با گزینه‌های «Consent»، «Do not consent» و دسترسی به Privacy options).
- برای **US state privacy** (CCPA/CPRA و قوانین ایالتی) پیام مربوطه را بسازید و منتشر کنید.
- پیام‌ها باید در وضعیت **Published** باشند تا فرم UMP نمایش داده شود.

## ۵) فایل app-ads.txt
برای معتبرسازی فروشندگان مجاز تبلیغات:
1. در AdMob → **Apps → app-ads.txt** (یا راهنمای AdMob) خط مربوط به شناسه ناشر (`pub-...`) خود را بردارید؛ نمونه:
   `google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0`
2. این فایل را در ریشه دامنه وب‌سایت/صفحه رسمی برنامه (مثلاً `https://jaliltoosi.github.io/DebtManager/app-ads.txt` با رعایت ساختار دامنه) قرار دهید و آدرس وب‌سایت را در صفحه برنامه در Google Play ثبت کنید.
3. قالب نمونه در [app-ads.txt](app-ads.txt) قرار دارد؛ شناسه ناشر را جایگزین کنید.

## ۶) محل و رفتار تبلیغات در برنامه
| محل | رفتار |
|-----|-------|
| صفحه اصلی (پایین محتوای صفحه، بالای نوار ناوبری برنامه) | بنر تطبیقی (Anchored Adaptive Banner) با عرض صفحه منهای حاشیه؛ تا آماده شدن تبلیغ مخفی است و در صورت خطا/پر نشدن مخفی می‌ماند |
| پس از ذخیره بدهی (فرم ثبت/ویرایش) | تبلیغ میان‌برنامه‌ای؛ هر **۲** بار ذخیره و حداقل با فاصله **۶۰ ثانیه** (`Ads.SAVES_BEFORE_INTERSTITIAL` و `INTERSTITIAL_COOLDOWN_MS`)؛ بعد از بسته شدن، تبلیغ بعدی از پیش بارگذاری می‌شود |
| حذف بدهی / تور / صفحه قفل | هیچ تبلیغی نیست |

- با خاموش بودن/رد شدن رضایت یا نبود اینترنت/سرویس‌های Google Play، هیچ خطا یا کرشی رخ نمی‌دهد و برنامه بدون تبلیغ کار می‌کند.
- **توجه:** در بیلد جایگزین بدون Gradle (`tools/build.ps1`)، فایل `Ads.java` با یک استاب خالی جایگزین می‌شود و تبلیغی ندارد؛ برای نسخه منتشرشده از بیلد Gradle/AAB استفاده کنید.

## ۷) الزامات Google Play
- **App content → Ads:** «Yes, my app contains ads» (فعلاً فقط Google AdMob؛ تبلیغات به‌صورت شخصی‌سازی‌شده فقط با رضایت).
- **Data safety:** مطابق [data-safety.md](data-safety.md) به‌روزرسانی شد (جمع‌آوری/اشتراک‌گذاری شناسه تبلیغاتی، موقعیت تقریبی، تعاملات و تشخیصی توسط SDK تبلیغات).
- **سیاست حریم خصوصی:** بخش تبلیغات Google AdMob به [privacy-policy.md](privacy-policy.md) و [privacy.html](privacy.html) اضافه شده است؛ نسخه منتشرشده روی وب (GitHub Pages) را هم به‌روزرسانی کنید.
- **هدفون/RTL:** SDK تبلیغات از جهت و زبان دستگاه (فارسی/عربی راست‌به‌چپ، انگلیسی چپ‌به‌راست) پشتیبانی می‌کند؛ در تست، چیدمان بنر را در هر سه زبان بررسی کنید.
- **other SDKs:** فقط Play In-App Updates، Google Mobile Ads و UMP؛ هیچ شبکه تبلیغاتی دیگری نیست.

## ۸) نکته پرداخت و محدودیت ایران
مانند Google Play، پرداخت‌های AdMob/AdSense به حساب‌های بانکی و نشانی‌های ایران پشتیبانی نمی‌شود؛ برای دریافت درآمد نیاز به اطلاعات پرداخت/مالیاتی کشورهای-supported (خارج از ایران) دارید. اگر این امکان را ندارید:
- می‌توانید با همین کد و شناسه‌های AdMob نمایش تبلیغات را داشته باشید (در صورت نمایش/اعتبارسنجی)، ولی برداشت درآمد ممکن نیست؛ یا
- شبکه‌های تبلیغاتی داخلی/دیگر (مثل Tapsell/Adivery) را به‌جای یا علاوه بر AdMob در نظر بگیرید (نیاز به ادغام SDK جداگانه دارد).

## ۹) تست
```powershell
# بیلد و نصب نسخه دارای تبلیغ
$env:JAVA_HOME='C:\dev\jdk\jdk-17.0.21.1+2'; $env:ANDROID_HOME='C:\dev\android-sdk'
C:\dev\gradle\gradle-8.9\bin\gradle.bat -p H:\Projects\DebtManager :app:assembleRelease --console=plain
C:\dev\android-sdk\platform-tools\adb.exe install -r build-gradle\app\outputs\apk\release\app-release.apk
```
- با شناسه‌های آزمایشی فعلی، در صفحه اصلی بنر آزمایشی Google («Test Ad») نمایش داده می‌شود و پس از ذخیره‌های متوالی، تبلیغ میان‌برنامه‌ای آزمایشی ظاهر می‌شود.
- در دستگاه‌های دارای Google Play Services و اینترنت، خطاهای بارگذاری تبلیغ در `logcat` نباید باعث کرش شوند؛ در صورت عدم پر شدن، کانتینر بنر مخفی می‌ماند.
- برای تست منطقه EEA می‌توانید در کد موقت `ConsentDebugSettings` با `DebugGeography.EEA` اضافه کنید (در نسخه نهایی نباشد).
