package com.debtmanager.app;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.security.MessageDigest;
import java.security.SecureRandom;

/** مدیریت رمز عبور، قفل و ورود بیومتریک */
public final class LockManager {

    private LockManager() {
    }

    private static SharedPreferences p(Context c) {
        return Reminders.prefs(c);
    }

    public static boolean hasPin(Context c) {
        return p(c).getString("pin_hash", null) != null;
    }

    public static void setPin(Context c, String pin) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            String saltHex = hex(salt);
            p(c).edit().putString("pin_salt", saltHex).putString("pin_hash", sha(saltHex + ":" + pin)).apply();
        } catch (Exception e) {
            p(c).edit().putString("pin_salt", "s").putString("pin_hash", sha("s:" + pin)).apply();
        }
    }

    public static boolean verify(Context c, String pin) {
        String salt = p(c).getString("pin_salt", "s");
        String hash = p(c).getString("pin_hash", null);
        return hash != null && hash.equals(sha(salt + ":" + pin));
    }

    public static void clearPin(Context c) {
        p(c).edit().remove("pin_hash").remove("pin_salt").remove("biometric").apply();
    }

    public static int failedAttempts(Context c) {
        return p(c).getInt("pin_fails", 0);
    }

    public static void setFailedAttempts(Context c, int n) {
        p(c).edit().putInt("pin_fails", n).apply();
    }

    public static boolean isBiometricEnabled(Context c) {
        return p(c).getBoolean("biometric", false);
    }

    public static void setBiometricEnabled(Context c, boolean on) {
        p(c).edit().putBoolean("biometric", on).apply();
    }

    public static boolean isLockOnBg(Context c) {
        return p(c).getBoolean("lock_bg", true);
    }

    public static void setLockOnBg(Context c, boolean on) {
        p(c).edit().putBoolean("lock_bg", on).apply();
    }

    /** آیا دستگاه از اثر انگشت/چهره پشتیبانی می‌کند؟ */
    public static boolean isBiometricAvailable(Context c) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                android.hardware.biometrics.BiometricManager bm = c.getSystemService(android.hardware.biometrics.BiometricManager.class);
                return bm != null && bm.canAuthenticate(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK)
                        == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS;
            } catch (Throwable t) {
                return false;
            }
        }
        if (Build.VERSION.SDK_INT >= 28) {
            PackageManager pm = c.getPackageManager();
            return pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) || pm.hasSystemFeature(PackageManager.FEATURE_FACE);
        }
        return false;
    }

    public static boolean isDeviceLocked(Context c) {
        KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    /** حذف کامل داده‌ها، سرفصل‌ها، رمز و تنظیمات */
    public static void wipeAll(Context c) {
        Db.get(c).wipe();
        p(c).edit().clear().apply();
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    private static String sha(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(s.getBytes("UTF-8")));
        } catch (Exception e) {
            return String.valueOf(s.hashCode());
        }
    }
}
