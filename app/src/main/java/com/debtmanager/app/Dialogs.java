package com.debtmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * دیالوگ‌های پیام، تأیید، فرم و انتخاب با قالب سفارشی و راست‌چین هماهنگ با راهنما و تور برنامه:
 * کارت سفید گردگوشه، سرتیتر با آیکون گرادیانی، عنوان و متن راست‌چین، ردیف‌های کارتی و دکمه‌های گرد.
 */
public final class Dialogs {

    /** عملیات دکمه تأیید؛ برای بستن دیالوگ true برگردانید. */
    public interface OnOk {
        boolean run();
    }

    /** انتخاب یک آیتم از فهرست. */
    public interface OnPick {
        void onPick(int index);
    }

    private Dialogs() {
    }

    // ---------- اجزای مشترک ----------

    private static int darken(int color, float f) {
        return Color.rgb((int) (Color.red(color) * f), (int) (Color.green(color) * f), (int) (Color.blue(color) * f));
    }

    private static LinearLayout base(Activity a) {
        LinearLayout box = Ui.col(a);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ui.round(a, Color.WHITE, 24));
        Ui.pad(box, 18, 16, 18, 14);
        return box;
    }

    private static LinearLayout header(Activity a, int iconRes, int color, String title, String subtitle) {
        LinearLayout row = Ui.row(a);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        FrameLayout hIcon = new FrameLayout(a);
        hIcon.setBackground(Ui.gradient(a, color, darken(color, 0.72f), 15));
        hIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));
        hIcon.addView(Ui.icon(a, iconRes, Color.WHITE, 23),
                new FrameLayout.LayoutParams(Ui.dp(a, 23), Ui.dp(a, 23), Gravity.CENTER));
        row.addView(hIcon);

        LinearLayout col = Ui.col(a);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginStart(Ui.dp(a, 12));
        col.setLayoutParams(clp);

        TextView tvTitle = Ui.text(a, title, 15.5f, Col.TEXT, true);
        tvTitle.setGravity(Gravity.RIGHT);
        tvTitle.setTextDirection(View.TEXT_DIRECTION_RTL);
        col.addView(tvTitle);

        if (subtitle != null && subtitle.length() > 0) {
            TextView tvSub = Ui.text(a, subtitle, 11f, Col.MUTED, false);
            tvSub.setGravity(Gravity.RIGHT);
            tvSub.setTextDirection(View.TEXT_DIRECTION_RTL);
            Ui.pad(tvSub, 0, 4, 0, 0);
            col.addView(tvSub);
        }
        row.addView(col);
        return row;
    }

    private static ScrollView boxedBody(Activity a, String msg) {
        TextView t = Ui.text(a, msg, 13f, Col.TEXT, false);
        t.setLineSpacing(Ui.dp(a, 5), 1.05f);
        t.setGravity(Gravity.RIGHT);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(t, 14, 12, 14, 12);
        t.setBackground(Ui.roundStroke(a, Col.SOFT, Ui.alpha(Col.PRIMARY, 0.10f), 1f, 16));
        ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(t, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private static AlertDialog present(final Activity a, final LinearLayout box, final ScrollView limit,
                                       final float widthFactor, final float heightFactor) {
        final AlertDialog dlg = new AlertDialog.Builder(a).setView(box).create();
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * widthFactor), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        if (limit != null) {
            box.post(new Runnable() {
                @Override
                public void run() {
                    int max = (int) (a.getResources().getDisplayMetrics().heightPixels * heightFactor);
                    View inner = limit.getChildAt(0);
                    if (inner != null && inner.getHeight() > max) {
                        ViewGroup.LayoutParams lp = limit.getLayoutParams();
                        lp.height = max;
                        limit.setLayoutParams(lp);
                    }
                }
            });
        }
        return dlg;
    }

    private static void addTwoButtons(final Activity a, LinearLayout box, final AlertDialog[] holder,
                                      String positive, int positiveColor, final OnOk onOk, String negative) {
        LinearLayout actions = Ui.row(a);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(a, 14);

        final TextView ok = Ui.button(a, positive, positiveColor, Color.WHITE);
        ok.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f));
        Ui.click(ok, new Runnable() {
            @Override
            public void run() {
                if (onOk == null || onOk.run()) {
                    if (holder[0] != null) holder[0].dismiss();
                }
            }
        });
        actions.addView(ok);

        final TextView cancel = Ui.outlineButton(a, negative, Col.GRAY);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginStart(Ui.dp(a, 8));
        cancel.setLayoutParams(clp);
        Ui.click(cancel, new Runnable() {
            @Override
            public void run() {
                if (holder[0] != null) holder[0].dismiss();
            }
        });
        actions.addView(cancel);

        box.addView(actions, alp);
    }

    private static AlertDialog build(Activity a, int iconRes, int color, String title, String subtitle,
                                     View content, String positive, int positiveColor, final OnOk onOk,
                                     String negative, float widthFactor, float heightFactor) {
        LinearLayout box = base(a);
        box.addView(header(a, iconRes, color, title, subtitle));

        ScrollView limit = null;
        if (content != null) {
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(a, 14);
            if (content instanceof ScrollView) limit = (ScrollView) content;
            box.addView(content, clp);
        }

        final AlertDialog[] holder = new AlertDialog[1];
        if (positive == null && negative != null) {
            // فقط دکمه انصراف تمام‌عرض
            final TextView cancel = Ui.outlineButton(a, negative, Col.GRAY);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(a, 14);
            Ui.click(cancel, new Runnable() {
                @Override
                public void run() {
                    if (holder[0] != null) holder[0].dismiss();
                }
            });
            box.addView(cancel, blp);
        } else if (positive != null && negative == null) {
            // دکمه تأیید تمام‌عرض (پیام ساده)
            final TextView ok = Ui.button(a, positive, positiveColor, Color.WHITE);
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            olp.topMargin = Ui.dp(a, 14);
            Ui.click(ok, new Runnable() {
                @Override
                public void run() {
                    if (holder[0] != null) holder[0].dismiss();
                }
            });
            box.addView(ok, olp);
        } else if (positive != null) {
            addTwoButtons(a, box, holder, positive, positiveColor, onOk, negative);
        }

        holder[0] = present(a, box, limit, widthFactor, heightFactor);
        return holder[0];
    }

    // ---------- API عمومی ----------

    /** پیام ساده با دکمه «باشه» */
    public static AlertDialog message(Activity a, String title, String msg) {
        return message(a, R.drawable.ic_info, Col.PRIMARY, title, msg);
    }

    /** پیام ساده با آیکون و رنگ دلخواه و دکمه «باشه» */
    public static AlertDialog message(Activity a, int iconRes, int color, String title, String msg) {
        return build(a, iconRes, color, title, null, boxedBody(a, msg), "باشه", color, null, null, 0.90f, 0.52f);
    }

    /** پیام تأیید دو دکمه‌ای (مثلاً حذف) با رنگ دلخواه دکمه تأیید */
    public static AlertDialog confirm(Activity a, int iconRes, int color, String title, String msg,
                                      String positive, int positiveColor, final Runnable onOk, String negative) {
        return build(a, iconRes, color, title, null, boxedBody(a, msg), positive, positiveColor,
                new OnOk() {
                    @Override
                    public boolean run() {
                        if (onOk != null) onOk.run();
                        return true;
                    }
                }, negative, 0.90f, 0.52f);
    }

    /** پیام با چند دکمه عملیاتی پشت سر هم (اولی توپُر، بقیه خطی) */
    public static AlertDialog actions(Activity a, int iconRes, int color, String title, String msg,
                                      String[] labels, int[] colors, final Runnable[] runs) {
        LinearLayout box = base(a);
        box.addView(header(a, iconRes, color, title, null));
        ScrollView sv = boxedBody(a, msg);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 14);
        box.addView(sv, slp);

        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            final int c = colors != null && i < colors.length ? colors[i] : Col.PRIMARY;
            final TextView btn = i == 0 ? Ui.button(a, labels[i], c, Color.WHITE) : Ui.outlineButton(a, labels[i], c);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(a, i == 0 ? 14 : 9);
            Ui.click(btn, new Runnable() {
                @Override
                public void run() {
                    if (holder[0] != null) holder[0].dismiss();
                    if (runs != null && idx < runs.length && runs[idx] != null) runs[idx].run();
                }
            });
            box.addView(btn, blp);
        }
        holder[0] = present(a, box, sv, 0.90f, 0.44f);
        return holder[0];
    }

    /**
     * فرم سفارشی با دکمه‌های تأیید و انصراف.
     *
     * @param content      محتوای فرم (در صورت ScrollView بودن، ارتفاعش محدود می‌شود)
     * @param onOk         عملیات تأیید؛ برای اعتبارسنجی ناموفق false برگردانید تا دیالوگ باز بماند
     * @param heightFactor حداکثر ارتفاع محتوای قابل پیمایش به نسبت ارتفاع صفحه
     */
    public static AlertDialog form(Activity a, int iconRes, int color, String title, String subtitle,
                                   View content, float heightFactor, String positive, int positiveColor,
                                   final OnOk onOk, String negative) {
        return build(a, iconRes, color, title, subtitle, content, positive, positiveColor, onOk, negative, 0.92f, heightFactor);
    }

    /** دیالوگ محتوایی با دکمه انصراف تمام‌عرض (برای انتخاب‌گرهای سفارشی) */
    public static AlertDialog sheet(Activity a, int iconRes, int color, String title, String subtitle,
                                    View content, float heightFactor, String cancelText) {
        return build(a, iconRes, color, title, subtitle, content, null, color, null, cancelText, 0.92f, heightFactor);
    }

    /**
     * فهرست انتخاب راست‌چین با ردیف‌های کارتی.
     *
     * @param items        متن ردیف‌ها؛ اگر شامل خط جدید باشد، خط اول عنوان و خط دوم زیرعنوان می‌شود
     * @param checkedIndex индекс انتخاب‌شده (برای نمایش دایره انتخاب) یا -۱ برای حالت ساده
     */
    public static AlertDialog list(Activity a, int iconRes, int color, String title, String subtitle,
                                   final String[] items, int checkedIndex, final OnPick onPick) {
        final LinearLayout box = base(a);
        box.addView(header(a, iconRes, color, title, subtitle));

        final AlertDialog[] holder = new AlertDialog[1];
        final LinearLayout listCol = Ui.col(a);
        Ui.pad(listCol, 0, 2, 0, 2);
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            final boolean sel = i == checkedIndex;
            LinearLayout r = Ui.row(a);
            r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            r.setBackground(sel
                    ? Ui.roundStroke(a, Ui.alpha(color, 0.08f), color, 1.6f, 14)
                    : Ui.round(a, Col.SOFT, 14));
            Ui.pad(r, 13, 11, 13, 11);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = Ui.dp(a, 8);

            String raw = items[i] == null ? "" : items[i];
            int nl = raw.indexOf('\n');
            String main = nl >= 0 ? raw.substring(0, nl) : raw;
            String sub = nl >= 0 ? raw.substring(nl + 1) : null;

            LinearLayout tcol = Ui.col(a);
            tcol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tv = Ui.text(a, main, 13.5f, sel ? color : Col.TEXT, sel || nl < 0);
            tv.setGravity(Gravity.RIGHT);
            tv.setTextDirection(View.TEXT_DIRECTION_RTL);
            tcol.addView(tv);
            if (sub != null && sub.length() > 0) {
                TextView st = Ui.text(a, sub, 11f, Col.MUTED, false);
                st.setGravity(Gravity.RIGHT);
                st.setTextDirection(View.TEXT_DIRECTION_RTL);
                Ui.pad(st, 0, 4, 0, 0);
                tcol.addView(st);
            }
            r.addView(tcol);

            if (checkedIndex >= 0) {
                FrameLayout ck = new FrameLayout(a);
                LinearLayout.LayoutParams cklp = new LinearLayout.LayoutParams(Ui.dp(a, 25), Ui.dp(a, 25));
                cklp.setMarginStart(Ui.dp(a, 10));
                ck.setLayoutParams(cklp);
                ck.setBackground(sel
                        ? Ui.round(a, color, 13)
                        : Ui.roundStroke(a, Color.WHITE, 0xFFCBD3E1, 1.6f, 13));
                if (sel) {
                    ck.addView(Ui.icon(a, R.drawable.ic_check, Color.WHITE, 15),
                            new FrameLayout.LayoutParams(Ui.dp(a, 15), Ui.dp(a, 15), Gravity.CENTER));
                }
                r.addView(ck);
            }

            Ui.click(r, new Runnable() {
                @Override
                public void run() {
                    if (holder[0] != null) holder[0].dismiss();
                    onPick.onPick(idx);
                }
            });
            listCol.addView(r, rlp);
        }

        ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(listCol, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 12);
        box.addView(sv, slp);

        final TextView cancel = Ui.outlineButton(a, "انصراف", Col.GRAY);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(a, 14);
        Ui.click(cancel, new Runnable() {
            @Override
            public void run() {
                if (holder[0] != null) holder[0].dismiss();
            }
        });
        box.addView(cancel, clp);

        holder[0] = present(a, box, sv, 0.92f, 0.50f);
        return holder[0];
    }
}
