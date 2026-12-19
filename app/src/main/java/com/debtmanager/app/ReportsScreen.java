package com.debtmanager.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.debtmanager.app.Models.CatSum;
import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Inst;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** گزارش‌های ماهانه و تجمعی */
public class ReportsScreen {

    private static final long DAY = 86400000L;

    private final MainActivity a;
    private int mode = 0; // 0 = ماهانه ، 1 = جمع تا تاریخ
    private int jy, jm;
    private long endDate;
    private int catIndex = 0;
    private List<Category> cats;
    private LinearLayout body;
    private TextView segMonth, segCum;
    private TextView tvCat;
    private View catDot;
    private AlertDialog pickDialog;
    private boolean init = true;

    public ReportsScreen(MainActivity a) {
        this.a = a;
        int[] j = Jalali.of(System.currentTimeMillis());
        jy = j[0];
        jm = j[1];
        endDate = Jalali.startOfDay(System.currentTimeMillis());
    }

    public View build() {
        cats = a.db.categories();
        LinearLayout page = Ui.page(a);

        LinearLayout seg = Ui.row(a);
        seg.setBackground(Ui.round(a, Col.SOFT, 14));
        Ui.pad(seg, 4, 4, 4, 4);
        segMonth = segBtn(T.t("گزارش ماهانه"), 0);
        segCum = segBtn(T.t("جمع تا تاریخ"), 1);
        seg.addView(segMonth);
        seg.addView(segCum);
        page.addView(seg);

        // کادر انتخاب سرفصل گزارش: سفید با حاشیه، نقطه رنگی، فلش رو به پایین و راهنمای لمس
        LinearLayout filter = Ui.col(a);
        Ui.pad(filter, 0, 12, 0, 0);
        LinearLayout flRow = Ui.row(a);
        TextView fl = Ui.text(a, T.t("سرفصل گزارش"), 12, Col.TEXT, true);
        fl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        flRow.addView(fl);
        flRow.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, T.t("راهنمای گزارش‌ها"), Help.TAB_HELP[2]));
        LinearLayout.LayoutParams frlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        frlp.bottomMargin = Ui.dp(a, 4);
        filter.addView(flRow, frlp);
        LinearLayout catBox = Ui.row(a);
        catBox.setBackground(Ui.roundStroke(a, Col.CARD, 0xFFD3DAE8, 1.2f, 14));
        Ui.pad(catBox, 14, 10, 12, 10);
        catDot = new View(a);
        catDot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12)));
        catBox.addView(catDot);
        LinearLayout catCol = Ui.col(a);
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cclp.setMarginStart(Ui.dp(a, 10));
        catCol.setLayoutParams(cclp);
        tvCat = Ui.text(a, "", 15, Col.TEXT, true);
        catCol.addView(tvCat);
        TextView catHint = Ui.text(a, T.t("برای انتخاب سرفصل، این کادر را بزنید"), 10.5f, Col.MUTED, false);
        Ui.pad(catHint, 0, 4, 0, 0);
        catCol.addView(catHint);
        catBox.addView(catCol);
        catBox.addView(Ui.icon(a, R.drawable.ic_expand_more, Col.PRIMARY, 26));
        Ui.click(catBox, new Runnable() {
            @Override
            public void run() {
                pickCategory();
            }
        });
        filter.addView(catBox);
        page.addView(filter);
        syncCat();

        body = Ui.col(a);
        Ui.pad(body, 0, 12, 0, 0);
        page.addView(body);
        init = false;
        updateSeg();
        rebuild();
        return Ui.scroll(a, page);
    }

    private void syncCat() {
        if (cats == null) cats = a.db.categories();
        if (catIndex < 0 || catIndex > cats.size()) catIndex = 0;
        if (catIndex == 0) {
            tvCat.setText(T.t("همه سرفصل‌ها"));
            catDot.setBackground(Ui.round(a, Col.PRIMARY, 6));
        } else {
            Category c = cats.get(catIndex - 1);
            tvCat.setText(c.name);
            catDot.setBackground(Ui.round(a, c.color, 6));
        }
    }

    /** دیالوگ انتخاب سرفصل گزارش با رنگ و علامت انتخاب */
    private void pickCategory() {
        if (cats == null) cats = a.db.categories();
        final int n = cats.size();
        LinearLayout box = Ui.col(a);
        Ui.pad(box, 0, 2, 0, 2);
        for (int i = 0; i <= n; i++) {
            final int idx = i;
            final String name = i == 0 ? T.t("همه سرفصل‌ها") : cats.get(i - 1).name;
            final int color = i == 0 ? Col.PRIMARY : cats.get(i - 1).color;
            boolean selected = idx == catIndex;
            LinearLayout r = Ui.row(a);
            r.setLayoutDirection(T.dir());
            r.setBackground(selected
                    ? Ui.roundStroke(a, Ui.alpha(Col.PRIMARY, 0.08f), Col.PRIMARY, 1.6f, 14)
                    : Ui.round(a, Col.SOFT, 14));
            Ui.pad(r, 13, 11, 13, 11);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = Ui.dp(a, 8);
            View dot = new View(a);
            dot.setBackground(Ui.round(a, color, 6));
            dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12)));
            r.addView(dot);
            TextView nm = Ui.text(a, name, 14, selected ? Col.PRIMARY : Col.TEXT, selected);
            nm.setGravity(Gravity.START);
            nm.setTextDirection(T.textDir());
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.setMarginStart(Ui.dp(a, 10));
            nm.setLayoutParams(nlp);
            r.addView(nm);
            if (selected) r.addView(Ui.icon(a, R.drawable.ic_check, Col.PRIMARY, 20));
            Ui.click(r, new Runnable() {
                @Override
                public void run() {
                    catIndex = idx;
                    syncCat();
                    if (pickDialog != null) pickDialog.dismiss();
                    rebuild();
                }
            });
            box.addView(r, rlp);
        }
        ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pickDialog = Dialogs.sheet(a, R.drawable.ic_chart, Col.PRIMARY, T.t("انتخاب سرفصل گزارش"),
                T.t("گزارش برای سرفصل انتخاب‌شده فیلتر می‌شود"), sv, 0.50f, T.t("انصراف"));
    }

    private TextView segBtn(String text, final int m) {
        TextView t = Ui.text(a, text, 13, Col.MUTED, false);
        t.setGravity(Gravity.CENTER);
        Ui.pad(t, 8, 11, 8, 11);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.click(t, new Runnable() {
            @Override
            public void run() {
                if (mode == m) return;
                mode = m;
                updateSeg();
                rebuild();
            }
        });
        return t;
    }

    private void updateSeg() {
        styleSeg(segMonth, mode == 0);
        styleSeg(segCum, mode == 1);
    }

    private void styleSeg(TextView t, boolean sel) {
        t.setBackground(sel ? Ui.round(a, Col.PRIMARY, 11) : null);
        t.setTextColor(sel ? Color.WHITE : Col.MUTED);
        t.setTypeface(sel ? Ui.BOLD : Ui.REG);
    }

    private void rebuild() {
        body.removeAllViews();
        final long from;
        final long to;
        final long spanFrom;
        if (mode == 0) {
            body.addView(monthNav());
            from = Jalali.monthStart(jy, jm);
            to = Jalali.monthEnd(jy, jm);
            spanFrom = 0;
        } else {
            body.addView(dateCard());
            from = 0;
            to = Jalali.startOfDay(endDate) + DAY;
            spanFrom = 0;
        }

        // محاسبه اقلام با فیلتر سرفصل
        List<Inst> raw = a.db.range(from, to, 0);
        List<Inst> list = new ArrayList<>();
        long total = 0, paid = 0;
        Map<Long, CatSum> byCat = new LinkedHashMap<>();
        for (Inst i : raw) {
            if (catIndex > 0 && i.catId != cats.get(catIndex - 1).id) continue;
            list.add(i);
            total += i.amount;
            if (i.paid) paid += i.amount;
            CatSum cs = byCat.get(i.catId);
            if (cs == null) {
                cs = new CatSum();
                cs.id = i.catId;
                cs.name = i.categoryName;
                cs.color = i.color;
                byCat.put(i.catId, cs);
            }
            cs.total += i.amount;
            if (i.paid) cs.paid += i.amount;
        }
        long remaining = Math.max(0, total - paid);

        // کارت خلاصه
        LinearLayout sum = Ui.col(a);
        sum.setBackground(Ui.gradient(a, Col.PRIMARY, Col.PURPLE, 20));
        sum.setElevation(Ui.dp(a, 3));
        Ui.pad(sum, 16, 16, 16, 16);
        String cap = mode == 0 ? T.t("جمع کل بدهی‌های ") + Jalali.monthTitle(jy, jm) : T.t("جمع کل بدهی تا ") + Jalali.format(endDate);
        LinearLayout sumTop = Ui.row(a);
        TextView capTv = Ui.text(a, cap, 12, 0xCCFFFFFF, false);
        capTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sumTop.addView(capTv);
        sumTop.addView(Help.iconButton(a, Color.WHITE, 0x33FFFFFF, 30, T.t("راهنمای خلاصه گزارش"), Help.REPORTS_SUMMARY));
        sum.addView(sumTop);
        TextView big = Ui.text(a, Fmt.money(total), 21, Color.WHITE, true);
        Ui.pad(big, 0, 7, 0, 0);
        sum.addView(big);

        LinearLayout sr = Ui.row(a);
        Ui.pad(sr, 0, 14, 0, 0);
        sr.addView(sumCol(T.t("پرداخت‌شده"), Fmt.money(paid)));
        sr.addView(sumCol(T.t("باقی‌مانده"), Fmt.money(remaining)));
        sr.addView(sumCol(T.t("تعداد اقلام"), Jalali.faNum(list.size())));
        sum.addView(sr);

        if (mode == 0) {
            long cum = 0, cumPaid = 0;
            List<Inst> all = a.db.range(spanFrom, to, 0);
            for (Inst i : all) {
                if (catIndex > 0 && i.catId != cats.get(catIndex - 1).id) continue;
                cum += i.amount;
                if (i.paid) cumPaid += i.amount;
            }
            TextView cumTv = Ui.text(a, T.t("جمع کل بدهی تا پایان این ماه: ") + Fmt.money(Math.max(0, cum - cumPaid)), 11.5f, 0xE6FFFFFF, true);
            Ui.pad(cumTv, 0, 12, 0, 0);
            sum.addView(cumTv);
        }
        body.addView(sum);

        // تفکیک سرفصل
        body.addView(Ui.space(a, 12));
        LinearLayout catCard = Ui.card(a);
        catCard.addView(Ui.text(a, T.t("به تفکیک سرفصل"), 14, Col.TEXT, true));
        catCard.addView(Ui.space(a, 10));
        if (byCat.isEmpty()) {
            catCard.addView(Ui.text(a, T.t("در این بازه بدهی‌ای ثبت نشده است."), 12.5f, Col.MUTED, false));
        } else {
            int idx = 0;
            for (CatSum cs : byCat.values()) {
                if (idx++ > 0) {
                    catCard.addView(Ui.space(a, 10));
                    catCard.addView(Ui.divider(a));
                    catCard.addView(Ui.space(a, 10));
                }
                LinearLayout r = Ui.row(a);
                View dot = new View(a);
                dot.setBackground(Ui.round(a, cs.color, 5));
                dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 10), Ui.dp(a, 10)));
                r.addView(dot);
                TextView nm = Ui.text(a, cs.name, 13, Col.TEXT, true);
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                nlp.setMarginStart(Ui.dp(a, 8));
                nm.setLayoutParams(nlp);
                r.addView(nm);
                r.addView(Ui.text(a, Fmt.money(cs.total), 13, Col.TEXT, true));
                catCard.addView(r);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 6));
                plp.topMargin = Ui.dp(a, 8);
                int pct = cs.total > 0 ? (int) (cs.paid * 100 / cs.total) : 0;
                catCard.addView(Ui.progress(a, pct, cs.color), plp);
                LinearLayout sub = Ui.row(a);
                Ui.pad(sub, 0, 6, 0, 0);
                TextView l = Ui.text(a, T.t("پرداخت‌شده ") + Fmt.money(cs.paid), 11, Col.MUTED, false);
                l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                sub.addView(l);
                sub.addView(Ui.text(a, T.t("باقی‌مانده ") + Fmt.money(Math.max(0, cs.total - cs.paid)), 11, Col.MUTED, false));
                catCard.addView(sub);
            }
        }
        body.addView(catCard);

        // نمودار ۶ ماه اخیر (فقط حالت ماهانه)
        if (mode == 0) {
            body.addView(Ui.space(a, 12));
            body.addView(chartCard());
        }

        // ریز اقلام
        body.addView(Ui.space(a, 12));
        LinearLayout itemsCard = Ui.card(a);
        itemsCard.addView(Ui.text(a, T.t("ریز اقلام"), 14, Col.TEXT, true));
        itemsCard.addView(Ui.space(a, 6));
        if (list.isEmpty()) {
            itemsCard.addView(Ui.text(a, T.t("موردی برای نمایش وجود ندارد."), 12.5f, Col.MUTED, false));
        } else {
            long today = Jalali.startOfDay(System.currentTimeMillis());
            int limit = Math.min(list.size(), 150);
            for (int i = 0; i < limit; i++) {
                Inst ins = list.get(i);
                if (i > 0) itemsCard.addView(Ui.divider(a));
                LinearLayout r = Ui.row(a);
                Ui.pad(r, 0, 9, 0, 9);
                View dot = new View(a);
                dot.setBackground(Ui.round(a, ins.color, 5));
                dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 10), Ui.dp(a, 10)));
                r.addView(dot);
                LinearLayout mid = Ui.col(a);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mlp.setMarginStart(Ui.dp(a, 9));
                mid.setLayoutParams(mlp);
                mid.addView(Ui.text(a, ins.title + (ins.seq > 1 || ins.title.length() > 0 ? T.t(" • قسط ") + Jalali.faNum(ins.seq) : ""), 12.5f, Col.TEXT, true));
                TextView sub = Ui.text(a, Jalali.format(ins.dueAt), 11, Col.MUTED, false);
                Ui.pad(sub, 0, 3, 0, 0);
                mid.addView(sub);
                r.addView(mid);
                LinearLayout end = Ui.col(a);
                end.setGravity(Gravity.END);
                end.addView(Ui.text(a, Fmt.money(ins.amount), 12, Col.TEXT, true));
                String st;
                int sc;
                if (ins.paid) {
                    st = T.t("پرداخت‌شده");
                    sc = Col.GREEN;
                } else if (ins.dueAt < today) {
                    st = T.t("معوق");
                    sc = Col.RED;
                } else {
                    st = T.t("در انتظار");
                    sc = Col.ORANGE;
                }
                TextView chip = Ui.pill(a, st, sc);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                clp.topMargin = Ui.dp(a, 4);
                end.addView(chip, clp);
                r.addView(end);
                itemsCard.addView(r);
            }
            if (list.size() > limit) {
                TextView more = Ui.text(a, T.t("و ") + Jalali.faNum(list.size() - limit) + T.t(" مورد دیگر"), 11, Col.MUTED, false);
                more.setGravity(Gravity.CENTER);
                Ui.pad(more, 0, 8, 0, 0);
                itemsCard.addView(more);
            }
        }
        body.addView(itemsCard);
    }

    private LinearLayout sumCol(String label, String value) {
        LinearLayout c = Ui.col(a);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c.addView(Ui.text(a, label, 10.5f, 0xCCFFFFFF, false));
        TextView v = Ui.text(a, value, 12.5f, Color.WHITE, true);
        Ui.pad(v, 0, 4, 0, 0);
        c.addView(v);
        return c;
    }

    private View monthNav() {
        LinearLayout card = Ui.row(a);
        card.setBackground(Ui.round(a, Col.CARD, 16));
        card.setElevation(Ui.dp(a, 1));
        Ui.pad(card, 8, 8, 8, 8);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(a, 12);
        card.setLayoutParams(clp);

        FrameLayout prev = navBtn(R.drawable.ic_chevron_right);
        Ui.click(prev, new Runnable() {
            @Override
            public void run() {
                int[] n = Jalali.addMonth(jy, jm, -1);
                jy = n[0];
                jm = n[1];
                rebuild();
            }
        });
        card.addView(prev);

        LinearLayout mid = Ui.col(a);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mid.setGravity(Gravity.CENTER);
        mid.addView(Ui.text(a, Jalali.monthTitle(jy, jm), 16, Col.TEXT, true));
        TextView sub = Ui.text(a, T.t("گزارش ماهانه"), 10.5f, Col.MUTED, false);
        Ui.pad(sub, 0, 3, 0, 0);
        mid.addView(sub);
        card.addView(mid);

        FrameLayout next = navBtn(R.drawable.ic_chevron_left);
        Ui.click(next, new Runnable() {
            @Override
            public void run() {
                int[] n = Jalali.addMonth(jy, jm, 1);
                jy = n[0];
                jm = n[1];
                rebuild();
            }
        });
        card.addView(next);
        return card;
    }

    private FrameLayout navBtn(int res) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(Ui.round(a, Col.SOFT, 12));
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42)));
        ImageView ic = Ui.icon(a, res, Col.PRIMARY, 24);
        f.addView(ic, new FrameLayout.LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24), Gravity.CENTER));
        return f;
    }

    private View dateCard() {
        LinearLayout card = Ui.row(a);
        card.setLayoutDirection(T.dir());
        card.setBackground(Ui.roundStroke(a, Col.CARD, Ui.alpha(Col.PRIMARY, 0.18f), 1.2f, 16));
        card.setElevation(Ui.dp(a, 1));
        Ui.pad(card, 12, 10, 12, 10);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(a, 12);
        card.setLayoutParams(clp);

        FrameLayout calIcon = new FrameLayout(a);
        calIcon.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.10f), 12));
        calIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        calIcon.addView(Ui.icon(a, R.drawable.ic_calendar, Col.PRIMARY, 20),
                new FrameLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20), Gravity.CENTER));
        card.addView(calIcon);

        LinearLayout mid = Ui.col(a);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.setMarginStart(Ui.dp(a, 10));
        mlp.setMarginEnd(Ui.dp(a, 8));
        mid.setLayoutParams(mlp);
        TextView lbl = Ui.text(a, T.t("محاسبه جمع کل بدهی تا پایان تاریخ:"), 11.5f, Col.MUTED, false);
        lbl.setGravity(Gravity.START);
        lbl.setTextDirection(T.textDir());
        mid.addView(lbl);
        TextView d = Ui.text(a, Jalali.withWeekday(endDate), 14.5f, Col.TEXT, true);
        d.setGravity(Gravity.START);
        d.setTextDirection(T.textDir());
        Ui.pad(d, 0, 4, 0, 0);
        mid.addView(d);
        card.addView(mid);
        FrameLayout btn = new FrameLayout(a);
        btn.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.12f), 12));
        btn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        btn.addView(Ui.icon(a, R.drawable.ic_edit, Col.PRIMARY, 18), new FrameLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18), Gravity.CENTER));
        Ui.click(btn, new Runnable() {
            @Override
            public void run() {
                JalaliPicker.pick(a, T.t("انتخاب تاریخ"), endDate, new JalaliPicker.Callback() {
                    @Override
                    public void onPick(long millis) {
                        endDate = Jalali.startOfDay(millis);
                        rebuild();
                    }
                });
            }
        });
        card.addView(btn);
        Ui.click(card, new Runnable() {
            @Override
            public void run() {
                JalaliPicker.pick(a, T.t("انتخاب تاریخ"), endDate, new JalaliPicker.Callback() {
                    @Override
                    public void onPick(long millis) {
                        endDate = Jalali.startOfDay(millis);
                        rebuild();
                    }
                });
            }
        });
        return card;
    }

    private View chartCard() {
        LinearLayout card = Ui.card(a);
        card.addView(Ui.text(a, T.t("روند ۶ ماه اخیر"), 14, Col.TEXT, true));
        LinearLayout legend = Ui.row(a);
        Ui.pad(legend, 0, 8, 0, 4);
        legend.addView(legendDot(Col.PRIMARY));
        legend.addView(legendText(T.t("پرداخت‌شده")));
        legend.addView(legendDot(0x55B7C4FF));
        legend.addView(legendText(T.t("کل بدهی")));
        card.addView(legend);

        String[] labels = new String[6];
        long[] totals = new long[6];
        long[] paids = new long[6];
        for (int k = 0; k < 6; k++) {
            int[] m = Jalali.addMonth(jy, jm, k - 5);
            labels[k] = Jalali.monthName(m[1]);
            long fs = Jalali.monthStart(m[0], m[1]);
            long fe = Jalali.monthEnd(m[0], m[1]);
            List<Inst> rs = a.db.range(fs, fe, 0);
            for (Inst i : rs) {
                if (catIndex > 0 && i.catId != cats.get(catIndex - 1).id) continue;
                totals[k] += i.amount;
                if (i.paid) paids[k] += i.amount;
            }
        }
        BarChartView chart = new BarChartView(a);
        chart.setData(labels, totals, paids);
        card.addView(chart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 200)));
        return card;
    }

    private View legendDot(int color) {
        View v = new View(a);
        v.setBackground(Ui.round(a, color, 5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 10), Ui.dp(a, 10));
        lp.setMarginEnd(Ui.dp(a, 5));
        v.setLayoutParams(lp);
        return v;
    }

    private TextView legendText(String s) {
        TextView t = Ui.text(a, s, 11, Col.MUTED, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(a, 14));
        t.setLayoutParams(lp);
        return t;
    }
}
