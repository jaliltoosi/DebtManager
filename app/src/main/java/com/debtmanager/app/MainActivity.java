package com.debtmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

import java.util.List;

public class MainActivity extends Activity {

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(T.wrap(base));
    }

    public static final int TAB_HOME = 0, TAB_DEBTS = 1, TAB_REPORTS = 2, TAB_SETTINGS = 3, TAB_ABOUT = 4;
    public static final int REQ_FORM = 1001;
    public static final int REQ_NOTIF = 1002;
    public static final int REQ_IMPORT = 1003;

    private static final int[] NAV_ICONS = {R.drawable.ic_home, R.drawable.ic_list, R.drawable.ic_chart,
            R.drawable.ic_settings, R.drawable.ic_info};
    private static final String[] NAV_TITLES = {"خانه", "بدهی‌ها", "گزارش‌ها", "تنظیمات", "درباره"};
    private static final String[] HEAD_TITLES = {"مدیریت بدهی", "بدهی‌ها و اقساط", "گزارش‌ها", "تنظیمات", "درباره ما"};
    private static final String[] HEAD_SUBS = {"خلاصه وضعیت بدهی‌های شما", "فهرست تمام بدهی‌ها و اقساط",
            "گزارش ماهانه و تجمعی بدهی‌ها", "امنیت، یادآوری و سرفصل‌ها", "درباره برنامه و ارسال بازخورد"};

    public Db db;
    FrameLayout root;
    FrameLayout container;
    TextView headerTitle, headerSub;
    View addBtn;
    LinearLayout nav;
    ImageView[] navIcons = new ImageView[5];
    TextView[] navLabels = new TextView[5];
    int tab = TAB_HOME;
    boolean built = false, needRefresh = false, unlocked = false, internalNav = false;
    View lockOverlay;
    long pendingDebt = 0;
    AlertDialog detailDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        db = Db.get(this);
        buildRoot();
        setContentView(root);
        if (LockManager.hasPin(this)) {
            showLock();
        } else {
            unlocked = true;
            selectTab(TAB_HOME);
            scheduleTour();
            startupTasks();
        }
        handleIntent(getIntent());
    }

    /** بررسی به‌روزرسانی و ثبت رضایت اطلاع‌رسانی نسخه جدید */
    private void startupTasks() {
        Updater.maybeAutoCheck(this);
        InstallReport.onLaunch(this);
        Ads.init(this);
    }

    /** نمایش تور معرفی بخش‌ها در اولین اجرای برنامه */
    private void scheduleTour() {
        root.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (unlocked && !isFinishing()) Tour.startIfNeeded(MainActivity.this);
            }
        }, 450);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent it) {
        if (it == null) return;
        long id = it.getLongExtra("debtId", 0);
        if (id > 0) {
            it.removeExtra("debtId");
            if (unlocked) openDebt(id);
            else pendingDebt = id;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (unlocked) PlayUpdate.resume(this);
        if (LockManager.hasPin(this) && !unlocked) {
            if (lockOverlay == null) showLock();
        } else if (unlocked && built && needRefresh) {
            needRefresh = false;
            refresh();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        needRefresh = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (internalNav) {
            internalNav = false;
        } else if (LockManager.hasPin(this) && LockManager.isLockOnBg(this) && !isChangingConfigurations()) {
            unlocked = false;
        }
    }

    // ---------------- ساخت رابط اصلی ----------------

    private void buildRoot() {
        root = new FrameLayout(this);
        root.setLayoutDirection(T.dir());
        root.setBackgroundColor(Col.BG);

        LinearLayout mainRoot = Ui.col(this);
        mainRoot.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout header = new FrameLayout(this);
        header.setBackground(Ui.headerBg(this));
        header.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 16));

        LinearLayout hrow = Ui.row(this);
        LinearLayout hcol = Ui.col(this);
        hcol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerTitle = Ui.text(this, "", 19, Color.WHITE, true);
        headerSub = Ui.text(this, "", 11.5f, 0xD9FFFFFF, false);
        Ui.pad(headerSub, 0, 5, 0, 0);
        hcol.addView(headerTitle);
        hcol.addView(headerSub);
        hrow.addView(hcol);

        FrameLayout add = new FrameLayout(this);
        GradientDrawable addBg = Ui.round(this, 0x33FFFFFF, 22);
        add.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), addBg, null));
        add.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        ImageView plus = Ui.icon(this, R.drawable.ic_plus, Color.WHITE, 24);
        add.addView(plus, new FrameLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24), Gravity.CENTER));
        Ui.click(add, new Runnable() {
            @Override
            public void run() {
                addDebt();
            }
        });
        hrow.addView(add);

        // دکمه راهنمای بخش فعلی
        FrameLayout help = new FrameLayout(this);
        GradientDrawable helpBg = Ui.round(this, 0x33FFFFFF, 21);
        help.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), helpBg, null));
        LinearLayout.LayoutParams helpLp = new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        helpLp.setMarginStart(Ui.dp(this, 8));
        help.setLayoutParams(helpLp);
        help.addView(Ui.icon(this, R.drawable.ic_help, Color.WHITE, 23),
                new FrameLayout.LayoutParams(Ui.dp(this, 23), Ui.dp(this, 23), Gravity.CENTER));
        Ui.click(help, new Runnable() {
            @Override
            public void run() {
                Help.show(MainActivity.this, T.t(HEAD_TITLES[tab]) + T.t(" — راهنما"), Help.TAB_HELP[Math.max(0, Math.min(4, tab))]);
            }
        });
        hrow.addView(help);

        header.addView(hrow);
        addBtn = add;

        mainRoot.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        container = new FrameLayout(this);
        mainRoot.addView(container, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        nav = Ui.row(this);
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(Ui.dp(this, 16));
        for (int i = 0; i < 5; i++) {
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            ImageView ic = Ui.icon(this, NAV_ICONS[i], Col.MUTED, 23);
            TextView lb = Ui.text(this, T.t(NAV_TITLES[i]), 10.5f, Col.MUTED, false);
            lb.setGravity(Gravity.CENTER);
            Ui.pad(lb, 0, 4, 0, 0);
            item.addView(ic);
            item.addView(lb);
            final int idx = i;
            Ui.click(item, new Runnable() {
                @Override
                public void run() {
                    selectTab(idx);
                }
            });
            nav.addView(item);
            navIcons[i] = ic;
            navLabels[i] = lb;
        }
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 64));
        mainRoot.addView(nav, navLp);

        root.addView(mainRoot);
        Ui.applyEdgeToEdge(this, root, header, nav, false);
    }

    public void selectTab(int i) {
        tab = i;
        built = true;
        headerTitle.setText(T.t(HEAD_TITLES[i]));
        headerSub.setText(T.t(HEAD_SUBS[i]));
        addBtn.setVisibility(i == TAB_HOME || i == TAB_DEBTS ? View.VISIBLE : View.GONE);
        for (int k = 0; k < 5; k++) {
            int c = k == i ? Col.PRIMARY : Col.MUTED;
            navIcons[k].setColorFilter(c);
            navLabels[k].setTextColor(c);
            navLabels[k].setTypeface(k == i ? Ui.BOLD : Ui.REG);
        }
        container.removeAllViews();
        View v;
        switch (i) {
            case TAB_DEBTS:
                v = new DebtsScreen(this).build();
                break;
            case TAB_REPORTS:
                v = new ReportsScreen(this).build();
                break;
            case TAB_SETTINGS:
                v = new SettingsScreen(this).build();
                break;
            case TAB_ABOUT:
                v = new AboutScreen(this).build();
                break;
            default:
                v = new HomeScreen(this).build();
        }
        container.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void refresh() {
        if (built) selectTab(tab);
    }

    public void addDebt() {
        internalNav = true;
        startActivityForResult(new Intent(this, DebtFormActivity.class), REQ_FORM);
    }

    public void editDebt(long id) {
        internalNav = true;
        Intent i = new Intent(this, DebtFormActivity.class);
        i.putExtra("debtId", id);
        startActivityForResult(i, REQ_FORM);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FORM) {
            needRefresh = false;
            if (resultCode == RESULT_OK) Reminders.rescheduleAllAsync(this);
            refresh();
            if (resultCode == RESULT_OK && data != null && data.getBooleanExtra("debtsaved", false)) {
                Ads.onDebtSaved(this);
            }
        } else if (requestCode == REQ_IMPORT) {
            if (resultCode == RESULT_OK && data != null) handleImport(data);
        } else if (requestCode == PlayUpdate.REQ_PLAY_UPDATE) {
            if (resultCode == RESULT_OK) {
                PlayUpdate.complete(this);
                Ui.toast(this, T.t("به‌روزرسانی با موفقیت دانلود شد؛ برای تکمیل، برنامه دوباره باز می‌شود"));
            } else {
                Ui.toast(this, T.t("به‌روزرسانی لغو شد"));
            }
        }
    }

    // ---------------- بارگذاری فایل خروجی (JSON) ----------------

    public void startImportBackup() {
        internalNav = true;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "application/octet-stream"});
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Throwable t) {
            internalNav = false;
            Ui.toast(this, T.t("امکان انتخاب فایل در این دستگاه وجود ندارد"));
        }
    }

    private String readPickedFile(Intent data) throws Exception {
        android.net.Uri uri = data.getData();
        if (uri == null) throw new IllegalArgumentException(T.t("فایلی انتخاب نشد"));
        java.io.InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IllegalArgumentException(T.t("امکان خواندن فایل وجود ندارد"));
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 20 * 1024 * 1024) {
                in.close();
                throw new IllegalArgumentException(T.t("حجم فایل بیشتر از ۲۰ مگابایت است"));
            }
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    private void handleImport(Intent data) {
        final Export.Backup backup;
        try {
            backup = Export.parseBackup(readPickedFile(data));
        } catch (Throwable t) {
            String msg = t.getMessage();
            if (msg == null || msg.trim().length() == 0) msg = T.t("فایل انتخاب‌شده یک فایل خروجی معتبر نیست");
            Dialogs.message(this, R.drawable.ic_close, Col.RED, T.t("خطا در بارگذاری"), msg);
            return;
        }
        String info = T.t("فایل خروجی شامل ") + Jalali.faNum(backup.cats.size()) + T.t(" سرفصل و ") + Jalali.faNum(backup.debts.size()) + T.t(" بدهی است.");
        String dup = Export.duplicatesReport(db, backup);
        if (dup == null) {
            Dialogs.confirm(this, R.drawable.ic_wallet, Col.PRIMARY, T.t("بارگذاری بدهی‌ها و سرفصل‌ها"),
                    info + T.t("\n\nهیچ مورد تکراری پیدا نشد. بارگذاری انجام شود؟"),
                    T.t("بارگذاری"), Col.PRIMARY, new Runnable() {
                        @Override
                        public void run() {
                            applyImport(backup, false);
                        }
                    }, T.t("انصراف"));
        } else {
            String msg = info + T.t("\n\nموارد تکراری پیدا شد:\n") + dup + "\n\n"
                    + T.t("• «جایگزینی»: سرفصل یا بدهی تکراری موجود، با نسخه داخل فایل جایگزین می‌شود (اقساط قبلی آن حذف می‌شود).\n")
                    + T.t("• «افزودن با نام جدید»: موارد موجود دست‌نخورده می‌مانند و نسخه تکراری با پسوند «(تکراری)» به فهرست اضافه می‌شود.");
            Dialogs.actions(this, R.drawable.ic_list, Col.ORANGE, T.t("موارد تکراری در فایل خروجی"), msg,
                    new String[]{T.t("جایگزینی"), T.t("افزودن با نام جدید"), T.t("انصراف")},
                    new int[]{Col.PRIMARY, Col.TEAL, Col.GRAY},
                    new Runnable[]{
                            new Runnable() {
                                @Override
                                public void run() {
                                    applyImport(backup, true);
                                }
                            },
                            new Runnable() {
                                @Override
                                public void run() {
                                    applyImport(backup, false);
                                }
                            },
                            null
                    });
        }
    }

    private void applyImport(Export.Backup backup, boolean replace) {
        try {
            String summary = Export.applyBackup(db, backup, replace);
            Reminders.rescheduleAllAsync(this);
            needRefresh = false;
            refresh();
            Dialogs.message(this, R.drawable.ic_check, Col.GREEN, T.t("نتیجه بارگذاری"), summary);
        } catch (Throwable t) {
            Dialogs.message(this, R.drawable.ic_close, Col.RED, T.t("خطا در بارگذاری"),
                    T.t("بارگذاری کامل نشد: ") + t.getMessage());
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            boolean ok = grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            Ui.toast(this, ok ? T.t("اعلان‌ها فعال شد") : T.t("اجازه اعلان داده نشد؛ می‌توانید از تنظیمات فعال کنید"));
            refresh();
        }
    }

    // ---------------- قفل و رمز عبور ----------------

    private void showLock() {
        if (lockOverlay != null) return;
        final LinearLayout v = Ui.col(this);
        v.setBackgroundColor(Color.WHITE);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        v.setClickable(true);
        v.setPadding(Ui.dp(this, 28), Ui.dp(this, 70), Ui.dp(this, 28), Ui.dp(this, 28));

        FrameLayout logo = new FrameLayout(this);
        logo.setBackground(Ui.gradient(this, Col.PRIMARY, Col.PURPLE, 34));
        logo.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78)));
        ImageView li = Ui.icon(this, R.drawable.ic_lock, Color.WHITE, 36);
        logo.addView(li, new FrameLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36), Gravity.CENTER));
        v.addView(logo);

        TextView t = Ui.text(this, T.t("ورود به برنامه"), 20, Col.TEXT, true);
        t.setGravity(Gravity.CENTER);
        Ui.pad(t, 0, 18, 0, 0);
        v.addView(t);

        TextView s = Ui.text(this, T.t("برای مشاهده اطلاعات، رمز عبور خود را وارد کنید"), 12, Col.MUTED, false);
        s.setGravity(Gravity.CENTER);
        Ui.pad(s, 0, 7, 0, 0);
        v.addView(s);

        final EditText pin = Ui.input(this, T.t("رمز عبور"));
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setGravity(Gravity.CENTER);
        pin.setTextSize(22);
        pin.setTypeface(Ui.BOLD);
        pin.setLetterSpacing(0.35f);
        pin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        pin.setImeOptions(EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(this, 26);
        v.addView(pin, plp);

        final TextView err = Ui.text(this, "", 12, Col.RED, true);
        err.setGravity(Gravity.CENTER);
        Ui.pad(err, 0, 10, 0, 0);
        err.setMinHeight(Ui.dp(this, 26));
        v.addView(err);

        final Runnable tryLogin = new Runnable() {
            @Override
            public void run() {
                String code = pin.getText().toString().trim();
                if (code.length() == 0) {
                    err.setText(T.t("رمز عبور را وارد کنید"));
                    return;
                }
                if (LockManager.verify(MainActivity.this, code)) {
                    LockManager.setFailedAttempts(MainActivity.this, 0);
                    unlock();
                } else {
                    int n = LockManager.failedAttempts(MainActivity.this) + 1;
                    LockManager.setFailedAttempts(MainActivity.this, n);
                    err.setText(T.t("رمز عبور نادرست است") + (n >= 3 ? " • " + Jalali.faNum(n) + T.t(" تلاش ناموفق") : ""));
                    pin.setText("");
                }
            }
        };

        TextView btn = Ui.button(this, T.t("ورود"), Col.PRIMARY, Color.WHITE);
        Ui.click(btn, tryLogin);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 4);
        v.addView(btn, blp);

        final boolean bio = LockManager.isBiometricEnabled(this) && LockManager.isBiometricAvailable(this);
        if (bio) {
            TextView bb = Ui.outlineButton(this, T.t("ورود با اثر انگشت"), Col.PRIMARY);
            Ui.click(bb, new Runnable() {
                @Override
                public void run() {
                    promptBiometric(err);
                }
            });
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp2.topMargin = Ui.dp(this, 12);
            v.addView(bb, lp2);
        }

        TextView forgot = Ui.text(this, T.t("رمز عبور را فراموش کرده‌ام"), 12, Col.MUTED, false);
        forgot.setGravity(Gravity.CENTER);
        Ui.pad(forgot, 0, 20, 0, 0);
        Ui.click(forgot, new Runnable() {
            @Override
            public void run() {
                forgotPin();
            }
        });
        v.addView(forgot);

        pin.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView tv, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_NEXT) {
                    tryLogin.run();
                    return true;
                }
                return false;
            }
        });

        lockOverlay = v;
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pin.requestFocus();
        if (bio) {
            root.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (lockOverlay != null) promptBiometric(err);
                }
            }, 400);
        }
    }

    private void promptBiometric(final TextView err) {
        BiometricHelper.prompt(this, T.t("ورود با اثر انگشت"), T.t("انگشت خود را روی حسگر قرار دهید"), T.t("استفاده از رمز عبور"),
                new Runnable() {
                    @Override
                    public void run() {
                        unlock();
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        err.setText(T.t("ورود بیومتریک ممکن نشد؛ از رمز عبور استفاده کنید"));
                    }
                });
    }

    private void forgotPin() {
        Dialogs.confirm(this, R.drawable.ic_lock, Col.RED, T.t("بازیابی رمز عبور"),
                T.t("در صورت فراموشی رمز عبور، تنها راه بازیابی، حذف کامل اطلاعات برنامه است. آیا ادامه می‌دهید؟"),
                T.t("حذف داده‌ها و ادامه"), Col.RED, new Runnable() {
                    @Override
                    public void run() {
                        LockManager.wipeAll(MainActivity.this);
                        Reminders.rescheduleAllAsync(MainActivity.this);
                        recreate();
                    }
                }, T.t("انصراف"));
    }

    private void unlock() {
        if (unlocked && lockOverlay == null) return;
        unlocked = true;
        if (lockOverlay != null) {
            root.removeView(lockOverlay);
            lockOverlay = null;
        }
        if (!built) selectTab(TAB_HOME);
        else refresh();
        if (pendingDebt > 0) {
            long id = pendingDebt;
            pendingDebt = 0;
            openDebt(id);
        } else {
            scheduleTour();
        }
        startupTasks();
    }

    // ---------------- جزئیات بدهی ----------------

    public void openDebt(final long id) {
        final Debt d0 = db.debt(id);
        if (d0 == null) return;
        if (detailDialog != null) {
            try {
                detailDialog.dismiss();
            } catch (Throwable ignored) {
            }
            detailDialog = null;
        }

        final LinearLayout box = Ui.col(this);
        box.setBackground(Ui.round(this, Color.WHITE, 20));
        Ui.pad(box, 18, 18, 18, 14);
        final ScrollView scroll = Ui.scroll(this, box);

        final AlertDialog[] dlgRef = new AlertDialog[1];
        final Runnable[] renderRef = new Runnable[1];
        /** آیا وضعیت پرداختی اقساط در این باز شدن دیالوگ تغییر کرده (برای تازه‌سازی تب پشت دیالوگ هنگام بستن) */
        final boolean[] dirty = {false};

        // ساخت/به‌روزرسانی محتوای دیالوگ بدون بستن و باز کردن مجدد آن
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                final Debt d = db.debt(id);
                if (d == null) {
                    if (dlgRef[0] != null) {
                        try {
                            dlgRef[0].dismiss();
                        } catch (Throwable ignored) {
                        }
                    }
                    return;
                }
                final List<Inst> insts = db.installments(id);
                box.removeAllViews();

                LinearLayout top = Ui.row(MainActivity.this);
                TextView title = Ui.text(MainActivity.this, d.title, 18, Col.TEXT, true);
                title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(title);
                top.addView(Ui.pill(MainActivity.this, d.categoryName, d.color));
                box.addView(top);

                TextView created = Ui.text(MainActivity.this, T.t("نوع: ") + d.typeName() + T.t(" • ثبت شده در ") + Jalali.formatShort(d.createdAt) + " • " + Jalali.faNum(insts.size()) + T.t(" قسط"), 11, Col.MUTED, false);
                Ui.pad(created, 0, 6, 0, 0);
                box.addView(created);
                box.addView(Ui.space(MainActivity.this, 14));

                LinearLayout sum = Ui.col(MainActivity.this);
                sum.setBackground(Ui.round(MainActivity.this, Col.SOFT, 14));
                Ui.pad(sum, 14, 12, 14, 12);
                LinearLayout sumRow = Ui.row(MainActivity.this);
                LinearLayout c1 = Ui.col(MainActivity.this);
                c1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                c1.addView(Ui.label(MainActivity.this, T.t("مبلغ کل")));
                TextView tvTotal = Ui.text(MainActivity.this, Fmt.money(d.total), 14, Col.TEXT, true);
                Ui.pad(tvTotal, 0, 4, 0, 0);
                c1.addView(tvTotal);
                sumRow.addView(c1);
                LinearLayout c2 = Ui.col(MainActivity.this);
                c2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                c2.addView(Ui.label(MainActivity.this, T.t("باقی‌مانده")));
                final TextView tvRem = Ui.text(MainActivity.this, Fmt.money(d.remaining()), 14, d.settled() ? Col.GREEN : Col.RED, true);
                Ui.pad(tvRem, 0, 4, 0, 0);
                c2.addView(tvRem);
                sumRow.addView(c2);
                sum.addView(sumRow);
                sum.addView(Ui.space(MainActivity.this, 10));
                final LinearLayout prog = (LinearLayout) Ui.progress(MainActivity.this, d.progress(), d.settled() ? Col.GREEN : d.color);
                sum.addView(prog);
                final TextView paidTxt = Ui.text(MainActivity.this, T.t("پرداخت‌شده: ") + Fmt.money(d.paid) + " (" + Jalali.faNum(d.progress()) + T.t("٪)"), 11, Col.MUTED, false);
                Ui.pad(paidTxt, 0, 8, 0, 0);
                sum.addView(paidTxt);
                TextView wordsTxt = Ui.text(MainActivity.this, T.t("به حروف: ") + Words.toman(d.total), 11.5f, Col.MUTED, false);
                wordsTxt.setGravity(Gravity.START);
                wordsTxt.setTextDirection(T.textDir());
                Ui.pad(wordsTxt, 0, 5, 0, 0);
                sum.addView(wordsTxt);
                box.addView(sum);

                if (d.notes != null && d.notes.trim().length() > 0) {
                    box.addView(Ui.space(MainActivity.this, 12));
                    box.addView(Ui.label(MainActivity.this, T.t("توضیحات")));
                    TextView n = Ui.text(MainActivity.this, d.notes, 13, Col.TEXT, false);
                    Ui.pad(n, 0, 5, 0, 0);
                    box.addView(n);
                }
                if (d.reminderAt > 0) {
                    box.addView(Ui.space(MainActivity.this, 12));
                    LinearLayout rr = Ui.row(MainActivity.this);
                    rr.addView(Ui.icon(MainActivity.this, R.drawable.ic_bell, Col.ORANGE, 16));
                    String rtText = T.t("  یادآوری: ") + Jalali.formatDateTime(d.reminderAt);
                    if (d.reminderText != null && d.reminderText.trim().length() > 0) {
                        rtText += T.t("\n  متن: ") + d.reminderText.trim();
                    }
                    if (d.reminderPhone != null && d.reminderPhone.trim().length() > 0) {
                        rtText += T.t("\n  پیامک به: ") + d.reminderPhone.trim();
                    }
                    TextView rt = Ui.text(MainActivity.this, rtText, 12, Col.TEXT, false);
                    rr.addView(rt);
                    box.addView(rr);
                }

                box.addView(Ui.space(MainActivity.this, 12));
                LinearLayout instHead = Ui.row(MainActivity.this);
                TextView instTitle = Ui.text(MainActivity.this, T.t("اقساط"), 14, Col.TEXT, true);
                instTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                instHead.addView(instTitle);
                instHead.addView(Help.iconButton(MainActivity.this, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, T.t("راهنمای اقساط"), Help.DETAIL_INSTALLMENTS));
                box.addView(instHead);
                box.addView(Ui.space(MainActivity.this, 8));

                long today = Jalali.startOfDay(System.currentTimeMillis());
                for (final Inst inst : insts) {
                    LinearLayout r = Ui.row(MainActivity.this);
                    GradientDrawable bg = Ui.round(MainActivity.this, inst.paid ? 0xFFF0FBF5 : Col.SOFT, 12);
                    r.setBackground(bg);
                    Ui.pad(r, 10, 10, 10, 10);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = Ui.dp(MainActivity.this, 8);
                    r.setLayoutParams(rlp);

                    // دایره وضعیت
                    FrameLayout circle = new FrameLayout(MainActivity.this);
                    GradientDrawable cb = inst.paid ? Ui.round(MainActivity.this, Col.GREEN, 13) : Ui.roundStroke(MainActivity.this, Color.WHITE, 0xFFCBD3E1, 1.6f, 13);
                    circle.setBackground(cb);
                    circle.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 26), Ui.dp(MainActivity.this, 26)));
                    if (inst.paid) {
                        ImageView ck = Ui.icon(MainActivity.this, R.drawable.ic_check, Color.WHITE, 16);
                        circle.addView(ck, new FrameLayout.LayoutParams(Ui.dp(MainActivity.this, 16), Ui.dp(MainActivity.this, 16), Gravity.CENTER));
                    }
                    r.addView(circle);

                    LinearLayout mid = Ui.col(MainActivity.this);
                    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    mlp.setMarginStart(Ui.dp(MainActivity.this, 10));
                    mid.setLayoutParams(mlp);
                    TextView l1 = Ui.text(MainActivity.this, T.t("قسط ") + Jalali.faNum(inst.seq) + (inst.paid ? T.t(" • پرداخت‌شده") : ""), 13, inst.paid ? Col.MUTED : Col.TEXT, true);
                    mid.addView(l1);
                    int days = Jalali.daysUntil(inst.dueAt);
                    int dc = Col.MUTED;
                    if (!inst.paid) {
                        if (inst.dueAt < today) dc = Col.RED;
                        else if (days <= 3) dc = Col.ORANGE;
                    }
                    TextView l2 = Ui.text(MainActivity.this, Jalali.format(inst.dueAt) + (inst.paid ? "" : " • " + Jalali.relative(days)), 11, dc, false);
                    Ui.pad(l2, 0, 4, 0, 0);
                    mid.addView(l2);
                    r.addView(mid);

                    LinearLayout endCol = Ui.col(MainActivity.this);
                    endCol.setGravity(Gravity.END);
                    endCol.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    TextView amt = Ui.text(MainActivity.this, Fmt.money(inst.amount), 12.5f, inst.paid ? Col.MUTED : Col.TEXT, true);
                    endCol.addView(amt, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    // برچسب راهنمای اقدام: ثبت پرداخت / برگشت به پرداخت‌نشده (کل ردیف قابل لمس است)
                    TextView act = Ui.pill(MainActivity.this, inst.paid ? T.t("برگشت به پرداخت‌نشده") : T.t("ثبت پرداخت"), inst.paid ? Col.ORANGE : Col.GREEN);
                    LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    actLp.topMargin = Ui.dp(MainActivity.this, 5);
                    endCol.addView(act, actLp);
                    r.addView(endCol);

                    Ui.click(r, new Runnable() {
                        @Override
                        public void run() {
                            // ثبت پرداخت یا برگرداندن به پرداخت‌نشده؛ فقط همان ردیف و خلاصه به‌صورت درجا به‌روز می‌شوند
                            boolean newPaid = !inst.paid;
                            db.setPaid(inst.id, newPaid);
                            inst.paid = newPaid;
                            // فقط یادآوری همین قسط (و یادآوری بدهی صاحبش) به‌روز می‌شود؛ نه کل اقساط برنامه
                            Reminders.syncInstPaid(MainActivity.this, inst, newPaid);
                            dirty[0] = true;

                            r.setBackground(Ui.round(MainActivity.this, newPaid ? 0xFFF0FBF5 : Col.SOFT, 12));

                            circle.setBackground(newPaid
                                    ? Ui.round(MainActivity.this, Col.GREEN, 13)
                                    : Ui.roundStroke(MainActivity.this, Color.WHITE, 0xFFCBD3E1, 1.6f, 13));
                            circle.removeAllViews();
                            if (newPaid) {
                                ImageView ck = Ui.icon(MainActivity.this, R.drawable.ic_check, Color.WHITE, 16);
                                circle.addView(ck, new FrameLayout.LayoutParams(Ui.dp(MainActivity.this, 16), Ui.dp(MainActivity.this, 16), Gravity.CENTER));
                            }

                            l1.setText(T.t("قسط ") + Jalali.faNum(inst.seq) + (newPaid ? T.t(" • پرداخت‌شده") : ""));
                            l1.setTextColor(newPaid ? Col.MUTED : Col.TEXT);

                            int days2 = Jalali.daysUntil(inst.dueAt);
                            int dc2 = Col.MUTED;
                            if (!newPaid) {
                                if (inst.dueAt < today) dc2 = Col.RED;
                                else if (days2 <= 3) dc2 = Col.ORANGE;
                            }
                            l2.setText(Jalali.format(inst.dueAt) + (newPaid ? "" : " • " + Jalali.relative(days2)));
                            l2.setTextColor(dc2);

                            amt.setTextColor(newPaid ? Col.MUTED : Col.TEXT);

                            int pillColor = newPaid ? Col.ORANGE : Col.GREEN;
                            act.setText(newPaid ? T.t("برگشت به پرداخت‌نشده") : T.t("ثبت پرداخت"));
                            act.setTextColor(pillColor);
                            act.setBackground(Ui.round(MainActivity.this, Ui.alpha(pillColor, 0.12f), 8));

                            // به‌روزرسانی خلاصه مبلغ باقی‌مانده و نوار پیشرفت
                            Debt fresh = db.debt(id);
                            if (fresh != null) {
                                d.paid = fresh.paid;
                                d.paidCount = fresh.paidCount;
                                d.nextDue = fresh.nextDue;
                                d.nextDueAmount = fresh.nextDueAmount;
                                d.count = fresh.count;
                                d.total = fresh.total;
                                tvRem.setText(Fmt.money(fresh.remaining()));
                                tvRem.setTextColor(fresh.settled() ? Col.GREEN : Col.RED);
                                int pct = fresh.progress();
                                int pc = fresh.settled() ? Col.GREEN : fresh.color;
                                float w2 = Math.max(0.001f, Math.min(100, pct));
                                View fill = prog.getChildAt(0);
                                View rest = prog.getChildAt(1);
                                if (fill != null && rest != null) {
                                    LinearLayout.LayoutParams flp = (LinearLayout.LayoutParams) fill.getLayoutParams();
                                    flp.weight = w2;
                                    fill.setLayoutParams(flp);
                                    fill.setBackground(Ui.round(MainActivity.this, pc, 6));
                                    LinearLayout.LayoutParams rlp2 = (LinearLayout.LayoutParams) rest.getLayoutParams();
                                    rlp2.weight = 100 - w2 + 0.001f;
                                    rest.setLayoutParams(rlp2);
                                }
                                paidTxt.setText(T.t("پرداخت‌شده: ") + Fmt.money(fresh.paid) + " (" + Jalali.faNum(pct) + T.t("٪)"));
                            }

                            Ui.toast(MainActivity.this, newPaid
                                    ? T.t("پرداخت ثبت شد؛ برای لغو دوباره روی قسط بزنید")
                                    : T.t("قسط به حالت پرداخت‌نشده برگشت"));
                        }
                    });
                    box.addView(r);
                }
                TextView hint = Ui.text(MainActivity.this, T.t("برای ثبت پرداخت یا لغو آن، روی هر قسط بزنید."), 11, Col.MUTED, false);
                hint.setGravity(Gravity.CENTER);
                Ui.pad(hint, 0, 2, 0, 8);
                box.addView(hint);

                TextView shareBtn = Ui.outlineButton(MainActivity.this, T.t("اشتراک‌گذاری این بدهی"), Col.PRIMARY);
                LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                shlp.bottomMargin = Ui.dp(MainActivity.this, 10);
                box.addView(shareBtn, shlp);
                Ui.click(shareBtn, new Runnable() {
                    @Override
                    public void run() {
                        Export.shareText(MainActivity.this, T.t("اشتراک‌گذاری بدهی"), Export.debtText(MainActivity.this, d, insts));
                    }
                });

                LinearLayout actions = Ui.row(MainActivity.this);
                TextView edit = Ui.outlineButton(MainActivity.this, T.t("ویرایش"), Col.PRIMARY);
                edit.setLayoutParams(weightLp(1f, 0));
                TextView del = Ui.outlineButton(MainActivity.this, T.t("حذف"), Col.RED);
                LinearLayout.LayoutParams dlp = weightLp(1f, 8);
                del.setLayoutParams(dlp);
                TextView close = Ui.outlineButton(MainActivity.this, T.t("بستن"), Col.GRAY);
                close.setLayoutParams(weightLp(1f, 8));
                actions.addView(edit);
                actions.addView(del);
                actions.addView(close);
                box.addView(actions);

                Ui.click(close, new Runnable() {
                    @Override
                    public void run() {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                    }
                });
                Ui.click(edit, new Runnable() {
                    @Override
                    public void run() {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        editDebt(d.id);
                    }
                });
                Ui.click(del, new Runnable() {
                    @Override
                    public void run() {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        confirmDelete(d.id, d.title);
                    }
                });
            }
        };

        // ساخت دیالوگ یک‌بار و به‌روزرسانی محتوای همان دیالوگ هنگام ثبت/لغو پرداخت
        renderRef[0].run();
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll).create();
        dlgRef[0] = dlg;
        detailDialog = dlg;
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                if (detailDialog == dlg) detailDialog = null;
                // تازه‌سازی تب پشت دیالوگ فقط یک‌بار و هنگام بستن (نه هنگام هر لمس قسط)
                if (dirty[0]) {
                    dirty[0] = false;
                    refresh();
                }
            }
        });
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(T.dir());
        }
        scroll.post(new Runnable() {
            @Override
            public void run() {
                int max = (int) (getResources().getDisplayMetrics().heightPixels * 0.78f);
                if (box.getHeight() > max) {
                    ViewGroup.LayoutParams lp = scroll.getLayoutParams();
                    lp.height = max;
                    scroll.setLayoutParams(lp);
                }
            }
        });
    }

    private LinearLayout.LayoutParams weightLp(float weight, int marginStartDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        lp.setMarginStart(Ui.dp(this, marginStartDp));
        return lp;
    }

    public void confirmDelete(final long id, String title) {
        Dialogs.confirm(this, R.drawable.ic_trash, Col.RED, T.t("حذف بدهی"),
                T.t("آیا «") + title + T.t("» و همه اقساط آن حذف شود؟ این عمل قابل بازگشت نیست."),
                T.t("حذف"), Col.RED, new Runnable() {
                    @Override
                    public void run() {
                        db.deleteDebt(id);
                        Reminders.rescheduleAllAsync(MainActivity.this);
                        refresh();
                        Ui.toast(MainActivity.this, T.t("بدهی حذف شد"));
                    }
                }, T.t("انصراف"));
    }
}
