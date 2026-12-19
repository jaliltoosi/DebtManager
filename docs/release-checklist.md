# چک‌لیست انتشار Qistly (نسخه ۱.۴.۰ / versionCode 11)

## الف) پیش از بیلد
- [ ] `app/build.gradle`: `versionCode 11`، `versionName "1.4.0"`، `compileSdk 36`، `targetSdk 36`، `minSdk 24`.
- [ ] `tools/build.ps1`: `versionName '1.4.0'`، `versionCode '11'`، `targetSdk '36'` (برای بیلد جایگزین بدون Gradle).
- [ ] `version.json` در ریشه مخزن: `versionCode: 11`، `versionName: "1.4.0"` و یادداشت‌های سه‌زبانه.
- [ ] نسخه نمایش‌داده‌شده در `AboutScreen` و `SettingsScreen` برابر `1.4.0`.
- [ ] `signing/release.keystore` (alias: `debtmanager`) موجود است و **پشتیبان آن در جای امن** نگهداری می‌شود (در git نیست).
- [ ] فایل‌های ترجمه: `tools\i18n_build.ps1` اجرا شده و `app/src/main/assets/i18n/{fa,ar,en}.txt` به‌روز است.
- [ ] هیچ کد دیباگ موقت (`dbg_*`) در سورس باقی نمانده باشد.

## ب) بیلد
```powershell
$env:JAVA_HOME  = 'C:\dev\jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\dev\android-sdk'
# APK و AAB امضاشده (Gradle 8.9 + AGP 8.7.3)
& C:\dev\gradle\gradle-8.9\bin\gradle.bat -p H:\Projects\DebtManager :app:assembleRelease :app:bundleRelease --console=plain
```
- خروجی‌ها:
  - `build-gradle\app\outputs\bundle\release\app-release.aab` → برای Google Play
  - `build-gradle\app\outputs\apk\release\app-release.apk` → نصب مستقیم/تست
- (اختیاری) بیلد جایگزین بدون Gradle: `powershell -ExecutionPolicy Bypass -File tools\build.ps1 -NoInstall` → `build\DebtManager-1.4.0.apk` (بدون Play Core؛ بررسی به‌روزرسانی از `version.json` کار می‌کند).

## ج) تست پیش از انتشار (روی گوشی واقعی)
- [ ] نصب APK: `adb install -r build-gradle\app\outputs\apk\release\app-release.apk` (یا نصب از Play Internal testing).
- [ ] اجرای برنامه بدون کرش (`adb logcat -d -b crash` خالی باشد).
- [ ] **زبان:** تغییر فارسی ← عربی ← انگلیسی از «تنظیمات ← زبان، تقویم و واحد پولی»؛ بررسی راست‌به‌چپ/چپ‌به‌راست، ارقام (فارسی: ۰۱۲۳، عربی/انگلیسی: 0123) و تغییر نام سرفصل‌های پیش‌فرض بدون تغییر شناسه/بدهی‌ها.
- [ ] **تقویم:** شمسی (پیش‌فرض فارسی) و میلادی (پیش‌فرض عربی/انگلیسی)؛ انتخاب دستی و باقی ماندن آن؛ بررسی اعداد درشت انتخابگر تاریخ (سال/روز ۲۷sp، نام ماه ۲۱sp) و تنظیم تعداد روزهای ماه‌های کوتاه/سال کبیسه.
- [ ] **واحد پولی:** تغییر تومان/ریال/دلار/یورو/درهم/دینار و بررسی برچسب‌ها در فرم، جزئیات، گزارش‌ها، خروجی CSV و «به حروف» (مبالغ تبدیل نمی‌شوند).
- [ ] **مبلغ به حروف:** نمایش زیر کادر مبلغ در فرم و در کارت خلاصه جزئیات بدهی (فارسی/عربی/انگلیسی)؛ مثال: ۱٬۲۵۰٬۰۰۰ → «یک میلیون و دویست و پنجاه هزار تومان».
- [ ] **انواع بدهی:** ثبت هر چهار نوع (یک‌جا، ماهانه با روز پرداخت، بانکی ماهانه با درصد و فاصله، اقساط متفاوت) و ویرایش/حذف.
- [ ] **پرداخت اقساط:** علامت زدن/برداشتن پرداخت و به‌روزرسانی باقی‌مانده و درصد.
- [ ] **یادآوری:** آلارم/اعلان، متن دلخواه، پیامک اختیاری (مجوز SMS)؛ مجوز اعلان در اندروید ۱۳+.
- [ ] **گزارش‌ها:** گزارش ماهانه، جمع تا تاریخ، نمودار ۶ ماه، فیلتر سرفصل.
- [ ] **خروجی/بارگذاری JSON (نسخه ۴):**
  - خروجی کامل → فایل `Download/DebtManager/debtmanager-backup-*.json` را باز کنید: وجود `"version": 4`، `"months"`، `"installments_count"` و **همه اقساط** هر بدهی در `installments`، جزییات کامل سرفصل‌ها (`id`, `name`, `color`, `color_hex`, `debt_type`, `type_name`, `debts_count`, `order`).
  - خروجی یک بدهی → فقط همان بدهی و سرفصلش.
  - بارگذاری همان فایل (در برنامه با داده تکراری) → «جایگزینی» و «افزودن با نام جدید»؛ تطابق کامل بدهی‌ها، اقساط، پرداخت‌ها، سرفصل‌ها (رنگ/نوع) با خروجی.
  - تست سازگاری با فایل قدیمی نسخه ۳ (بدون `months`/جزییات کامل) → باید بدون خطا بارگذاری شود.
- [ ] **قفل:** تعیین رمز ۴–۶ رقمی، ورود با اثر انگشت، قفل خودکار هنگام خروج، حذف رمز، فراموشی رمز.
- [ ] **به‌روزرسانی:** «تنظیمات ← به‌روزرسانی و اطلاع‌رسانی»: بررسی دستی (اتصال اینترنت) → «شما آخرین نسخه برنامه را دارید»؛ با تغییر موقت `version.json` (یا نسخه تست پایین‌تر) → دیالوگ/اعلان نسخه جدید؛ بررسی گزینه «اعلان نسخه جدید» و «اطلاع‌رسانی نصب نسخه جدید» (رضایت در اولین اجرا، ذخیره محلی، غیرفعال‌سازی).
- [ ] **پشتیبان‌گیری/بازگردانی و پاک‌سازی:** «حذف همه داده‌ها» و بررسی سرفصل‌های پیش‌فرض زبان فعلی.
- [ ] **ظاهر:** تور ۸ مرحله‌ای، دکمه‌های راهنما (؟) در همه بخش‌ها، دیالوگ‌های سفارشی، بدون متن بریده/ناخوانا در ۳ زبان.

## د) انتشار در Google Play
- [ ] دنبال کردن [play-console-guide.md](play-console-guide.md): تکمیل App content (Privacy policy، Data safety، Content rating، Target audience، Ads، Permissions declaration برای SMS و Exact alarm).
- [ ] آپلود `app-release.aab` در Internal testing و تست نصب از Play Store.
- [ ] Closed testing با ۱۲ تستر × ۱۴ روز (حساب شخصی جدید) و درخواست Production access.
- [ ] انتشار Production با Staged rollout.

## هـ) پس از انتشار
- [ ] کامیت و پوش `version.json` با `versionCode`/`versionName` نسخه منتشرشده (همین حالا برای ۱.۴.۰ آماده است).
- [ ] بررسی لینک صفحه Play و باز شدن آن از دیالوگ «دریافت نسخه جدید».
- [ ] (اختیاری) فعال‌سازی GitHub Pages برای انتشار `docs/privacy.html` در نشانی `https://jaliltoosi.github.io/DebtManager/privacy.html`.
- [ ] برچسب (tag) نسخه در گیت: `git tag v1.4.0 && git push origin v1.4.0`.
