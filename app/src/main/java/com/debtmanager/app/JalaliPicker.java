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

/** انتخابگر تاریخ شمسی راست‌چین با نمایش زنده تاریخ انتخاب‌شده */
public final class JalaliPicker {

    public interface Callback {
        void onPick(long millis);
    }

    private JalaliPicker() {
    }

    private static String faDigits(int v) {
        return Jalali.faNum(String.valueOf(v));
    }

    /** فونت درشت و خوانای ستون‌های سال / ماه / روز */
    private static final float PICKER_TEXT_SP = 24f;
    private static final float LABEL_TEXT_SP = 15f;

    private static void stylePicker(Context ctx, NumberPicker p) {
        p.setWrapSelectorWheel(true);
        if (Build.VERSION.SDK_INT >= 29) {
            p.setTextColor(Col.TEXT);
            p.setTextSize(PICKER_TEXT_SP);
        }
        // بعضی نسخه‌ها/رابط‌ها فونت داخلی انتخابگر را تغییر نمی‌دهند؛ متن‌های داخلی را مستقیم بزرگ می‌کنیم
        for (int i = 0; i < p.getChildCount(); i++) {
            View child = p.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTextColor(Col.TEXT);
                ((TextView) child).setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PICKER_TEXT_SP);
            }
        }
        // بزرگ‌کردن قلم چرخ انتخابگر (در صورت دسترسی؛ در نبود دسترسی نادیده گرفته می‌شود)
        try {
            java.lang.reflect.Field f = NumberPicker.class.getDeclaredField("mSelectorWheelPaint");
            f.setAccessible(true);
            android.graphics.Paint paint = (android.graphics.Paint) f.get(p);
            if (paint != null) {
                paint.setTextSize(PICKER_TEXT_SP * ctx.getResources().getDisplayMetrics().scaledDensity);
                p.invalidate();
            }
        } catch (Throwable ignored) {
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
        picker.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(picker);
        return col;
    }

    public static void pick(final Context ctx, String title, long initial, final Callback cb) {
        final int[] j = Jalali.of(initial);
        final Activity act = (Activity) ctx;

        LinearLayout box = Ui.col(ctx);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(box, 0, 2, 0, 0);

        // نمایش زنده تاریخ انتخاب‌شده
        final TextView preview = Ui.text(ctx, "", 17.5f, Col.PRIMARY, true);
        preview.setGravity(Gravity.CENTER);
        preview.setTextDirection(View.TEXT_DIRECTION_RTL);
        preview.setBackground(Ui.roundStroke(ctx, Ui.alpha(Col.PRIMARY, 0.07f), Ui.alpha(Col.PRIMARY, 0.20f), 1.2f, 14));
        Ui.pad(preview, 10, 12, 10, 12);
        box.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ردیف انتخابگرها راست‌به‌چپ: سال (راست) | ماه | روز (چپ)
        LinearLayout row = Ui.row(ctx);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER);
        row.setBackground(Ui.round(ctx, Col.SOFT, 16));
        Ui.pad(row, 6, 8, 6, 8);

        final NumberPicker py = new NumberPicker(ctx);
        final NumberPicker pm = new NumberPicker(ctx);
        final NumberPicker pd = new NumberPicker(ctx);
        stylePicker(ctx, py);
        stylePicker(ctx, pm);
        stylePicker(ctx, pd);

        py.setMinValue(1400);
        py.setMaxValue(1450);
        py.setValue(j[0]);
        py.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return faDigits(value);
            }
        });

        pm.setMinValue(1);
        pm.setMaxValue(12);
        pm.setDisplayedValues(Jalali.MONTHS);
        pm.setValue(j[1]);
        pm.setWrapSelectorWheel(false);

        pd.setMinValue(1);
        pd.setMaxValue(Jalali.monthDays(j[0], j[1]));
        pd.setValue(j[2]);
        pd.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return faDigits(value);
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

        row.addView(column(ctx, "سال", py, 1.10f));
        row.addView(column(ctx, "ماه", pm, 1.55f));
        row.addView(column(ctx, "روز", pd, 0.95f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(ctx, 10);
        box.addView(row, rlp);

        updatePreview.run();

        Dialogs.form(act, R.drawable.ic_calendar, Col.PRIMARY, title, "سال، ماه و روز را انتخاب کنید",
                box, 0.50f, "تأیید", Col.PRIMARY, new Dialogs.OnOk() {
                    @Override
                    public boolean run() {
                        cb.onPick(Jalali.millis(py.getValue(), pm.getValue(), pd.getValue(), 12, 0));
                        return true;
                    }
                }, "انصراف");
    }
}
