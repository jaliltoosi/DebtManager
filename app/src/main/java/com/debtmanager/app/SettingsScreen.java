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

        // ---------- امنیت ----------
        page.addView(sectionTitle("امنیت", Help.SETTINGS_SECURITY));
        LinearLayout sec = Ui.card(a);

        // رمز عبور
        LinearLayout r1 = Ui.row(a);
        r1.addView(iconBox(R.drawable.ic_lock, Col.PRIMARY));
        LinearLayout c1 = Ui.col(a);
        LinearLayout.LayoutParams c1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c1lp.setMarginStart(Ui.dp(a, 11));
        c1.setLayoutParams(c1lp);
        c1.addView(Ui.text(a, "رمز عبور", 13.5f, Col.TEXT, true));
        c1.addView(sub(hasPin ? "رمز عبور فعال است" : "برای محافظت از اطلاعات، رمز تعیین کنید"));
        r1.addView(c1);
        TextView pinBtn = Ui.outlineButton(a, hasPin ? "تغییر" : "تعیین", Col.PRIMARY);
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
        c2.addView(Ui.text(a, "ورود با اثر انگشت / چهره", 13.5f, Col.TEXT, true));
        c2.addView(sub(!bioAvail ? "این دستگاه از ورود بیومتریک پشتیبانی نمی‌کند" : !hasPin ? "ابتدا رمز عبور تعیین کنید" : "می‌توانید به‌جای رمز، با اثر انگشت وارد شوید"));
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
                    Ui.toast(a, "ورود بیومتریک فعال شد");
                } else {
                    LockManager.setBiometricEnabled(a, false);
                    Ui.toast(a, "ورود بیومتریک غیرفعال شد");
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
        c3.addView(Ui.text(a, "قفل خودکار هنگام خروج", 13.5f, Col.TEXT, true));
        c3.addView(sub(!hasPin ? "پس از تعیین رمز فعال می‌شود" : "با رفتن برنامه به پس‌زمینه، دوباره قفل شود"));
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
            TextView remove = Ui.text(a, "حذف رمز عبور", 13.5f, Col.RED, true);
            remove.setGravity(Gravity.CENTER);
            Ui.pad(remove, 0, 4, 0, 4);
            Ui.click(remove, new Runnable() {
                @Override
                public void run() {
                    new AlertDialog.Builder(a)
                            .setTitle("حذف رمز عبور")
                            .setMessage("با حذف رمز، برنامه دیگر با رمز عبور یا اثر انگشت قفل نمی‌شود. ادامه می‌دهید؟")
                            .setPositiveButton("حذف رمز", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    LockManager.clearPin(a);
                                    Ui.toast(a, "رمز عبور حذف شد");
                                    a.refresh();
                                }
                            })
                            .setNegativeButton("انصراف", null)
                            .show();
                }
            });
            sec.addView(remove);
        }
        page.addView(sec);

        // ---------- یادآوری ----------
        page.addView(sectionTitle("یادآوری و اعلان‌ها", Help.SETTINGS_REMINDERS));
        LinearLayout rem = Ui.card(a);

        LinearLayout rr1 = Ui.row(a);
        rr1.addView(iconBox(R.drawable.ic_bell, Col.ORANGE));
        LinearLayout rc1 = Ui.col(a);
        LinearLayout.LayoutParams rc1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rc1lp.setMarginStart(Ui.dp(a, 11));
        rc1.setLayoutParams(rc1lp);
        rc1.addView(Ui.text(a, "یادآوری پیش‌فرض", 13.5f, Col.TEXT, true));
        rc1.addView(sub("چند روز قبل از سررسید هر قسط اعلان داده شود"));
        rr1.addView(rc1);
        final int[] daysOpt = {0, 1, 2, 3, 5, 7, 10, 14, 30};
        final String[] daysNames = {"روز سررسید", "۱ روز قبل", "۲ روز قبل", "۳ روز قبل", "۵ روز قبل", "۷ روز قبل", "۱۰ روز قبل", "۱۴ روز قبل", "۳۰ روز قبل"};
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
        rc2.addView(Ui.text(a, "ساعت اعلان", 13.5f, Col.TEXT, true));
        rc2.addView(sub("اعلان‌ها در این ساعت ارسال می‌شوند"));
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
        rc3.addView(Ui.text(a, "اعلان‌های برنامه", 13.5f, Col.TEXT, true));
        rc3.addView(sub(notifOk ? "اعلان‌ها فعال است" : "برای دریافت یادآوری‌ها، اعلان‌ها را فعال کنید"));
        rr3.addView(rc3);
        TextView notifBtn = Ui.outlineButton(a, notifOk ? "تنظیمات" : "فعال‌سازی", notifOk ? Col.GRAY : Col.PRIMARY);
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

        // ---------- سرفصل‌ها ----------
        page.addView(sectionTitle("سرفصل‌های بدهی", Help.SETTINGS_CATEGORIES));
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
            mid.addView(sub("نوع: " + c.typeName() + " • " + (cnt > 0 ? Jalali.faNum(cnt) + " بدهی" : "بدون بدهی")));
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
        TextView addCat = Ui.button(a, "+ افزودن سرفصل جدید", Ui.alpha(Col.PRIMARY, 0.1f), Col.PRIMARY);
        Ui.click(addCat, new Runnable() {
            @Override
            public void run() {
                categoryDialog(null);
            }
        });
        catCard.addView(addCat);
        page.addView(catCard);

        // ---------- داده‌ها ----------
        page.addView(sectionTitle("داده‌ها", Help.SETTINGS_DATA));

        // خروجی گرفتن، اشتراک‌گذاری و بارگذاری
        LinearLayout backupCard = Ui.card(a);
        backupCard.addView(cardHeader("خروجی، اشتراک‌گذاری و بارگذاری بدهی‌ها",
                "راهنمای خروجی و بارگذاری", Help.SETTINGS_DATA));
        backupCard.addView(sub("ذخیره یا اشتراک‌گذاری بدهی‌ها و سرفصل‌ها و بارگذاری مجدد فایل خروجی در همین یا هر گوشی دیگر"));

        TextView expJson = Ui.button(a, "خروجی کامل همه بدهی‌ها و سرفصل‌ها (JSON)", Col.PRIMARY, Color.WHITE);
        LinearLayout.LayoutParams ejlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ejlp.topMargin = Ui.dp(a, 12);
        Ui.click(expJson, new Runnable() {
            @Override
            public void run() {
                Export.exportBackup(a, a.db);
            }
        });
        backupCard.addView(expJson, ejlp);

        TextView expOne = Ui.outlineButton(a, "خروجی یک بدهی (JSON)", Col.PRIMARY);
        LinearLayout.LayoutParams eolp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eolp.topMargin = Ui.dp(a, 8);
        Ui.click(expOne, new Runnable() {
            @Override
            public void run() {
                pickDebtForExport();
            }
        });
        backupCard.addView(expOne, eolp);

        TextView expCsv = Ui.outlineButton(a, "خروجی CSV همه اقساط", Col.TEAL);
        LinearLayout.LayoutParams eclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eclp.topMargin = Ui.dp(a, 8);
        Ui.click(expCsv, new Runnable() {
            @Override
            public void run() {
                Export.exportCsv(a, a.db);
            }
        });
        backupCard.addView(expCsv, eclp);

        TextView shareAll = Ui.outlineButton(a, "اشتراک‌گذاری کل بدهی‌ها (متن)", Col.PRIMARY);
        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        salp.topMargin = Ui.dp(a, 8);
        Ui.click(shareAll, new Runnable() {
            @Override
            public void run() {
                List<Debt> all = a.db.debts("", 0);
                if (all.isEmpty()) {
                    Ui.toast(a, "بدهی‌ای برای اشتراک‌گذاری وجود ندارد");
                    return;
                }
                Export.shareText(a, "اشتراک‌گذاری کل بدهی‌ها", Export.allText(a, all));
            }
        });
        backupCard.addView(shareAll, salp);

        TextView shareCat = Ui.outlineButton(a, "اشتراک‌گذاری بدهی‌های سرفصل‌های خاص (متن)", Col.VIOLET);
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sclp.topMargin = Ui.dp(a, 8);
        Ui.click(shareCat, new Runnable() {
            @Override
            public void run() {
                pickCategoryForShare();
            }
        });
        backupCard.addView(shareCat, sclp);

        TextView impJson = Ui.outlineButton(a, "بارگذاری بدهی از فایل خروجی (JSON)", Col.ORANGE);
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
        dc.addView(Ui.text(a, "حذف همه داده‌ها", 13.5f, Col.RED, true));
        dc.addView(sub("همه بدهی‌ها، اقساط، سرفصل‌ها، رمز و تنظیمات پاک می‌شوند"));
        dr.addView(dc);
        TextView wipeBtn = Ui.outlineButton(a, "پاکسازی", Col.RED);
        Ui.click(wipeBtn, new Runnable() {
            @Override
            public void run() {
                new AlertDialog.Builder(a)
                        .setTitle("حذف همه داده‌ها")
                        .setMessage("تمام بدهی‌ها، اقساط، سرفصل‌ها، رمز عبور و تنظیمات حذف می‌شوند و قابل بازیابی نیستند. ادامه می‌دهید؟")
                        .setPositiveButton("بله، همه را حذف کن", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                LockManager.wipeAll(a);
                                Reminders.rescheduleAll(a);
                                a.recreate();
                            }
                        })
                        .setNegativeButton("انصراف", null)
                        .show();
            }
        });
        dr.addView(wipeBtn);
        dataCard.addView(dr);
        page.addView(dataCard);

        // ---------- راهنما و آموزش ----------
        page.addView(sectionTitle("راهنما و آموزش", Help.SETTINGS_TOUR));
        LinearLayout guideCard = Ui.card(a);
        guideCard.addView(cardHeader("تور معرفی برنامه", "راهنمای تور معرفی", Help.SETTINGS_TOUR));
        guideCard.addView(sub("در اولین اجرا، بخش‌های مختلف برنامه در قالب یک تور کوتاه معرفی می‌شود. می‌توانید هر زمان آن را دوباره ببینید."));
        TextView tourBtn = Ui.button(a, "نمایش دوباره تور معرفی برنامه", Ui.alpha(Col.PRIMARY, 0.1f), Col.PRIMARY);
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

        TextView ver = Ui.text(a, "مدیریت بدهی • نسخه " + Jalali.faNum("1.2.1"), 11, Col.MUTED, false);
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
            Ui.toast(a, "بدهی‌ای برای خروجی گرفتن وجود ندارد");
            return;
        }
        String[] items = new String[debts.size()];
        for (int i = 0; i < debts.size(); i++) {
            Debt d = debts.get(i);
            items[i] = d.title + "\n" + d.categoryName + " • " + Fmt.money(d.total);
        }
        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("انتخاب بدهی برای خروجی JSON")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Export.exportBackup(a, a.db, debts.get(which).id);
                    }
                })
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        if (dlg.getWindow() != null) dlg.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    /**
     * انتخاب یک یا چند سرفصل برای اشتراک‌گذاری متنی بدهی‌های آن‌ها.
     * دیالوگ سفارشی راست‌چین با ردیف‌های کارتی، دایره انتخاب، انتخاب همه و شمارنده انتخاب‌ها.
     */
    private void pickCategoryForShare() {
        final List<Category> cats = a.db.categories();
        if (cats.isEmpty()) {
            Ui.toast(a, "سرفصلی وجود ندارد");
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
            Ui.toast(a, "هنوز بدهی‌ای ثبت نشده است؛ ابتدا بدهی ثبت کنید");
            return;
        }

        // ---------- قاب اصلی دیالوگ (کارت سفید گردگوشه، راست‌چین) ----------
        final LinearLayout box = Ui.col(a);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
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
        TextView title = Ui.text(a, "انتخاب سرفصل برای اشتراک‌گذاری", 15.5f, Col.TEXT, true);
        title.setGravity(Gravity.RIGHT);
        title.setTextDirection(View.TEXT_DIRECTION_RTL);
        hcol.addView(title);
        TextView subtitle = Ui.text(a, "می‌توانید یک یا چند سرفصل را انتخاب کنید؛ گزارش متنی بدهی‌های آن‌ها یکجا به اشتراک گذاشته می‌شود.", 11, Col.MUTED, false);
        subtitle.setGravity(Gravity.RIGHT);
        subtitle.setTextDirection(View.TEXT_DIRECTION_RTL);
        Ui.pad(subtitle, 0, 5, 0, 0);
        hcol.addView(subtitle);
        header.addView(hcol);
        box.addView(header);

        // ---------- نوار ابزار: شمارنده + دکمه انتخاب همه ----------
        LinearLayout tools = Ui.row(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 14);
        final TextView countTv = Ui.text(a, "", 11.5f, Col.MUTED, false);
        countTv.setGravity(Gravity.RIGHT);
        countTv.setTextDirection(View.TEXT_DIRECTION_RTL);
        countTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tools.addView(countTv);
        final TextView selAll = Ui.text(a, "انتخاب همه", 11.5f, Col.PRIMARY, true);
        selAll.setGravity(Gravity.CENTER);
        selAll.setBackground(Ui.round(a, Ui.alpha(Col.PRIMARY, 0.10f), 12));
        Ui.pad(selAll, 12, 7, 12, 7);
        selAll.setTextDirection(View.TEXT_DIRECTION_RTL);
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
                    nm.setGravity(Gravity.RIGHT);
                    nm.setTextDirection(View.TEXT_DIRECTION_RTL);
                    mid.addView(nm);
                    TextView st = Ui.text(a, "نوع: " + c.typeName() + " • " + (has ? Jalali.faNum(counts[i]) + " بدهی" : "بدون بدهی"),
                            10.5f, has ? Col.MUTED : 0xFFA9B2C3, false);
                    st.setGravity(Gravity.RIGHT);
                    st.setTextDirection(View.TEXT_DIRECTION_RTL);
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
                    countTv.setText("هیچ سرفصلی انتخاب نشده است");
                } else {
                    countTv.setText(Jalali.faNum(selCats) + " سرفصل • " + Jalali.faNum(selDebts) + " بدهی انتخاب شده");
                }
                selAll.setText(allSelected ? "لغو انتخاب همه" : "انتخاب همه");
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
        final TextView shareBtn = Ui.button(a, "اشتراک‌گذاری", Col.PRIMARY, Color.WHITE);
        shareBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
        final TextView cancelBtn = Ui.outlineButton(a, "انصراف", Col.GRAY);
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
                    Ui.toast(a, "حداقل یک سرفصل را انتخاب کنید");
                    return;
                }
                List<Debt> merged = new ArrayList<>();
                for (long id : ids) merged.addAll(a.db.debts("", id));
                if (merged.isEmpty()) {
                    Ui.toast(a, "در سرفصل‌های انتخاب‌شده بدهی‌ای وجود ندارد");
                    return;
                }
                dlg.dismiss();
                String heading;
                String shareTitle;
                if (names.size() == 1) {
                    heading = "سرفصل «" + names.get(0) + "»";
                    shareTitle = "اشتراک‌گذاری بدهی‌های سرفصل «" + names.get(0) + "»";
                } else {
                    StringBuilder nb = new StringBuilder();
                    for (int k = 0; k < names.size(); k++) {
                        if (k > 0) nb.append("، ");
                        nb.append("«").append(names.get(k)).append("»");
                    }
                    heading = "سرفصل‌های " + nb;
                    shareTitle = "اشتراک‌گذاری بدهی‌های " + Jalali.faNum(names.size()) + " سرفصل";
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
            w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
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
        r.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, s + " — راهنما", helpBody));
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
        final EditText et = Ui.input(a, "رمز فعلی");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        LinearLayout box = Ui.col(a);
        Ui.pad(box, 22, 8, 22, 0);
        box.addView(et);
        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("تغییر رمز عبور")
                .setMessage("ابتدا رمز فعلی را وارد کنید")
                .setView(box)
                .setPositiveButton("ادامه", null)
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (LockManager.verify(a, et.getText().toString().trim())) {
                    dlg.dismiss();
                    newPinDialog(false);
                } else {
                    et.setError("رمز فعلی نادرست است");
                    et.setText("");
                }
            }
        });
    }

    private void newPinDialog(final boolean enableBio) {
        LinearLayout box = Ui.col(a);
        Ui.pad(box, 22, 8, 22, 0);
        final EditText p1 = Ui.input(a, "رمز جدید (۴ تا ۶ رقم)");
        p1.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        final EditText p2 = Ui.input(a, "تکرار رمز جدید");
        p2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p2.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        box.addView(p1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, 10);
        box.addView(p2, lp);
        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(LockManager.hasPin(a) ? "تغییر رمز عبور" : "تعیین رمز عبور")
                .setMessage("رمز عبور باید عددی و بین ۴ تا ۶ رقم باشد")
                .setView(box)
                .setPositiveButton("ذخیره", null)
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s1 = p1.getText().toString().trim();
                String s2 = p2.getText().toString().trim();
                if (s1.length() < 4 || s1.length() > 6) {
                    p1.setError("رمز باید بین ۴ تا ۶ رقم باشد");
                    return;
                }
                if (!s1.equals(s2)) {
                    p2.setError("تکرار رمز مطابقت ندارد");
                    return;
                }
                LockManager.setPin(a, s1);
                if (enableBio) LockManager.setBiometricEnabled(a, true);
                dlg.dismiss();
                Ui.toast(a, "رمز عبور ذخیره شد");
                a.refresh();
            }
        });
    }

    // ---------------- سرفصل‌ها ----------------

    private void deleteCategory(final Category c) {
        List<Category> cats = a.db.categories();
        if (cats.size() <= 1) {
            Ui.toast(a, "حداقل یک سرفصل باید باقی بماند");
            return;
        }
        int cnt = a.db.countDebtsInCategory(c.id);
        String msg = cnt > 0
                ? Jalali.faNum(cnt) + " بدهی در این سرفصل وجود دارد؛ با حذف آن، این بدهی‌ها به اولین سرفصل دیگر منتقل می‌شوند. ادامه می‌دهید؟"
                : "آیا سرفصل «" + c.name + "» حذف شود؟";
        new AlertDialog.Builder(a)
                .setTitle("حذف سرفصل")
                .setMessage(msg)
                .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        a.db.deleteCategory(c.id);
                        a.refresh();
                    }
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void categoryDialog(final Category cat) {
        final int[] palette = {Col.PRIMARY, Col.TEAL, Col.ORANGE, Col.VIOLET, Col.RED, Col.GREEN, Col.PURPLE, Col.GRAY};
        final int[] selColor = {cat != null ? cat.color : Col.PRIMARY};
        final int[] selType = {cat != null ? cat.debtType : 0};

        ScrollView sv = new ScrollView(a);
        LinearLayout box = Ui.col(a);
        Ui.pad(box, 22, 10, 22, 4);
        sv.addView(box);

        final EditText name = Ui.input(a, "نام سرفصل (مثلاً: قسط خودرو)");
        if (cat != null) name.setText(cat.name);
        box.addView(name);
        TextView cl = Ui.text(a, "رنگ سرفصل:", 12, Col.MUTED, false);
        Ui.pad(cl, 0, 14, 0, 0);
        box.addView(cl);
        final LinearLayout colorRow = Ui.row(a);
        Ui.pad(colorRow, 0, 10, 0, 0);
        final Runnable[] buildColors = new Runnable[1];
        buildColors[0] = new Runnable() {
            @Override
            public void run() {
                colorRow.removeAllViews();
                for (final int c : palette) {
                    FrameLayout f = new FrameLayout(a);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 38), Ui.dp(a, 38));
                    lp.setMarginEnd(Ui.dp(a, 6));
                    f.setLayoutParams(lp);
                    f.setBackground(Ui.roundStroke(a, Color.TRANSPARENT, selColor[0] == c ? c : Color.TRANSPARENT, 2.2f, 19));
                    View dot = new View(a);
                    dot.setBackground(Ui.round(a, c, 13));
                    f.addView(dot, new FrameLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26), Gravity.CENTER));
                    Ui.click(f, new Runnable() {
                        @Override
                        public void run() {
                            selColor[0] = c;
                            buildColors[0].run();
                        }
                    });
                    colorRow.addView(f);
                }
            }
        };
        buildColors[0].run();
        box.addView(colorRow);

        // نوع بدهی این سرفصل همراه با توضیح هر چهار نوع
        LinearLayout tlRow = Ui.row(a);
        Ui.pad(tlRow, 0, 12, 0, 0);
        TextView tl = Ui.text(a, "نوع بدهی این سرفصل *", 12, Col.MUTED, false);
        tl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tlRow.addView(tl);
        tlRow.addView(Help.iconButton(a, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 26, "راهنمای نوع بدهی سرفصل", Help.SETTINGS_CATEGORIES));
        box.addView(tlRow);
        TextView th = Ui.text(a, "نوع انتخابی، نوع پیش‌فرض هنگام ثبت بدهی در این سرفصل است و توضیح آن به کاربر نمایش داده می‌شود.", 10.5f, Col.MUTED, false);
        Ui.pad(th, 0, 4, 0, 8);
        box.addView(th);
        final LinearLayout typeBox = Ui.col(a);
        box.addView(typeBox);
        final Runnable[] buildTypes = new Runnable[1];
        buildTypes[0] = new Runnable() {
            @Override
            public void run() {
                typeBox.removeAllViews();
                for (int i = 0; i < 4; i++) {
                    final int idx = i;
                    final boolean sel = selType[0] == idx;
                    LinearLayout r = Ui.col(a);
                    r.setBackground(sel ? Ui.roundStroke(a, Ui.alpha(Col.PRIMARY, 0.09f), Col.PRIMARY, 1.6f, 12) : Ui.round(a, Col.SOFT, 12));
                    Ui.pad(r, 12, 10, 12, 10);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    if (i > 0) lp.topMargin = Ui.dp(a, 8);
                    LinearLayout head = Ui.row(a);
                    TextView nm = Ui.text(a, Debt.TYPE_NAMES[i], 13, sel ? Col.PRIMARY : Col.TEXT, true);
                    nm.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    head.addView(nm);
                    if (sel) head.addView(Ui.icon(a, R.drawable.ic_check, Col.PRIMARY, 18));
                    r.addView(head);
                    TextView ds = Ui.text(a, Debt.TYPE_DESCRIPTIONS[i], 10.5f, Col.MUTED, false);
                    Ui.pad(ds, 0, 4, 0, 0);
                    r.addView(ds);
                    Ui.click(r, new Runnable() {
                        @Override
                        public void run() {
                            selType[0] = idx;
                            buildTypes[0].run();
                        }
                    });
                    typeBox.addView(r, lp);
                }
            }
        };
        buildTypes[0].run();

        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(cat == null ? "افزودن سرفصل" : "ویرایش سرفصل")
                .setView(sv)
                .setPositiveButton("ذخیره", null)
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() == 0) {
                    name.setError("نام سرفصل را وارد کنید");
                    return;
                }
                if (cat == null) a.db.addCategory(n, selColor[0], selType[0]);
                else a.db.updateCategory(cat.id, n, selColor[0], selType[0]);
                dlg.dismiss();
                Ui.toast(a, "سرفصل ذخیره شد");
                a.refresh();
            }
        });
    }
}
