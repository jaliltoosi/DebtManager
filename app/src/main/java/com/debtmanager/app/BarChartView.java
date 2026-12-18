package com.debtmanager.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/** نمودار میله‌ای ساده برای گزارش ماهانه */
public class BarChartView extends View {

    private String[] labels = new String[0];
    private long[] totals = new long[0];
    private long[] paid = new long[0];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public BarChartView(Context c) {
        super(c);
        paint.setTypeface(Ui.REG);
    }

    public void setData(String[] labels, long[] totals, long[] paid) {
        this.labels = labels;
        this.totals = totals;
        this.paid = paid;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        if (w == 0) w = Ui.dp(getContext(), 300);
        int h = Ui.dp(getContext(), 200);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = labels.length;
        if (n == 0) return;
        int w = getWidth();
        int h = getHeight();
        Context c = getContext();
        float labelH = Ui.dp(c, 24);
        float topPad = Ui.dp(c, 26);
        float bottom = h - labelH;
        float span = bottom - topPad;
        long max = 1;
        for (long t : totals) if (t > max) max = t;
        float slot = w / (float) n;
        float barW = Math.min(slot * 0.42f, Ui.dp(c, 30));
        float radius = Ui.dp(c, 6);

        for (int i = 0; i < n; i++) {
            float cx = slot * (i + 0.5f);
            float th = span * totals[i] / (float) max;
            float ph = span * paid[i] / (float) max;
            if (th > 0) {
                paint.setColor(Ui.alpha(Col.PRIMARY, 0.18f));
                rect.set(cx - barW / 2, bottom - th, cx + barW / 2, bottom);
                canvas.drawRoundRect(rect, radius, radius, paint);
            } else {
                paint.setColor(Col.LINE);
                rect.set(cx - barW / 2, bottom - Ui.dp(c, 3), cx + barW / 2, bottom);
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
            if (ph > 0) {
                paint.setColor(Col.PRIMARY);
                rect.set(cx - barW / 2, bottom - ph, cx + barW / 2, bottom);
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
            // مقدار
            if (totals[i] > 0) {
                paint.setColor(Col.TEXT);
                paint.setTextSize(Ui.dp(c, 9.5f));
                paint.setTypeface(Ui.BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(Fmt.moneyShort(totals[i]), cx, bottom - th - Ui.dp(c, 7), paint);
            }
            // برچسب ماه
            paint.setColor(Col.MUTED);
            paint.setTextSize(Ui.dp(c, 10));
            paint.setTypeface(Ui.REG);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(labels[i], cx, h - Ui.dp(c, 6), paint);
        }
    }
}
