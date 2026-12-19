package com.debtmanager.app;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** بررسی نسخه جدید از فایل version.json و نمایش اعلان/دیالوگ به‌روزرسانی */
public final class Updater {

    public static final String VERSION_URL = "https://raw.githubusercontent.com/jaliltoosi/DebtManager/main/version.json";
    public static final String CHANNEL_UPDATES = "app_updates";
    private static final long CHECK_INTERVAL = 12L * 60 * 60 * 1000;

    private Updater() {
    }

    private static SharedPreferences p(Context c) {
        return Reminders.prefs(c);
    }

    public static boolean notifyEnabled(Context c) {
        return p(c).getBoolean("update_notify", true);
    }

    public static void setNotifyEnabled(Context c, boolean on) {
        p(c).edit().putBoolean("update_notify", on).apply();
    }

    public static int currentVersionCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return (int) pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static String currentVersionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    /** بررسی خودکار حداکثر هر ۱۲ ساعت؛ در صورت وجود نسخه جدید اعلان نمایش می‌دهد */
    public static void maybeAutoCheck(Activity a) {
        if (!notifyEnabled(a)) return;
        long last = p(a).getLong("update_last_check", 0);
        if (System.currentTimeMillis() - last < CHECK_INTERVAL) return;
        check(a, false);
    }

    /** بررسی نسخه؛ manual=true دیالوگ نتیجه را نمایش می‌دهد، در غیر این صورت فقط اعلان */
    public static void check(final Activity a, final boolean manual) {
        if (manual) {
            PlayUpdate.check(a, new PlayUpdate.Callback() {
                @Override
                public void onResult(boolean handled) {
                    if (!handled) fetch(a, true);
                }
            });
        } else {
            fetch(a, false);
        }
    }

    private static void fetch(final Activity a, final boolean manual) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Remote remote;
                try {
                    remote = fetchRemote();
                } catch (Throwable t) {
                    if (!a.isFinishing()) {
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (manual) {
                                    Dialogs.message(a, R.drawable.ic_close, Col.RED, T.t("بررسی به‌روزرسانی"),
                                            T.t("بررسی به‌روزرسانی ممکن نشد؛ اتصال اینترنت را بررسی کنید."));
                                }
                            }
                        });
                    }
                    return;
                }
                p(a).edit().putLong("update_last_check", System.currentTimeMillis()).apply();
                final int cur = currentVersionCode(a);
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (a.isFinishing()) return;
                        if (remote.versionCode > cur) {
                            if (manual) showDialog(a, remote);
                            else notifyUpdate(a, remote);
                        } else if (manual) {
                            Dialogs.message(a, R.drawable.ic_check, Col.GREEN, T.t("بررسی به‌روزرسانی"),
                                    T.t("شما آخرین نسخه برنامه را دارید.") + "\n" + T.t("نسخه ") + currentVersionName(a));
                        }
                    }
                });
            }
        }, "version-check").start();
    }

    static class Remote {
        int versionCode;
        String versionName = "";
        String notes = "";
        String url = "";
    }

    private static Remote fetchRemote() throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(VERSION_URL).openConnection();
        con.setConnectTimeout(8000);
        con.setReadTimeout(8000);
        con.setRequestProperty("Accept", "application/json");
        con.setRequestProperty("User-Agent", "Qistly-Android");
        try {
            int code = con.getResponseCode();
            if (code != 200) throw new IllegalStateException("HTTP " + code);
            BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            JSONObject o = new JSONObject(sb.toString());
            Remote rem = new Remote();
            rem.versionCode = o.optInt("versionCode", 0);
            rem.versionName = o.optString("versionName", "");
            rem.url = o.optString("url", "");
            if (rem.url.length() == 0) {
                rem.url = "https://play.google.com/store/apps/details?id=" + App.get().getPackageName();
            }
            JSONObject notes = o.optJSONObject("notes");
            if (notes != null) {
                rem.notes = notes.optString(T.lang(), notes.optString("en", ""));
            } else {
                rem.notes = o.optString("notes", "");
            }
            return rem;
        } finally {
            con.disconnect();
        }
    }

    private static void showDialog(final Activity a, final Remote r) {
        String msg = T.t("نسخه جدید برنامه در دسترس است.") + "\n"
                + T.t("نسخه ") + r.versionName + "\n\n" + r.notes;
        Dialogs.actions(a, R.drawable.ic_info, Col.PRIMARY, T.t("به‌روزرسانی Qistly"), msg,
                new String[]{T.t("دریافت نسخه جدید"), T.t("بعداً")},
                new int[]{Col.PRIMARY, Col.GRAY},
                new Runnable[]{new Runnable() {
                    @Override
                    public void run() {
                        openUrl(a, r.url);
                    }
                }, null});
    }

    public static void openUrl(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            a.startActivity(i);
        } catch (Throwable t) {
            Ui.toast(a, T.t("مرورگر یا فروشگاه روی این دستگاه در دسترس نیست"));
        }
    }

    public static void notifyUpdate(Context c, Remote r) {
        int notified = p(c).getInt("update_notified_code", 0);
        if (notified >= r.versionCode) return;
        p(c).edit().putInt("update_notified_code", r.versionCode).apply();
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_UPDATES,
                        T.t("به‌روزرسانی برنامه"), NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription(T.t("اطلاع‌رسانی نسخه جدید Qistly"));
                nm.createNotificationChannel(ch);
            }
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(r.url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, 9101, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, CHANNEL_UPDATES)
                    : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_info)
                    .setContentTitle(T.t("نسخه جدید Qistly در دسترس است"))
                    .setContentText(T.t("برای دریافت نسخه ") + r.versionName + T.t(" ضربه بزنید"))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(9101, b.build());
        } catch (Throwable ignored) {
        }
    }
}
