package com.debtmanager.app;

/** تبدیل مبلغ به حروف برای نمایش در فرم بدهی، جزئیات بدهی و خروجی‌ها (فارسی، عربی، انگلیسی) */
public final class Words {

    private Words() {
    }

    /** مبلغ به حروف با واحد پولی انتخاب‌شده در تنظیمات، بر اساس زبان فعلی برنامه */
    public static String money(long amount) {
        if (amount < 0) amount = -amount;
        String words;
        if (T.EN.equals(T.lang())) words = en(amount);
        else if (T.AR.equals(T.lang())) words = ar(amount);
        else words = fa(amount);
        return words + " " + T.currencyName();
    }

    /** سازگاری با کدهای قبلی */
    public static String toman(long amount) {
        return money(amount);
    }

    // ---------------- فارسی ----------------

    private static final String[] FA_ONES = {"", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه"};
    private static final String[] FA_TEENS = {"ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"};
    private static final String[] FA_TENS = {"", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود"};
    private static final String[] FA_HUNDREDS = {"", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد"};
    private static final String[] FA_SCALES = {"", " هزار", " میلیون", " میلیارد", " هزار میلیارد"};

    private static String faGroup(int n) {
        StringBuilder sb = new StringBuilder();
        int h = n / 100, r = n % 100;
        if (h > 0) sb.append(FA_HUNDREDS[h]);
        if (r > 0) {
            if (sb.length() > 0) sb.append(" و ");
            if (r < 10) sb.append(FA_ONES[r]);
            else if (r < 20) sb.append(FA_TEENS[r - 10]);
            else {
                sb.append(FA_TENS[r / 10]);
                if (r % 10 > 0) sb.append(" و ").append(FA_ONES[r % 10]);
            }
        }
        return sb.toString();
    }

    private static String fa(long n) {
        if (n == 0) return "صفر";
        int[] groups = split(n);
        if (groups == null) return String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = groups.length - 1; i >= 0; i--) {
            int g = groups[i];
            if (g == 0) continue;
            if (sb.length() > 0) sb.append(" و ");
            sb.append(faGroup(g)).append(FA_SCALES[i]);
        }
        return sb.toString();
    }

    // ---------------- انگلیسی ----------------

    private static final String[] EN_ONES = {"", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] EN_TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
    private static final String[] EN_SCALES = {"", " thousand", " million", " billion", " trillion"};

    private static String enGroup(int n) {
        StringBuilder sb = new StringBuilder();
        int h = n / 100, r = n % 100;
        if (h > 0) sb.append(EN_ONES[h]).append(" hundred");
        if (r > 0) {
            if (sb.length() > 0) sb.append(" ");
            if (r < 20) sb.append(EN_ONES[r]);
            else {
                sb.append(EN_TENS[r / 10]);
                if (r % 10 > 0) sb.append("-").append(EN_ONES[r % 10]);
            }
        }
        return sb.toString();
    }

    private static String en(long n) {
        if (n == 0) return "Zero";
        int[] groups = split(n);
        if (groups == null) return String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = groups.length - 1; i >= 0; i--) {
            int g = groups[i];
            if (g == 0) continue;
            if (sb.length() > 0) sb.append(" ");
            sb.append(enGroup(g)).append(EN_SCALES[i]);
        }
        String s = sb.toString();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---------------- عربی ----------------

    private static final String[] AR_ONES = {"", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة"};
    private static final String[] AR_TEENS = {"عشرة", "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر",
            "ستة عشر", "سبعة عشر", "ثمانية عشر", "تسعة عشر"};
    private static final String[] AR_TENS = {"", "", "عشرون", "ثلاثون", "أربعون", "خمسون", "ستون", "سبعون", "ثمانون", "تسعون"};
    private static final String[] AR_HUNDREDS = {"", "مئة", "مئتان", "ثلاثمئة", "أربعمئة", "خمسمئة", "ستمئة", "سبعمئة", "ثمانمئة", "تسعمئة"};
    private static final String[][] AR_SCALES = {
            {"", "", "", ""},
            {"ألف", "ألفان", "آلاف", "ألف"},
            {"مليون", "مليونان", "ملايين", "مليون"},
            {"مليار", "ملياران", "مليارات", "مليار"},
            {"تريليون", "تريليونان", "تريليونات", "تريليون"}
    };

    private static String arGroup(int n) {
        StringBuilder sb = new StringBuilder();
        int h = n / 100, r = n % 100;
        if (h > 0) sb.append(AR_HUNDREDS[h]);
        if (r > 0) {
            if (sb.length() > 0) sb.append(" و");
            if (r < 10) sb.append(AR_ONES[r]);
            else if (r < 20) sb.append(AR_TEENS[r - 10]);
            else {
                int u = r % 10;
                if (u > 0) sb.append(AR_ONES[u]).append(" و");
                sb.append(AR_TENS[r / 10]);
            }
        }
        return sb.toString();
    }

    private static String arScale(int g, int scale) {
        if (scale == 0) return arGroup(g);
        String[] forms = AR_SCALES[scale];
        if (g == 1) return forms[0];
        if (g == 2) return forms[1];
        if (g >= 3 && g <= 10) return arGroup(g) + " " + forms[2];
        return arGroup(g) + " " + forms[3];
    }

    private static String ar(long n) {
        if (n == 0) return "صفر";
        int[] groups = split(n);
        if (groups == null) return String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = groups.length - 1; i >= 0; i--) {
            int g = groups[i];
            if (g == 0) continue;
            if (sb.length() > 0) sb.append(" و");
            sb.append(arScale(g, i));
        }
        return sb.toString();
    }

    // ---------------- مشترک ----------------

    /** تقسیم عدد به گروه‌های سه‌رقمی (کم‌ارزش‌ترین گروه اندیس ۰)؛ null اگر بزرگ‌تر از ۵ گروه باشد */
    private static int[] split(long n) {
        int[] groups = new int[5];
        long x = n;
        for (int i = 0; i < groups.length; i++) {
            groups[i] = (int) (x % 1000);
            x /= 1000;
        }
        if (x > 0) return null;
        return groups;
    }
}
