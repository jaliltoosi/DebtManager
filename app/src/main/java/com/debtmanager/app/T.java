package com.debtmanager.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.view.Gravity;
import android.view.View;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * پشتیبانی سه‌زبانه (فارسی، عربی، انگلیسی)، انتخاب تقویم شمسی/میلادی،
 * جهت رابط کاربری و ترجمه متون برنامه از روی فایل‌های assets/i18n/*.txt
 */
public final class T {

    public static final String FA = "fa", AR = "ar", EN = "en";
    public static final String[] LANG_CODES = {FA, AR, EN};
    public static final String[] LANG_NAMES = {"فارسی", "العربية", "English"};

    /** نام‌های پیش‌فرض سرفصل‌ها (کلید ثابت فارسی) به ترتیب چهار نوع بدهی */
    public static final String[] DEFAULT_CATS = {"قسط یک‌جا", "قسط ماهانه", "قسط بانکی ماهانه", "قسط اقساط متفاوت"};

    private static String lang = FA;
    private static AssetManager assets;
    private static final Map<String, Map<String, String>> DICTS = new HashMap<>();

    private T() {
    }

    // ---------------- زبان و دیکشنری ----------------

    public static String prefLang(Context c) {
        String l = Reminders.prefs(c).getString("lang", FA);
        if (!FA.equals(l) && !AR.equals(l) && !EN.equals(l)) l = FA;
        return l;
    }

    public static String lang() {
        return lang;
    }

    /** بسته‌بندی Context با زبان و جهت ذخیره‌شده؛ در attachBaseContext اکتیویتی‌ها و Application صدا زده می‌شود */
    public static Context wrap(Context base) {
        String l = prefLang(base);
        setLanguageInternal(base, l);
        Locale locale = localeOf(l);
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        return base.createConfigurationContext(cfg);
    }

    public static void init(Context c) {
        assets = c.getApplicationContext().getAssets();
        lang = prefLang(c);
        currencyCode = prefCurrency(c);
        Locale.setDefault(localeOf(lang));
        if (assets != null) {
            // اطمینان از بارگذاری دیکشنری زبان فعلی
            dict(lang);
        }
    }

    // ---------------- واحد پولی ----------------

    public static final String[] CUR_CODES = {"toman", "rial", "usd", "eur", "aed", "iqd"};
    /** نام واحدهای پولی: ستون‌ها به ترتیب فارسی، عربی، انگلیسی */
    private static final String[][] CUR_NAMES = {
            {"تومان", "تومان", "Toman"},
            {"ریال", "ريال", "Rial"},
            {"دلار", "دولار", "US Dollar"},
            {"یورو", "يورو", "Euro"},
            {"درهم", "درهم", "Dirham"},
            {"دینار", "دينار", "Dinar"}
    };
    private static String currencyCode = "toman";

    public static String prefCurrency(Context c) {
        String cur = Reminders.prefs(c).getString("currency", "toman");
        for (String s : CUR_CODES) if (s.equals(cur)) return cur;
        return "toman";
    }

    private static int langCol() {
        if (EN.equals(lang)) return 2;
        if (AR.equals(lang)) return 1;
        return 0;
    }

    private static int currencyIdx() {
        for (int i = 0; i < CUR_CODES.length; i++) if (CUR_CODES[i].equals(currencyCode)) return i;
        return 0;
    }

    public static String currencyCode() {
        return currencyCode;
    }

    public static String currencyName() {
        return CUR_NAMES[currencyIdx()][langCol()];
    }

    public static String[] currencyNames() {
        int col = langCol();
        String[] out = new String[CUR_CODES.length];
        for (int i = 0; i < CUR_CODES.length; i++) out[i] = CUR_NAMES[i][col];
        return out;
    }

    public static void setCurrency(Context c, String code) {
        for (String s : CUR_CODES) {
            if (s.equals(code)) {
                currencyCode = s;
                Reminders.prefs(c).edit().putString("currency", s).apply();
                return;
            }
        }
    }

    /** جایگزینی واژه «تومان / Toman» در برچسب‌های ترجمه‌شده با واحد پولی انتخاب‌شده کاربر */
    public static String withCurrency(String s) {
        if (s == null) return null;
        String cur = currencyName();
        if ("تومان".equals(cur) || "Toman".equals(cur)) return s;
        return s.replace("تومان", cur).replace("Toman", cur);
    }

    private static Locale localeOf(String l) {
        if (AR.equals(l)) return new Locale("ar", "SA");
        if (EN.equals(l)) return new Locale("en", "US");
        return new Locale("fa", "IR");
    }

    private static void setLanguageInternal(Context c, String l) {
        lang = l;
        if (c != null) {
            assets = c.getApplicationContext() != null ? c.getApplicationContext().getAssets() : c.getAssets();
            currencyCode = prefCurrency(c);
        }
    }

    /** تغییر زبان برنامه (فایل ترجمه بارگذاری می‌شود؛ اکتیویتی باید recreate شود) */
    public static void setLanguage(Context c, String l) {
        if (!FA.equals(l) && !AR.equals(l) && !EN.equals(l)) l = FA;
        Reminders.prefs(c).edit().putString("lang", l).apply();
        setLanguageInternal(c, l);
        Locale.setDefault(localeOf(l));
    }

    private static Map<String, String> dict(String l) {
        Map<String, String> m = DICTS.get(l);
        if (m != null) return m;
        m = new HashMap<>();
        AssetManager am = assets;
        if (am != null) {
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(am.open("i18n/" + l + ".txt"), "UTF-8"));
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.length() == 0 || line.startsWith("#")) continue;
                    int eq = line.indexOf('=');
                    if (eq <= 0) continue;
                    String k = unescape(line.substring(0, eq));
                    String v = unescape(line.substring(eq + 1));
                    m.put(k, v);
                }
                r.close();
            } catch (Throwable ignored) {
            }
        }
        DICTS.put(l, m);
        return m;
    }

    /** ترجمه متن فارسی به زبان فعلی؛ اگر ترجمه‌ای نبود متن اصلی برگردانده می‌شود */
    public static String t(String fa) {
        if (fa == null) return null;
        if (assets == null) init(App.get());
        Map<String, String> m = dict(lang);
        String v = m.get(fa);
        return v != null ? v : fa;
    }

    /** ترجمه یک متن فارسی به زبان مشخص */
    public static String trInLang(String fa, String targetLang) {
        if (fa == null) return null;
        if (FA.equals(targetLang)) return fa;
        if (assets == null) init(App.get());
        String v = dict(targetLang).get(fa);
        return v != null ? v : fa;
    }

    private static String unescape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'n') b.append('\n');
                else if (n == 'r') b.append('\r');
                else if (n == 't') b.append('\t');
                else if (n == '\\') b.append('\\');
                else b.append(n);
            } else {
                b.append(ch);
            }
        }
        return b.toString();
    }

    // ---------------- جهت و چیدمان ----------------

    public static boolean isRtl() {
        return !EN.equals(lang);
    }

    // مقادیر ثابت View (بدون ارجاع مستقیم تا ابزار جایگزینی جهت به آن‌ها دست نزند)
    private static final int LAYOUT_RTL = 1, LAYOUT_LTR = 0, TEXT_RTL = 4, TEXT_LTR = 3;

    public static int dir() {
        return isRtl() ? LAYOUT_RTL : LAYOUT_LTR;
    }

    public static int textDir() {
        return isRtl() ? TEXT_RTL : TEXT_LTR;
    }

    public static int gravityStart() {
        return Gravity.START;
    }

    // ---------------- ارقام ----------------

    /** ارقام فارسی برای زبان فارسی و ارقام لاتین برای عربی/انگلیسی */
    public static String num(String s) {
        if (s == null) return "";
        if (!FA.equals(lang)) return s;
        char[] a = s.toCharArray();
        for (int i = 0; i < a.length; i++) {
            if (a[i] >= '0' && a[i] <= '9') a[i] = (char) ('۰' + (a[i] - '0'));
        }
        return new String(a);
    }

    public static String num(long v) {
        return num(String.valueOf(v));
    }

    public static boolean usePersianDigits() {
        return FA.equals(lang);
    }

    // ---------------- تقویم ----------------

    public static String calendarPref(Context c) {
        return Reminders.prefs(c).getString("calendar", "auto");
    }

    public static boolean isJalaliSound(String cal) {
        return "jalali".equals(cal);
    }

    /** تقویم فعال: شمسی برای فارسی (یا انتخاب صریح کاربر) و میلادی برای عربی/انگلیسی */
    public static boolean isJalali() {
        String p = Reminders.prefs(App.get()).getString("calendar", "auto");
        if ("jalali".equals(p)) return true;
        if ("gregorian".equals(p)) return false;
        return FA.equals(lang);
    }

    public static void setCalendar(Context c, String value) {
        Reminders.prefs(c).edit().putString("calendar", value).apply();
    }

    // ---------------- نام ماه‌ها و روزها ----------------

    public static final String[] JALALI_FA_KEYS = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
    public static final String[] WEEKDAY_KEYS = {"شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"};
    private static final String[] JALALI_FA = JALALI_FA_KEYS;
    private static final String[] JALALI_AR = {"فَرْوَرْدِين", "أُرْدِيبِهْشْت", "خُرْدَاد", "تِير", "مُرْدَاد", "شَهْرِير", "مِهْر", "آبَان", "آذَر", "دِي", "بَهْمَن", "إِسْفَنْد"};
    private static final String[] JALALI_EN = {"Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar", "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand"};
    private static final String[] GREG_FA = {"ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن", "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"};
    private static final String[] GREG_AR = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    private static final String[] GREG_EN = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
    private static final String[] WD_FA = WEEKDAY_KEYS;
    private static final String[] WD_AR = {"السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"};
    private static final String[] WD_EN = {"Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};

    public static String[] monthNames() {
        if (!isJalali()) {
            if (EN.equals(lang)) return GREG_EN;
            if (AR.equals(lang)) return GREG_AR;
            return GREG_FA;
        }
        if (EN.equals(lang)) return JALALI_EN;
        if (AR.equals(lang)) return JALALI_AR;
        return JALALI_FA;
    }

    public static String weekdayName(int index) {
        int i = ((index % 7) + 7) % 7;
        if (EN.equals(lang)) return WD_EN[i];
        if (AR.equals(lang)) return WD_AR[i];
        return WD_FA[i];
    }

    // ---------------- سرفصل‌های پیش‌فرض ----------------

    /** نام‌های پیش‌فرض سرفصل‌ها به زبان مقصد */
    public static String[] defaultCategoryNames(String targetLang) {
        String[] out = new String[DEFAULT_CATS.length];
        for (int i = 0; i < DEFAULT_CATS.length; i++) out[i] = trInLang(DEFAULT_CATS[i], targetLang);
        return out;
    }

    public static boolean isDefaultCategoryName(String name) {
        if (name == null) return false;
        for (String l : new String[]{FA, AR, EN}) {
            for (String n : defaultCategoryNames(l)) {
                if (name.equals(n)) return true;
            }
        }
        return false;
    }

    /** تغییر نام سرفصل‌های پیش‌فرض در پایگاه داده به زبان جدید (شناسه‌ها و بدهی‌ها دست‌نخورده می‌مانند) */
    public static void localizeDefaultCategories(Db db, String targetLang) {
        if (db == null) return;
        String[] target = defaultCategoryNames(targetLang);
        for (int i = 0; i < DEFAULT_CATS.length; i++) {
            String dest = target[i];
            for (String l : new String[]{FA, AR, EN}) {
                String old = trInLang(DEFAULT_CATS[i], l);
                if (!old.equals(dest)) db.renameCategory(old, dest);
            }
        }
    }

    /** ترجمه نام سرفصل در صورت پیش‌فرض بودن (برای نمایش) */
    public static String categoryName(String name) {
        if (name == null) return "";
        for (int i = 0; i < DEFAULT_CATS.length; i++) {
            for (String l : new String[]{FA, AR, EN}) {
                if (name.equals(trInLang(DEFAULT_CATS[i], l))) {
                    return trInLang(DEFAULT_CATS[i], lang);
                }
            }
        }
        return name;
    }
}
