package com.debtmanager.app;

import android.app.Activity;

import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;

/** یکپارچه‌سازی به‌روزرسانی درون‌برنامه‌ای Google Play (Play In-App Updates) */
public final class PlayUpdate {

    public static final int REQ_PLAY_UPDATE = 8101;

    public interface Callback {
        /** true یعنی Play خودش جریان به‌روزرسانی را مدیریت کرد */
        void onResult(boolean handled);
    }

    private PlayUpdate() {
    }

    private static AppUpdateManager manager(Activity a) {
        return AppUpdateManagerFactory.create(a);
    }

    /** بررسی نسخه در Play؛ در صورت وجود نسخه جدید، جریان به‌روزرسانی انعطاف‌پذیر آغاز می‌شود */
    public static void check(final Activity a, final Callback cb) {
        try {
            final AppUpdateManager m = manager(a);
            m.getAppUpdateInfo().addOnSuccessListener(info -> {
                try {
                    if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                            && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                        m.startUpdateFlowForResult(info, AppUpdateType.FLEXIBLE, a, REQ_PLAY_UPDATE);
                        cb.onResult(true);
                    } else {
                        cb.onResult(false);
                    }
                } catch (Throwable t) {
                    cb.onResult(false);
                }
            }).addOnFailureListener(e -> cb.onResult(false));
        } catch (Throwable t) {
            cb.onResult(false);
        }
    }

    /** تکمیل به‌روزرسانی در حال اجرا پس از بازگشت به برنامه */
    public static void resume(final Activity a) {
        try {
            final AppUpdateManager m = manager(a);
            m.getAppUpdateInfo().addOnSuccessListener(info -> {
                try {
                    if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        m.startUpdateFlowForResult(info, AppUpdateType.FLEXIBLE, a, REQ_PLAY_UPDATE);
                    }
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** نصب نسخه دانلودشده پس از تأیید کاربر */
    public static void complete(Activity a) {
        try {
            manager(a).completeUpdate();
        } catch (Throwable ignored) {
        }
    }
}
