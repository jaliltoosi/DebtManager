package com.debtmanager.app;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** کلاس Application: تنظیم زبان فارسی و راست‌به‌چپ برای کل برنامه */
public class App extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        Locale locale = new Locale("fa", "IR");
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Ui.init(this);
        Reminders.ensureChannel(this);
        Reminders.rescheduleAll(this);
    }
}
