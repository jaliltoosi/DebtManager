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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** زمان‌بندی یادآوری‌ها و اعلان‌ها */
public final class Reminders {

    public static final String CHANNEL = "debt_reminders";
    public static final int DEBT_REQ_OFFSET = 1000000;
    private static final long DAY = 86400000L;
    private static final String PREF_SCHED_INST = "rem_sched_inst";
    private static final String PREF_SCHED_DEBT = "rem_sched_debt";
    private static final Object LOCK = new Object();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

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
        synchronized (LOCK) {
            ensureChannel(c);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Db db = Db.get(c);
            long now = System.currentTimeMillis();
            int days = defaultDays(c);
            int hour = defaultHour(c);
            int minute = defaultMinute(c);
            android.content.SharedPreferences p = prefs(c);

            // اقساط پرداخت‌نشده: فقط کسانی که زمان یادآوری‌شان در آینده است زمان‌بندی می‌شوند
            // (setAlarm با همان PendingIntent آلارم قبلی را جایگزین می‌کند؛ نیازی به لغو تکی نیست)
            Set<String> prevInst = readSet(p, PREF_SCHED_INST);
            Set<String> nextInst = new HashSet<>();
            for (Inst i : db.unpaidReminderInsts()) {
                long at = reminderTime(i.dueAt, days, hour, minute);
                if (at <= now) continue;
                nextInst.add(String.valueOf(i.id));
                setAlarm(am, at, pending(c, (int) i.id, i.id));
            }
            for (String s : prevInst) {
                if (!nextInst.contains(s)) cancelReq(am, c, s, 0);
            }

            // یادآوری‌های اختصاصی بدهی‌ها
            Set<String> prevDebt = readSet(p, PREF_SCHED_DEBT);
            Set<String> nextDebt = new HashSet<>();
            for (Debt d : db.debtsReminderInfo()) {
                if (d.settled() || d.reminderAt <= now) continue;
                nextDebt.add(String.valueOf(d.id));
                setAlarm(am, d.reminderAt, pending(c, DEBT_REQ_OFFSET + (int) d.id, d.id));
            }
            for (String s : prevDebt) {
                if (!nextDebt.contains(s)) cancelReq(am, c, s, DEBT_REQ_OFFSET);
            }

            p.edit().putStringSet(PREF_SCHED_INST, nextInst)
                    .putStringSet(PREF_SCHED_DEBT, nextDebt).apply();
        }
    }

    /** زمان‌بندی مجدد در نخ پس‌زمینه تا رابط کاربری هنگام ثبت/ویرایش/پرداخت معطل نماند */
    public static void rescheduleAllAsync(Context c) {
        if (c == null) return;
        final Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    rescheduleAll(app);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /**
     * به‌روزرسانی سریع یادآوری یک قسط و بدهی صاحب آن پس از علامت‌زدن/لغو پرداخت،
     * بدون زمان‌بندی مجدد همه اقساط برنامه.
     */
    public static void syncInstPaid(Context c, Inst inst, boolean paid) {
        if (inst == null) return;
        synchronized (LOCK) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long now = System.currentTimeMillis();
            android.content.SharedPreferences p = prefs(c);
            Set<String> instSet = readSet(p, PREF_SCHED_INST);
            String key = String.valueOf(inst.id);
            PendingIntent pi = pending(c, (int) inst.id, inst.id);
            if (paid) {
                am.cancel(pi);
                instSet.remove(key);
            } else {
                long at = reminderTime(inst.dueAt, defaultDays(c), defaultHour(c), defaultMinute(c));
                if (at > now) {
                    setAlarm(am, at, pi);
                    instSet.add(key);
                } else {
                    am.cancel(pi);
                    instSet.remove(key);
                }
            }

            Set<String> debtSet = readSet(p, PREF_SCHED_DEBT);
            Debt d = Db.get(c).debt(inst.debtId);
            if (d != null) {
                String dkey = String.valueOf(d.id);
                PendingIntent dpi = pending(c, DEBT_REQ_OFFSET + (int) d.id, d.id);
                if (d.settled() || d.reminderAt <= now) {
                    am.cancel(dpi);
                    debtSet.remove(dkey);
                } else {
                    setAlarm(am, d.reminderAt, dpi);
                    debtSet.add(dkey);
                }
            }
            p.edit().putStringSet(PREF_SCHED_INST, instSet)
                    .putStringSet(PREF_SCHED_DEBT, debtSet).apply();
        }
    }

    private static Set<String> readSet(android.content.SharedPreferences p, String key) {
        Set<String> s = p.getStringSet(key, null);
        return s == null ? new HashSet<String>() : new HashSet<String>(s);
    }

    private static void cancelReq(AlarmManager am, Context c, String idStr, int offset) {
        try {
            long id = Long.parseLong(idStr);
            am.cancel(pending(c, offset + (int) id, id));
        } catch (Throwable ignored) {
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
