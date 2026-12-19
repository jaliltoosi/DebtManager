package com.debtmanager.app;

import android.app.Activity;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;

/** ورود بیومتریک (فقط API 28 به بالا) */
public final class BiometricHelper {

    private BiometricHelper() {
    }

    public static void prompt(final Activity act, String title, String subtitle, String negative,
                              final Runnable onSuccess, final Runnable onError) {
        if (Build.VERSION.SDK_INT < 28) {
            onError.run();
            return;
        }
        try {
            BiometricPrompt.Builder b = new BiometricPrompt.Builder(act)
                    .setTitle(title)
                    .setSubtitle(subtitle);
            // در اندروید ۱۰+ فقط احراز هویت بیومتریک (اثر انگشت/چهره) درخواست می‌شود.
            // دکمه منفی وقتی DEVICE_CREDENTIAL فعال باشد مجاز نیست و باعث خطای ساخت پنجره می‌شد؛
            // بنابراین از دکمه منفی سیستمی استفاده می‌کنیم و آن را تنظیم نمی‌کنیم.
            if (Build.VERSION.SDK_INT >= 30) {
                b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK);
            }
            BiometricPrompt bp = b.build();
            bp.authenticate(null, act.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    onSuccess.run();
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
                        onError.run();
                    }
                }
            });
        } catch (Throwable t) {
            onError.run();
        }
    }
}
