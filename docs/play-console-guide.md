# راهنمای انتشار در Google Play Console — Qistly

این سند گام‌به‌گام مسیر انتشار نسخه ۱.۴.۰ (`com.debtmanager.app`، `versionCode 11`) را در Google Play توضیح می‌دهد.

> ⚠️ **نکته مهم درباره ایران:** Google Play برای ثبت‌نام حساب توسعه‌دهنده (Developer) و دریافت/پرداخت وجه، کشور ایران را پشتیبانی نمی‌کند. برای انتشار در Play به یک حساب Google با کشور/نشانی خارج از ایران و کارت بانکی بین‌المللی (برای هزینه ۲۵ دلاری ثبت‌نام) نیاز دارید. اگر این امکان را ندارید، گزینه‌های جایگزین: انتشار در کافه‌بازار/مایکت/بازارهای ایرانی و به‌روزرسانی از طریق `version.json` + اعلان درون‌برنامه (که همین حالا پیاده‌سازی شده است).

---

## ۰) پیش‌نیازها
1. حساب Google Play Console (ثبت‌نام یک‌بار ۲۵ دلار).
2. **تأیید هویت** حساب: برای حساب‌های شخصی، Google نام، نشانی و مدارک هویتی را بررسی می‌کند؛ برای حساب‌های سازمانی (Organization) شماره **D-U-N-S** لازم است.
3. **Developer verification** (الزام تدریجی Google برای همه توسعه‌دهندگان): تأیید نشانی ایمیل، شماره تلفن و در برخی موارد کارت شناسایی/سازمان. بدون آن ممکن است انتشار برنامه‌های جدید محدود شود.
4. **حساب شخصی جدید:** Google از توسعه‌دهندگان شخصی جدید می‌خواهد پیش از درخواست دسترسی به Production، برنامه را با **حداقل ۱۲ تستر واقعی** در یک **Closed testing** حداقل **۱۴ روز پیوسته** آزمایش کنند (تسترها باید درخواست عضویت را بپذیرند و برنامه را نصب/استفاده کنند).
5. کلید امضا: فایل `signing/release.keystore` (alias: `debtmanager`، رمزها: `debtmanager123` — **این فایل و رمزها را در جای امن نگه دارید و در جای عمومی منتشر نکنید**؛ در `.gitignore` هستند). از این کیستور برای Play App Signing به‌عنوان **Upload key** استفاده می‌کنیم.
6. فایل AAB ساخته‌شده: `build-gradle\app\outputs\bundle\release\app-release.aab`.

---

## ۱) ساخت حساب و برنامه
1. وارد <https://play.google.com/console> شوید و حساب Developer را بسازید (نوع Personal یا Organization).
2. پس از تأیید ایمیل/هویت: **Create app**.
   - App name: `Qistly`
   - Default language: `English (United States)` (ترجمه‌های fa و ar را بعداً در Store listing اضافه کنید)
   - App or game: `App`
   - Free or paid: `Free`
   - Declarations: تأیید سیاست‌های Play (Developer Program Policies, US export laws).
3. در **Dashboard** کارهای لازم (Setup tasks) را انجام دهید تا همه تیک بخورند.

## ۲) Play App Signing (مدیریت کلید)
1. مسیر **Setup → App signing** (هنگام اولین آپلود AAB یا از منوی Setup).
2. گزینه **Upload key** را انتخاب کنید: Play یک **App signing key** نزد خودش نگه می‌دارد و شما با **upload key** (همان `release.keystore` فعلی) بسته‌ها را امضا می‌کنید. گزینه «Export and upload a key from Java keystore»/درخواست گواهی PEM را طبق راهنمای Console با همان کیستور فعلی انجام دهید (یا اگر Console گزینه «Use a Google-generated upload key» را پیشنهاد داد و ترجیح می‌دهید کیستور جدید بگیرید، `signing/*.keystore` و `app/build.gradle` را با آن به‌روز کنید).
3. **گواهی upload key** را (مثلاً با `keytool -export -rfc -alias debtmanager -keystore signing/release.keystore > upload_certificate.pem`) در Console آپلود کنید.
4. **از کیستور و رمزهای آن نسخه پشتیبان بگیرید.** اگر upload key را گم کنید، می‌توانید از Play Console درخواست Reset upload key دهید (فرایند تأیید دارد)، اما از دست دادن App signing key (که نزد Google است) مشکلی ایجاد نمی‌کند. امضای دائمی برنامه از این پس توسط Google انجام می‌شود؛ پس از اولین انتشار نمی‌توانید اثر انگشت امضای برنامه را عوض کنید.

## ۳) App content (محتوای برنامه)
در منوی **Policy → App content** این بخش‌ها را تکمیل کنید (پاسخ‌ها در سندهای مرتبط آماده است):
| بخش | پاسخ / سند |
|------|-------------|
| Privacy policy | نشانی صفحه منتشرشده `privacy.html` — سند [privacy-policy.md](privacy-policy.md) |
| App access | `All features are available without any account or login. The app lock is an optional user-enabled local password.` |
| Ads | `No, my app does not contain ads` |
| Content rating | پرسش‌نامه IARC؛ دسته Finance/Utility؛ همه پاسخ‌های حساس «No» → نتیجه Everyone |
| Target audience | ۱۸+ (یا ۱۳+)؛ `Designed for Families: No` |
| Data safety | سند [data-safety.md](data-safety.md) |
| Government apps | `No` |
| Financial features | `None of the above` (تراکنش مالی/وام‌دهی واقعی انجام نمی‌شود؛ فقط دفترچه ثبت بدهی شخصی است) |
| Health apps | `No` |

### اظهارنامه مجوزها (Permissions Declaration)
- **SMS (`SEND_SMS`):** در بخش Permission declarations فرم **SMS and Call Log Permissions** را پر کنید. توضیح پیشنهادی برای «Core functionality»:
  > Qistly lets users optionally send a reminder SMS about a debt installment to a phone number they enter themselves, at a date/time they choose. No SMS is sent without the user explicitly enabling "Send reminder SMS", entering the number and tapping Save. No SMS content is read, collected or transmitted to any server. If the user denies the SMS permission, all other features continue to work and only the optional SMS reminder is skipped.
  
  ⚠️ این مجوز در Google Play حساس است و ممکن است رد شود. اگر رد شد، نسخه‌ای از برنامه را با حذف `SEND_SMS` و جایگزینی ارسال پیامک با `Intent.ACTION_SENDTO` (`smsto:`) به اپلیکیشن پیامک گوشی آماده کنید (کاربر خودش دکمه ارسال را در برنامه پیامک می‌زند) و AAB جدید با versionCode بالاتر بفرستید.
- **Exact alarms (`SCHEDULE_EXACT_ALARM`):** در فرم مربوطه توضیح دهید:
  > The app is a debt/installment reminder tool. Users choose a specific date and time to be reminded before an installment is due. Exact alarms are required to deliver that reminder on time. No other use is made of exact alarms.
- `POST_NOTIFICATIONS`، `RECEIVE_BOOT_COMPLETED`، `USE_BIOMETRIC`، `VIBRATE` و `INTERNET` اظهارنامه خاصی ندارند.

## ۴) Store listing (صفحه فروشگاه)
1. **Main store listing:** زبان پیش‌فرض `en-US`:
   - App name، Short description و Full description را از [play-store-listing.md](play-store-listing.md) کپی کنید.
   - Graphics: آیکون ۵۱۲×۵۱۲، Feature graphic ۱۰۲۴×۵۰۰، حداقل ۴ اسکرین‌شات گوشی (نمونه: صفحه اصلی، بدهی‌ها، جزئیات بدهی، فرم ثبت/انتخابگر تاریخ، گزارش‌ها، تنظیمات).
   - Contact details: ایمیل `sarbazvatan1396@gmail.com` (اختیاری: وب‌سایت/تلفن).
2. **Manage translations → Add your own translations** برای `Persian (fa-IR)` و `Arabic (ar)` و کپی متن‌های همان زبان.
3. **Store settings:** Category = `Finance`؛ Tags (در صورت وجود)؛ فروشگاه‌های کشورها: همه کشورها یا کشورهای هدف (توجه: ایران در فهرست کشورهای Play برای برنامه‌های رایگان هم موجود نیست/محدودیت دارد؛ برای کاربران ایرانی توزیع مستقیم APK یا بازارهای داخلی را در نظر بگیرید).

## ۵) آپلود بسته و تست
1. **Testing → Internal testing → Create new release** و آپلود `app-release.aab`.
2. Release notes را از [play-store-listing.md](play-store-listing.md) (بخش یادداشت‌های نسخه ۱.۴.۰) وارد کنید.
3. **Review and rollout** → شروع Internal testing و دعوت ایمیل خودتان برای نصب از Play Store.
4. **Testing → Closed testing** (برای حساب‌های شخصی جدید الزامی):
   - یک Track بسازید (مثلاً `Beta`)، ایمیل ۱۲ تستر واقعی را اضافه کنید (می‌توانید از Tester list یا Google Group استفاده کنید).
   - تسترها لینک عضویت را می‌پذیرند، برنامه را از Play Store نصب و حداقل ۱۴ روز به‌طور مداوم استفاده می‌کنند (Google فعالیت واقعی تسترها را بررسی می‌کند).
   - پس از ۱۴ روز، در Dashboard گزینه **Apply for production access** فعال می‌شود؛ در فرم توضیح دهید چه چیزهایی را تست کرده‌اید (ایجاد بدهی‌های چهارگانه، پرداخت اقساط، یادآوری/اعلان، گزارش‌ها، خروجی/بارگذاری JSON، زبان‌ها و تقویم).
5. **Production → Create new release** و آپلود همان AAB (یا Promote از Closed testing). به تدریج (Staged rollout مثلاً ۲۰٪ → ۵۰٪ → ۱۰۰٪) منتشر کنید.

## ۶) بررسی و انتشار
- بررسی اولیه برنامه‌های جدید معمولاً چند روز (گاهی تا ۷ روز یا بیشتر) طول می‌کشد.
- در صورت رد شدن، ایمیل دلیل ارسال می‌شود؛ اصلاحات را انجام دهید و نسخه جدید با `versionCode` بالاتر آپلود کنید.
- Play Console → **Publishing overview** وضعیت بررسی را نشان می‌دهد.

## ۷) به‌روزرسانی‌های بعدی (نسخه ۱.۴.۱ به بعد)
1. در `app/build.gradle`: `versionCode` را ۱ واحد زیاد و `versionName` را به‌روز کنید (مثلاً ۱۲ و `1.4.1`). در `tools/build.ps1` هم همین مقادیر را به‌روز کنید.
2. یادداشت‌های نسخه را در Store listing وارد کنید.
3. بیلد و تست:
   ```powershell
   $env:JAVA_HOME='C:\dev\jdk\jdk-17.0.21.1+2'; $env:ANDROID_HOME='C:\dev\android-sdk'
   C:\dev\gradle\gradle-8.9\bin\gradle.bat -p H:\Projects\DebtManager :app:bundleRelease :app:assembleRelease --console=plain
   ```
4. آپلود AAB جدید در Production و انتشار.
5. پس از انتشار در Play، فایل `version.json` را در ریشه مخزن به‌روز کنید (`versionCode`, `versionName`, `notes` سه‌زبانه):
   - کاربران نسخه‌های Play با `PlayUpdate` (Play In-App Updates) و در صورت فعال بودن، با اعلان نسخه جدید از `version.json` مطلع می‌شوند.
   - کاربرانی که مستقیم APK نصب کرده‌اند، از طریق اعلان/دیالوگ بررسی به‌روزرسانی به لینک `url` (صفحه Play یا هر لینک دانلود مستقیم که در `version.json` بگذارید) هدایت می‌شوند.
6. تغییرات `version.json` را کامیت و پوش کنید (بررسی به‌روزرسانی از `main` روی GitHub خوانده می‌شود: `https://raw.githubusercontent.com/jaliltoosi/DebtManager/main/version.json`).

## ۸) پشتیبانی از کاربران
- ایمیل پشتیبانی: `sarbazvatan1396@gmail.com` (در صفحه «درباره ما» و Store listing).
- سؤالات متداول/توضیح حذف داده: «تنظیمات ← داده‌ها ← حذف همه داده‌ها» یا حذف برنامه.
