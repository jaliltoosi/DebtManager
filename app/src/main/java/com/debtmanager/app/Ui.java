package com.debtmanager.app;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/** ابزارهای ساخت رابط کاربری */
public final class Ui {

    public static Typeface REG = Typeface.DEFAULT;
    public static Typeface BOLD = Typeface.DEFAULT_BOLD;
    private static boolean inited;

    private Ui() {
    }

    public static void init(Context c) {
        if (inited) return;
        inited = true;
        try {
            REG = Typeface.createFromAsset(c.getAssets(), "fonts/Vazirmatn-Regular.ttf");
            BOLD = Typeface.createFromAsset(c.getAssets(), "fonts/Vazirmatn-Bold.ttf");
        } catch (Throwable t) {
            REG = Typeface.DEFAULT;
            BOLD = Typeface.DEFAULT_BOLD;
        }
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static int statusBar(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
    }

    /**
     * سازگاری با Edge-to-Edge اجباری اندروید ۱۵+ (targetSdk 35/36):
     *  - بالای هدر با ارتفاع واقعی نوار وضعیت/بریدگی پد می‌شود (پس‌زمینه گرادیان تا پشت نوار وضعیت ادامه دارد)
     *  - نوار پایین (در صورت وجود) به اندازه نوار ناوبری سیستم بلندتر می‌شود تا دکمه‌های کنترلی سیستم روی آن نیفتند
     *  - یا کل ریشه از پایین (نوار ناوبری + کیبورد) پد می‌شود تا محتوا زیر دکمه‌های سیستم/کیبورد نرود
     */
    public static void applyEdgeToEdge(final Activity a, final View root, final View header, final View bottomNav, final boolean padRootBottom) {
        try {
            final Window w = a.getWindow();
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
            } else {
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
            final int hL = header != null ? header.getPaddingLeft() : 0;
            final int hR = header != null ? header.getPaddingRight() : 0;
            final int hB = header != null ? header.getPaddingBottom() : 0;
            final int hBaseTop = dp(a, 10);
            final int navBaseH = bottomNav != null && bottomNav.getLayoutParams() != null ? bottomNav.getLayoutParams().height : 0;
            final int navL = bottomNav != null ? bottomNav.getPaddingLeft() : 0;
            final int navT = bottomNav != null ? bottomNav.getPaddingTop() : 0;
            final int navR = bottomNav != null ? bottomNav.getPaddingRight() : 0;
            final int navB = bottomNav != null ? bottomNav.getPaddingBottom() : 0;
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int l, t, r, b, ime = 0;
                    if (Build.VERSION.SDK_INT >= 30) {
                        Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                        l = bars.left;
                        t = bars.top;
                        r = bars.right;
                        b = bars.bottom;
                        if (padRootBottom) ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                    } else {
                        l = insets.getSystemWindowInsetLeft();
                        t = insets.getSystemWindowInsetTop();
                        r = insets.getSystemWindowInsetRight();
                        b = insets.getSystemWindowInsetBottom();
                    }
                    if (header != null) header.setPadding(hL, hBaseTop + t, hR, hB);
                    if (bottomNav != null) {
                        bottomNav.setPadding(navL, navT, navR, navB + b);
                        ViewGroup.LayoutParams lp = bottomNav.getLayoutParams();
                        if (lp != null && navBaseH > 0) {
                            lp.height = navBaseH + b;
                            bottomNav.setLayoutParams(lp);
                        }
                    }
                    root.setPadding(l, 0, r, padRootBottom ? Math.max(b, ime) : 0);
                    return insets;
                }
            });
            root.post(new Runnable() {
                @Override
                public void run() {
                    root.requestApplyInsets();
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? BOLD : REG);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(c, 4), 1f);
        return t;
    }

    public static TextView label(Context c, CharSequence s) {
        return text(c, s, 12, Col.MUTED, false);
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(Context c, int color, int strokeColor, float strokeDp, float radiusDp) {
        GradientDrawable d = round(c, color, radiusDp);
        d.setStroke(dp(c, strokeDp), strokeColor);
        return d;
    }

    public static GradientDrawable gradient(Context c, int from, int to, float radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable headerBg(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Col.PRIMARY, Col.PURPLE});
        float r = dp(c, 26);
        d.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        return d;
    }

    public static void pad(View v, int l, int t, int r, int b) {
        v.setPadding(dp(v.getContext(), l), dp(v.getContext(), t), dp(v.getContext(), r), dp(v.getContext(), b));
    }

    public static View space(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, h)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Col.LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(round(c, Col.CARD, 18));
        l.setElevation(dp(c, 2));
        pad(l, 16, 14, 16, 14);
        return l;
    }

    public static TextView button(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 15, fg, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = round(c, bg, 14);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(0xFFFFFFFF, 0.25f)), d, null));
        pad(t, 14, 13, 14, 13);
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView outlineButton(Context c, String s, int color) {
        TextView t = text(c, s, 14, color, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = roundStroke(c, Col.CARD, color, 1f, 14);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(color, 0.12f)), d, null));
        pad(t, 14, 11, 14, 11);
        t.setClickable(true);
        return t;
    }

    public static TextView pill(Context c, String s, int color) {
        TextView t = text(c, s, 11, color, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(c, alpha(color, 0.12f), 8));
        pad(t, 8, 4, 8, 4);
        return t;
    }

    public static ImageView icon(Context c, int res, int tint, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return iv;
    }

    public static EditText input(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTextColor(Col.TEXT);
        e.setHintTextColor(Col.MUTED);
        e.setTypeface(REG);
        e.setBackground(round(c, Col.SOFT, 14));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        e.setSingleLine(true);
        e.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        return e;
    }

    public static EditText numberInput(Context c, String hint) {
        EditText e = input(c, hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        return e;
    }

    public static Spinner spinner(Context c, String[] items) {
        Spinner s = new Spinner(c);
        ArrayAdapter<String> a = new ArrayAdapter<>(c, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
        s.setBackground(round(c, Col.SOFT, 14));
        s.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        return s;
    }

    public static ScrollView scroll(Context c, View child) {
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setClipToPadding(false);
        s.setVerticalScrollBarEnabled(false);
        s.addView(child, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    public static LinearLayout page(Context c) {
        LinearLayout l = col(c);
        pad(l, 16, 14, 16, 28);
        return l;
    }

    public static View progress(Context c, int pct, int color) {
        LinearLayout l = row(c);
        l.setBackground(round(c, Col.LINE, 6));
        int h = dp(c, 7);
        l.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h));
        View fill = new View(c);
        fill.setBackground(round(c, color, 6));
        float w = Math.max(0.001f, Math.min(100, pct));
        l.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, w));
        View rest = new View(c);
        l.addView(rest, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 100 - w + 0.001f));
        return l;
    }

    public static int alpha(int color, float a) {
        int al = (int) (255 * a);
        return (al << 24) | (color & 0x00FFFFFF);
    }

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static void click(View v, final Runnable r) {
        v.setClickable(true);
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                r.run();
            }
        });
    }

    public static TextView empty(Context c, String title, String sub) {
        LinearLayout box = col(c);
        box.setGravity(Gravity.CENTER);
        pad(box, 24, 40, 24, 40);
        TextView t = text(c, title, 15, Col.TEXT, true);
        t.setGravity(Gravity.CENTER);
        TextView s = text(c, sub, 12, Col.MUTED, false);
        s.setGravity(Gravity.CENTER);
        pad(s, 0, 8, 0, 0);
        box.addView(t);
        box.addView(s);
        TextView w = new TextView(c);
        w.setLayoutParams(new LinearLayout.LayoutParams(0, 0));
        return t;
    }
}
