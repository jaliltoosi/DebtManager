package com.debtmanager.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * رضایت کاربر برای اطلاع‌رسانی نصب نسخه جدید.
 * در این نسخه هیچ داده‌ای به اینترنت ارسال نمی‌شود؛ فقط رضایت و رکوردهای نسخه
 * به‌صورت محلی ذخیره می‌شوند تا در نسخه‌های بعدی (در صورت داشتن سرور) ارسال شوند.
 */
public final class InstallReport {

    private static final String KEY_CONSENT = "install_email_consent";
    private static final String KEY_ASKED = "install_consent_asked";
    private static final String KEY_LAST = "install_last_version";
    private static final String KEY_QUEUE = "install_email_queue";

    private InstallReport() {
    }

    private static SharedPreferences p(Context c) {
        return Reminders.prefs(c);
    }

    public static boolean hasConsent(Context c) {
        return p(c).getBoolean(KEY_CONSENT, false);
    }

    public static boolean asked(Context c) {
        return p(c).getBoolean(KEY_ASKED, false);
    }

    public static void setConsent(Context c, boolean on) {
        p(c).edit().putBoolean(KEY_CONSENT, on).putBoolean(KEY_ASKED, true).apply();
        if (on) recordIfNewVersion(c);
    }

    public static int queueCount(Context c) {
        try {
            return new JSONArray(p(c).getString(KEY_QUEUE, "[]")).length();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void clearQueue(Context c) {
        p(c).edit().putString(KEY_QUEUE, "[]").apply();
    }

    /** در شروع برنامه صدا زده می‌شود: پرسش رضایت در اولین اجرا و ثبت نسخه جدید در صورت موافقت */
    public static void onLaunch(final Activity a) {
        if (!asked(a)) {
            a.getWindow().getDecorView().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (a.isFinishing() || asked(a)) return;
                    ask(a);
                }
            }, 1600);
            return;
        }
        if (hasConsent(a)) recordIfNewVersion(a);
    }

    private static void ask(final Activity a) {
        String msg = T.t("برای اطلاع از نصب نسخه‌های جدید، فقط اطلاعات نسخه برنامه، مدل دستگاه و نسخه اندروید به‌صورت محلی ذخیره می‌شود.")
                + "\n\n" + T.t("در این نسخه هیچ اطلاعاتی به اینترنت ارسال نمی‌شود؛ رضایت شما ذخیره می‌شود و ارسال (در صورت راه‌اندازی سرور) فقط با همین اجازه در نسخه‌های بعدی انجام خواهد شد.")
                + "\n\n" + T.t("آیا با ذخیره محلی این اطلاعات موافقید؟");
        Dialogs.confirm(a, R.drawable.ic_mail, Col.PRIMARY, T.t("اطلاع‌رسانی نصب نسخه جدید"), msg,
                T.t("موافقم"), Col.PRIMARY, new Runnable() {
                    @Override
                    public void run() {
                        setConsent(a, true);
                        Ui.toast(a, T.t("رضایت شما ذخیره شد"));
                    }
                }, T.t("فعلاً نه"));
        p(a).edit().putBoolean(KEY_ASKED, true).apply();
    }

    /** ثبت یک رکورد محلی برای نسخه نصب‌شده (فقط اگر قبلاً برای این نسخه ثبت نشده باشد) */
    public static void recordIfNewVersion(Context c) {
        if (!hasConsent(c)) return;
        int cur = Updater.currentVersionCode(c);
        int last = p(c).getInt(KEY_LAST, 0);
        if (cur <= 0 || cur == last) return;
        try {
            JSONArray arr;
            try {
                arr = new JSONArray(p(c).getString(KEY_QUEUE, "[]"));
            } catch (Throwable t) {
                arr = new JSONArray();
            }
            JSONObject o = new JSONObject();
            o.put("versionCode", cur);
            o.put("versionName", Updater.currentVersionName(c));
            o.put("model", Build.MANUFACTURER + " " + Build.MODEL);
            o.put("android", Build.VERSION.RELEASE);
            o.put("lang", T.lang());
            o.put("calendar", T.isJalali() ? "jalali" : "gregorian");
            o.put("at", System.currentTimeMillis());
            arr.put(o);
            p(c).edit().putString(KEY_QUEUE, arr.toString()).putInt(KEY_LAST, cur).apply();
        } catch (Throwable ignored) {
        }
    }
}
