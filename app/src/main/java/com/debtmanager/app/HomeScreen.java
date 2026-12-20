package com.debtmanager.app;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;
import com.debtmanager.app.Models.Sum;

import java.util.ArrayList;
import java.util.List;

/** صفحه اصلی */
public class HomeScreen {

    /** دو حالت قابل انتخاب (هم‌زمان) برای بخش «اقساط پیش رو»: موعد گذشته و روزهای پیش رو */
    public static final int DEFAULT_DAYS = 30, MIN_DAYS = 1, MAX_DAYS = 365;

    private static final String PREF_LEGACY_MODE = "home_inst_mode";
    private static final String PREF_OVERDUE = "home_show_overdue";
    private static final String PREF_UPCOMING = "home_show_upcoming";
    private static final String PREF_PAID = "home_show_paid";
    private static final String PREF_DAYS = "home_inst_days";
    private static final long DAY = 86400000L;

    private final MainActivity a;

    public HomeScreen(MainActivity a) {
        this.a = a;
    }

    // ---------------- تنظیمات بخش اقساط پیش رو (در تنظیمات قابل تغییر است) ----------------

    /** مهاجرت از تنظیم تک‌حالته نسخه قبل به دو حالت قابل انتخاب */
    private static void migrate(Context c) {
        android.content.SharedPreferences p = Reminders.prefs(c);
        if (p.contains(PREF_OVERDUE) || p.contains(PREF_UPCOMING)) return;
        String legacy = p.getString(PREF_LEGACY_MODE, null);
        boolean ov = true, up = true;
        int days = Math.max(MIN_DAYS, Math.min(MAX_DAYS, p.getInt(PREF_DAYS, DEFAULT_DAYS)));
        if ("overdue".equals(legacy)) {
            ov = true;
            up = false;
        } else if ("ten_months".equals(legacy)) {
            ov = false;
            up = true;
            days = 300;
        } else {
            // "current" یا بدون تنظیم قبلی: هر دو حالت فعال (قابل تغییر در تنظیمات)
            ov = true;
            up = true;
        }
        p.edit().putBoolean(PREF_OVERDUE, ov).putBoolean(PREF_UPCOMING, up)
                .putInt(PREF_DAYS, days).remove(PREF_LEGACY_MODE).apply();
    }

    /** نمایش اقساط موعد گذشته در بخش «اقساط پیش رو» (پیش‌فرض: روشن) */
    public static boolean showOverdue(Context c) {
        migrate(c);
        return Reminders.prefs(c).getBoolean(PREF_OVERDUE, true);
    }

    public static void setShowOverdue(Context c, boolean on) {
        migrate(c);
        Reminders.prefs(c).edit().putBoolean(PREF_OVERDUE, on).apply();
    }

    /** نمایش اقساط روزهای پیش رو در بخش «اقساط پیش رو» (پیش‌فرض: روشن) */
    public static boolean showUpcoming(Context c) {
        migrate(c);
        return Reminders.prefs(c).getBoolean(PREF_UPCOMING, true);
    }

    public static void setShowUpcoming(Context c, boolean on) {
        migrate(c);
        Reminders.prefs(c).edit().putBoolean(PREF_UPCOMING, on).apply();
    }

    /** نمایش اقساط پرداخت‌شده در بازه «اقساط روزهای پیش رو» (پیش‌فرض: روشن) */
    public static boolean showPaid(Context c) {
        return Reminders.prefs(c).getBoolean(PREF_PAID, true);
    }

    public static void setShowPaid(Context c, boolean on) {
        Reminders.prefs(c).edit().putBoolean(PREF_PAID, on).apply();
    }

    /** تعداد روزهای پیش رو (۱ تا ۳۶۵، پیش‌فرض ۳۰) */
    public static int days(Context c) {
        int d = Reminders.prefs(c).getInt(PREF_DAYS, DEFAULT_DAYS);
        return Math.max(MIN_DAYS, Math.min(MAX_DAYS, d));
    }

    public static void setDays(Context c, int d) {
        d = Math.max(MIN_DAYS, Math.min(MAX_DAYS, d));
        Reminders.prefs(c).edit().putInt(PREF_DAYS, d).apply();
    }

    /** عنوان حالت‌های فعال به‌همراه تعداد روز (برای نمایش در صفحه اصلی) */
    public static String modeLabel(boolean showOverdue, boolean showUpcoming, int days) {
        String s;
        if (showOverdue && showUpcoming) {
            s = T.t("اقساط موعد گذشته") + " + " + T.t("اقساط روزهای پیش رو");
        } else if (showOverdue) {
            s = T.t("اقساط موعد گذشته");
        } else {
            s = T.t("اقساط روزهای پیش رو");
        }
        if (showUpcoming) s += " • " + Jalali.faNum(days) + T.t(" روز آینده");
        return s;
    }

    public View build() {
        LinearLayout page = Ui.page(a);
        Db db = a.db;
        Sum all = db.sumAll();
        long now = System.currentTimeMillis();
        long today = Jalali.startOfDay(now);
        int[] j = Jalali.of(now);
        long mStart = Jalali.monthStart(j[0], j[1]);
        long mEnd = Jalali.monthEnd(j[0], j[1]);
        Sum month = db.sum(mStart, mEnd);
        Sum overdue = db.sum(0, today);
        int activeDebts = db.countActiveDebts();
        int unpaid = db.countUnpaid();

        // کارت اصلی
        LinearLayout hero = Ui.col(a);
        hero.setBackground(Ui.gradient(a, Col.PRIMARY, Col.PURPLE, 22));
        hero.setElevation(Ui.dp(a, 4));
        Ui.pad(hero, 18, 18, 18, 18);
        LinearLayout heroTop = Ui.row(a);
        TextView heroLabel = Ui.text(a, T.t("کل بدهی باقی‌مانده"), 12, 0xCCFFFFFF, false);
        heroLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        heroTop.addView(heroLabel);
        heroTop.addView(Help.iconButton(a, Color.WHITE, 0x33FFFFFF, 30, T.t("راهنمای خلاصه وضعیت"), Help.HOME_SUMMARY));
        hero.addView(heroTop);
        TextView big = Ui.text(a, Fmt.money(all.remaining()), 25, Color.WHITE, true);
        Ui.pad(big, 0, 8, 0, 0);
        hero.addView(big);

        LinearLayout hrow = Ui.row(a);
        Ui.pad(hrow, 0, 16, 0, 0);
        LinearLayout hc1 = Ui.col(a);
        hc1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hc1.addView(Ui.text(a, T.t("پرداخت‌شده"), 11, 0xCCFFFFFF, false));
        TextView tvPaid = Ui.text(a, Fmt.money(all.paid), 13, Color.WHITE, true);
        Ui.pad(tvPaid, 0, 4, 0, 0);
        hc1.addView(tvPaid);
        hrow.addView(hc1);
        LinearLayout hc2 = Ui.col(a);
        hc2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hc2.addView(Ui.text(a, T.t("اقساط باقی‌مانده"), 11, 0xCCFFFFFF, false));
        TextView tvCnt = Ui.text(a, Jalali.faNum(unpaid) + T.t(" قسط"), 13, Color.WHITE, true);
        Ui.pad(tvCnt, 0, 4, 0, 0);
        hc2.addView(tvCnt);
        hrow.addView(hc2);
        hero.addView(hrow);
        page.addView(hero);

        // آمار کوچک
        LinearLayout stats = Ui.row(a);
        Ui.pad(stats, 0, 12, 0, 0);
        stats.addView(statCard(T.t("این ماه"), Fmt.moneyShort(month.total), Col.PRIMARY, 0));
        stats.addView(statCard(T.t("معوق"), Fmt.moneyShort(overdue.remaining()), Col.RED, 8));
        stats.addView(statCard(T.t("بدهی فعال"), Jalali.faNum(activeDebts) + T.t(" مورد"), Col.TEAL, 8));
        page.addView(stats);

        // اقساط پیش رو
        LinearLayout sec = Ui.row(a);
        Ui.pad(sec, 0, 22, 0, 10);
        TextView st = Ui.text(a, T.t("اقساط پیش رو"), 15, Col.TEXT, true);
        st.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sec.addView(st);
        View upHelp = Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, T.t("راهنمای اقساط پیش رو"), Help.HOME_UPCOMING);
        LinearLayout.LayoutParams uhlp = new LinearLayout.LayoutParams(Ui.dp(a, 30), Ui.dp(a, 30));
        uhlp.setMarginEnd(Ui.dp(a, 10));
        upHelp.setLayoutParams(uhlp);
        sec.addView(upHelp);
        TextView more = Ui.text(a, T.t("همه بدهی‌ها"), 12, Col.PRIMARY, true);
        Ui.click(more, new Runnable() {
            @Override
            public void run() {
                a.selectTab(MainActivity.TAB_DEBTS);
            }
        });
        sec.addView(more);
        page.addView(sec);

        // دو حالت قابل انتخاب هم‌زمان: اقساط موعد گذشته و/یا اقساط روزهای پیش رو (N روز آینده)
        final boolean showOverdue = showOverdue(a);
        final boolean showUpcoming = showUpcoming(a);
        final boolean showPaid = showPaid(a);
        final int days = days(a);
        List<Inst> items = new ArrayList<>();
        if (showOverdue) items.addAll(db.overdueInsts(today));
        if (showUpcoming) {
            long to = today + (long) days * DAY;
            if (showPaid) items.addAll(db.range(today, to, 0));
            else items.addAll(db.unpaidRange(today, to));
        }
        // عنوان حالت‌های فعال زیر سرتیتر بخش (مثلاً «اقساط موعد گذشته + اقساط روزهای پیش رو • ۳۰ روز آینده • ۲ قسط»)
        LinearLayout modeRow = Ui.row(a);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView modeTv = Ui.text(a, modeLabel(showOverdue, showUpcoming, days) + T.t(" • ") + Jalali.faNum(items.size()) + T.t(" قسط"), 11.5f, Col.PRIMARY, true);
        modeTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        modeRow.addView(modeTv);
        TextView modeEdit = Ui.text(a, T.t("تغییر"), 11.5f, Col.PRIMARY, true);
        modeRow.addView(modeEdit);
        Ui.click(modeEdit, new Runnable() {
            @Override
            public void run() {
                a.selectTab(MainActivity.TAB_SETTINGS);
            }
        });
        Ui.pad(modeRow, 2, 0, 2, 10);
        page.addView(modeRow);

        // مبلغ مورد نیاز برای اقساط پرداخت‌نشده موجود در فهرست نمایش‌داده‌شده
        long needTotal = 0;
        int needCount = 0;
        for (Inst inst : items) {
            if (!inst.paid) {
                needTotal += inst.amount;
                needCount++;
            }
        }
        if (needCount > 0) {
            LinearLayout needBox = Ui.row(a);
            needBox.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.08f), 14));
            Ui.pad(needBox, 14, 11, 14, 11);
            LinearLayout needCol = Ui.col(a);
            needCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            needCol.addView(Ui.text(a, T.t("مبلغ مورد نیاز برای پرداخت") + " (" + Jalali.faNum(needCount) + T.t(" قسط") + ")", 12.5f, Col.TEXT, true));
            needBox.addView(needCol);
            needBox.addView(Ui.text(a, Fmt.money(needTotal), 15, Col.PRIMARY, true));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.bottomMargin = Ui.dp(a, 10);
            page.addView(needBox, nlp);
        }

        boolean hasAnyDebt = !db.debts("", 0).isEmpty();
        if (!hasAnyDebt) {
            LinearLayout empty = Ui.card(a);
            empty.setGravity(Gravity.CENTER);
            Ui.pad(empty, 16, 26, 16, 26);
            empty.addView(Ui.icon(a, R.drawable.ic_wallet, Col.PRIMARY, 40));
            TextView t = Ui.text(a, T.t("هنوز بدهی‌ای ثبت نشده است"), 14, Col.TEXT, true);
            t.setGravity(Gravity.CENTER);
            Ui.pad(t, 0, 12, 0, 0);
            empty.addView(t);
            TextView s = Ui.text(a, T.t("اولین بدهی یا قسط خود را ثبت کنید تا سررسید و یادآوری آن را مدیریت کنیم."), 12, Col.MUTED, false);
            s.setGravity(Gravity.CENTER);
            Ui.pad(s, 0, 6, 0, 14);
            empty.addView(s);
            TextView b = Ui.button(a, T.t("ثبت بدهی جدید"), Col.PRIMARY, Color.WHITE);
            Ui.click(b, new Runnable() {
                @Override
                public void run() {
                    a.addDebt();
                }
            });
            empty.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            page.addView(empty);
        } else if (items.isEmpty()) {
            LinearLayout c = Ui.card(a);
            String msg;
            int msgColor;
            if (unpaid == 0) {
                msg = T.t("هیچ قسط باقی‌مانده‌ای ندارید؛ همه بدهی‌ها تسویه شده‌اند. 🎉");
                msgColor = Col.GREEN;
            } else if (showOverdue && !showUpcoming) {
                msg = T.t("هیچ قسط معوقی ندارید. 🎉");
                msgColor = Col.GREEN;
            } else if (showOverdue && showUpcoming) {
                msg = T.t("در حالت‌های انتخاب‌شده قسطی برای نمایش وجود ندارد.");
                msgColor = Col.MUTED;
            } else {
                msg = T.t("در این بازه قسطی برای نمایش وجود ندارد.");
                msgColor = Col.MUTED;
            }
            TextView t = Ui.text(a, msg, 13, msgColor, true);
            t.setGravity(Gravity.CENTER);
            c.addView(t);
            page.addView(c);
        } else {
            for (final Inst inst : items) {
                page.addView(instRow(inst, today));
            }
        }
        // جایگاه تبلیغ بنر AdMob در پایین صفحه اصلی (تا بارگذاری موفق مخفی می‌ماند)
        FrameLayout adBox = new FrameLayout(a);
        adBox.setVisibility(View.GONE);
        LinearLayout.LayoutParams adLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        adLp.topMargin = Ui.dp(a, 4);
        page.addView(adBox, adLp);
        Ads.attachBanner(a, adBox);
        return Ui.scroll(a, page);
    }

    private View statCard(String label, String value, int color, int marginStart) {
        LinearLayout c = Ui.col(a);
        c.setBackground(Ui.round(a, Col.CARD, 16));
        c.setElevation(Ui.dp(a, 1));
        c.setGravity(Gravity.CENTER);
        Ui.pad(c, 6, 12, 6, 12);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(a, marginStart));
        c.setLayoutParams(lp);
        TextView v = Ui.text(a, value, 14, color, true);
        v.setGravity(Gravity.CENTER);
        c.addView(v);
        TextView l = Ui.text(a, label, 10.5f, Col.MUTED, false);
        l.setGravity(Gravity.CENTER);
        Ui.pad(l, 0, 5, 0, 0);
        c.addView(l);
        return c;
    }

    private View instRow(final Inst inst, long today) {
        // ردیف افقی درون کارت (Ui.card عمودی است و برای چیدمان افقی آیکون/متن/مبلغ مناسب نیست)
        LinearLayout card = Ui.row(a);
        card.setBackground(Ui.round(a, inst.paid ? 0xFFF0FBF5 : Col.CARD, 16));
        card.setElevation(Ui.dp(a, 1));
        Ui.pad(card, 12, 11, 12, 11);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(a, 9);
        card.setLayoutParams(lp);

        // آیکون تاریخ
        LinearLayout icBox = Ui.col(a);
        int rowColor = inst.paid ? Col.GREEN : inst.color;
        icBox.setBackground(Ui.round(a, Ui.alpha(rowColor, 0.12f), 12));
        icBox.setGravity(Gravity.CENTER);
        icBox.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42)));
        icBox.addView(Ui.icon(a, R.drawable.ic_calendar, rowColor, 21));
        card.addView(icBox);

        LinearLayout mid = Ui.col(a);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.setMarginStart(Ui.dp(a, 11));
        mid.setLayoutParams(mlp);
        mid.addView(Ui.text(a, inst.title, 13.5f, inst.paid ? Col.MUTED : Col.TEXT, true));
        TextView sub = Ui.text(a, inst.categoryName + " • " + Jalali.formatShort(inst.dueAt) + (inst.paid ? " • " + T.t("پرداخت‌شده") : ""), 11, Col.MUTED, false);
        Ui.pad(sub, 0, 4, 0, 0);
        mid.addView(sub);
        card.addView(mid);

        LinearLayout end = Ui.col(a);
        end.setGravity(Gravity.END);
        end.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView amt = Ui.text(a, Fmt.money(inst.amount), 12.5f, inst.paid ? Col.MUTED : Col.TEXT, true);
        end.addView(amt, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView chip;
        if (inst.paid) {
            chip = Ui.pill(a, T.t("پرداخت‌شده"), Col.GREEN);
        } else {
            int days = Jalali.daysUntil(inst.dueAt);
            int chipColor = days < 0 ? Col.RED : days == 0 ? Col.ORANGE : days <= 3 ? Col.ORANGE : Col.PRIMARY;
            chip = Ui.pill(a, Jalali.relative(days), chipColor);
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(a, 5);
        end.addView(chip, clp);
        card.addView(end);

        Ui.click(card, new Runnable() {
            @Override
            public void run() {
                a.openDebt(inst.debtId);
            }
        });
        return card;
    }
}
