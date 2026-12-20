package com.debtmanager.app;

import android.Manifest;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;

import java.util.ArrayList;
import java.util.List;

/** صفحه تنظیمات */
public class SettingsScreen {

    private final MainActivity a;
    private boolean suppress = false;

    public SettingsScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout page = Ui.page(a);
        final boolean hasPin = LockManager.hasPin(a);
        final boolean bioAvail = LockManager.isBiometricAvailable(a);

        // ---------- زبان، تقویم و واحد پولی ----------
        page.addView(sectionTitle(T.t("زبان، تقویم و واحد پولی"), Help.SETTINGS_GENERAL));
        LinearLayout gen = Ui.card(a);

        LinearLayout gl = Ui.row(a);
        gl.addView(iconBox(R.drawable.ic_info, Col.PRIMARY));
        LinearLayout glc = Ui.col(a);
        LinearLayout.LayoutParams gllp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gllp.setMarginStart(Ui.dp(a, 11));
        glc.setLayoutParams(gllp);
        glc.addView(Ui.text(a, T.t("زبان برنامه"), 13.5f, Col.TEXT, true));
        int langIdx = 0;
        for (int i = 0; i < T.LANG_CODES.length; i++) if (T.LANG_CODES[i].equals(T.lang())) langIdx = i;
        glc.addView(sub(T.LANG_NAMES[langIdx] + " • " + (T.isRtl() ? T.t("راست‌به‌چپ") : T.t("چپ‌به‌راست"))));
        gl.addView(glc);
        TextView langBtn = Ui.outlineButton(a, T.t("تغییر"), Col.PRIMARY);
        Ui.click(langBtn, new Runnable() {
            @Override
            public void run() {
                int cur = 0;
                for (int i = 0; i < T.LANG_CODES.length; i++) if (T.LANG_CODES[i].equals(T.lang())) cur = i;
                Dialogs.list(a, R.drawable.ic_info, Col.PRIMARY, T.t("زبان برنامه"),
                        T.t("زبان و جهت رابط کاربری را انتخاب کنید"), T.LANG_NAMES, cur, new Dialogs.OnPick() {
                            @Override
                            public void onPick(int index) {
                                final String code = T.LANG_CODES[index];
                                if (code.equals(T.lang())) return;
                                T.setLanguage(a, code);
                                T.localizeDefaultCategories(a.db, code);
                                Reminders.rescheduleAll(a);
                                a.recreate();
                            }
                        });
            }
        });
        gl.addView(langBtn);
        gen.addView(gl);

        gen.addView(Ui.space(a, 12));
        gen.addView(Ui.divider(a));
        gen.addView(Ui.space(a, 12));

        LinearLayout gc = Ui.row(a);
        gc.addView(iconBox(R.drawable.ic_calendar, Col.TEAL));
        LinearLayout gcc = Ui.col(a);
        LinearLayout.LayoutParams gclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gclp.setMarginStart(Ui.dp(a, 11));
        gcc.setLayoutParams(gclp);
        gcc.addView(Ui.text(a, T.t("تقویم"), 13.5f, Col.TEXT, true));
        gcc.addView(sub(T.isJalali() ? T.t("شمسی (جلالی)") : T.t("میلادی")));
        gc.addView(gcc);
        TextView calBtn = Ui.outlineButton(a, T.t("تغییر"), Col.TEAL);
        Ui.click(calBtn, new Runnable() {
            @Override
            public void run() {
                int cur = T.isJalali() ? 0 : 1;
                Dialogs.list(a, R.drawable.ic_calendar, Col.TEAL, T.t("تقویم"),
                        T.t("تقویم نمایش تاریخ‌ها را انتخاب کنید"),
                        new String[]{T.t("شمسی (جلالی)"), T.t("میلادی")}, cur, new Dialogs.OnPick() {
                            @Override
                            public void onPick(int index) {
                                T.setCalendar(a, index == 0 ? "jalali" : "gregorian");
                                Reminders.rescheduleAll(a);
                                a.recreate();
                            }
                        });
            }
        });
        gc.addView(calBtn);
        gen.addView(gc);

        gen.addView(Ui.space(a, 12));
        gen.addView(Ui.divider(a));
        gen.addView(Ui.space(a, 12));

        LinearLayout gcu = Ui.row(a);
        gcu.addView(iconBox(R.drawable.ic_wallet, Col.VIOLET));
        LinearLayout gcuc = Ui.col(a);
        LinearLayout.LayoutParams gculp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gculp.setMarginStart(Ui.dp(a, 11));
        gcuc.setLayoutParams(gculp);
        gcuc.addView(Ui.text(a, T.t("واحد پولی"), 13.5f, Col.TEXT, true));
        gcuc.addView(sub(T.currencyName()));
        gcu.addView(gcuc);
        TextView curBtn = Ui.outlineButton(a, T.t("تغییر"), Col.VIOLET);
        Ui.click(curBtn, new Runnable() {
            @Override
            public void run() {
                int cur = 0;
                for (int i = 0; i < T.CUR_CODES.length; i++) if (T.CUR_CODES[i].equals(T.currencyCode())) cur = i;
                Dialogs.list(a, R.drawable.ic_wallet, Col.VIOLET, T.t("واحد پولی"),
                        T.t("واحد پولی نمایش مبالغ را انتخاب کنید (فقط برچسب مبالغ تغییر می‌کند و مبالغ تبدیل نمی‌شوند)"),
                        T.currencyNames(), cur, new Dialogs.OnPick() {
                            @Override
                            public void onPick(int index) {
                                T.setCurrency(a, T.CUR_CODES[index]);
                                a.recreate();
                            }
                        });
            }
        });
        gcu.addView(curBtn);
        gen.addView(gcu);
        page.addView(gen);

        // ---------- امنیت ----------
        page.addView(sectionTitle(T.t("امنیت"), Help.SETTINGS_SECURITY));
        LinearLayout sec = Ui.card(a);

        // رمز عبور
        LinearLayout r1 = Ui.row(a);
        r1.addView(iconBox(R.drawable.ic_lock, Col.PRIMARY));
        LinearLayout c1 = Ui.col(a);
        LinearLayout.LayoutParams c1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c1lp.setMarginStart(Ui.dp(a, 11));
        c1.setLayoutParams(c1lp);
        c1.addView(Ui.text(a, T.t("رمز عبور"), 13.5f, Col.TEXT, true));
        c1.addView(sub(hasPin ? T.t("رمز عبور فعال است") : T.t("برای محافظت از اطلاعات، رمز تعیین کنید")));
        r1.addView(c1);
        TextView pinBtn = Ui.outlineButton(a, hasPin ? T.t("تغییر") : T.t("تعیین"), Col.PRIMARY);
        Ui.click(pinBtn, new Runnable() {
            @Override
            public void run() {
                askCurrentThenNew();
            }
        });
        r1.addView(pinBtn);
        sec.addView(r1);

        sec.addView(Ui.space(a, 12));
        sec.addView(Ui.divider(a));
        sec.addView(Ui.space(a, 12));

        // بیومتریک
        LinearLayout r2 = Ui.row(a);
        r2.addView(iconBox(R.drawable.ic_shield, Col.TEAL));
        LinearLayout c2 = Ui.col(a);
        LinearLayout.LayoutParams c2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c2lp.setMarginStart(Ui.dp(a, 11));
        c2.setLayoutParams(c2lp);
        c2.addView(Ui.text(a, T.t("ورود با اثر انگشت / چهره"), 13.5f, Col.TEXT, true));
        c2.addView(sub(!bioAvail ? T.t("این دستگاه از ورود بیومتریک پشتیبانی نمی‌کند") : !hasPin ? T.t("ابتدا رمز عبور تعیین کنید") : T.t("می‌توانید به‌جای رمز، با اثر انگشت وارد شوید")));
        r2.addView(c2);
        final Switch swBio = new Switch(a);
        swBio.setChecked(bioAvail && hasPin && LockManager.isBiometricEnabled(a));
        swBio.setEnabled(bioAvail && hasPin);
        swBio.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (suppress) return;
                if (isChecked) {
                    LockManager.setBiometricEnabled(a, true);
                    Ui.toast(a, T.t("ورود بیومتریک فعال شد"));
                } else {
                    LockManager.setBiometricEnabled(a, false);
                    Ui.toast(a, T.t("ورود بیومتریک غیرفعال شد"));
                }
            }
        });
        r2.addView(swBio);
        sec.addView(r2);

        sec.addView(Ui.space(a, 12));
        sec.addView(Ui.divider(a));
        sec.addView(Ui.space(a, 12));

        // قفل خودکار
        LinearLayout r3 = Ui.row(a);
        r3.addView(iconBox(R.drawable.ic_lock, Col.VIOLET));
        LinearLayout c3 = Ui.col(a);
        LinearLayout.LayoutParams c3lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c3lp.setMarginStart(Ui.dp(a, 11));
        c3.setLayoutParams(c3lp);
        c3.addView(Ui.text(a, T.t("قفل خودکار هنگام خروج"), 13.5f, Col.TEXT, true));
        c3.addView(sub(!hasPin ? T.t("پس از تعیین رمز فعال می‌شود") : T.t("با رفتن برنامه به پس‌زمینه، دوباره قفل شود")));
        r3.addView(c3);
        final Switch swLock = new Switch(a);
        swLock.setChecked(hasPin && LockManager.isLockOnBg(a));
        swLock.setEnabled(hasPin);
        swLock.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                LockManager.setLockOnBg(a, isChecked);
            }
        });
        r3.addView(swLock);
        sec.addView(r3);

        if (hasPin) {
            sec.addView(Ui.space(a, 12));
            sec.addView(Ui.divider(a));
            sec.addView(Ui.space(a, 12));
            TextView remove = Ui.text(a, T.t("حذف رمز عبور"), 13.5f, Col.RED, true);
            remove.setGravity(Gravity.CENTER);
            Ui.pad(remove, 0, 4, 0, 4);
            Ui.click(remove, new Runnable() {
                @Override
                public void run() {
                    Dialogs.confirm(a, R.drawable.ic_lock, Col.RED, T.t("حذف رمز عبور"),
                            T.t("با حذف رمز، برنامه دیگر با رمز عبور یا اثر انگشت قفل نمی‌شود. ادامه می‌دهید؟"),
                            T.t("حذف رمز"), Col.RED, new Runnable() {
                                @Override
                                public void run() {
                                    LockManager.clearPin(a);
                                    Ui.toast(a, T.t("رمز عبور حذف شد"));
                                    a.refresh();
                                }
                            }, T.t("انصراف"));
                }
            });
            sec.addView(remove);
        }
        page.addView(sec);

        // ---------- یادآوری ----------
        page.addView(sectionTitle(T.t("یادآوری و اعلان‌ها"), Help.SETTINGS_REMINDERS));
        LinearLayout rem = Ui.card(a);

        LinearLayout rr1 = Ui.row(a);
        rr1.addView(iconBox(R.drawable.ic_bell, Col.ORANGE));
        LinearLayout rc1 = Ui.col(a);
        LinearLayout.LayoutParams rc1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rc1lp.setMarginStart(Ui.dp(a, 11));
        rc1.setLayoutParams(rc1lp);
        rc1.addView(Ui.text(a, T.t("یادآوری پیش‌فرض"), 13.5f, Col.TEXT, true));
        rc1.addView(sub(T.t("چند روز قبل از سررسید هر قسط اعلان داده شود")));
        rr1.addView(rc1);
        final int[] daysOpt = {0, 1, 2, 3, 5, 7, 10, 14, 30};
        final String[] daysNames = {T.t("روز سررسید"), T.t("۱ روز قبل"), T.t("۲ روز قبل"), T.t("۳ روز قبل"), T.t("۵ روز قبل"), T.t("۷ روز قبل"), T.t("۱۰ روز قبل"), T.t("۱۴ روز قبل"), T.t("۳۰ روز قبل")};
        final Spinner spDays = Ui.spinner(a, daysNames);
        int cur = Reminders.defaultDays(a);
        int curIdx = 2;
        for (int i = 0; i < daysOpt.length; i++) if (daysOpt[i] == cur) curIdx = i;
        spDays.setSelection(curIdx);
        spDays.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 128), ViewGroup.LayoutParams.WRAP_CONTENT));
        suppress = true;
        spDays.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppress) return;
                Reminders.setDefaultDays(a, daysOpt[position]);
                Reminders.rescheduleAll(a);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spDays.post(new Runnable() {
            @Override
            public void run() {
                suppress = false;
            }
        });
        rr1.addView(spDays);
        rem.addView(rr1);

        rem.addView(Ui.space(a, 12));
        rem.addView(Ui.divider(a));
        rem.addView(Ui.space(a, 12));

        LinearLayout rr2 = Ui.row(a);
        rr2.addView(iconBox(R.drawable.ic_clock, Col.PRIMARY));
        LinearLayout rc2 = Ui.col(a);
        LinearLayout.LayoutParams rc2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rc2lp.setMarginStart(Ui.dp(a, 11));
        rc2.setLayoutParams(rc2lp);
        rc2.addView(Ui.text(a, T.t("ساعت اعلان"), 13.5f, Col.TEXT, true));
        rc2.addView(sub(T.t("اعلان‌ها در این ساعت ارسال می‌شوند")));
        rr2.addView(rc2);
        String timeTxt = Jalali.faNum(String.format(java.util.Locale.US, "%02d:%02d", Reminders.defaultHour(a), Reminders.defaultMinute(a)));
        TextView timeBtn = Ui.outlineButton(a, timeTxt, Col.PRIMARY);
        Ui.click(timeBtn, new Runnable() {
            @Override
            public void run() {
                new TimePickerDialog(a, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        Reminders.setDefaultTime(a, hourOfDay, minute);
                        Reminders.rescheduleAll(a);
                        a.refresh();
                    }
                }, Reminders.defaultHour(a), Reminders.defaultMinute(a), true).show();
            }
        });
        rr2.addView(timeBtn);
        rem.addView(rr2);

        rem.addView(Ui.space(a, 12));
        rem.addView(Ui.divider(a));
        rem.addView(Ui.space(a, 12));

        LinearLayout rr3 = Ui.row(a);
        rr3.addView(iconBox(R.drawable.ic_notif, Col.RED));
        LinearLayout rc3 = Ui.col(a);
        LinearLayout.LayoutParams rc3lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rc3lp.setMarginStart(Ui.dp(a, 11));
        rc3.setLayoutParams(rc3lp);
        final boolean notifOk = notifGranted();
        rc3.addView(Ui.text(a, T.t("اعلان‌های برنامه"), 13.5f, Col.TEXT, true));
        rc3.addView(sub(notifOk ? T.t("اعلان‌ها فعال است") : T.t("برای دریافت یادآوری‌ها، اعلان‌ها را فعال کنید")));
        rr3.addView(rc3);
        TextView notifBtn = Ui.outlineButton(a, notifOk ? T.t("تنظیمات") : T.t("فعال‌سازی"), notifOk ? Col.GRAY : Col.PRIMARY);
        Ui.click(notifBtn, new Runnable() {
            @Override
            public void run() {
                if (!notifGranted() && Build.VERSION.SDK_INT >= 33) {
                    a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, MainActivity.REQ_NOTIF);
                } else {
                    openNotifSettings();
                }
            }
        });
        rr3.addView(notifBtn);
        rem.addView(rr3);
        page.addView(rem);

        // ---------- اقساط صفحه اصلی ----------
        page.addView(sectionTitle(T.t("اقساط صفحه اصلی"), Help.SETTINGS_HOME_INST));
        LinearLayout homeInst = Ui.card(a);
        final int curDays = HomeScreen.days(a);

        // حالت ۱: اقساط موعد گذشته
        LinearLayout hr1 = Ui.row(a);
        hr1.addView(iconBox(R.drawable.ic_list, Col.RED));
        LinearLayout hc1 = Ui.col(a);
        LinearLayout.LayoutParams hc1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hc1lp.setMarginStart(Ui.dp(a, 11));
        hc1.setLayoutParams(hc1lp);
        hc1.addView(Ui.text(a, T.t("اقساط موعد گذشته"), 13.5f, Col.TEXT, true));
        hc1.addView(sub(T.t("نمایش اقساط پرداخت‌نشده با سررسید گذشته در صفحه اصلی")));
        hr1.addView(hc1);
        final Switch swOverdue = new Switch(a);
        swOverdue.setChecked(HomeScreen.showOverdue(a));
        hr1.addView(swOverdue);
        homeInst.addView(hr1);

        homeInst.addView(Ui.space(a, 12));
        homeInst.addView(Ui.divider(a));
        homeInst.addView(Ui.space(a, 12));

        // حالت ۲: اقساط روزهای پیش رو
        LinearLayout hr2 = Ui.row(a);
        hr2.addView(iconBox(R.drawable.ic_calendar, Col.PRIMARY));
        LinearLayout hc2 = Ui.col(a);
        LinearLayout.LayoutParams hc2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hc2lp.setMarginStart(Ui.dp(a, 11));
        hc2.setLayoutParams(hc2lp);
        hc2.addView(Ui.text(a, T.t("اقساط روزهای پیش رو"), 13.5f, Col.TEXT, true));
        hc2.addView(sub(T.t("نمایش اقساط پرداخت‌نشده روزهای آینده در صفحه اصلی")));
        hr2.addView(hc2);
        final Switch swUpcoming = new Switch(a);
        swUpcoming.setChecked(HomeScreen.showUpcoming(a));
        hr2.addView(swUpcoming);
        homeInst.addView(hr2);

        homeInst.addView(Ui.space(a, 12));
        homeInst.addView(Ui.divider(a));
        homeInst.addView(Ui.space(a, 12));

        // تعداد روزهای پیش رو (۱ تا ۳۶۵)
        LinearLayout hr3 = Ui.row(a);
        hr3.addView(iconBox(R.drawable.ic_clock, Col.ORANGE));
        LinearLayout hc3 = Ui.col(a);
        LinearLayout.LayoutParams hc3lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hc3lp.setMarginStart(Ui.dp(a, 11));
        hc3.setLayoutParams(hc3lp);
        final TextView tvDaysSub = sub(Jalali.faNum(curDays) + T.t(" روز آینده"));
        hc3.addView(Ui.text(a, T.t("تعداد روزهای پیش رو"), 13.5f, Col.TEXT, true));
        hc3.addView(tvDaysSub);
        hr3.addView(hc3);
        TextView daysBtn = Ui.outlineButton(a, T.t("تغییر"), Col.ORANGE);
        Ui.click(daysBtn, new Runnable() {
            @Override
            public void run() {
                LinearLayout box = Ui.col(a);
                final android.widget.EditText et = Ui.numberInput(a, "");
                et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
                et.setGravity(Gravity.CENTER);
                et.setTypeface(Ui.BOLD);
                et.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18);
                et.setText(Jalali.faNum(HomeScreen.days(a)));
                et.setSelectAllOnFocus(true);
                box.addView(et);
                Dialogs.form(a, R.drawable.ic_clock, Col.ORANGE, T.t("تعداد روزهای پیش رو"),
                        T.t("عدد بین ۱ تا ۳۶۵ روز را وارد کنید"), box, 0.5f, T.t("ذخیره"), Col.PRIMARY,
                        new Dialogs.OnOk() {
                            @Override
                            public boolean run() {
                                int d = (int) Fmt.parse(et.getText().toString());
                                if (d < HomeScreen.MIN_DAYS || d > HomeScreen.MAX_DAYS) {
                                    String err = T.t("تعداد روز باید بین ۱ تا ۳۶۵ باشد");
                                    et.setError(err);
                                    Ui.toast(a, err);
                                    return false;
                                }
                                HomeScreen.setDays(a, d);
                                tvDaysSub.setText(Jalali.faNum(d) + T.t(" روز آینده"));
                                return true;
                            }
                        }, T.t("انصراف"));
            }
        });
        hr3.addView(daysBtn);
        homeInst.addView(hr3);

        homeInst.addView(Ui.space(a, 12));
        homeInst.addView(Ui.divider(a));
        homeInst.addView(Ui.space(a, 12));

        // نمایش اقساط پرداخت‌شده در بخش «اقساط پیش رو»
        LinearLayout hr4 = Ui.row(a);
        hr4.addView(iconBox(R.drawable.ic_check, Col.GREEN));
        LinearLayout hc4 = Ui.col(a);
        LinearLayout.LayoutParams hc4lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hc4lp.setMarginStart(Ui.dp(a, 11));
        hc4.setLayoutParams(hc4lp);
        hc4.addView(Ui.text(a, T.t("نمایش اقساط پرداخت‌شده"), 13.5f, Col.TEXT, true));
        hc4.addView(sub(T.t("نمایش اقساط پرداخت‌شده در بخش اقساط پیش رو")));
        hr4.addView(hc4);
        final Switch swPaid = new Switch(a);
        swPaid.setChecked(HomeScreen.showPaid(a));
        hr4.addView(swPaid);
        homeInst.addView(hr4);

        // امکان انتخاب هر دو حالت هم‌زمان؛ حداقل یکی باید فعال بماند
        final boolean[] guard = {false};
        swOverdue.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (guard[0]) return;
                if (!isChecked && !HomeScreen.showUpcoming(a)) {
                    guard[0] = true;
                    swOverdue.setChecked(true);
                    guard[0] = false;
                    Ui.toast(a, T.t("حداقل یکی از دو حالت باید فعال باشد"));
                    return;
                }
                HomeScreen.setShowOverdue(a, isChecked);
            }
        });
        swUpcoming.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (guard[0]) return;
                if (!isChecked && !HomeScreen.showOverdue(a)) {
                    guard[0] = true;
                    swUpcoming.setChecked(true);
                    guard[0] = false;
                    Ui.toast(a, T.t("حداقل یکی از دو حالت باید فعال باشد"));
                    return;
                }
                HomeScreen.setShowUpcoming(a, isChecked);
            }
        });
        swPaid.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                HomeScreen.setShowPaid(a, isChecked);
            }
        });
        page.addView(homeInst);

        // ---------- به‌روزرسانی و اطلاع‌رسانی ----------
        page.addView(sectionTitle(T.t("به‌روزرسانی و اطلاع‌رسانی"), Help.SETTINGS_UPDATE));
        LinearLayout upd = Ui.card(a);

        LinearLayout ur1 = Ui.row(a);
        ur1.addView(iconBox(R.drawable.ic_info, Col.PRIMARY));
        LinearLayout uc1 = Ui.col(a);
        LinearLayout.LayoutParams uc1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uc1lp.setMarginStart(Ui.dp(a, 11));
        uc1.setLayoutParams(uc1lp);
        uc1.addView(Ui.text(a, T.t("بررسی به‌روزرسانی"), 13.5f, Col.TEXT, true));
        uc1.addView(sub(T.t("نسخه فعلی: ") + Jalali.faNum(Updater.currentVersionName(a))));
        ur1.addView(uc1);
        TextView checkBtn = Ui.outlineButton(a, T.t("بررسی"), Col.PRIMARY);
        Ui.click(checkBtn, new Runnable() {
            @Override
            public void run() {
                Updater.check(a, true);
            }
        });
        ur1.addView(checkBtn);
        upd.addView(ur1);

        upd.addView(Ui.space(a, 12));
        upd.addView(Ui.divider(a));
        upd.addView(Ui.space(a, 12));

        LinearLayout ur2 = Ui.row(a);
        ur2.addView(iconBox(R.drawable.ic_bell, Col.ORANGE));
        LinearLayout uc2 = Ui.col(a);
        LinearLayout.LayoutParams uc2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uc2lp.setMarginStart(Ui.dp(a, 11));
        uc2.setLayoutParams(uc2lp);
        uc2.addView(Ui.text(a, T.t("اعلان نسخه جدید"), 13.5f, Col.TEXT, true));
        uc2.addView(sub(T.t("در صورت وجود نسخه جدید، اعلان نمایش داده می‌شود")));
        ur2.addView(uc2);
        final Switch swUpd = new Switch(a);
        swUpd.setChecked(Updater.notifyEnabled(a));
        swUpd.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                Updater.setNotifyEnabled(a, isChecked);
            }
        });
        ur2.addView(swUpd);
        upd.addView(ur2);

        upd.addView(Ui.space(a, 12));
        upd.addView(Ui.divider(a));
        upd.addView(Ui.space(a, 12));

        LinearLayout ur3 = Ui.row(a);
        ur3.addView(iconBox(R.drawable.ic_mail, Col.TEAL));
        LinearLayout uc3 = Ui.col(a);
        LinearLayout.LayoutParams uc3lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uc3lp.setMarginStart(Ui.dp(a, 11));
        uc3.setLayoutParams(uc3lp);
        uc3.addView(Ui.text(a, T.t("اطلاع‌رسانی نصب نسخه جدید"), 13.5f, Col.TEXT, true));
        final boolean consent = InstallReport.hasConsent(a);
        int qn = InstallReport.queueCount(a);
        uc3.addView(sub(consent
                ? T.t("فعال است • ") + Jalali.faNum(qn) + T.t(" مورد ذخیره محلی (ارسال در نسخه‌های بعدی)")
                : T.t("غیرفعال • در این نسخه هیچ اطلاعاتی ارسال نمی‌شود")));
        ur3.addView(uc3);
        final Switch swMail = new Switch(a);
        swMail.setChecked(consent);
        swMail.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                InstallReport.setConsent(a, isChecked);
                Ui.toast(a, isChecked ? T.t("رضایت شما ذخیره شد") : T.t("اطلاع‌رسانی غیرفعال شد"));
                a.refresh();
            }
        });
        ur3.addView(swMail);
        upd.addView(ur3);
        page.addView(upd);

        // ---------- تبلیغات و حریم خصوصی ----------
        page.addView(sectionTitle(T.t("تبلیغات و حریم خصوصی"), Help.SETTINGS_ADS));
        LinearLayout adsCard = Ui.card(a);
        LinearLayout ar = Ui.row(a);
        ar.addView(iconBox(R.drawable.ic_shield, Col.TEAL));
        LinearLayout ac = Ui.col(a);
        LinearLayout.LayoutParams aclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        aclp.setMarginStart(Ui.dp(a, 11));
        ac.setLayoutParams(aclp);
        ac.addView(Ui.text(a, T.t("مدیریت رضایت تبلیغات شخصی‌سازی‌شده"), 13.5f, Col.TEXT, true));
        ac.addView(sub(T.t("برای تغییر رضایت تبلیغات شخصی‌سازی‌شده، تنظیمات حریم خصوصی را باز کنید")));
        ar.addView(ac);
        adsCard.addView(ar);
        TextView privacyBtn = Ui.outlineButton(a, T.t("تنظیمات حریم خصوصی"), Col.TEAL);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pblp.topMargin = Ui.dp(a, 12);
        Ui.click(privacyBtn, new Runnable() {
            @Override
            public void run() {
                Ads.showPrivacyOptions(a);
            }
        });
        adsCard.addView(privacyBtn, pblp);
        page.addView(adsCard);

        // ---------- سرفصل‌ها ----------
        page.addView(sectionTitle(T.t("سرفصل‌های بدهی"), Help.SETTINGS_CATEGORIES));
        final List<Category> cats = a.db.categories();
        LinearLayout catCard = Ui.card(a);
        for (int i = 0; i < cats.size(); i++) {
            final Category c = cats.get(i);
            if (i > 0) {
                catCard.addView(Ui.space(a, 8));
                catCard.addView(Ui.divider(a));
                catCard.addView(Ui.space(a, 8));
            }
            LinearLayout r = Ui.row(a);
            View dot = new View(a);
            dot.setBackground(Ui.round(a, c.color, 6));
            dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12)));
            r.addView(dot);
            LinearLayout mid = Ui.col(a);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMarginStart(Ui.dp(a, 10));
            mid.setLayoutParams(mlp);
            mid.addView(Ui.text(a, c.name, 13.5f, Col.TEXT, true));
            int cnt = a.db.countDebtsInCategory(c.id);
            mid.addView(sub(T.t("نوع: ") + c.typeName() + " • " + (cnt > 0 ? Jalali.faNum(cnt) + T.t(" بدهی") : T.t("بدون بدهی"))));
            r.addView(mid);
            FrameLayout edit = miniBtn(R.drawable.ic_edit, Col.PRIMARY);
            Ui.click(edit, new Runnable() {
                @Override
                public void run() {
                    categoryDialog(c);
                }
            });
            r.addView(edit);
            FrameLayout del = miniBtn(R.drawable.ic_trash, Col.RED);
            Ui.click(del, new Runnable() {
                @Override
                public void run() {
                    deleteCategory(c);
                }
            });
            r.addView(del);
            catCard.addView(r);
        }
        catCard.addView(Ui.space(a, 12));
        TextView addCat = Ui.button(a, T.t("+ افزودن سرفصل جدید"), Ui.alpha(Col.PRIMARY, 0.1f), Col.PRIMARY);
        Ui.click(addCat, new Runnable() {
            @Override
            public void run() {
                categoryDialog(null);
            }
        });
        catCard.addView(addCat);
        page.addView(catCard);

        // ---------- داده‌ها ----------
        page.addView(sectionTitle(T.t("داده‌ها"), Help.SETTINGS_DATA));

        // خروجی گرفتن، اشتراک‌گذاری و بارگذاری
        LinearLayout backupCard = Ui.card(a);
        backupCard.addView(cardHeader(T.t("خروجی، اشتراک‌گذاری و بارگذاری بدهی‌ها"),
                T.t("راهنمای خروجی و بارگذاری"), Help.SETTINGS_DATA));
        backupCard.addView(sub(T.t("ذخیره یا اشتراک‌گذاری بدهی‌ها و سرفصل‌ها و بارگذاری مجدد فایل خروجی در همین یا هر گوشی دیگر")));

        TextView expJson = Ui.button(a, T.t("خروجی کامل همه بدهی‌ها و سرفصل‌ها (JSON)"), Col.PRIMARY, Color.WHITE);
        LinearLayout.LayoutParams ejlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ejlp.topMargin = Ui.dp(a, 12);
        Ui.click(expJson, new Runnable() {
            @Override
            public void run() {
                Export.exportBackup(a, a.db);
            }
        });
        backupCard.addView(expJson, ejlp);

        TextView expOne = Ui.outlineButton(a, T.t("خروجی یک بدهی (JSON)"), Col.PRIMARY);
        LinearLayout.LayoutParams eolp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eolp.topMargin = Ui.dp(a, 8);
        Ui.click(expOne, new Runnable() {
            @Override
            public void run() {
                pickDebtForExport();
            }
        });
        backupCard.addView(expOne, eolp);

        TextView expCsv = Ui.outlineButton(a, T.t("خروجی CSV همه اقساط"), Col.TEAL);
        LinearLayout.LayoutParams eclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eclp.topMargin = Ui.dp(a, 8);
        Ui.click(expCsv, new Runnable() {
            @Override
            public void run() {
                Export.exportCsv(a, a.db);
            }
        });
        backupCard.addView(expCsv, eclp);

        TextView shareAll = Ui.outlineButton(a, T.t("اشتراک‌گذاری کل بدهی‌ها (متن)"), Col.PRIMARY);
        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        salp.topMargin = Ui.dp(a, 8);
        Ui.click(shareAll, new Runnable() {
            @Override
            public void run() {
                List<Debt> all = a.db.debts("", 0);
                if (all.isEmpty()) {
                    Ui.toast(a, T.t("بدهی‌ای برای اشتراک‌گذاری وجود ندارد"));
                    return;
                }
                Export.shareText(a, T.t("اشتراک‌گذاری کل بدهی‌ها"), Export.allText(a, all));
            }
        });
        backupCard.addView(shareAll, salp);

        TextView shareCat = Ui.outlineButton(a, T.t("اشتراک‌گذاری بدهی‌های سرفصل‌های خاص (متن)"), Col.VIOLET);
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sclp.topMargin = Ui.dp(a, 8);
        Ui.click(shareCat, new Runnable() {
            @Override
            public void run() {
                pickCategoryForShare();
            }
        });
        backupCard.addView(shareCat, sclp);

        TextView impJson = Ui.outlineButton(a, T.t("بارگذاری بدهی از فایل خروجی (JSON)"), Col.ORANGE);
        LinearLayout.LayoutParams ijlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ijlp.topMargin = Ui.dp(a, 8);
        Ui.click(impJson, new Runnable() {
            @Override
            public void run() {
                a.startImportBackup();
            }
        });
        backupCard.addView(impJson, ijlp);
        page.addView(backupCard);

        page.addView(Ui.space(a, 12));
        LinearLayout dataCard = Ui.card(a);
        LinearLayout dr = Ui.row(a);
        LinearLayout dc = Ui.col(a);
        LinearLayout.LayoutParams dclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dc.setLayoutParams(dclp);
        dc.addView(Ui.text(a, T.t("حذف همه داده‌ها"), 13.5f, Col.RED, true));
        dc.addView(sub(T.t("همه بدهی‌ها، اقساط، سرفصل‌ها، رمز و تنظیمات پاک می‌شوند")));
        dr.addView(dc);
        TextView wipeBtn = Ui.outlineButton(a, T.t("پاکسازی"), Col.RED);
        Ui.click(wipeBtn, new Runnable() {
            @Override
            public void run() {
                Dialogs.confirm(a, R.drawable.ic_trash, Col.RED, T.t("حذف همه داده‌ها"),
                        T.t("تمام بدهی‌ها، اقساط، سرفصل‌ها، رمز عبور و تنظیمات حذف می‌شوند و قابل بازیابی نیستند. ادامه می‌دهید؟"),
                        T.t("بله، همه را حذف کن"), Col.RED, new Runnable() {
                            @Override
                            public void run() {
                                LockManager.wipeAll(a);
                                Reminders.rescheduleAll(a);
                                a.recreate();
                            }
                        }, T.t("انصراف"));
            }
        });
        dr.addView(wipeBtn);
        dataCard.addView(dr);
        page.addView(dataCard);

        // ---------- راهنما و آموزش ----------
        page.addView(sectionTitle(T.t("راهنما و آموزش"), Help.SETTINGS_TOUR));
        LinearLayout guideCard = Ui.card(a);
        guideCard.addView(cardHeader(T.t("تور معرفی برنامه"), T.t("راهنمای تور معرفی"), Help.SETTINGS_TOUR));
        guideCard.addView(sub(T.t("در اولین اجرا، بخش‌های مختلف برنامه در قالب یک تور کوتاه معرفی می‌شود. می‌توانید هر زمان آن را دوباره ببینید.")));
        TextView tourBtn = Ui.button(a, T.t("نمایش دوباره تور معرفی برنامه"), Ui.alpha(Col.PRIMARY, 0.1f), Col.PRIMARY);
        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tblp.topMargin = Ui.dp(a, 12);
        Ui.click(tourBtn, new Runnable() {
            @Override
            public void run() {
                Tour.start(a);
            }
        });
        guideCard.addView(tourBtn, tblp);
        page.addView(guideCard);

        TextView ver = Ui.text(a, T.t("مدیریت بدهی • نسخه ") + Jalali.faNum(Updater.currentVersionName(a)), 11, Col.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        Ui.pad(ver, 0, 24, 0, 0);
        page.addView(ver);
        return Ui.scroll(a, page);
    }

    // ---------------- خروجی و اشتراک‌گذاری ----------------

    /** انتخاب یک بدهی برای گرفتن خروجی JSON */
    private void pickDebtForExport() {
        final List<Debt> debts = a.db.debts("", 0);
        if (debts.isEmpty()) {
            Ui.toast(a, T.t("بدهی‌ای برای خروجی گرفتن وجود ندارد"));
            return;
        }
        String[] items = new String[debts.size()];
        for (int i = 0; i < debts.size(); i++) {
            Debt d = debts.get(i);
            items[i] = d.title + "\n" + d.categoryName + " • " + Fmt.money(d.total);
        }
        Dialogs.list(a, R.drawable.ic_share, Col.PRIMARY, T.t("انتخاب بدهی برای خروجی JSON"),
                T.t("فایل JSON فقط برای بدهی انتخاب‌شده ساخته می‌شود"), items, -1, new Dialogs.OnPick() {
                    @Override
                    public void onPick(int index) {
                        Export.exportBackup(a, a.db, debts.get(index).id);
                    }
                });
    }

    /**
     * انتخاب یک یا چند سرفصل برای اشتراک‌گذاری متنی بدهی‌های آن‌ها.
     * دیالوگ سفارشی راست‌چین با ردیف‌های کارتی، دایره انتخاب، انتخاب همه و شمارنده انتخاب‌ها.
     */
    private void pickCategoryForShare() {
        final List<Category> cats = a.db.categories();
        if (cats.isEmpty()) {
            Ui.toast(a, T.t("سرفصلی وجود ندارد"));
            return;
        }
        final int n = cats.size();
        final boolean[] selected = new boolean[n];
        final int[] counts = new int[n];
        int withDebt = 0;
        for (int i = 0; i < n; i++) {
            counts[i] = a.db.countDebtsInCategory(cats.get(i).id);
            if (counts[i] > 0) withDebt++;
        }
        if (withDebt == 0) {
            Ui.toast(a, T.t("هنوز بدهی‌ای ثبت نشده است؛ ابتدا بدهی ثبت کنید"));
            return;
        }

        // ---------- قاب اصلی دیالوگ (کارت سفید گردگوشه، راست‌چین) ----------
        final LinearLayout box = Ui.col(a);
        box.setLayoutDirection(T.dir());
        box.setBackground(Ui.round(a, Color.WHITE, 24));
        Ui.pad(box, 18, 16, 18, 14);

        // هدر: آیکون + عنوان راست‌چین + توضیح
        LinearLayout header = Ui.row(a);
        FrameLayout hIcon = new FrameLayout(a);
        hIcon.setBackground(Ui.gradient(a, Col.PRIMARY, Col.PURPLE, 15));
        hIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));
        hIcon.addView(Ui.icon(a, R.drawable.ic_share, Color.WHITE, 22),
                new FrameLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22), Gravity.CENTER));
        header.addView(hIcon);

        LinearLayout hcol = Ui.col(a);
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hclp.setMarginStart(Ui.dp(a, 12));
        hcol.setLayoutParams(hclp);
        TextView title = Ui.text(a, T.t("انتخاب سرفصل برای اشتراک‌گذاری"), 15.5f, Col.TEXT, true);
        title.setGravity(Gravity.START);
        title.setTextDirection(T.textDir());
        hcol.addView(title);
        TextView subtitle = Ui.text(a, T.t("می‌توانید یک یا چند سرفصل را انتخاب کنید؛ گزارش متنی بدهی‌های آن‌ها یکجا به اشتراک گذاشته می‌شود."), 11, Col.MUTED, false);
        subtitle.setGravity(Gravity.START);
        subtitle.setTextDirection(T.textDir());
        Ui.pad(subtitle, 0, 5, 0, 0);
        hcol.addView(subtitle);
        header.addView(hcol);
        box.addView(header);

        // ---------- نوار ابزار: شمارنده + دکمه انتخاب همه ----------
        LinearLayout tools = Ui.row(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 14);
        final TextView countTv = Ui.text(a, "", 11.5f, Col.MUTED, false);
        countTv.setGravity(Gravity.START);
        countTv.setTextDirection(T.textDir());
        countTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tools.addView(countTv);
        final TextView selAll = Ui.text(a, T.t("انتخاب همه"), 11.5f, Col.PRIMARY, true);
        selAll.setGravity(Gravity.CENTER);
        selAll.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.10f), 12));
        Ui.pad(selAll, 12, 7, 12, 7);
        selAll.setTextDirection(T.textDir());
        tools.addView(selAll);
        box.addView(tools, tlp);

        // ---------- فهرست سرفصل‌ها ----------
        final LinearLayout list = Ui.col(a);
        Ui.pad(list, 2, 8, 2, 6);
        final ScrollView sv = new ScrollView(a);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 6);
        box.addView(sv, slp);

        final Runnable[] render = new Runnable[1];
        render[0] = new Runnable() {
            @Override
            public void run() {
                list.removeAllViews();
                int selCats = 0, selDebts = 0;
                boolean allSelected = true;
                for (int i = 0; i < n; i++) {
                    final Category c = cats.get(i);
                    final int idx = i;
                    final boolean has = counts[i] > 0;
                    final boolean sel = selected[i];
                    if (sel) {
                        selCats++;
                        selDebts += counts[i];
                    }
                    if (has && !sel) allSelected = false;

                    LinearLayout r = Ui.row(a);
                    r.setBackground(sel
                            ? Ui.roundStroke(a, Ui.alpha(Col.PRIMARY, 0.09f), Col.PRIMARY, 1.6f, 15)
                            : Ui.round(a, has ? Col.SOFT : 0xFFF7F8FB, 15));
                    Ui.pad(r, 12, 10, 12, 10);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    if (i > 0) rlp.topMargin = Ui.dp(a, 8);

                    View dot = new View(a);
                    dot.setBackground(Ui.round(a, has ? c.color : Col.LINE, 6));
                    dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12)));
                    r.addView(dot);

                    LinearLayout mid = Ui.col(a);
                    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    mlp.setMarginStart(Ui.dp(a, 10));
                    mid.setLayoutParams(mlp);
                    TextView nm = Ui.text(a, c.name, 13.5f, has ? Col.TEXT : Col.MUTED, sel);
                    nm.setGravity(Gravity.START);
                    nm.setTextDirection(T.textDir());
                    mid.addView(nm);
                    TextView st = Ui.text(a, T.t("نوع: ") + c.typeName() + " • " + (has ? Jalali.faNum(counts[i]) + T.t(" بدهی") : T.t("بدون بدهی")),
                            10.5f, has ? Col.MUTED : 0xFFA9B2C3, false);
                    st.setGravity(Gravity.START);
                    st.setTextDirection(T.textDir());
                    Ui.pad(st, 0, 4, 0, 0);
                    mid.addView(st);
                    r.addView(mid);

                    // دایره انتخاب (چندتایی)
                    FrameLayout ck = new FrameLayout(a);
                    ck.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 25), Ui.dp(a, 25)));
                    ck.setBackground(sel
                            ? Ui.round(a, Col.PRIMARY, 13)
                            : Ui.roundStroke(a, Color.WHITE, has ? 0xFFCBD3E1 : 0xFFE2E6EE, 1.6f, 13));
                    if (sel) {
                        ck.addView(Ui.icon(a, R.drawable.ic_check, Color.WHITE, 15),
                                new FrameLayout.LayoutParams(Ui.dp(a, 15), Ui.dp(a, 15), Gravity.CENTER));
                    }
                    r.addView(ck);

                    if (has) {
                        Ui.click(r, new Runnable() {
                            @Override
                            public void run() {
                                selected[idx] = !selected[idx];
                                render[0].run();
                            }
                        });
                    }
                    list.addView(r, rlp);
                }

                if (selCats == 0) {
                    countTv.setText(T.t("هیچ سرفصلی انتخاب نشده است"));
                } else {
                    countTv.setText(Jalali.faNum(selCats) + T.t(" سرفصل • ") + Jalali.faNum(selDebts) + T.t(" بدهی انتخاب شده"));
                }
                selAll.setText(allSelected ? T.t("لغو انتخاب همه") : T.t("انتخاب همه"));
            }
        };
        Ui.click(selAll, new Runnable() {
            @Override
            public void run() {
                boolean allSelected = true;
                for (int i = 0; i < n; i++) if (counts[i] > 0 && !selected[i]) allSelected = false;
                for (int i = 0; i < n; i++) selected[i] = counts[i] > 0 && !allSelected;
                render[0].run();
            }
        });

        // ---------- دکمه‌های پایین ----------
        LinearLayout actions = Ui.row(a);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(a, 12);
        final TextView shareBtn = Ui.button(a, T.t("اشتراک‌گذاری"), Col.PRIMARY, Color.WHITE);
        shareBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
        final TextView cancelBtn = Ui.outlineButton(a, T.t("انصراف"), Col.GRAY);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginStart(Ui.dp(a, 8));
        cancelBtn.setLayoutParams(clp);
        actions.addView(shareBtn);
        actions.addView(cancelBtn);
        box.addView(actions, alp);

        final AlertDialog dlg = new AlertDialog.Builder(a).setView(box).create();
        Ui.click(cancelBtn, new Runnable() {
            @Override
            public void run() {
                dlg.dismiss();
            }
        });
        Ui.click(shareBtn, new Runnable() {
            @Override
            public void run() {
                final List<Long> ids = new ArrayList<>();
                final List<String> names = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    if (selected[i]) {
                        ids.add(cats.get(i).id);
                        names.add(cats.get(i).name);
                    }
                }
                if (ids.isEmpty()) {
                    Ui.toast(a, T.t("حداقل یک سرفصل را انتخاب کنید"));
                    return;
                }
                List<Debt> merged = new ArrayList<>();
                for (long id : ids) merged.addAll(a.db.debts("", id));
                if (merged.isEmpty()) {
                    Ui.toast(a, T.t("در سرفصل‌های انتخاب‌شده بدهی‌ای وجود ندارد"));
                    return;
                }
                dlg.dismiss();
                String heading;
                String shareTitle;
                if (names.size() == 1) {
                    heading = T.t("سرفصل «") + names.get(0) + "»";
                    shareTitle = T.t("اشتراک‌گذاری بدهی‌های سرفصل «") + names.get(0) + "»";
                } else {
                    StringBuilder nb = new StringBuilder();
                    for (int k = 0; k < names.size(); k++) {
                        if (k > 0) nb.append(T.t("، "));
                        nb.append("«").append(names.get(k)).append("»");
                    }
                    heading = T.t("سرفصل‌های ") + nb;
                    shareTitle = T.t("اشتراک‌گذاری بدهی‌های ") + Jalali.faNum(names.size()) + T.t(" سرفصل");
                }
                Export.shareText(a, shareTitle, Export.allText(a, merged, heading));
            }
        });

        render[0].run();
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(T.dir());
        }
        box.post(new Runnable() {
            @Override
            public void run() {
                int max = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.42f);
                if (list.getHeight() > max) {
                    ViewGroup.LayoutParams lp = sv.getLayoutParams();
                    lp.height = max;
                    sv.setLayoutParams(lp);
                }
            }
        });
    }

    private boolean notifGranted() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void openNotifSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            a.startActivity(i);
        } catch (Throwable t) {
            try {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + a.getPackageName())));
            } catch (Throwable ignored) {
            }
        }
    }

    /** عنوان بخش تنظیمات همراه با آیکون راهنمای همان بخش */
    private LinearLayout sectionTitle(String s, String helpBody) {
        LinearLayout r = Ui.row(a);
        Ui.pad(r, 4, 16, 0, 4);
        TextView t = Ui.text(a, s, 13.5f, Col.TEXT, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, s + T.t(" — راهنما"), helpBody));
        return r;
    }

    /** عنوان کارت به همراه آیکون راهنما */
    private LinearLayout cardHeader(String title, String helpTitle, String helpBody) {
        LinearLayout r = Ui.row(a);
        TextView t = Ui.text(a, title, 13.5f, Col.TEXT, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 28, helpTitle, helpBody));
        return r;
    }

    private TextView sub(String s) {
        TextView t = Ui.text(a, s, 11, Col.MUTED, false);
        Ui.pad(t, 0, 4, 0, 0);
        return t;
    }

    private FrameLayout iconBox(int res, int color) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(Ui.round(a, Ui.alpha(color, 0.12f), 12));
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        f.addView(Ui.icon(a, res, color, 20), new FrameLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20), Gravity.CENTER));
        return f;
    }

    private FrameLayout miniBtn(int res, int color) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(Ui.round(a, Ui.alpha(color, 0.08f), 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36));
        lp.setMarginStart(Ui.dp(a, 6));
        f.setLayoutParams(lp);
        f.addView(Ui.icon(a, res, color, 18), new FrameLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18), Gravity.CENTER));
        return f;
    }

    // ---------------- رمز عبور ----------------

    private void askCurrentThenNew() {
        if (!LockManager.hasPin(a)) {
            newPinDialog(false);
            return;
        }
        final EditText et = Ui.input(a, T.t("رمز فعلی"));
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        final AlertDialog[] holder = new AlertDialog[1];
        holder[0] = Dialogs.form(a, R.drawable.ic_lock, Col.PRIMARY, T.t("تغییر رمز عبور"),
                T.t("ابتدا رمز فعلی را وارد کنید"), et, 0.40f, T.t("ادامه"), Col.PRIMARY,
                new Dialogs.OnOk() {
                    @Override
                    public boolean run() {
                        if (LockManager.verify(a, et.getText().toString().trim())) {
                            holder[0].dismiss();
                            newPinDialog(false);
                        } else {
                            et.setError(T.t("رمز فعلی نادرست است"));
                            et.setText("");
                        }
                        return false;
                    }
                }, T.t("انصراف"));
    }

    private void newPinDialog(final boolean enableBio) {
        LinearLayout box = Ui.col(a);
        final EditText p1 = Ui.input(a, T.t("رمز جدید (۴ تا ۶ رقم)"));
        p1.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        final EditText p2 = Ui.input(a, T.t("تکرار رمز جدید"));
        p2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p2.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        box.addView(p1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, 10);
        box.addView(p2, lp);
        Dialogs.form(a, R.drawable.ic_lock, Col.PRIMARY,
                LockManager.hasPin(a) ? T.t("تغییر رمز عبور") : T.t("تعیین رمز عبور"),
                T.t("رمز عبور باید عددی و بین ۴ تا ۶ رقم باشد"), box, 0.45f, T.t("ذخیره"), Col.PRIMARY,
                new Dialogs.OnOk() {
                    @Override
                    public boolean run() {
                        String s1 = p1.getText().toString().trim();
                        String s2 = p2.getText().toString().trim();
                        if (s1.length() < 4 || s1.length() > 6) {
                            p1.setError(T.t("رمز باید بین ۴ تا ۶ رقم باشد"));
                            return false;
                        }
                        if (!s1.equals(s2)) {
                            p2.setError(T.t("تکرار رمز مطابقت ندارد"));
                            return false;
                        }
                        LockManager.setPin(a, s1);
                        if (enableBio) LockManager.setBiometricEnabled(a, true);
                        Ui.toast(a, T.t("رمز عبور ذخیره شد"));
                        a.refresh();
                        return true;
                    }
                }, T.t("انصراف"));
    }

    // ---------------- سرفصل‌ها ----------------

    private void deleteCategory(final Category c) {
        List<Category> cats = a.db.categories();
        if (cats.size() <= 1) {
            Ui.toast(a, T.t("حداقل یک سرفصل باید باقی بماند"));
            return;
        }
        int cnt = a.db.countDebtsInCategory(c.id);
        String msg = cnt > 0
                ? Jalali.faNum(cnt) + T.t(" بدهی در این سرفصل وجود دارد؛ با حذف آن، این بدهی‌ها به اولین سرفصل دیگر منتقل می‌شوند. ادامه می‌دهید؟")
                : T.t("آیا سرفصل «") + c.name + T.t("» حذف شود؟");
        Dialogs.confirm(a, R.drawable.ic_trash, Col.RED, T.t("حذف سرفصل"), msg,
                T.t("حذف"), Col.RED, new Runnable() {
                    @Override
                    public void run() {
                        a.db.deleteCategory(c.id);
                        a.refresh();
                    }
                }, T.t("انصراف"));
    }

    private void categoryDialog(final Category cat) {
        CategoryEditor.show(a, a.db, cat, new CategoryEditor.OnSaved() {
            @Override
            public void onSaved(Category c) {
                a.refresh();
            }
        });
    }
}
