package com.debtmanager.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;

import java.util.ArrayList;

/** ارسال پیامک یادآوری به شماره انتخابی کاربر */
public final class Sms {

    private Sms() {
    }

    public static boolean hasPermission(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        return c.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    /** شماره را به شکل ساده اعتبارسنجی می‌کند (حداقل ۱۰ رقم) */
    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String p = phone.trim();
        int digits = 0;
        for (int i = 0; i < p.length(); i++) {
            char ch = p.charAt(i);
            if (ch >= '0' && ch <= '9') digits++;
            else if (ch >= '۰' && ch <= '۹') digits++;
            else if (ch != '+' && ch != ' ' && ch != '-' && ch != '(' && ch != ')') return false;
        }
        return digits >= 10;
    }

    /** تبدیل ارقام فارسی/عربی به لاتین برای ارسال */
    public static String normalizePhone(String phone) {
        if (phone == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < phone.length(); i++) {
            char ch = phone.charAt(i);
            if (ch >= '۰' && ch <= '۹') b.append((char) ('0' + (ch - '۰')));
            else if (ch >= '٠' && ch <= '٩') b.append((char) ('0' + (ch - '٠')));
            else if (ch == ' ' || ch == '-' || ch == '(' || ch == ')') continue;
            else b.append(ch);
        }
        return b.toString().trim();
    }

    /** ارسال پیامک؛ true اگر بدون خطا تحویل SmsManager شد */
    public static boolean send(Context c, String phone, String text) {
        if (!isValidPhone(phone) || text == null || text.trim().length() == 0) return false;
        if (!hasPermission(c)) return false;
        try {
            SmsManager sm = SmsManager.getDefault();
            ArrayList<String> parts = sm.divideMessage(text);
            if (parts.size() > 1) sm.sendMultipartTextMessage(normalizePhone(phone), null, parts, null, null);
            else sm.sendTextMessage(normalizePhone(phone), null, text, null, null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
