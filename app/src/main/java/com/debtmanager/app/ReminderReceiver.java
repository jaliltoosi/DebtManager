package com.debtmanager.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

/** دریافت آلارم و نمایش اعلان یادآوری */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int req = intent.getIntExtra("req", 0);
        if (req <= 0) return;
        Db db = Db.get(context);
        if (req >= Reminders.DEBT_REQ_OFFSET) {
            long debtId = req - Reminders.DEBT_REQ_OFFSET;
            Debt d = db.debt(debtId);
            if (d == null || d.settled()) return;
            String when = d.nextDue > 0 ? T.t("سررسید بعدی: ") + Jalali.format(d.nextDue) : "";
            String custom = d.reminderText == null ? "" : d.reminderText.trim();
            String base = T.t("مبلغ باقی‌مانده: ") + Fmt.money(d.remaining()) + (when.isEmpty() ? "" : "\n" + when);
            String text = custom.isEmpty() ? base : custom + "\n" + base;
            notify(context, req, T.t("یادآوری بدهی: ") + d.title, text, debtId);
            // ارسال پیامک یادآوری به شماره انتخابی کاربر
            if (d.reminderPhone != null && d.reminderPhone.trim().length() > 0) {
                String smsText = custom.isEmpty()
                        ? T.t("یادآوری بدهی «") + d.title + "»\n" + base
                        : custom + T.t("\nبدهی «") + d.title + "»\n" + base;
                Sms.send(context, d.reminderPhone, smsText);
            }
        } else {
            Inst i = db.installment(req);
            if (i == null || i.paid) return;
            int days = Jalali.daysUntil(i.dueAt);
            String head = days > 0 ? T.t("سررسید «") + i.title + "» " + Jalali.relative(days) + T.t(" است")
                    : days == 0 ? T.t("سررسید «") + i.title + T.t("» امروز است")
                    : T.t("قسط «") + i.title + "» " + Jalali.relative(days) + T.t(" سررسید شده است");
            String text = (i.seq > 1 || i.title != null ? T.t("قسط ") + Jalali.faNum(i.seq) + " • " : "") +
                    Fmt.money(i.amount) + T.t("\nتاریخ سررسید: ") + Jalali.format(i.dueAt);
            Debt owner = db.debt(i.debtId);
            String custom = owner != null && owner.reminderText != null ? owner.reminderText.trim() : "";
            if (custom.length() > 0) {
                text = custom + "\n" + text;
            }
            notify(context, req, head, text, i.debtId);
            // ارسال پیامک یادآوری قسط به شماره انتخابی کاربر (در صورت فعال بودن)
            if (owner != null && owner.reminderPhone != null && owner.reminderPhone.trim().length() > 0) {
                String smsText = (custom.length() > 0 ? custom + "\n" : "")
                        + T.t("یادآوری قسط «") + i.title + T.t("» (قسط ") + Jalali.faNum(i.seq) + ")\n"
                        + Fmt.money(i.amount) + T.t(" • سررسید: ") + Jalali.format(i.dueAt);
                Sms.send(context, owner.reminderPhone, smsText);
            }
        }
        // زمان‌بندی مجدد برای اطمینان
        Reminders.rescheduleAll(context);
    }

    private void notify(Context c, int id, String title, String text, long debtId) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Reminders.ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("debtId", debtId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, id, open, flags);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(c, Reminders.CHANNEL);
        else b = new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(text.replace("\n", " • "))
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setColor(Col.PRIMARY);
        try {
            nm.notify(id, b.build());
        } catch (Exception ignored) {
        }
    }
}
