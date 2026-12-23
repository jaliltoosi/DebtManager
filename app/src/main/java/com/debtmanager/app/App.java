package com.debtmanager.app;

import android.app.Application;
import android.content.Context;

/** کلاس Application: اعمال زبان، جهت و تقویم انتخابی کاربر برای کل برنامه */
public class App extends Application {

    private static App inst;

    public static App get() {
        return inst;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(T.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        T.init(this);
        Ui.init(this);
        Reminders.ensureChannel(this);
        Reminders.rescheduleAllAsync(this);
    }
}
