package com.debtmanager.app;

import android.app.Activity;
import android.content.Context;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * یکپارچه‌سازی به‌روزرسانی درون‌برنامه‌ای Google Play (Play In-App Updates).
 * دسترسی به کتابخانه Play Core با بازتاب (reflection) انجام می‌شود تا بیلد جایگزین بدون Gradle هم کار کند؛
 * در نبود کتابخانه (مثلاً نصب مستقیم APK) برنامه به‌صورت خودکار به بررسی نسخه از version.json برمی‌گردد.
 */
public final class PlayUpdate {

    public static final int REQ_PLAY_UPDATE = 8101;

    // مقادیر ثابت Play Core
    private static final int UPDATE_AVAILABLE = 2;
    private static final int DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS = 3;
    private static final int FLEXIBLE = 0;

    private static final String CLS_FACTORY = "com.google.android.play.core.appupdate.AppUpdateManagerFactory";
    private static final String CLS_MANAGER = "com.google.android.play.core.appupdate.AppUpdateManager";
    private static final String CLS_INFO = "com.google.android.play.core.appupdate.AppUpdateInfo";
    private static final String CLS_TASK = "com.google.android.gms.tasks.Task";
    private static final String CLS_SUCCESS = "com.google.android.gms.tasks.OnSuccessListener";

    public interface Callback {
        /** true یعنی Play خودش جریان به‌روزرسانی را مدیریت کرد */
        void onResult(boolean handled);
    }

    private PlayUpdate() {
    }

    private static Object manager(Activity a) throws Exception {
        Class<?> factory = Class.forName(CLS_FACTORY);
        Method create = factory.getMethod("create", Context.class);
        return create.invoke(null, a);
    }

    private interface InfoHandler {
        void onInfo(Activity a, Object manager, Object info);
    }

    /** دریافت AppUpdateInfo از Play با بازتاب؛ در صورت موفقیت onInfo در رشته اصلی صدا زده می‌شود */
    private static void withUpdateInfo(final Activity a, final InfoHandler handler) {
        try {
            final Object m = manager(a);
            Class<?> mgrCls = Class.forName(CLS_MANAGER);
            Object task = mgrCls.getMethod("getAppUpdateInfo").invoke(m);
            if (task == null) return;
            Class<?> taskCls = Class.forName(CLS_TASK);
            Class<?> listenerCls = Class.forName(CLS_SUCCESS);
            Object listener = Proxy.newProxyInstance(listenerCls.getClassLoader(), new Class<?>[]{listenerCls},
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            if (args != null && args.length == 1 && args[0] != null) {
                                try {
                                    handler.onInfo(a, m, args[0]);
                                } catch (Throwable ignored) {
                                }
                            }
                            return null;
                        }
                    });
            taskCls.getMethod("addOnSuccessListener", listenerCls).invoke(task, listener);
        } catch (Throwable ignored) {
            // Play Core در دسترس نیست (نصب مستقیم APK یا دستگاه بدون Google Play)
        }
    }

    /** بررسی نسخه در Play؛ در صورت وجود نسخه جدید، جریان به‌روزرسانی انعطاف‌پذیر آغاز می‌شود */
    public static void check(final Activity a, final Callback cb) {
        final boolean[] called = {false};
        withUpdateInfo(a, new InfoHandler() {
            @Override
            public void onInfo(Activity act, Object manager, Object info) {
                try {
                    Class<?> infoCls = Class.forName(CLS_INFO);
                    int availability = (Integer) infoCls.getMethod("updateAvailability").invoke(info);
                    boolean allowed = (Boolean) infoCls.getMethod("isUpdateTypeAllowed", int.class).invoke(info, FLEXIBLE);
                    if (availability == UPDATE_AVAILABLE && allowed) {
                        Class<?> mgrCls = Class.forName(CLS_MANAGER);
                        mgrCls.getMethod("startUpdateFlowForResult", infoCls, int.class, Activity.class, int.class)
                                .invoke(manager, info, FLEXIBLE, act, REQ_PLAY_UPDATE);
                        called[0] = true;
                        cb.onResult(true);
                    } else {
                        called[0] = true;
                        cb.onResult(false);
                    }
                } catch (Throwable t) {
                    if (!called[0]) {
                        called[0] = true;
                        cb.onResult(false);
                    }
                }
            }
        });
        // اگر Play Core نبود یا پاسخ نداد، به بررسی version.json برمی‌گردیم
        a.getWindow().getDecorView().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!called[0]) {
                    called[0] = true;
                    cb.onResult(false);
                }
            }
        }, 1800);
    }

    /** تکمیل به‌روزرسانی در حال اجرا پس از بازگشت به برنامه */
    public static void resume(final Activity a) {
        withUpdateInfo(a, new InfoHandler() {
            @Override
            public void onInfo(Activity act, Object manager, Object info) {
                try {
                    Class<?> infoCls = Class.forName(CLS_INFO);
                    int availability = (Integer) infoCls.getMethod("updateAvailability").invoke(info);
                    if (availability == DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        Class<?> mgrCls = Class.forName(CLS_MANAGER);
                        mgrCls.getMethod("startUpdateFlowForResult", infoCls, int.class, Activity.class, int.class)
                                .invoke(manager, info, FLEXIBLE, act, REQ_PLAY_UPDATE);
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /** نصب نسخه دانلودشده پس از تأیید کاربر */
    public static void complete(Activity a) {
        try {
            Object m = manager(a);
            Class<?> mgrCls = Class.forName(CLS_MANAGER);
            mgrCls.getMethod("completeUpdate").invoke(m);
        } catch (Throwable ignored) {
        }
    }
}
