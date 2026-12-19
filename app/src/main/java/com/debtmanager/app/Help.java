package com.debtmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** راهنمای بخش‌های مختلف برنامه (آیکون علامت سؤال در همه بخش‌ها) */
public final class Help {

    private Help() {
    }

    /** متن راهنمای هر تب اصلی برنامه (خانه، بدهی‌ها، گزارش‌ها، تنظیمات، درباره) */
    public static final String[] TAB_HELP = {
            "این صفحه خلاصه وضعیت بدهی‌های شماست:\n\n"
                    + "• «کل بدهی باقی‌مانده»: مجموع مبلغی که هنوز باید پرداخت کنید.\n"
                    + "• «پرداخت‌شده»: مجموع مبالغی که تاکنون پرداخت کرده‌اید.\n"
                    + "• کارت «این ماه»: جمع اقساط سررسیدشده در ماه جاری شمسی.\n"
                    + "• کارت «معوق»: جمع اقساط پرداخت‌نشده‌ای که تاریخ سررسیدشان گذشته است.\n"
                    + "• کارت «بدهی فعال»: تعداد بدهی‌هایی که هنوز قسط پرداخت‌نشده دارند.\n"
                    + "• «اقساط پیش رو»: نزدیک‌ترین اقساط معوق و آینده. با لمس هر ردیف، جزئیات همان بدهی باز می‌شود.\n\n"
                    + "برای ثبت بدهی جدید روی دکمه + در بالای صفحه بزنید.",
            "در این بخش همه بدهی‌ها و اقساط شما نمایش داده می‌شود:\n\n"
                    + "• با کادر جستجو می‌توانید در عنوان و توضیحات بدهی‌ها جستجو کنید.\n"
                    + "• با تراشه‌های رنگی زیر کادر جستجو، بدهی‌های یک سرفصل خاص را فیلتر کنید.\n"
                    + "• هر کارت عنوان، سرفصل، وضعیت (فعال/معوق/تسویه‌شده)، سررسید بعدی، مبلغ کل، باقی‌مانده، نوار پیشرفت و تعداد اقساط پرداخت‌شده را نشان می‌دهد.\n"
                    + "• با لمس کارت، پنجره جزئیات بدهی باز می‌شود و با لمس طولانی، حذف بدهی انجام می‌گیرد.\n\n"
                    + "خروجی گرفتن، اشتراک‌گذاری و بارگذاری فایل از «تنظیمات ← داده‌ها» در دسترس است.",
            "در این بخش گزارش‌های مالی بدهی‌ها را می‌بینید:\n\n"
                    + "• گزارش ماهانه: جمع اقساط هر ماه شمسی به تفکیک سرفصل‌ها و نمودار روند ۶ ماه اخیر.\n"
                    + "• جمع تا تاریخ: جمع کل بدهی تا پایان تاریخ دلخواه و جمع کل تا پایان هر ماه.\n"
                    + "• با انتخاب سرفصل از کادر بالای صفحه، گزارش را برای همان سرفصل فیلتر کنید.\n"
                    + "• با دکمه‌های پیکان کنار نام ماه، بین ماه‌ها جابه‌جا شوید و با لمس کادر تاریخ، تاریخ دلخواه را انتخاب کنید.",
            "در این بخش می‌توانید برنامه را تنظیم و از داده‌ها پشتیبان بگیرید:\n\n"
                    + "• امنیت: تعیین یا تغییر رمز عبور، فعال‌سازی ورود با اثر انگشت/چهره و قفل خودکار هنگام خروج.\n"
                    + "• یادآوری و اعلان‌ها: چند روز قبل از سررسید و در چه ساعتی اعلان داده شود و فعال‌سازی مجوز اعلان.\n"
                    + "• سرفصل‌های بدهی: افزودن، ویرایش و حذف سرفصل‌ها همراه با انتخاب رنگ و نوع بدهی هر سرفصل.\n"
                    + "• داده‌ها: خروجی کامل JSON، خروجی یک بدهی، خروجی CSV، اشتراک‌گذاری کل بدهی‌ها یا سرفصل‌های خاص (با امکان انتخاب چندتایی) و بارگذاری از فایل خروجی.\n"
                    + "• راهنما و آموزش: نمایش دوباره تور معرفی بخش‌های برنامه.\n"
                    + "• حذف همه داده‌ها: پاک کردن کامل بدهی‌ها، سرفصل‌ها، رمز و تنظیمات.",
            "در این بخش درباره برنامه و راه‌های ارتباط با ما اطلاعات می‌بینید:\n\n"
                    + "• معرفی برنامه و فهرست امکانات.\n"
                    + "• ارسال بازخورد از طریق ایمیل به پشتیبانی (موضوع و متن ایمیل به‌صورت آماده پر می‌شود).\n"
                    + "• اشتراک‌گذاری برنامه با دیگران.\n\n"
                    + "همه داده‌های شما فقط روی همین گوشی ذخیره می‌شود و برنامه به اینترنت دسترسی ندارد."
    };

    public static final String HOME_SUMMARY =
            "این کارت وضعیت کلی مالی شما را نشان می‌دهد:\n\n"
                    + "• کل بدهی باقی‌مانده = جمع مبلغ همه بدهی‌ها منهای مبالغ پرداخت‌شده.\n"
                    + "• پرداخت‌شده = مجموع مبالغ اقساطی که تاکنون به‌عنوان پرداخت‌شده علامت زده‌اید.\n"
                    + "• اقساط باقی‌مانده = تعداد اقساطی که هنوز پرداخت نشده‌اند.\n\n"
                    + "برای ثبت پرداخت هر قسط، روی آن بدهی بزنید و در پنجره جزئیات، قسط موردنظر را لمس کنید.";

    public static final String HOME_UPCOMING =
            "اقساط پیش رو و معوق:\n\n"
                    + "• اقساط معوق (سررسید گذشته و پرداخت‌نشده) در بالای فهرست نمایش داده می‌شوند.\n"
                    + "• پس از آن نزدیک‌ترین اقساط آینده بر اساس تاریخ سررسید فهرست می‌شوند.\n"
                    + "• برچسب رنگی هر قسط، فاصله تا سررسید را نشان می‌دهد: قرمز = گذشته، نارنجی = نزدیک (۳ روز یا کمتر)، آبی = آینده.\n"
                    + "• با لمس هر ردیف، پنجره جزئیات همان بدهی و امکان ثبت پرداخت باز می‌شود.";

    public static final String DEBTS_HELP =
            "راهنمای فهرست بدهی‌ها:\n\n"
                    + "• جستجو: بخشی از عنوان یا توضیحات بدهی را بنویسید تا فهرست فیلتر شود.\n"
                    + "• تراشه‌های سرفصل: روی هر تراشه بزنید تا فقط بدهی‌های آن سرفصل نمایش داده شوند؛ «همه» فیلتر را برمی‌دارد.\n"
                    + "• کارت بدهی: با لمس کارت، جزئیات و اقساط باز می‌شود؛ با لمس طولانی، بدهی حذف می‌شود.\n"
                    + "• وضعیت‌ها: «فعال» یعنی قسط باقی‌مانده دارید، «معوق» یعنی سررسید قسطی گذشته، «تسویه‌شده» یعنی همه اقساط پرداخت شده‌اند.\n\n"
                    + "برای ثبت بدهی جدید از دکمه + در بالای صفحه استفاده کنید.";

    public static final String REPORTS_SUMMARY =
            "کارت خلاصه گزارش:\n\n"
                    + "• مبلغ بزرگ، جمع اقساط بازه انتخاب‌شده است (ماه جاری در گزارش ماهانه یا تا تاریخ دلخواه در گزارش جمع تا تاریخ).\n"
                    + "• «پرداخت‌شده»: جمع اقساط پرداخت‌شده در این بازه.\n"
                    + "• «باقی‌مانده»: جمع اقساط پرداخت‌نشده در این بازه.\n"
                    + "• «تعداد اقلام»: تعداد اقساط موجود در این بازه.\n"
                    + "• در گزارش ماهانه، جمع کل بدهی باقی‌مانده تا پایان همان ماه نیز نمایش داده می‌شود.";

    public static final String FORM =
            "در این فرم بدهی جدید ثبت یا بدهی قبلی ویرایش می‌شود:\n\n"
                    + "۱) عنوان بدهی و سرفصل را انتخاب کنید. نوع بدهی به‌صورت خودکار از روی نوع تعیین‌شده برای سرفصل مشخص می‌شود و فیلدهای متناسب با همان نوع نمایش داده می‌شوند؛ برای تغییر نوع، سرفصل دیگری انتخاب کنید یا نوع سرفصل را در تنظیمات ویرایش کنید.\n"
                    + "۲) چهار نوع بدهی:\n"
                    + "• یک‌جا: مبلغ کل، تاریخ سررسید و توضیحات؛ یک قسط ساخته می‌شود.\n"
                    + "• ماهانه: مبلغ هر ماه، تعداد ماه و روز پرداخت قسط (فقط شماره روز ۱ تا ۳۱)؛ اقساط مساوی ماهانه در همان روز هر ماه ساخته می‌شوند و در ماه‌های کوتاه‌تر آخرین روز ماه محاسبه می‌شود.\n"
                    + "• بانکی ماهانه: کل مبلغ وام، درصد وام (اختیاری)، تعداد اقساط، فاصله اقساط و تاریخ اولین قسط؛ مبلغ هر قسط با احتساب درصد وام محاسبه می‌شود.\n"
                    + "• اقساط متفاوت: تعداد ماه را وارد کنید و برای هر قسط، مبلغ و تاریخ سررسید آن را جداگانه تعیین کنید.\n"
                    + "۳) در بخش یادآوری می‌توانید تاریخ و ساعت آلارم، متن دلخواه یادآوری و ارسال پیامک به شماره مشخص را تعیین کنید.\n"
                    + "۴) با دکمه «ذخیره بدهی» اطلاعات ذخیره و یادآوری‌ها زمان‌بندی می‌شوند.";

    public static final String FORM_REMINDER =
            "راهنمای یادآوری بدهی:\n\n"
                    + "• با روشن کردن کلید «یادآوری قبل از سررسید»، در تاریخ و ساعت دلخواه یک آلارم و اعلان با متن دلخواه شما نمایش داده می‌شود.\n"
                    + "• برای تغییر زمان یادآوری، روی کادر تاریخ و ساعت یادآوری بزنید.\n"
                    + "• «متن دلخواه یادآوری»: متنی که در اعلان و پیامک نمایش داده می‌شود (اختیاری).\n"
                    + "• «ارسال پیامک یادآوری»: با روشن کردن آن و وارد کردن شماره موبایل، در زمان یادآوری پیامک نیز به آن شماره ارسال می‌شود. برای این کار اجازه ارسال پیامک لازم است.\n\n"
                    + "علاوه بر این، برای هر قسط نیز چند روز قبل از سررسید (طبق تنظیمات) یادآوری خودکار ارسال می‌شود.";

    public static final String DETAIL_INSTALLMENTS =
            "اقساط این بدهی:\n\n"
                    + "• هر ردیف یک قسط را با شماره، تاریخ سررسید، فاصله تا سررسید و مبلغ نشان می‌دهد.\n"
                    + "• دایره سبز با علامت تیک یعنی آن قسط پرداخت شده است.\n"
                    + "• برای ثبت پرداخت یا لغو آن، روی همان قسط بزنید؛ مبلغ باقی‌مانده و درصد پیشرفت به‌صورت خودکار به‌روز می‌شود.\n"
                    + "• تاریخ قرمز یعنی سررسید گذشته و پرداخت نشده است.";

    public static final String SETTINGS_SECURITY =
            "راهنمای امنیت:\n\n"
                    + "• رمز عبور: یک رمز عددی ۴ تا ۶ رقمی برای ورود به برنامه تعیین کنید. با فعال بودن رمز، هنگام باز کردن برنامه باید آن را وارد کنید.\n"
                    + "• ورود با اثر انگشت / چهره: پس از تعیین رمز و در صورت پشتیبانی گوشی، می‌توانید به‌جای وارد کردن رمز از اثر انگشت یا چهره استفاده کنید.\n"
                    + "• قفل خودکار هنگام خروج: با رفتن برنامه به پس‌زمینه، برنامه دوباره قفل می‌شود و برای ورود مجدد رمز یا بیومتریک لازم است.\n"
                    + "• حذف رمز عبور: قفل برنامه را به‌طور کامل غیرفعال می‌کند.";

    public static final String SETTINGS_REMINDERS =
            "راهنمای یادآوری و اعلان‌ها:\n\n"
                    + "• یادآوری پیش‌فرض: تعیین می‌کند چند روز قبل از سررسید هر قسط، یادآوری خودکار ارسال شود (از روز سررسید تا ۳۰ روز قبل).\n"
                    + "• ساعت اعلان: ساعت ارسال اعلان‌ها و یادآوری‌های خودکار را تعیین می‌کند.\n"
                    + "• اعلان‌های برنامه: در اندروید ۱۳ و بالاتر باید اجازه نمایش اعلان را به برنامه بدهید تا یادآوری‌ها نمایش داده شوند.\n\n"
                    + "یادآوری‌های اختصاصی هر بدهی (تاریخ، ساعت، متن دلخواه و پیامک) در فرم ثبت یا ویرایش همان بدهی تنظیم می‌شود.";

    public static final String SETTINGS_CATEGORIES =
            "راهنمای سرفصل‌های بدهی:\n\n"
                    + "• هر سرفصل یک نام، رنگ و نوع بدهی پیش‌فرض دارد.\n"
                    + "• هنگام ثبت بدهی، کاربر عنوان و سرفصل را انتخاب می‌کند و نوع بدهی به‌صورت خودکار از روی نوع همان سرفصل تعیین می‌شود؛ انتخاب دستی نوع بدهی در فرم ثبت بدهی وجود ندارد و توضیح نوع انتخاب‌شده نمایش داده می‌شود.\n"
                    + "• چهار نوع بدهی: یک‌جا، ماهانه، بانکی ماهانه و اقساط متفاوت.\n"
                    + "• با دکمه ویرایش کنار هر سرفصل می‌توانید نام، رنگ و نوع آن را تغییر دهید و با دکمه سطل زباله آن را حذف کنید. با حذف سرفصلی که بدهی دارد، بدهی‌های آن به اولین سرفصل دیگر منتقل می‌شوند.\n"
                    + "• حداقل یک سرفصل باید در برنامه باقی بماند.";

    public static final String SETTINGS_DATA =
            "راهنمای داده‌ها (خروجی، اشتراک‌گذاری و بارگذاری):\n\n"
                    + "• خروجی کامل JSON: همه سرفصل‌ها، بدهی‌ها و اقساط (با وضعیت پرداخت) در یک فایل JSON ذخیره می‌شود. فایل روی گوشی در پوشه Download/DebtManager ذخیره و امکان اشتراک‌گذاری آن نیز فراهم می‌شود.\n"
                    + "• خروجی یک بدهی: یکی از بدهی‌ها را انتخاب کنید تا فایل JSON فقط برای همان بدهی ساخته شود.\n"
                    + "• خروجی CSV: فهرست همه اقساط با جزئیات برای باز کردن در اکسل.\n"
                    + "• اشتراک‌گذاری کل بدهی‌ها: متن گزارش کامل همه بدهی‌ها را با پیام‌رسان‌ها به اشتراک می‌گذارد.\n"
                    + "• اشتراک‌گذاری سرفصل‌های خاص: در دیالوگ «انتخاب سرفصل برای اشتراک‌گذاری» می‌توانید یک یا چند سرفصل را با لمس هر ردیف انتخاب کنید (دایره انتخاب پر می‌شود)، با «انتخاب همه» همه سرفصل‌های دارای بدهی را برگزینید و با «اشتراک‌گذاری» گزارش متنی بدهی‌های سرفصل‌های انتخاب‌شده را یکجا به اشتراک بگذارید.\n"
                    + "• بارگذاری از فایل JSON: فایل خروجی قبلی را انتخاب کنید. اگر موردی تکراری وجود داشته باشد، می‌توانید «جایگزینی» یا «افزودن با نام جدید» را انتخاب کنید.";

    public static final String SETTINGS_TOUR =
            "تور معرفی برنامه:\n\n"
                    + "در اولین اجرای برنامه، توری نمایش داده می‌شود که بخش‌های مختلف برنامه را معرفی می‌کند.\n"
                    + "با دکمه زیر می‌توانید این تور را هر زمان که خواستید دوباره ببینید.\n\n"
                    + "همچنین در سربرگ هر صفحه و کنار عنوان بخش‌های مختلف، آیکون علامت سؤال (؟) قرار دارد که با لمس آن راهنمای همان بخش نمایش داده می‌شود.";

    public static final String ABOUT_HELP =
            "این صفحه اطلاعات برنامه و راه‌های ارتباط با پشتیبانی را نشان می‌دهد. برای ارسال نظر، پیشنهاد یا گزارش مشکل، از دکمه «ارسال ایمیل به پشتیبانی» استفاده کنید.";

    public static final String ABOUT_FEATURES =
            "فهرست امکانات اصلی برنامه:\n\n"
                    + "• مدیریت سرفصل‌های بدهی با رنگ و نوع بدهی اختصاصی هر سرفصل\n"
                    + "• ثبت چهار نوع بدهی: یک‌جا، ماهانه، بانکی ماهانه و اقساط متفاوت\n"
                    + "• یادآوری با آلارم، متن دلخواه و پیامک به شماره مشخص\n"
                    + "• گزارش‌های ماهانه و تجمعی همراه با نمودار\n"
                    + "• خروجی JSON و CSV، اشتراک‌گذاری و بارگذاری پشتیبان\n"
                    + "• قفل با رمز عبور و ورود بیومتریک\n"
                    + "• تور معرفی و راهنمای هر بخش از برنامه";

    public static final String ABOUT_FEEDBACK =
            "با لمس دکمه زیر، برنامه ایمیل شما را با موضوع و متن آماده باز می‌کند تا نظر، پیشنهاد یا مشکل خود را برای پشتیبانی ارسال کنید. اگر برنامه ایمیلی روی گوشی نصب نباشد، می‌توانید به نشانی نمایش‌داده‌شده ایمیل بزنید.";

    public static final String ABOUT_SHARE =
            "با لمس دکمه زیر می‌توانید متن معرفی برنامه را از طریق پیام‌رسان‌ها یا شبکه‌های اجتماعی برای دوستان و آشنایان ارسال کنید.";

    /**
     * نمایش دیالوگ راهنما با قالب سفارشی و راست‌چین:
     * کارت سفید گردگوشه، سرتیتر با آیکون گرادیانی و عنوان راست‌چین،
     * متن راهنما در کادر نرم قابل پیمایش و دکمه تأیید تمام‌عرض.
     */
    public static void show(Activity a, String title, String body) {
        final LinearLayout box = Ui.col(a);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ui.round(a, Color.WHITE, 24));
        Ui.pad(box, 18, 16, 18, 14);

        // ---------- سرتیتر: آیکون + عنوان و زیرعنوان راست‌چین ----------
        LinearLayout header = Ui.row(a);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        FrameLayout hIcon = new FrameLayout(a);
        hIcon.setBackground(Ui.gradient(a, Col.PRIMARY, Col.PURPLE, 15));
        hIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));
        hIcon.addView(Ui.icon(a, R.drawable.ic_help, Color.WHITE, 24),
                new FrameLayout.LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24), Gravity.CENTER));
        header.addView(hIcon);

        LinearLayout hcol = Ui.col(a);
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hclp.setMarginStart(Ui.dp(a, 12));
        hcol.setLayoutParams(hclp);
        TextView tvTitle = Ui.text(a, title, 15.5f, Col.TEXT, true);
        tvTitle.setGravity(Gravity.RIGHT);
        tvTitle.setTextDirection(View.TEXT_DIRECTION_RTL);
        tvTitle.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        hcol.addView(tvTitle);
        TextView tvSub = Ui.text(a, "راهنمای این بخش", 11f, Col.MUTED, false);
        tvSub.setGravity(Gravity.RIGHT);
        tvSub.setTextDirection(View.TEXT_DIRECTION_RTL);
        Ui.pad(tvSub, 0, 4, 0, 0);
        hcol.addView(tvSub);
        header.addView(hcol);
        box.addView(header);

        // ---------- متن راهنما در کادر نرم ----------
        TextView msg = Ui.text(a, body, 13f, Col.TEXT, false);
        msg.setLineSpacing(Ui.dp(a, 5), 1.05f);
        msg.setGravity(Gravity.RIGHT);
        msg.setTextDirection(View.TEXT_DIRECTION_RTL);
        msg.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(msg, 14, 12, 14, 12);
        msg.setBackground(Ui.roundStroke(a, Col.SOFT, Ui.alpha(Col.PRIMARY, 0.10f), 1f, 16));
        final ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(msg, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 14);
        box.addView(sv, slp);

        // ---------- دکمه تأیید ----------
        final TextView ok = Ui.button(a, "متوجه شدم", Col.PRIMARY, Color.WHITE);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        olp.topMargin = Ui.dp(a, 14);
        box.addView(ok, olp);

        final AlertDialog dlg = new AlertDialog.Builder(a).setView(box).create();
        Ui.click(ok, new Runnable() {
            @Override
            public void run() {
                dlg.dismiss();
            }
        });
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.90f), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        box.post(new Runnable() {
            @Override
            public void run() {
                int max = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.52f);
                if (msg.getHeight() > max) {
                    ViewGroup.LayoutParams lp = sv.getLayoutParams();
                    lp.height = max;
                    sv.setLayoutParams(lp);
                }
            }
        });
    }

    /**
     * ساخت دکمه گرد آیکون راهنما (؟) با اندازه پیش‌فرض ۴۰dp برای سربرگ‌ها.
     */
    public static View iconButton(final Activity a, int iconColor, int bgColor, final String title, final String body) {
        return iconButton(a, iconColor, bgColor, 40, title, body);
    }

    /**
     * ساخت دکمه گرد آیکون راهنما (؟).
     *
     * @param iconColor رنگ آیکون
     * @param bgColor   رنگ پس‌زمینه دکمه
     * @param sizeDp    اندازه دکمه به dp
     */
    public static View iconButton(final Activity a, int iconColor, int bgColor, int sizeDp, final String title, final String body) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(Ui.round(a, bgColor, sizeDp / 2f));
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, sizeDp), Ui.dp(a, sizeDp)));
        int iconSize = Math.max(14, Math.round(sizeDp * 0.6f));
        f.addView(Ui.icon(a, R.drawable.ic_help, iconColor, iconSize), new FrameLayout.LayoutParams(Ui.dp(a, iconSize), Ui.dp(a, iconSize), Gravity.CENTER));
        Ui.click(f, new Runnable() {
            @Override
            public void run() {
                show(a, title, body);
            }
        });
        return f;
    }
}
