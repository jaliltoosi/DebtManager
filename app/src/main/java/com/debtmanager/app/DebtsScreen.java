package com.debtmanager.app;

import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;

import java.util.ArrayList;
import java.util.List;

/** فهرست بدهی‌ها با جستجو و فیلتر سرفصل */
public class DebtsScreen {

    private final MainActivity a;
    private long categoryId = 0;
    private String query = "";
    private LinearLayout chipsRow;
    private LinearLayout listCol;
    private TextView countTv;
    private List<Category> cats;

    public DebtsScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        cats = a.db.categories();
        LinearLayout root = Ui.col(a);

        LinearLayout top = Ui.col(a);
        Ui.pad(top, 16, 12, 16, 6);

        final EditText search = Ui.input(a, T.t("جستجو در عنوان یا توضیحات..."));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                rebuildList();
            }
        });
        top.addView(search);

        HorizontalScrollView hsv = new HorizontalScrollView(a);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(a, 10);
        hsv.setLayoutParams(hlp);
        chipsRow = Ui.row(a);
        hsv.addView(chipsRow, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        top.addView(hsv);

        LinearLayout countRow = Ui.row(a);
        Ui.pad(countRow, 2, 10, 0, 0);
        countTv = Ui.text(a, "", 11, Col.MUTED, false);
        countTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        countRow.addView(countTv);
        countRow.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, T.t("راهنمای بدهی‌ها"), Help.DEBTS_HELP));
        top.addView(countRow);
        root.addView(top);

        ScrollView scroll = new ScrollView(a);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scroll.setLayoutParams(slp);
        listCol = Ui.col(a);
        Ui.pad(listCol, 16, 4, 16, 28);
        scroll.addView(listCol, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);

        buildChips();
        rebuildList();
        return root;
    }

    private void buildChips() {
        chipsRow.removeAllViews();
        addChip(T.t("همه"), 0, Col.PRIMARY);
        for (Category c : cats) addChip(c.name, c.id, c.color);
    }

    private void addChip(String name, final long id, final int color) {
        boolean sel = id == categoryId;
        TextView t = Ui.text(a, name, 12, sel ? Color.WHITE : Col.TEXT, sel);
        t.setBackground(sel ? Ui.round(a, color, 18) : Ui.roundStroke(a, Col.CARD, Col.LINE, 1f, 18));
        Ui.pad(t, 14, 8, 14, 8);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(a, 8));
        t.setLayoutParams(lp);
        Ui.click(t, new Runnable() {
            @Override
            public void run() {
                categoryId = id;
                buildChips();
                rebuildList();
            }
        });
        chipsRow.addView(t);
    }

    private void rebuildList() {
        if (listCol == null) return;
        listCol.removeAllViews();
        List<Debt> list = a.db.debts(query, categoryId);
        int totalCount = a.db.debts("", 0).size();
        countTv.setText(list.size() == totalCount ? Jalali.faNum(list.size()) + T.t(" بدهی") : Jalali.faNum(list.size()) + T.t(" بدهی از ") + Jalali.faNum(totalCount));
        if (list.isEmpty()) {
            LinearLayout c = Ui.card(a);
            c.setGravity(Gravity.CENTER);
            Ui.pad(c, 16, 30, 16, 30);
            c.addView(Ui.icon(a, R.drawable.ic_list, Col.MUTED, 38));
            TextView t = Ui.text(a, totalCount == 0 ? T.t("هنوز بدهی‌ای ثبت نشده است") : T.t("بدهی‌ای با این مشخصات یافت نشد"), 14, Col.TEXT, true);
            t.setGravity(Gravity.CENTER);
            Ui.pad(t, 0, 12, 0, 0);
            c.addView(t);
            if (totalCount == 0) {
                TextView b = Ui.button(a, T.t("ثبت بدهی جدید"), Col.PRIMARY, Color.WHITE);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = Ui.dp(a, 14);
                Ui.click(b, new Runnable() {
                    @Override
                    public void run() {
                        a.addDebt();
                    }
                });
                c.addView(b, blp);
            }
            listCol.addView(c);
            return;
        }
        for (final Debt d : list) listCol.addView(debtCard(d));
    }

    private View debtCard(final Debt d) {
        LinearLayout card = Ui.card(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(a, 10);
        card.setLayoutParams(lp);
        long today = Jalali.startOfDay(System.currentTimeMillis());

        LinearLayout top = Ui.row(a);
        TextView title = Ui.text(a, d.title, 15, Col.TEXT, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);
        if (d.settled()) top.addView(Ui.pill(a, T.t("تسویه‌شده"), Col.GREEN));
        else if (d.nextDue > 0 && d.nextDue < today) top.addView(Ui.pill(a, T.t("معوق"), Col.RED));
        else top.addView(Ui.pill(a, T.t("فعال"), d.color));
        card.addView(top);

        LinearLayout meta = Ui.row(a);
        Ui.pad(meta, 0, 10, 0, 0);
        meta.addView(Ui.pill(a, d.categoryName, d.color));
        TextView due = Ui.text(a, "", 11, Col.MUTED, false);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.setMarginStart(Ui.dp(a, 10));
        due.setLayoutParams(dlp);
        due.setGravity(Gravity.END);
        if (d.nextDue > 0) {
            int days = Jalali.daysUntil(d.nextDue);
            due.setText(T.t("سررسید بعدی: ") + Jalali.formatShort(d.nextDue) + " • " + Jalali.relative(days));
        } else {
            due.setText(T.t("همه اقساط پرداخت شده"));
        }
        meta.addView(due);
        card.addView(meta);

        // مبلغ قسط سررسید بعدی
        if (d.nextDue > 0 && d.nextDueAmount > 0) {
            LinearLayout nextBox = Ui.row(a);
            nextBox.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.07f), 10));
            Ui.pad(nextBox, 10, 7, 10, 7);
            nextBox.setGravity(Gravity.CENTER_VERTICAL);
            TextView nl = Ui.text(a, T.t("مبلغ سررسید بعدی"), 11.5f, Col.MUTED, false);
            nl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            nextBox.addView(nl);
            TextView na = Ui.text(a, Fmt.money(d.nextDueAmount), 12.5f, Col.PRIMARY, true);
            nextBox.addView(na);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = Ui.dp(a, 10);
            card.addView(nextBox, nlp);
        }

        LinearLayout amounts = Ui.row(a);
        Ui.pad(amounts, 0, 14, 0, 0);
        LinearLayout c1 = Ui.col(a);
        c1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c1.addView(Ui.label(a, T.t("مبلغ کل")));
        TextView t1 = Ui.text(a, Fmt.money(d.total), 13.5f, Col.TEXT, true);
        Ui.pad(t1, 0, 3, 0, 0);
        c1.addView(t1);
        amounts.addView(c1);
        LinearLayout c2 = Ui.col(a);
        c2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c2.addView(Ui.label(a, T.t("باقی‌مانده")));
        TextView t2 = Ui.text(a, Fmt.money(d.remaining()), 13.5f, d.settled() ? Col.GREEN : Col.RED, true);
        Ui.pad(t2, 0, 3, 0, 0);
        c2.addView(t2);
        amounts.addView(c2);
        card.addView(amounts);

        View pr = Ui.progress(a, d.progress(), d.settled() ? Col.GREEN : d.color);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 7));
        plp.topMargin = Ui.dp(a, 12);
        card.addView(pr, plp);

        LinearLayout foot = Ui.row(a);
        Ui.pad(foot, 0, 9, 0, 0);
        TextView f1 = Ui.text(a, T.t("پرداخت‌شده ") + Jalali.faNum(d.paidCount) + T.t(" از ") + Jalali.faNum(d.count) + T.t(" قسط (") + Jalali.faNum(d.progress()) + T.t("٪)"), 11, Col.MUTED, false);
        f1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(f1);
        TextView f2 = Ui.text(a, T.t("جزئیات"), 11, Col.PRIMARY, true);
        foot.addView(f2);
        card.addView(foot);

        Ui.click(card, new Runnable() {
            @Override
            public void run() {
                a.openDebt(d.id);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                a.confirmDelete(d.id, d.title);
                return true;
            }
        });
        return card;
    }
}
