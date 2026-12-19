package com.debtmanager.app;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;

/**
 * دیالوگ مشترک افزودن/ویرایش سرفصل: نام، رنگ و انتخاب اجباری نوع بدهی توسط کاربر
 * همراه با توضیح نوع انتخاب‌شده. هم از تنظیمات و هم از انتخاب‌گر سرفصل فرم ثبت بدهی استفاده می‌شود.
 */
public final class CategoryEditor {

    public interface OnSaved {
        void onSaved(Category category);
    }

    private static final int[] PALETTE = {
            Col.PRIMARY, Col.TEAL, Col.ORANGE, Col.VIOLET, Col.RED, Col.GREEN, Col.PURPLE, Col.GRAY
    };

    private CategoryEditor() {
    }

    private static LinearLayout.LayoutParams weightLp(Activity a, float weight, int marginStartDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        if (marginStartDp > 0) lp.setMarginStart(Ui.dp(a, marginStartDp));
        return lp;
    }

    public static void show(final Activity a, final Db db, final Category cat, final OnSaved onSaved) {
        final int[] selColor = {cat != null ? cat.color : Col.PRIMARY};
        // برای سرفصل جدید هیچ نوعی از پیش انتخاب نمی‌شود تا کاربر خودش نوع را تعیین کند
        final int[] selType = {cat != null ? cat.debtType : -1};

        LinearLayout box = Ui.col(a);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(box, 0, 2, 0, 2);

        final EditText name = Ui.input(a, "نام سرفصل (مثلاً: قسط خودرو)");
        name.setTextDirection(View.TEXT_DIRECTION_RTL);
        if (cat != null) name.setText(cat.name);
        box.addView(name);

        // ---------- نوع بدهی این سرفصل (انتخاب کاربر) ----------
        LinearLayout tlRow = Ui.row(a);
        tlRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(tlRow, 0, 14, 0, 0);
        TextView tl = Ui.text(a, "نوع بدهی این سرفصل *", 12, Col.MUTED, false);
        tl.setGravity(Gravity.RIGHT);
        tl.setTextDirection(View.TEXT_DIRECTION_RTL);
        tl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tlRow.addView(tl);
        tlRow.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 26, "راهنمای نوع بدهی سرفصل", Help.SETTINGS_CATEGORIES));
        box.addView(tlRow);

        TextView th = Ui.text(a, "نوعی را که برای بدهی‌های این سرفصل پیش‌فرض است انتخاب کنید؛ توضیح آن در فرم ثبت بدهی نمایش داده می‌شود.", 10.5f, Col.MUTED, false);
        th.setGravity(Gravity.RIGHT);
        th.setTextDirection(View.TEXT_DIRECTION_RTL);
        Ui.pad(th, 0, 4, 0, 8);
        box.addView(th);

        final TextView typeDesc = Ui.text(a, "", 11.5f, Col.TEXT, false);
        typeDesc.setGravity(Gravity.RIGHT);
        typeDesc.setTextDirection(View.TEXT_DIRECTION_RTL);
        typeDesc.setBackground(Ui.roundStroke(a, Ui.alpha(Col.PRIMARY, 0.06f), Ui.alpha(Col.PRIMARY, 0.20f), 1.2f, 12));
        Ui.pad(typeDesc, 12, 10, 12, 10);

        final TextView typeErr = Ui.text(a, "نوع بدهی را انتخاب کنید", 11, Col.RED, true);
        typeErr.setGravity(Gravity.RIGHT);
        typeErr.setTextDirection(View.TEXT_DIRECTION_RTL);
        Ui.pad(typeErr, 2, 6, 2, 0);
        typeErr.setVisibility(View.GONE);

        final LinearLayout typeGrid = Ui.col(a);
        final Runnable[] buildTypes = new Runnable[1];
        buildTypes[0] = new Runnable() {
            @Override
            public void run() {
                typeGrid.removeAllViews();
                for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
                    LinearLayout row = Ui.row(a);
                    row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                    if (rowIdx > 0) {
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        rlp.topMargin = Ui.dp(a, 8);
                        row.setLayoutParams(rlp);
                    }
                    for (int colIdx = 0; colIdx < 2; colIdx++) {
                        final int idx = rowIdx * 2 + colIdx;
                        boolean sel = selType[0] == idx;
                        TextView btn = Ui.text(a, Debt.TYPE_NAMES[idx], 12.5f, sel ? Color.WHITE : Col.TEXT, true);
                        btn.setGravity(Gravity.CENTER);
                        btn.setTextDirection(View.TEXT_DIRECTION_RTL);
                        btn.setBackground(sel ? Ui.round(a, Col.PRIMARY, 12) : Ui.round(a, Col.SOFT, 12));
                        Ui.pad(btn, 8, 11, 8, 11);
                        Ui.click(btn, new Runnable() {
                            @Override
                            public void run() {
                                selType[0] = idx;
                                typeErr.setVisibility(View.GONE);
                                buildTypes[0].run();
                            }
                        });
                        row.addView(btn, weightLp(a, 1f, colIdx == 0 ? 0 : 8));
                    }
                    typeGrid.addView(row);
                }
                if (selType[0] >= 0 && selType[0] < 4) {
                    typeDesc.setText(Debt.TYPE_DESCRIPTIONS[selType[0]]);
                    typeDesc.setTextColor(Col.TEXT);
                } else {
                    typeDesc.setText("یکی از چهار نوع بدهی بالا را انتخاب کنید تا توضیح و نحوه کار آن نمایش داده شود.");
                    typeDesc.setTextColor(Col.MUTED);
                }
            }
        };
        buildTypes[0].run();
        box.addView(typeGrid);

        LinearLayout.LayoutParams tdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tdlp.topMargin = Ui.dp(a, 8);
        box.addView(typeDesc, tdlp);
        box.addView(typeErr);

        // ---------- رنگ سرفصل ----------
        TextView cl = Ui.text(a, "رنگ سرفصل:", 12, Col.MUTED, false);
        cl.setGravity(Gravity.RIGHT);
        cl.setTextDirection(View.TEXT_DIRECTION_RTL);
        Ui.pad(cl, 0, 14, 0, 0);
        box.addView(cl);
        final LinearLayout colorRow = Ui.row(a);
        colorRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(colorRow, 0, 10, 0, 0);
        final Runnable[] buildColors = new Runnable[1];
        buildColors[0] = new Runnable() {
            @Override
            public void run() {
                colorRow.removeAllViews();
                for (final int c : PALETTE) {
                    FrameLayout f = new FrameLayout(a);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 34));
                    lp.setMarginEnd(Ui.dp(a, 4));
                    f.setLayoutParams(lp);
                    f.setBackground(Ui.roundStroke(a, Color.TRANSPARENT, selColor[0] == c ? c : Color.TRANSPARENT, 2.2f, 17));
                    View dot = new View(a);
                    dot.setBackground(Ui.round(a, c, 12));
                    f.addView(dot, new FrameLayout.LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24), Gravity.CENTER));
                    Ui.click(f, new Runnable() {
                        @Override
                        public void run() {
                            selColor[0] = c;
                            buildColors[0].run();
                        }
                    });
                    colorRow.addView(f);
                }
            }
        };
        buildColors[0].run();
        box.addView(colorRow);

        ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Dialogs.form(a, R.drawable.ic_label, Col.PRIMARY,
                cat == null ? "افزودن سرفصل" : "ویرایش سرفصل",
                "نام، نوع بدهی و رنگ این سرفصل را تعیین کنید",
                sv, 0.60f, "ذخیره", Col.PRIMARY, new Dialogs.OnOk() {
                    @Override
                    public boolean run() {
                        String n = name.getText().toString().trim();
                        if (n.length() == 0) {
                            name.setError("نام سرفصل را وارد کنید");
                            name.requestFocus();
                            return false;
                        }
                        if (selType[0] < 0 || selType[0] > 3) {
                            typeErr.setVisibility(View.VISIBLE);
                            return false;
                        }
                        long id;
                        if (cat == null) {
                            id = db.addCategory(n, selColor[0], selType[0]);
                        } else {
                            id = cat.id;
                            db.updateCategory(cat.id, n, selColor[0], selType[0]);
                        }
                        Ui.toast(a, "سرفصل ذخیره شد");
                        Category saved = db.category(id);
                        if (onSaved != null && saved != null) onSaved.onSaved(saved);
                        return true;
                    }
                }, "انصراف");
    }
}
