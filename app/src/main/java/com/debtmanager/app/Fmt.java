package com.debtmanager.app;

import java.util.Locale;

/** قالب‌بندی مبلغ و اعداد */
public final class Fmt {

    private Fmt() {
    }

    public static String num(long v) {
        return Jalali.faNum(String.format(Locale.US, "%,d", v)).replace(',', '٬');
    }

    public static String money(long v) {
        return num(v) + " تومان";
    }

    public static String moneyShort(long v) {
        if (v >= 1000000000L) return trim(v / 1000000000.0) + " میلیارد";
        if (v >= 1000000L) return trim(v / 1000000.0) + " میلیون";
        if (v >= 1000L) return trim(v / 1000.0) + " هزار";
        return num(v);
    }

    private static String trim(double d) {
        String s = String.format(Locale.US, "%.1f", d);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return Jalali.faNum(s).replace('.', '٫');
    }

    public static long parse(String s) {
        if (s == null) return 0;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') b.append(ch);
            else if (ch >= '۰' && ch <= '۹') b.append((char) ('0' + (ch - '۰')));
            else if (ch >= '٠' && ch <= '٩') b.append((char) ('0' + (ch - '٠')));
        }
        if (b.length() == 0) return 0;
        if (b.length() > 15) b.setLength(15);
        return Long.parseLong(b.toString());
    }

    /** گروه‌بندی سه‌رقمی هنگام تایپ */
    public static String group(long v) {
        return String.format(Locale.US, "%,d", v);
    }
}
