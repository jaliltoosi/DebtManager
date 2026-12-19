# پاسخ‌های فرم Data Safety در Google Play (نسخه ۱.۴.۰)

این سند پاسخ‌های پیشنهادی برای بخش **App content → Data safety** در Play Console است. با توجه به اینکه در نسخه ۱.۴.۰ هیچ داده‌ای از دستگاه خارج نمی‌شود و سروری وجود ندارد، پاسخ‌ها ساده‌اند.

## خلاصه پاسخ‌ها
| پرسش Play Console | پاسخ پیشنهادی |
|-------------------|----------------|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | برای داده‌های جمع‌آوری‌شده مصداق ندارد؛ اگر پرسیده شد فقط درخواست بررسی نسخه روی HTTPS است → **Yes** (در توضیح ذکر شود) |
| Do you provide a way for users to request that their data is deleted? | **No account/data on server**؛ داده‌ها فقط روی دستگاه کاربر است و با «تنظیمات ← داده‌ها ← حذف همه داده‌ها» یا حذف برنامه پاک می‌شود. در فیلد توضیح: `All data is stored locally on the user's device and can be deleted in-app or by uninstalling the app.` |
| Is your app designed for children / Families policy? | **No** |
| Contains ads? | **No** |
| In-app purchases? | **No** |

> اگر در آینده سرور اطلاع‌رسانی نصب نسخه جدید را فعال کردید (ارسال اختیاری نسخه برنامه/مدل دستگاه/نسخه اندروید با رضایت کاربر)، باید این فرم و سیاست حریم خصوصی را به‌روزرسانی کنید و نوع داده «App info and performance → Crash logs/Diagnostics» یا «Device or other IDs» را با اعلام جمع‌آوری و اشتراک‌گذاری (در صورت وجود) تکمیل نمایید.

## جدول انواع داده (همه «جمع‌آوری نمی‌شود»)
| دسته | نوع داده | جمع‌آوری | اشتراک‌گذاری | توضیح |
|------|----------|----------|--------------|-------|
| Location | Approximate/Precise location | خیر | خیر | استفاده نمی‌شود |
| Personal info | Name, email, address, phone, IDs | خیر | خیر | شماره تلفن یادآوری پیامک فقط روی دستگاه کاربر می‌ماند و ارسال نمی‌شود |
| Financial info | User payment info, purchase history, credit info | خیر | خیر | مبالغ بدهی‌ها فقط روی دستگاه ذخیره می‌شود؛ تراکنش مالی واقعی انجام نمی‌شود |
| Health & fitness | — | خیر | خیر | — |
| Messages | SMS/MMS, emails | خیر | خیر | پیامک یادآوری با سیم‌کارت خود کاربر و به شماره‌ای که خودش انتخاب کرده ارسال می‌شود؛ محتوای پیام‌ها ذخیره یا ارسال نمی‌شود |
| Photos & videos | Photos, videos | خیر | خیر | فقط فایلی که کاربر برای بارگذاری JSON انتخاب کند خوانده می‌شود |
| Audio | — | خیر | خیر | — |
| Files & docs | Files and docs | خیر | خیر | فایل پشتیبان JSON که کاربر خودش انتخاب می‌کند؛ هیچ فایلی ارسال نمی‌شود |
| Calendar | Calendar events | خیر | خیر | تاریخ‌ها روی دستگاه محاسبه می‌شوند |
| Contacts | Contacts | خیر | خیر | عدم استفاده |
| App activity | Page views, in-app search history, etc. | خیر | خیر | — |
| Web browsing | — | خیر | خیر | — |
| App info & performance | Crash logs, diagnostics | خیر | خیر | در نسخه ۱.۴.۰ هیچ ابزار گزارش خطا وجود ندارد |
| Device or other IDs | Device ID | خیر | خیر | — |

## یادداشت درباره درخواست اینترنت برای بررسی نسخه جدید
برنامه در صورت فعال بودن «اعلان نسخه جدید» یک درخواست `GET` ساده و بدون احراز هویت به این نشانی HTTPS می‌فرستد:
`https://raw.githubusercontent.com/jaliltoosi/DebtManager/main/version.json` (میزبانی GitHub Pages/raw). این درخواست هیچ داده کاربری (بدهی، شماره، شناسه دستگاه) نمی‌فرستد و پاسخ فقط شماره نسخه و متن تغییرات است. مانند هر درخواست وب، سرور GitHub آدرس IP و User-Agent (`Qistly-Android`) را در لاگ‌های استاندارد خود می‌بیند؛ این داده‌ها توسط توسعه‌دهنده جمع‌آوری، ذخیره یا به اشتراک گذاشته نمی‌شود. (Ephemeral/third-party infrastructure؛ طبق راهنمای Data Safety از موارد «جمع‌آوری» توسط توسعه‌دهنده خارج است.)
همچنین کتابخانه Google Play In-App Updates (Play Core) برای بررسی و نصب به‌روزرسانی از طریق Google Play استفاده می‌شود که پردازش آن تابع سیاست‌های Google Play است.

## رضایت «اطلاع‌رسانی نصب نسخه جدید»
- در اولین اجرا (پس از باز شدن قفل/تور) یا با فعال کردن گزینه در تنظیمات، فقط با موافقت کاربر این موارد **به‌صورت محلی** ذخیره می‌شود: نسخه برنامه، مدل دستگاه، نسخه اندروید، زبان، تقویم و زمان نصب.
- در نسخه ۱.۴.۰ هیچ ارسالی انجام نمی‌شود. گزینه در «تنظیمات ← به‌روزرسانی و اطلاع‌رسانی» قابل غیرفعال‌سازی است و کاربر می‌تواند با «حذف همه داده‌ها» صف محلی را پاک کند.

## مجوزها و اظهارنامه‌های Play
| مجوز | کاربرد در برنامه | اقدام در Play Console |
|------|------------------|------------------------|
| `INTERNET` | دریافت فایل `version.json` برای بررسی نسخه جدید و Play In-App Updates | مجوز عادی |
| `POST_NOTIFICATIONS` | نمایش اعلان یادآوری اقساط و اعلان نسخه جدید (اندروید ۱۳+) | مجوز عادی؛ در زمان اجرا درخواست می‌شود |
| `SCHEDULE_EXACT_ALARM` | آلارم دقیق یادآوری در تاریخ و ساعت انتخابی کاربر | در فرم Permissions Declaration توضیح دهید: «زمان‌بندی آلارم یادآوری بدهی در زمان انتخاب‌شده توسط کاربر» — برنامه‌های یادآور/آلارم مجاز هستند |
| `RECEIVE_BOOT_COMPLETED` | زمان‌بندی مجدد یادآوری‌ها پس از روشن شدن گوشی | مجوز عادی |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` | ورود با اثر انگشت/چهره با BiometricPrompt | مجوز عادی |
| `VIBRATE` | لرزش اعلان | مجوز عادی |
| `SEND_SMS` | ارسال پیامک یادآوری به شماره‌ای که کاربر وارد کرده (اختیاری، با تیک کاربر) | **نیازمند فرم Permissions Declaration (SMS/Call Log) در Play Console** — توضیح در سند [play-console-guide.md](play-console-guide.md) |

## محتوای صفحه برنامه (App content)
- **Privacy policy URL:** نشانی صفحه منتشرشده `privacy.html` (مثلاً `https://jaliltoosi.github.io/DebtManager/privacy.html`).
- **Ads:** «No, my app does not contain ads».
- **App access:** همه امکانات بدون ورود/حساب در دسترس است؛ اگر کاربر رمز برنامه را خودش فعال کرده باشد ورود با همان رمز/بیومتریک انجام می‌شود. پاسخ: `All features are available without any account or login. The app lock is an optional user-enabled local password.`
- **Content rating (IARC):** دسته‌بندی «Utility / Productivity / Finance»؛ پاسخ به همه پرسش‌های خشونت، محتوا، شرط‌بندی و... «No». نتیجه معمولاً Everyone / 3+.
- **Target audience:** رده سنی ۱۸+ (یا حداقل ۱۳+)؛ «No» برای Designed for Families.
- **Data deletion:** چون حساب کاربری و داده سروری وجود ندارد، گزینه «No» برای درخواست حذف از طریق وب؛ توضیح دهید حذف با «تنظیمات ← داده‌ها ← حذف همه داده‌ها» یا حذف برنامه انجام می‌شود.
