package com.debtmanager.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;
import com.debtmanager.app.Models.Sum;

import java.util.ArrayList;
import java.util.List;

/** صفحه اصلی */
public class HomeScreen {

    private final MainActivity a;

    public HomeScreen(MainActivity a) {
        this.a = a;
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

        List<Inst> items = new ArrayList<>();
        List<Inst> over = db.overdueInsts(today);
        for (int i = 0; i < Math.min(3, over.size()); i++) items.add(over.get(i));
        items.addAll(db.upcoming(today, 6));

        if (items.isEmpty() && activeDebts == 0) {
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
            TextView t = Ui.text(a, T.t("هیچ قسط باقی‌مانده‌ای ندارید؛ همه بدهی‌ها تسویه شده‌اند. 🎉"), 13, Col.GREEN, true);
            t.setGravity(Gravity.CENTER);
            c.addView(t);
            page.addView(c);
        } else {
            for (final Inst inst : items) {
                page.addView(instRow(inst, today));
            }
        }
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
        LinearLayout card = Ui.card(a);
        Ui.pad(card, 12, 11, 12, 11);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(a, 9);
        card.setLayoutParams(lp);

        // آیکون تاریخ
        LinearLayout icBox = Ui.col(a);
        icBox.setBackground(Ui.round(a, Ui.alpha(inst.color, 0.12f), 12));
        icBox.setGravity(Gravity.CENTER);
        icBox.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42)));
        icBox.addView(Ui.icon(a, R.drawable.ic_calendar, inst.color, 21));
        card.addView(icBox);

        LinearLayout mid = Ui.col(a);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.setMarginStart(Ui.dp(a, 11));
        mid.setLayoutParams(mlp);
        mid.addView(Ui.text(a, inst.title, 13.5f, Col.TEXT, true));
        TextView sub = Ui.text(a, inst.categoryName + " • " + Jalali.formatShort(inst.dueAt), 11, Col.MUTED, false);
        Ui.pad(sub, 0, 4, 0, 0);
        mid.addView(sub);
        card.addView(mid);

        LinearLayout end = Ui.col(a);
        end.setGravity(Gravity.END);
        TextView amt = Ui.text(a, Fmt.money(inst.amount), 12.5f, Col.TEXT, true);
        end.addView(amt);
        int days = Jalali.daysUntil(inst.dueAt);
        int chipColor = days < 0 ? Col.RED : days == 0 ? Col.ORANGE : days <= 3 ? Col.ORANGE : Col.PRIMARY;
        TextView chip = Ui.pill(a, Jalali.relative(days), chipColor);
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
