package com.debtmanager.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;

/** انتخابگر تاریخ شمسی */
public final class JalaliPicker {

    public interface Callback {
        void onPick(long millis);
    }

    private JalaliPicker() {
    }

    private static String faDigits(int v) {
        return Jalali.faNum(String.valueOf(v));
    }

    public static void pick(final Context ctx, String title, long initial, final Callback cb) {
        final int[] j = Jalali.of(initial);
        LinearLayout box = Ui.col(ctx);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(box, 16, 10, 16, 0);

        LinearLayout row = Ui.row(ctx);
        row.setGravity(Gravity.CENTER);

        final NumberPicker py = new NumberPicker(ctx);
        final NumberPicker pm = new NumberPicker(ctx);
        final NumberPicker pd = new NumberPicker(ctx);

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

        final Runnable syncDays = new Runnable() {
            @Override
            public void run() {
                int max = Jalali.monthDays(py.getValue(), pm.getValue());
                int cur = Math.min(pd.getValue(), max);
                pd.setMaxValue(max);
                pd.setValue(cur);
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

        LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        row.addView(py, ylp);
        row.addView(pm, mlp);
        row.addView(pd, dlp);
        box.addView(row);

        final AlertDialog dlg = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("تأیید", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        cb.onPick(Jalali.millis(py.getValue(), pm.getValue(), pd.getValue(), 12, 0));
                    }
                })
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        if (dlg.getWindow() != null) {
            dlg.getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        }
    }
}
