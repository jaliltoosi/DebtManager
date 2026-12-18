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

        final EditText search = Ui.input(a, "جستجو در عنوان یا توضیحات...");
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

        countTv = Ui.text(a, "", 11, Col.MUTED, false);
        Ui.pad(countTv, 2, 10, 0, 0);
        top.addView(countTv);

        // خروجی گرفتن و اشتراک‌گذاری بدهی‌ها
        LinearLayout exportRow = Ui.row(a);
        LinearLayout.LayoutParams erlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        erlp.topMargin = Ui.dp(a, 10);
        exportRow.setLayoutParams(erlp);
        TextView shareAll = Ui.outlineButton(a, "اشتراک‌گذاری بدهی‌ها", Col.PRIMARY);
        shareAll.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
        shareAll.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView csvBtn = Ui.outlineButton(a, "خروجی CSV", Col.TEAL);
        csvBtn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams csvlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.62f);
        csvlp.setMarginStart(Ui.dp(a, 8));
        csvBtn.setLayoutParams(csvlp);
        Ui.click(shareAll, new Runnable() {
            @Override
            public void run() {
                List<Debt> current = a.db.debts(query, categoryId);
                if (current.isEmpty()) {
                    Ui.toast(a, "بدهی‌ای برای اشتراک‌گذاری وجود ندارد");
                    return;
                }
                Export.shareText(a, "اشتراک‌گذاری بدهی‌ها", Export.allText(a, current));
            }
        });
        Ui.click(csvBtn, new Runnable() {
            @Override
            public void run() {
                Export.exportCsv(a, a.db);
            }
        });
        exportRow.addView(shareAll);
        exportRow.addView(csvBtn);
        top.addView(exportRow);

        // خروجی و بارگذاری کامل بدهی‌ها و سرفصل‌ها (JSON)
        LinearLayout backupRow = Ui.row(a);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = Ui.dp(a, 8);
        backupRow.setLayoutParams(brlp);
        TextView jsonOut = Ui.outlineButton(a, "خروجی کامل (JSON)", Col.PRIMARY);
        jsonOut.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
        jsonOut.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView jsonIn = Ui.outlineButton(a, "بارگذاری از فایل (JSON)", Col.ORANGE);
        jsonIn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f);
        LinearLayout.LayoutParams jilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        jilp.setMarginStart(Ui.dp(a, 8));
        jsonIn.setLayoutParams(jilp);
        Ui.click(jsonOut, new Runnable() {
            @Override
            public void run() {
                Export.exportBackup(a, a.db);
            }
        });
        Ui.click(jsonIn, new Runnable() {
            @Override
            public void run() {
                a.startImportBackup();
            }
        });
        backupRow.addView(jsonOut);
        backupRow.addView(jsonIn);
        top.addView(backupRow);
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
        addChip("همه", 0, Col.PRIMARY);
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
        countTv.setText(list.size() == totalCount ? Jalali.faNum(list.size()) + " بدهی" : Jalali.faNum(list.size()) + " بدهی از " + Jalali.faNum(totalCount));
        if (list.isEmpty()) {
            LinearLayout c = Ui.card(a);
            c.setGravity(Gravity.CENTER);
            Ui.pad(c, 16, 30, 16, 30);
            c.addView(Ui.icon(a, R.drawable.ic_list, Col.MUTED, 38));
            TextView t = Ui.text(a, totalCount == 0 ? "هنوز بدهی‌ای ثبت نشده است" : "بدهی‌ای با این مشخصات یافت نشد", 14, Col.TEXT, true);
            t.setGravity(Gravity.CENTER);
            Ui.pad(t, 0, 12, 0, 0);
            c.addView(t);
            if (totalCount == 0) {
                TextView b = Ui.button(a, "ثبت بدهی جدید", Col.PRIMARY, Color.WHITE);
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
        if (d.settled()) top.addView(Ui.pill(a, "تسویه‌شده", Col.GREEN));
        else if (d.nextDue > 0 && d.nextDue < today) top.addView(Ui.pill(a, "معوق", Col.RED));
        else top.addView(Ui.pill(a, "فعال", d.color));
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
            due.setText("سررسید بعدی: " + Jalali.formatShort(d.nextDue) + " • " + Jalali.relative(days));
        } else {
            due.setText("همه اقساط پرداخت شده");
        }
        meta.addView(due);
        card.addView(meta);

        LinearLayout amounts = Ui.row(a);
        Ui.pad(amounts, 0, 14, 0, 0);
        LinearLayout c1 = Ui.col(a);
        c1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c1.addView(Ui.label(a, "مبلغ کل"));
        TextView t1 = Ui.text(a, Fmt.money(d.total), 13.5f, Col.TEXT, true);
        Ui.pad(t1, 0, 3, 0, 0);
        c1.addView(t1);
        amounts.addView(c1);
        LinearLayout c2 = Ui.col(a);
        c2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c2.addView(Ui.label(a, "باقی‌مانده"));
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
        TextView f1 = Ui.text(a, "پرداخت‌شده " + Jalali.faNum(d.paidCount) + " از " + Jalali.faNum(d.count) + " قسط (" + Jalali.faNum(d.progress()) + "٪)", 11, Col.MUTED, false);
        f1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(f1);
        TextView f2 = Ui.text(a, "جزئیات", 11, Col.PRIMARY, true);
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
