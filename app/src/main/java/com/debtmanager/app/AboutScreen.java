package com.debtmanager.app;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** صفحه درباره ما */
public class AboutScreen {

    public static final String SUPPORT_EMAIL = "sarbazvatan1396@gmail.com";
    private final MainActivity a;

    public AboutScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout page = Ui.page(a);

        // سربرگ
        LinearLayout hero = Ui.col(a);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(hero, 0, 12, 0, 4);
        FrameLayout logo = new FrameLayout(a);
        logo.setBackground(Ui.gradient(a, Col.PRIMARY, Col.PURPLE, 26));
        logo.setElevation(Ui.dp(a, 4));
        logo.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 84), Ui.dp(a, 84)));
        logo.addView(Ui.icon(a, R.drawable.ic_wallet, Color.WHITE, 40), new FrameLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40), Gravity.CENTER));
        hero.addView(logo);
        TextView name = Ui.text(a, T.t("مدیریت بدهی"), 20, Col.TEXT, true);
        Ui.pad(name, 0, 14, 0, 0);
        hero.addView(name);
        TextView ver = Ui.text(a, T.t("نسخه ") + Jalali.faNum(Updater.currentVersionName(a)) + T.t(" • طراحی شده برای مدیریت آسان اقساط و بدهی‌ها"), 11.5f, Col.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        Ui.pad(ver, 0, 6, 0, 0);
        hero.addView(ver);
        page.addView(hero);

        // درباره برنامه
        page.addView(Ui.space(a, 16));
        LinearLayout about = Ui.card(a);
        about.addView(cardHeader(T.t("درباره برنامه"), T.t("راهنمای درباره ما"), Help.ABOUT_HELP));
        TextView p = Ui.text(a, T.t("Qistly یک برنامه ساده، سریع و آفلاین برای ثبت، پیگیری و مدیریت بدهی‌ها و اقساط است. با این برنامه می‌توانید همه بدهی‌های خود — از قرض‌های شخصی و اقساط بانکی تا اشتراک سرویس‌های اینترنتی — را در یک جا ثبت کنید، سررسید هر یک را ببینید، پرداخت‌ها را علامت بزنید و با گزارش‌های دقیق ماهانه و تجمعی، برنامه مالی خود را بهتر مدیریت کنید.\n\nتمام اطلاعات بدهی‌ها به‌صورت محلی روی گوشی شما ذخیره می‌شود و هیچ داده‌ای از بدهی‌ها یا حساب‌های شما ارسال نمی‌گردد. برنامه فقط برای بررسی نسخه جدید، یک درخواست اینترنتی عمومی ارسال می‌کند."), 12.5f, Col.TEXT, false);
        Ui.pad(p, 0, 10, 0, 0);
        about.addView(p);
        page.addView(about);

        // امکانات
        page.addView(Ui.space(a, 12));
        LinearLayout feats = Ui.card(a);
        feats.addView(cardHeader(T.t("امکانات برنامه"), T.t("راهنمای امکانات"), Help.ABOUT_FEATURES));
        Ui.pad(feats, 16, 10, 16, 8);
        String[] items = {
                T.t("تعریف انواع سرفصل‌های بدهی (بدهی به اشخاص، اقساط بانکی، سرویس‌های اینترنتی و ...) و امکان افزودن سرفصل دلخواه"),
                T.t("انتخاب نوع بدهی برای هر سرفصل همراه با توضیح نحوه کار هر نوع برای کاربر"),
                T.t("ثبت بدهی در چهار نوع: یک‌جا، ماهانه، بانکی ماهانه (با محاسبه خودکار مبلغ قسط) و ماهانه با اقساط متفاوت"),
                T.t("آلارم و یادآوری قبل از سررسید با متن دلخواه و امکان ارسال پیامک یادآوری به شماره انتخابی"),
                T.t("خروجی کامل JSON، خروجی یک بدهی، خروجی CSV، اشتراک‌گذاری کل بدهی‌ها یا چند سرفصل خاص و بارگذاری پشتیبان با مدیریت موارد تکراری (در تنظیمات ← داده‌ها)"),
                T.t("گزارش ماهانه بدهی‌ها به تفکیک سرفصل، گزارش جمع کل تا تاریخ دلخواه و نمودار روند ۶ ماه اخیر"),
                T.t("قفل برنامه با رمز عبور عددی و امکان ورود با اثر انگشت یا چهره (بیومتریک)"),
                T.t("ثبت پرداخت هر قسط و محاسبه خودکار باقی‌مانده و درصد پیشرفت"),
                T.t("تقویم شمسی (جلالی) و میلادی در تمام بخش‌های برنامه"),
                T.t("تور معرفی بخش‌های برنامه در اولین اجرا و آیکون راهنما (؟) در همه بخش‌ها"),
        };
        for (String s : items) {
            LinearLayout r = Ui.row(a);
            Ui.pad(r, 0, 10, 0, 10);
            r.setGravity(Gravity.TOP);
            FrameLayout ck = new FrameLayout(a);
            ck.setBackground(Ui.round(a, Ui.alpha(Col.GREEN, 0.14f), 10));
            ck.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
            ck.addView(Ui.icon(a, R.drawable.ic_check, Col.GREEN, 14), new FrameLayout.LayoutParams(Ui.dp(a, 14), Ui.dp(a, 14), Gravity.CENTER));
            r.addView(ck);
            TextView t = Ui.text(a, s, 12.5f, Col.TEXT, false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart(Ui.dp(a, 10));
            t.setLayoutParams(tlp);
            r.addView(t);
            feats.addView(r);
        }
        page.addView(feats);

        // بازخورد
        page.addView(Ui.space(a, 12));
        LinearLayout fb = Ui.card(a);
        fb.addView(cardHeader(T.t("ارسال بازخورد و پیشنهاد"), T.t("راهنمای ارسال بازخورد"), Help.ABOUT_FEEDBACK));
        TextView ft = Ui.text(a, T.t("نظر، پیشنهاد یا مشکل خود را درباره برنامه از طریق ایمیل برای ما بنویسید. پیام شما مستقیماً به صندوق پشتیبانی ارسال می‌شود و در بهبود برنامه مؤثر است."), 12.5f, Col.TEXT, false);
        Ui.pad(ft, 0, 9, 0, 12);
        fb.addView(ft);
        LinearLayout mailRow = Ui.row(a);
        mailRow.setBackground(Ui.round(a, Col.SOFT, 13));
        Ui.pad(mailRow, 12, 11, 12, 11);
        mailRow.addView(Ui.icon(a, R.drawable.ic_mail, Col.PRIMARY, 19));
        TextView mail = Ui.text(a, SUPPORT_EMAIL, 13, Col.TEXT, true);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.setMarginStart(Ui.dp(a, 9));
        mail.setLayoutParams(mlp);
        mailRow.addView(mail);
        fb.addView(mailRow);
        fb.addView(Ui.space(a, 12));
        TextView send = Ui.button(a, T.t("ارسال ایمیل به پشتیبانی"), Col.PRIMARY, Color.WHITE);
        Ui.click(send, new Runnable() {
            @Override
            public void run() {
                sendFeedback();
            }
        });
        fb.addView(send, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(fb);

        // اشتراک‌گذاری
        page.addView(Ui.space(a, 12));
        LinearLayout sh = Ui.card(a);
        sh.addView(cardHeader(T.t("معرفی برنامه به دوستان"), T.t("راهنمای اشتراک‌گذاری برنامه"), Help.ABOUT_SHARE));
        TextView sht = Ui.text(a, T.t("اگر این برنامه برایتان مفید بود، آن را به دوستان و خانواده خود معرفی کنید."), 12.5f, Col.TEXT, false);
        Ui.pad(sht, 0, 9, 0, 12);
        sh.addView(sht);
        TextView shareBtn = Ui.outlineButton(a, T.t("اشتراک‌گذاری برنامه"), Col.PRIMARY);
        Ui.click(shareBtn, new Runnable() {
            @Override
            public void run() {
                shareApp();
            }
        });
        sh.addView(shareBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sh);

        TextView footer = Ui.text(a, "© " + Jalali.faNum("1405") + T.t(" • مدیریت بدهی و اقساط • ساخته شده با ❤️"), 11, Col.MUTED, false);
        footer.setGravity(Gravity.CENTER);
        Ui.pad(footer, 0, 26, 0, 0);
        page.addView(footer);

        return Ui.scroll(a, page);
    }

    /** عنوان کارت همراه با آیکون راهنما */
    private LinearLayout cardHeader(String title, String helpTitle, String helpBody) {
        LinearLayout r = Ui.row(a);
        TextView t = Ui.text(a, title, 14, Col.TEXT, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 28, helpTitle, helpBody));
        return r;
    }

    private void sendFeedback() {
        String subject = T.t("بازخورد برنامه مدیریت بدهی");
        String body = T.t("سلام،\n")
                + T.t("خوشحال می‌شوم نظر، پیشنهاد یا مشکل خود را درباره برنامه «مدیریت بدهی» با من در میان بگذارید.\n\n")
                + T.t("متن بازخورد:\n")
                + T.t("• برنامه را چقدر مفید می‌دانم: خیلی خوب / خوب / متوسط / ضعیف\n")
                + T.t("• چیزی که بیشتر از همه پسندیدم: \n")
                + T.t("• پیشنهاد برای بهبود برنامه: \n")
                + T.t("• مشکلی که مشاهده کردم (در صورت وجود): \n\n")
                + "— — — — — — — — — —\n"
                + T.t("نسخه برنامه: ") + Jalali.faNum(Updater.currentVersionName(a)) + "\n"
                + T.t("دستگاه: ") + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + T.t("نسخه اندروید: ") + Jalali.faNum(Build.VERSION.RELEASE) + "\n"
                + T.t("لطفاً متن بازخورد خود را در بخش بالا بنویسید و ایمیل را ارسال کنید. سپاسگزارم!");
        Uri uri = Uri.parse("mailto:" + SUPPORT_EMAIL + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body));
        Intent i = new Intent(Intent.ACTION_SENDTO, uri);
        try {
            a.startActivity(Intent.createChooser(i, T.t("ارسال بازخورد با ایمیل")));
        } catch (Throwable t) {
            Ui.toast(a, T.t("هیچ برنامه ایمیلی روی دستگاه پیدا نشد. می‌توانید به ") + SUPPORT_EMAIL + T.t(" ایمیل بزنید."));
        }
    }

    private void shareApp() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, T.t("معرفی برنامه مدیریت بدهی"));
        i.putExtra(Intent.EXTRA_TEXT, T.t("برنامه «مدیریت بدهی و اقساط» را برای ثبت و مدیریت بدهی‌ها، اقساط و یادآوری سررسیدها امتحان کنید."));
        try {
            a.startActivity(Intent.createChooser(i, T.t("اشتراک‌گذاری با...")));
        } catch (Throwable t) {
            Ui.toast(a, T.t("امکان اشتراک‌گذاری وجود ندارد"));
        }
    }
}
