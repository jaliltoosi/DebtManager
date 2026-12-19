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
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** تور معرفی بخش‌های برنامه (نمایش در اولین اجرای برنامه و امکان نمایش دوباره از تنظیمات) */
public final class Tour {

    private Tour() {
    }

    private static final String PREF_KEY = "tour_seen";

    public static boolean seen(Activity a) {
        return Reminders.prefs(a).getBoolean(PREF_KEY, false);
    }

    public static void markSeen(Activity a) {
        Reminders.prefs(a).edit().putBoolean(PREF_KEY, true).apply();
    }

    private static class Step {
        final int icon;
        final int color;
        final String title;
        final String body;

        Step(int icon, int color, String title, String body) {
            this.icon = icon;
            this.color = color;
            this.title = title;
            this.body = body;
        }
    }

    private static List<Step> steps() {
        List<Step> s = new ArrayList<>();
        s.add(new Step(R.drawable.ic_wallet, Col.PRIMARY, T.t("به «مدیریت بدهی» خوش آمدید"),
                T.t("در این برنامه می‌توانید همه بدهی‌ها و اقساط خود را ثبت کنید، سررسیدها را پیگیری کنید و با یادآوری‌ها هیچ پرداختی را فراموش نکنید.\nهمه اطلاعات فقط روی همین گوشی و به‌صورت آفلاین ذخیره می‌شود.")));
        s.add(new Step(R.drawable.ic_home, Col.TEAL, T.t("خانه — خلاصه وضعیت"),
                T.t("در صفحه خانه، کل بدهی باقی‌مانده، مبلغ پرداخت‌شده و تعداد اقساط باقی‌مانده را می‌بینید.\nاقساط پیش رو و معوق نیز فهرست می‌شوند و با لمس هر کدام، جزئیات همان بدهی باز می‌شود.")));
        s.add(new Step(R.drawable.ic_list, Col.ORANGE, T.t("بدهی‌ها و اقساط"),
                T.t("در بخش «بدهی‌ها» فهرست همه بدهی‌ها را با جستجو و فیلتر سرفصل می‌بینید.\nبا دکمه + در بالای صفحه بدهی جدید ثبت کنید. در پنجره جزئیات هر بدهی، با لمس هر قسط آن را «پرداخت‌شده» یا «پرداخت‌نشده» کنید.")));
        s.add(new Step(R.drawable.ic_help, Col.VIOLET, T.t("چهار نوع بدهی"),
                T.t("هنگام ثبت بدهی، نوع بدهی از روی سرفصل انتخابی تعیین می‌شود و توضیح آن نمایش داده می‌شود:\n")
                        + T.t("• یک‌جا: یک قسط با مبلغ کل و سررسید\n")
                        + T.t("• ماهانه: مبلغ ثابت هر ماه × تعداد ماه\n")
                        + T.t("• بانکی ماهانه: کل وام، درصد وام، تعداد و فاصله اقساط (محاسبه خودکار مبلغ قسط)\n")
                        + T.t("• اقساط متفاوت: مبلغ و تاریخ جداگانه برای هر قسط\n")
                        + T.t("نوع هر سرفصل را هنگام افزودن یا ویرایش آن در «تنظیمات ← سرفصل‌های بدهی» انتخاب می‌کنید.")));
        s.add(new Step(R.drawable.ic_bell, Col.RED, T.t("یادآوری، آلارم و پیامک"),
                T.t("برای هر بدهی می‌توانید تاریخ و ساعت یادآوری، متن دلخواه و ارسال پیامک به شماره مشخص را تنظیم کنید.\nیادآوری پیش‌فرض اقساط و ساعت اعلان در تنظیمات تغییر می‌کند. برای دریافت اعلان‌ها در اندروید ۱۳+ مجوز اعلان را فعال کنید.")));
        s.add(new Step(R.drawable.ic_chart, Col.PRIMARY, T.t("گزارش‌ها"),
                T.t("در بخش «گزارش‌ها» گزارش ماهانه به تفکیک سرفصل، گزارش جمع کل بدهی تا تاریخ دلخواه، جمع کل تا پایان هر ماه و نمودار روند ۶ ماه اخیر را می‌بینید.")));
        s.add(new Step(R.drawable.ic_settings, Col.TEAL, T.t("تنظیمات و پشتیبان‌گیری"),
                T.t("در تنظیمات می‌توانید سرفصل‌ها را مدیریت کنید، رمز عبور و اثر انگشت را فعال کنید، خروجی کامل JSON یا خروجی یک بدهی بگیرید، خروجی CSV بگیرید، بدهی‌های کل یا چند سرفصل خاص را به اشتراک بگذارید و بدهی‌ها را از فایل بارگذاری کنید.")));
        s.add(new Step(R.drawable.ic_info, Col.ORANGE, T.t("درباره ما و راهنما"),
                T.t("در هر بخش برنامه، آیکون علامت سؤال (؟) راهنمای همان بخش را نمایش می‌دهد.\nدر «درباره ما» می‌توانید نظر و بازخورد خود را از طریق ایمیل برای ما ارسال کنید.")));
        return s;
    }

    public static void startIfNeeded(Activity a) {
        if (seen(a)) return;
        start(a);
    }

    /** نمایش تور از قدم اول (حتی اگر قبلاً دیده شده باشد) */
    public static void start(final Activity a) {
        final List<Step> steps = steps();
        final int[] idx = {0};
        final AlertDialog[] holder = new AlertDialog[1];

        final LinearLayout box = Ui.col(a);
        box.setLayoutDirection(T.dir());
        box.setBackground(Ui.round(a, Color.WHITE, 22));
        Ui.pad(box, 20, 16, 20, 14);

        final FrameLayout top = new FrameLayout(a);
        top.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final TextView skip = Ui.text(a, T.t("رد کردن تور"), 12, Col.MUTED, false);
        Ui.pad(skip, 6, 4, 6, 4);
        top.addView(skip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END));
        box.addView(top);

        final LinearLayout content = Ui.col(a);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        box.addView(content);

        final LinearLayout nav = Ui.row(a);
        LinearLayout.LayoutParams navlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navlp.topMargin = Ui.dp(a, 16);
        box.addView(nav, navlp);
        final TextView prev = Ui.outlineButton(a, T.t("قبلی"), Col.GRAY);
        final TextView next = Ui.button(a, T.t("بعدی"), Col.PRIMARY, Color.WHITE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f);
        nlp.setMarginStart(Ui.dp(a, 8));
        nav.addView(prev, plp);
        nav.addView(next, nlp);

        Ui.click(skip, new Runnable() {
            @Override
            public void run() {
                markSeen(a);
                if (holder[0] != null) holder[0].dismiss();
            }
        });

        final Runnable render = new Runnable() {
            @Override
            public void run() {
                Step s = steps.get(idx[0]);
                content.removeAllViews();
                FrameLayout ic = new FrameLayout(a);
                ic.setBackground(Ui.round(a, Ui.alpha(s.color, 0.12f), 34));
                ic.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 72), Ui.dp(a, 72)));
                ic.addView(Ui.icon(a, s.icon, s.color, 34), new FrameLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 34), Gravity.CENTER));
                content.addView(ic);

                TextView cnt = Ui.text(a, T.t("قدم ") + Jalali.faNum(idx[0] + 1) + T.t(" از ") + Jalali.faNum(steps.size()), 11, Col.MUTED, false);
                cnt.setGravity(Gravity.CENTER);
                Ui.pad(cnt, 0, 10, 0, 0);
                content.addView(cnt);

                TextView t = Ui.text(a, s.title, 16.5f, Col.TEXT, true);
                t.setGravity(Gravity.CENTER);
                Ui.pad(t, 0, 6, 0, 0);
                content.addView(t);

                TextView b = Ui.text(a, s.body, 12.5f, Col.TEXT, false);
                b.setLineSpacing(Ui.dp(a, 2), 1f);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = Ui.dp(a, 10);
                content.addView(b, blp);

                prev.setVisibility(idx[0] == 0 ? View.INVISIBLE : View.VISIBLE);
                next.setText(idx[0] == steps.size() - 1 ? T.t("شروع کنید") : T.t("بعدی"));
            }
        };

        Ui.click(prev, new Runnable() {
            @Override
            public void run() {
                if (idx[0] > 0) {
                    idx[0]--;
                    render.run();
                }
            }
        });
        Ui.click(next, new Runnable() {
            @Override
            public void run() {
                if (idx[0] >= steps.size() - 1) {
                    markSeen(a);
                    if (holder[0] != null) holder[0].dismiss();
                } else {
                    idx[0]++;
                    render.run();
                }
            }
        });

        render.run();
        AlertDialog dlg = new AlertDialog.Builder(a).setView(box).setCancelable(false).create();
        holder[0] = dlg;
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.90f), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(T.dir());
        }
    }
}
