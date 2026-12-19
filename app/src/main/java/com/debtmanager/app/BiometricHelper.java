package com.debtmanager.app;

import android.app.Activity;
import android.content.DialogInterface;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.util.Log;

/** ورود بیومتریک (فقط API 28 به بالا) */
public final class BiometricHelper {

    private static final String TAG = "BiometricHelper";
    private static CancellationSignal active;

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
            // در اندروید ۱۰+ فقط احراز هویت بیومتریک (اثر انگشت/چهره) درخواست می‌شود؛
            // به همین دلیل استفاده از دکمه منفی («استفاده از رمز عبور») مجاز است.
            // بدون دکمه منفی، ساخت پنجره BiometricPrompt در برخی نسخه‌ها خطا می‌دهد.
            if (Build.VERSION.SDK_INT >= 30) {
                b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK);
            }
            if (negative != null) {
                b.setNegativeButton(negative, act.getMainExecutor(), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        // کاربر «استفاده از رمز عبور» را انتخاب کرد؛ پنجره بسته می‌شود و فرم رمز باقی می‌ماند.
                    }
                });
            }
            BiometricPrompt bp = b.build();
            // پلتفرم‌های جدید (اندروید ۱۳+) بدون CancellationSignal خطای
            // «Must supply a cancellation signal» می‌دهند؛ پس همیشه یک سیگنال می‌سازیم
            // و در صورت نمایش دوباره، سیگنال قبلی را لغو می‌کنیم.
            if (active != null) active.cancel();
            final CancellationSignal cancel = new CancellationSignal();
            active = cancel;
            bp.authenticate(cancel, act.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    if (active == cancel) active = null;
                    onSuccess.run();
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    if (active == cancel) active = null;
                    Log.w(TAG, "onAuthenticationError " + errorCode + ": " + errString);
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
                        onError.run();
                    }
                }
            });
        } catch (Throwable t) {
            Log.e(TAG, "prompt failed", t);
            onError.run();
        }
    }
}
