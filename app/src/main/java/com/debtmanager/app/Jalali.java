package com.debtmanager.app;

import java.util.Calendar;
import java.util.Locale;

/** تبدیل و قالب‌بندی تاریخ شمسی (جلالی) و میلادی بر اساس تقویم و زبان انتخابی کاربر */
public final class Jalali {

    public static final String[] MONTHS = T.JALALI_FA_KEYS;
    public static final String[] WEEKDAYS = T.WEEKDAY_KEYS;

    private static final long DAY = 86400000L;

    private Jalali() {
    }

    public static int[] toJalali(int gy, int gm, int gd) {
        int[] gDaysInMonth = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334};
        int gy2 = (gm > 2) ? (gy + 1) : gy;
        int days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100)
                + ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1];
        int jy = -1595 + (33 * (days / 12053));
        days %= 12053;
        jy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            jy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int jm, jd;
        if (days < 186) {
            jm = 1 + (days / 31);
            jd = 1 + (days % 31);
        } else {
            jm = 7 + ((days - 186) / 30);
            jd = 1 + ((days - 186) % 30);
        }
        return new int[]{jy, jm, jd};
    }

    public static int[] toGregorian(int jy, int jm, int jd) {
        int jy2 = jy + 1595;
        int days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4)
                + jd + ((jm < 7) ? ((jm - 1) * 31) : (((jm - 7) * 30) + 186));
        int gy = 400 * (days / 146097);
        days %= 146097;
        if (days > 36524) {
            days--;
            gy += 100 * (days / 36524);
            days %= 36524;
            if (days >= 365) days++;
        }
        gy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            gy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int gd = days + 1;
        boolean leap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0);
        int[] sal = {0, 31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        int gm;
        for (gm = 0; gm < 13; gm++) {
            int v = sal[gm];
            if (gd <= v) break;
            gd -= v;
        }
        return new int[]{gy, gm, gd};
    }

    /** سال، ماه و روز تاریخ میلادی در تقویم فعال (شمسی یا میلادی) */
    public static int[] of(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        if (T.isJalali()) {
            return toJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
        }
        return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)};
    }

    /** تبدیل تاریخ تقویم فعال به میلی‌ثانیه */
    public static long millis(int jy, int jm, int jd, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.clear();
        if (T.isJalali()) {
            int[] g = toGregorian(jy, jm, jd);
            c.set(g[0], g[1] - 1, g[2], hour, minute, 0);
        } else {
            c.set(jy, jm - 1, jd, hour, minute, 0);
        }
        return c.getTimeInMillis();
    }

    public static long dateMillis(int jy, int jm, int jd) {
        return millis(jy, jm, jd, 12, 0);
    }

    public static long startOfDay(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    public static int monthDays(int jy, int jm) {
        int[] n = addMonth(jy, jm, 1);
        return (int) Math.round((dateMillis(n[0], n[1], 1) - dateMillis(jy, jm, 1)) / (double) DAY);
    }

    public static int[] addMonth(int jy, int jm, int delta) {
        int total = (jy * 12 + (jm - 1)) + delta;
        int ny = total / 12;
        int nm = total % 12 + 1;
        return new int[]{ny, nm};
    }

    public static long plusMonths(long ms, int months) {
        int[] j = of(ms);
        int[] n = addMonth(j[0], j[1], months);
        int day = Math.min(j[2], monthDays(n[0], n[1]));
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return millis(n[0], n[1], day, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    public static long monthStart(int jy, int jm) {
        return millis(jy, jm, 1, 0, 0);
    }

    public static long monthEnd(int jy, int jm) {
        int[] n = addMonth(jy, jm, 1);
        return millis(n[0], n[1], 1, 0, 0);
    }

    public static int weekdayIndex(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c.get(Calendar.DAY_OF_WEEK) % 7;
    }

    public static int daysUntil(long ms) {
        long diff = startOfDay(ms) - startOfDay(now());
        return (int) Math.round(diff / (double) DAY);
    }

    public static String faNum(String s) {
        return T.num(s);
    }

    public static String faNum(long v) {
        return T.num(v);
    }

    public static String monthName(int m) {
        if (m < 1 || m > 12) return "";
        return T.monthNames()[m - 1];
    }

    public static String monthTitle(int jy, int jm) {
        return monthName(jm) + " " + faNum(jy);
    }

    /** ۲۷ آذر ۱۴۰۵ */
    public static String format(long ms) {
        int[] j = of(ms);
        return faNum(j[2]) + " " + monthName(j[1]) + " " + faNum(j[0]);
    }

    /** ۱۴۰۵/۰۹/۲۷ */
    public static String formatShort(long ms) {
        int[] j = of(ms);
        if (!T.usePersianDigits()) {
            if (T.EN.equals(T.lang())) return pad(j[1]) + "/" + pad(j[2]) + "/" + faNum(j[0]);
            return faNum(j[0]) + "/" + pad(j[1]) + "/" + pad(j[2]);
        }
        return faNum(j[0]) + "/" + pad(j[1]) + "/" + pad(j[2]);
    }

    public static String formatTime(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return faNum(String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
    }

    public static String formatDateTime(long ms) {
        return format(ms) + " - " + formatTime(ms);
    }

    public static String withWeekday(long ms) {
        return T.weekdayName(weekdayIndex(ms)) + " " + format(ms);
    }

    private static String pad(int v) {
        String p = v < 10 ? "0" + v : String.valueOf(v);
        return faNum(p);
    }

    public static String relative(int days) {
        if (days == 0) return T.t("امروز");
        if (days == 1) return T.t("فردا");
        if (days == -1) return T.t("دیروز");
        if (days > 1) return faNum(days) + T.t(" روز دیگر");
        return faNum(-days) + T.t(" روز گذشته");
    }
}
