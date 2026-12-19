package com.debtmanager.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

import java.util.List;

/** زمان‌بندی یادآوری‌ها و اعلان‌ها */
public final class Reminders {

    public static final String CHANNEL = "debt_reminders";
    public static final int DEBT_REQ_OFFSET = 1000000;
    private static final long DAY = 86400000L;

    private Reminders() {
    }

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public static int defaultDays(Context c) {
        return prefs(c).getInt("reminder_days", 2);
    }

    public static void setDefaultDays(Context c, int days) {
        prefs(c).edit().putInt("reminder_days", days).apply();
    }

    public static int defaultHour(Context c) {
        return prefs(c).getInt("reminder_hour", 9);
    }

    public static int defaultMinute(Context c) {
        return prefs(c).getInt("reminder_min", 0);
    }

    public static void setDefaultTime(Context c, int hour, int minute) {
        prefs(c).edit().putInt("reminder_hour", hour).putInt("reminder_min", minute).apply();
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL, T.t("یادآوری بدهی‌ها"), NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(T.t("اعلان سررسید بدهی‌ها و اقساط"));
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }
    }

    /** لغو و زمان‌بندی مجدد همه یادآوری‌ها بر اساس داده‌های فعلی */
    public static void rescheduleAll(Context c) {
        ensureChannel(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Db db = Db.get(c);
        long now = System.currentTimeMillis();
        int days = defaultDays(c);
        int hour = defaultHour(c);
        int minute = defaultMinute(c);

        for (long instId : db.unpaidReminderIds()) {
            int req = (int) instId;
            PendingIntent pi = pending(c, req, instId);
            am.cancel(pi);
            Inst i = db.installment(instId);
            if (i == null || i.paid) continue;
            long at = reminderTime(i.dueAt, days, hour, minute);
            if (at > now) setAlarm(am, at, pi);
        }
        for (long debtId : db.debtsWithReminder()) {
            int req = DEBT_REQ_OFFSET + (int) debtId;
            PendingIntent pi = pending(c, req, debtId);
            am.cancel(pi);
            Debt d = db.debt(debtId);
            if (d == null || d.settled() || d.reminderAt <= now) continue;
            setAlarm(am, d.reminderAt, pi);
        }
    }

    public static long reminderTime(long dueAt, int daysBefore, int hour, int minute) {
        long t = Jalali.startOfDay(dueAt) - daysBefore * DAY;
        int[] j = Jalali.of(t);
        return Jalali.millis(j[0], j[1], j[2], hour, minute);
    }

    private static PendingIntent pending(Context c, int req, long refId) {
        Intent i = new Intent(c, ReminderReceiver.class).putExtra("req", req).putExtra("ref", refId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, req, i, flags);
    }

    private static void setAlarm(AlarmManager am, long at, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }
}
