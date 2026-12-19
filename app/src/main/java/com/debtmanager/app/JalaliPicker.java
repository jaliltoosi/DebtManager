package com.debtmanager.app;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

/** انتخابگر تاریخ (شمسی یا میلادی بر اساس تنظیمات) با نمایش زنده تاریخ انتخاب‌شده */
public final class JalaliPicker {

    public interface Callback {
        void onPick(long millis);
    }

    private JalaliPicker() {
    }

    private static String digits(int v) {
        return Jalali.faNum(String.valueOf(v));
    }

    /** فونت درشت و خوانای ستون‌های سال / ماه / روز (مقادیر عددی کمی درشت‌تر از نام ماه‌ها) */
    private static final float VALUE_TEXT_SP = 27f;
    private static final float MONTH_TEXT_SP = 21f;
    private static final float LABEL_TEXT_SP = 15.5f;

    private static void stylePicker(Context ctx, NumberPicker p, float sp) {
        p.setWrapSelectorWheel(true);
        float dmScale = ctx.getResources().getDisplayMetrics().scaledDensity;
        float px = sp * dmScale;
        // نکته: NumberPicker.setTextSize(float) بر حسب پیکسل است، نه sp؛
        // بنابراین مقدار sp باید با scaledDensity به پیکسل تبدیل شود (پیش‌تر ۲۴ پیکسل ≈ ۸sp بود و ریز دیده می‌شد)
        if (Build.VERSION.SDK_INT >= 29) {
            p.setTextColor(Col.TEXT);
            p.setTextSize(px);
        }
        // بعضی نسخه‌ها/رابط‌ها فونت داخلی انتخابگر را تغییر نمی‌دهند؛ متن‌های داخلی را مستقیم بزرگ می‌کنیم
        for (int i = 0; i < p.getChildCount(); i++) {
            View child = p.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTextColor(Col.TEXT);
                ((TextView) child).setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sp);
            }
        }
        // بزرگ‌کردن قلم چرخ انتخابگر (در صورت دسترسی؛ در نبود دسترسی نادیده گرفته می‌شود)
        try {
            java.lang.reflect.Field f = NumberPicker.class.getDeclaredField("mSelectorWheelPaint");
            f.setAccessible(true);
            android.graphics.Paint paint = (android.graphics.Paint) f.get(p);
            if (paint != null) {
                paint.setTextSize(px);
                p.invalidate();
            }
        } catch (Throwable ignored) {
        }
        // ارتفاع کافی برای نمایش سه ردیف با قلم درشت
        int rowH = Math.round(px * 1.55f);
        if (p.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            p.getLayoutParams().height = rowH * 3;
        } else {
            p.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, rowH * 3));
        }
    }

    /** ستون یک انتخابگر با برچسب بالای آن (سال / ماه / روز) */
    private static LinearLayout column(Context ctx, String label, NumberPicker picker, float weight) {
        LinearLayout col = Ui.col(ctx);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight));
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView l = Ui.text(ctx, label, LABEL_TEXT_SP, Col.MUTED, true);
        l.setGravity(Gravity.CENTER);
        Ui.pad(l, 0, 0, 0, 4);
        col.addView(l);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (picker.getLayoutParams() != null && picker.getLayoutParams().height > 0) plp.height = picker.getLayoutParams().height;
        picker.setLayoutParams(plp);
        col.addView(picker);
        return col;
    }

    public static void pick(final Context ctx, String title, long initial, final Callback cb) {
        final int[] j = Jalali.of(initial);
        final Activity act = (Activity) ctx;
        final boolean jalali = T.isJalali();

        LinearLayout box = Ui.col(ctx);
        box.setLayoutDirection(T.dir());
        Ui.pad(box, 0, 2, 0, 0);

        // نمایش زنده تاریخ انتخاب‌شده
        final TextView preview = Ui.text(ctx, "", 17.5f, Col.PRIMARY, true);
        preview.setGravity(Gravity.CENTER);
        preview.setTextDirection(T.textDir());
        preview.setBackground(Ui.roundStroke(ctx, Ui.alpha(Col.PRIMARY, 0.07f), Ui.alpha(Col.PRIMARY, 0.20f), 1.2f, 14));
        Ui.pad(preview, 10, 12, 10, 12);
        box.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout row = Ui.row(ctx);
        row.setLayoutDirection(T.dir());
        row.setGravity(Gravity.CENTER);
        row.setBackground(Ui.round(ctx, Col.SOFT, 16));
        Ui.pad(row, 6, 8, 6, 8);

        final NumberPicker py = new NumberPicker(ctx);
        final NumberPicker pm = new NumberPicker(ctx);
        final NumberPicker pd = new NumberPicker(ctx);
        stylePicker(ctx, py, VALUE_TEXT_SP);
        stylePicker(ctx, pm, MONTH_TEXT_SP);
        stylePicker(ctx, pd, VALUE_TEXT_SP);

        int minYear = jalali ? 1400 : Math.max(1900, j[0] - 15);
        int maxYear = jalali ? 1460 : j[0] + 15;
        if (j[0] < minYear || j[0] > maxYear) {
            minYear = Math.min(minYear, j[0]);
            maxYear = Math.max(maxYear, j[0]);
        }
        py.setMinValue(minYear);
        py.setMaxValue(maxYear);
        py.setValue(j[0]);
        py.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return digits(value);
            }
        });

        pm.setMinValue(1);
        pm.setMaxValue(12);
        pm.setDisplayedValues(T.monthNames());
        pm.setValue(j[1]);
        pm.setWrapSelectorWheel(false);

        pd.setMinValue(1);
        pd.setMaxValue(Jalali.monthDays(j[0], j[1]));
        pd.setValue(j[2]);
        pd.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return digits(value);
            }
        });
        pd.setWrapSelectorWheel(false);

        final Runnable updatePreview = new Runnable() {
            @Override
            public void run() {
                preview.setText(Jalali.withWeekday(Jalali.millis(py.getValue(), pm.getValue(), pd.getValue(), 12, 0)));
            }
        };
        final Runnable syncDays = new Runnable() {
            @Override
            public void run() {
                int max = Jalali.monthDays(py.getValue(), pm.getValue());
                int cur = Math.min(pd.getValue(), max);
                pd.setMaxValue(max);
                pd.setValue(cur);
                updatePreview.run();
            }
        };
        NumberPicker.OnValueChangeListener listener = new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker picker, int oldVal, int newVal) {
                syncDays.run();
            }
        };
        py.setOnValueChangedListener(listener);
        pm.setOnValueChangedListener(listener);
        pd.setOnValueChangedListener(listener);

        row.addView(column(ctx, T.t("سال"), py, 1.10f));
        row.addView(column(ctx, T.t("ماه"), pm, 1.55f));
        row.addView(column(ctx, T.t("روز"), pd, 0.95f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(ctx, 10);
        box.addView(row, rlp);

        updatePreview.run();

        Dialogs.form(act, R.drawable.ic_calendar, Col.PRIMARY, title, T.t("سال، ماه و روز را انتخاب کنید"),
                box, 0.50f, T.t("تأیید"), Col.PRIMARY, new Dialogs.OnOk() {
                    @Override
                    public boolean run() {
                        cb.onPick(Jalali.millis(py.getValue(), pm.getValue(), pd.getValue(), 12, 0));
                        return true;
                    }
                }, T.t("انصراف"));
    }
}
