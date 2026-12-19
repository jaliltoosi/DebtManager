package com.debtmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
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
        }
        handleIntent(getIntent());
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
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Col.BG);

        LinearLayout mainRoot = Ui.col(this);
        mainRoot.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout header = new FrameLayout(this);
        header.setBackground(Ui.headerBg(this));
        header.setPadding(Ui.dp(this, 18), Ui.statusBar(this) + Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 16));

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
                Help.show(MainActivity.this, HEAD_TITLES[tab] + " — راهنما", Help.TAB_HELP[Math.max(0, Math.min(4, tab))]);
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
            TextView lb = Ui.text(this, NAV_TITLES[i], 10.5f, Col.MUTED, false);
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
    }

    public void selectTab(int i) {
        tab = i;
        built = true;
        headerTitle.setText(HEAD_TITLES[i]);
        headerSub.setText(HEAD_SUBS[i]);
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
            Reminders.rescheduleAll(this);
            refresh();
        } else if (requestCode == REQ_IMPORT) {
            if (resultCode == RESULT_OK && data != null) handleImport(data);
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
            Ui.toast(this, "امکان انتخاب فایل در این دستگاه وجود ندارد");
        }
    }

    private String readPickedFile(Intent data) throws Exception {
        android.net.Uri uri = data.getData();
        if (uri == null) throw new IllegalArgumentException("فایلی انتخاب نشد");
        java.io.InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IllegalArgumentException("امکان خواندن فایل وجود ندارد");
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 20 * 1024 * 1024) {
                in.close();
                throw new IllegalArgumentException("حجم فایل بیشتر از ۲۰ مگابایت است");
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
            if (msg == null || msg.trim().length() == 0) msg = "فایل انتخاب‌شده یک فایل خروجی معتبر نیست";
            new AlertDialog.Builder(this).setTitle("خطا در بارگذاری").setMessage(msg)
                    .setPositiveButton("باشه", null).show();
            return;
        }
        String info = "فایل خروجی شامل " + Jalali.faNum(backup.cats.size()) + " سرفصل و " + Jalali.faNum(backup.debts.size()) + " بدهی است.";
        String dup = Export.duplicatesReport(db, backup);
        if (dup == null) {
            new AlertDialog.Builder(this)
                    .setTitle("بارگذاری بدهی‌ها و سرفصل‌ها")
                    .setMessage(info + "\n\nهیچ مورد تکراری پیدا نشد. بارگذاری انجام شود؟")
                    .setPositiveButton("بارگذاری", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            applyImport(backup, false);
                        }
                    })
                    .setNegativeButton("انصراف", null)
                    .show();
        } else {
            String msg = info + "\n\nموارد تکراری پیدا شد:\n" + dup + "\n\n"
                    + "• «جایگزینی»: سرفصل یا بدهی تکراری موجود، با نسخه داخل فایل جایگزین می‌شود (اقساط قبلی آن حذف می‌شود).\n"
                    + "• «افزودن با نام جدید»: موارد موجود دست‌نخورده می‌مانند و نسخه تکراری با پسوند «(تکراری)» به فهرست اضافه می‌شود.";
            new AlertDialog.Builder(this)
                    .setTitle("موارد تکراری در فایل خروجی")
                    .setMessage(msg)
                    .setPositiveButton("جایگزینی", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            applyImport(backup, true);
                        }
                    })
                    .setNeutralButton("افزودن با نام جدید", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            applyImport(backup, false);
                        }
                    })
                    .setNegativeButton("انصراف", null)
                    .show();
        }
    }

    private void applyImport(Export.Backup backup, boolean replace) {
        try {
            String summary = Export.applyBackup(db, backup, replace);
            Reminders.rescheduleAll(this);
            refresh();
            new AlertDialog.Builder(this).setTitle("نتیجه بارگذاری").setMessage(summary)
                    .setPositiveButton("باشه", null).show();
        } catch (Throwable t) {
            new AlertDialog.Builder(this).setTitle("خطا در بارگذاری")
                    .setMessage("بارگذاری کامل نشد: " + t.getMessage())
                    .setPositiveButton("باشه", null).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            boolean ok = grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            Ui.toast(this, ok ? "اعلان‌ها فعال شد" : "اجازه اعلان داده نشد؛ می‌توانید از تنظیمات فعال کنید");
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

        TextView t = Ui.text(this, "ورود به برنامه", 20, Col.TEXT, true);
        t.setGravity(Gravity.CENTER);
        Ui.pad(t, 0, 18, 0, 0);
        v.addView(t);

        TextView s = Ui.text(this, "برای مشاهده اطلاعات، رمز عبور خود را وارد کنید", 12, Col.MUTED, false);
        s.setGravity(Gravity.CENTER);
        Ui.pad(s, 0, 7, 0, 0);
        v.addView(s);

        final EditText pin = Ui.input(this, "رمز عبور");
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
                    err.setText("رمز عبور را وارد کنید");
                    return;
                }
                if (LockManager.verify(MainActivity.this, code)) {
                    LockManager.setFailedAttempts(MainActivity.this, 0);
                    unlock();
                } else {
                    int n = LockManager.failedAttempts(MainActivity.this) + 1;
                    LockManager.setFailedAttempts(MainActivity.this, n);
                    err.setText("رمز عبور نادرست است" + (n >= 3 ? " • " + Jalali.faNum(n) + " تلاش ناموفق" : ""));
                    pin.setText("");
                }
            }
        };

        TextView btn = Ui.button(this, "ورود", Col.PRIMARY, Color.WHITE);
        Ui.click(btn, tryLogin);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 4);
        v.addView(btn, blp);

        final boolean bio = LockManager.isBiometricEnabled(this) && LockManager.isBiometricAvailable(this);
        if (bio) {
            TextView bb = Ui.outlineButton(this, "ورود با اثر انگشت", Col.PRIMARY);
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

        TextView forgot = Ui.text(this, "رمز عبور را فراموش کرده‌ام", 12, Col.MUTED, false);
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
        BiometricHelper.prompt(this, "ورود با اثر انگشت", "انگشت خود را روی حسگر قرار دهید", "استفاده از رمز عبور",
                new Runnable() {
                    @Override
                    public void run() {
                        unlock();
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        err.setText("ورود بیومتریک ممکن نشد؛ از رمز عبور استفاده کنید");
                    }
                });
    }

    private void forgotPin() {
        new AlertDialog.Builder(this)
                .setTitle("بازیابی رمز عبور")
                .setMessage("در صورت فراموشی رمز عبور، تنها راه بازیابی، حذف کامل اطلاعات برنامه است. آیا ادامه می‌دهید؟")
                .setPositiveButton("حذف داده‌ها و ادامه", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        LockManager.wipeAll(MainActivity.this);
                        Reminders.rescheduleAll(MainActivity.this);
                        recreate();
                    }
                })
                .setNegativeButton("انصراف", null)
                .show();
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
    }

    // ---------------- جزئیات بدهی ----------------

    public void openDebt(long id) {
        final Debt d = db.debt(id);
        if (d == null) return;
        final List<Inst> insts = db.installments(id);

        LinearLayout box = Ui.col(this);
        box.setBackground(Ui.round(this, Color.WHITE, 20));
        Ui.pad(box, 18, 18, 18, 14);

        LinearLayout top = Ui.row(this);
        TextView title = Ui.text(this, d.title, 18, Col.TEXT, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);
        top.addView(Ui.pill(this, d.categoryName, d.color));
        box.addView(top);

        TextView created = Ui.text(this, "نوع: " + d.typeName() + " • ثبت شده در " + Jalali.formatShort(d.createdAt) + " • " + Jalali.faNum(insts.size()) + " قسط", 11, Col.MUTED, false);
        Ui.pad(created, 0, 6, 0, 0);
        box.addView(created);
        box.addView(Ui.space(this, 14));

        LinearLayout sum = Ui.col(this);
        sum.setBackground(Ui.round(this, Col.SOFT, 14));
        Ui.pad(sum, 14, 12, 14, 12);
        LinearLayout sumRow = Ui.row(this);
        LinearLayout c1 = Ui.col(this);
        c1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c1.addView(Ui.label(this, "مبلغ کل"));
        TextView tvTotal = Ui.text(this, Fmt.money(d.total), 14, Col.TEXT, true);
        Ui.pad(tvTotal, 0, 4, 0, 0);
        c1.addView(tvTotal);
        sumRow.addView(c1);
        LinearLayout c2 = Ui.col(this);
        c2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c2.addView(Ui.label(this, "باقی‌مانده"));
        TextView tvRem = Ui.text(this, Fmt.money(d.remaining()), 14, d.settled() ? Col.GREEN : Col.RED, true);
        Ui.pad(tvRem, 0, 4, 0, 0);
        c2.addView(tvRem);
        sumRow.addView(c2);
        sum.addView(sumRow);
        sum.addView(Ui.space(this, 10));
        sum.addView(Ui.progress(this, d.progress(), d.settled() ? Col.GREEN : d.color));
        TextView paidTxt = Ui.text(this, "پرداخت‌شده: " + Fmt.money(d.paid) + " (" + Jalali.faNum(d.progress()) + "٪)", 11, Col.MUTED, false);
        Ui.pad(paidTxt, 0, 8, 0, 0);
        sum.addView(paidTxt);
        box.addView(sum);

        if (d.notes != null && d.notes.trim().length() > 0) {
            box.addView(Ui.space(this, 12));
            box.addView(Ui.label(this, "توضیحات"));
            TextView n = Ui.text(this, d.notes, 13, Col.TEXT, false);
            Ui.pad(n, 0, 5, 0, 0);
            box.addView(n);
        }
        if (d.reminderAt > 0) {
            box.addView(Ui.space(this, 12));
            LinearLayout rr = Ui.row(this);
            rr.addView(Ui.icon(this, R.drawable.ic_bell, Col.ORANGE, 16));
            String rtText = "  یادآوری: " + Jalali.formatDateTime(d.reminderAt);
            if (d.reminderText != null && d.reminderText.trim().length() > 0) {
                rtText += "\n  متن: " + d.reminderText.trim();
            }
            if (d.reminderPhone != null && d.reminderPhone.trim().length() > 0) {
                rtText += "\n  پیامک به: " + d.reminderPhone.trim();
            }
            TextView rt = Ui.text(this, rtText, 12, Col.TEXT, false);
            rr.addView(rt);
            box.addView(rr);
        }

        box.addView(Ui.space(this, 12));
        LinearLayout instHead = Ui.row(this);
        TextView instTitle = Ui.text(this, "اقساط", 14, Col.TEXT, true);
        instTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        instHead.addView(instTitle);
        instHead.addView(Help.iconButton(this, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, "راهنمای اقساط", Help.DETAIL_INSTALLMENTS));
        box.addView(instHead);
        box.addView(Ui.space(this, 8));

        long today = Jalali.startOfDay(System.currentTimeMillis());
        for (final Inst inst : insts) {
            LinearLayout r = Ui.row(this);
            GradientDrawable bg = Ui.round(this, inst.paid ? 0xFFF0FBF5 : Col.SOFT, 12);
            r.setBackground(bg);
            Ui.pad(r, 10, 10, 10, 10);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(this, 8);
            r.setLayoutParams(rlp);

            // دایره وضعیت
            FrameLayout circle = new FrameLayout(this);
            GradientDrawable cb = inst.paid ? Ui.round(this, Col.GREEN, 13) : Ui.roundStroke(this, Color.WHITE, 0xFFCBD3E1, 1.6f, 13);
            circle.setBackground(cb);
            circle.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
            if (inst.paid) {
                ImageView ck = Ui.icon(this, R.drawable.ic_check, Color.WHITE, 16);
                circle.addView(ck, new FrameLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16), Gravity.CENTER));
            }
            r.addView(circle);

            LinearLayout mid = Ui.col(this);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMarginStart(Ui.dp(this, 10));
            mid.setLayoutParams(mlp);
            TextView l1 = Ui.text(this, "قسط " + Jalali.faNum(inst.seq) + (inst.paid ? " • پرداخت‌شده" : ""), 13, inst.paid ? Col.MUTED : Col.TEXT, true);
            mid.addView(l1);
            int days = Jalali.daysUntil(inst.dueAt);
            int dc = Col.MUTED;
            if (!inst.paid) {
                if (inst.dueAt < today) dc = Col.RED;
                else if (days <= 3) dc = Col.ORANGE;
            }
            TextView l2 = Ui.text(this, Jalali.format(inst.dueAt) + (inst.paid ? "" : " • " + Jalali.relative(days)), 11, dc, false);
            Ui.pad(l2, 0, 4, 0, 0);
            mid.addView(l2);
            r.addView(mid);

            TextView amt = Ui.text(this, Fmt.money(inst.amount), 12.5f, inst.paid ? Col.MUTED : Col.TEXT, true);
            r.addView(amt);

            Ui.click(r, new Runnable() {
                @Override
                public void run() {
                    db.setPaid(inst.id, !inst.paid);
                    Reminders.rescheduleAll(MainActivity.this);
                    refresh();
                    if (detailDialog != null) detailDialog.dismiss();
                    openDebt(d.id);
                }
            });
            box.addView(r);
        }
        TextView hint = Ui.text(this, "برای ثبت پرداخت یا لغو آن، روی هر قسط بزنید.", 11, Col.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        Ui.pad(hint, 0, 2, 0, 8);
        box.addView(hint);

        TextView shareBtn = Ui.outlineButton(this, "اشتراک‌گذاری این بدهی", Col.PRIMARY);
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shlp.bottomMargin = Ui.dp(this, 10);
        box.addView(shareBtn, shlp);
        Ui.click(shareBtn, new Runnable() {
            @Override
            public void run() {
                Export.shareText(MainActivity.this, "اشتراک‌گذاری بدهی", Export.debtText(MainActivity.this, d, insts));
            }
        });

        LinearLayout actions = Ui.row(this);
        TextView edit = Ui.outlineButton(this, "ویرایش", Col.PRIMARY);
        edit.setLayoutParams(weightLp(1f, 0));
        TextView del = Ui.outlineButton(this, "حذف", Col.RED);
        LinearLayout.LayoutParams dlp = weightLp(1f, 8);
        del.setLayoutParams(dlp);
        TextView close = Ui.outlineButton(this, "بستن", Col.GRAY);
        close.setLayoutParams(weightLp(1f, 8));
        actions.addView(edit);
        actions.addView(del);
        actions.addView(close);
        box.addView(actions);

        Ui.click(close, new Runnable() {
            @Override
            public void run() {
                if (detailDialog != null) detailDialog.dismiss();
            }
        });
        Ui.click(edit, new Runnable() {
            @Override
            public void run() {
                if (detailDialog != null) detailDialog.dismiss();
                editDebt(d.id);
            }
        });
        Ui.click(del, new Runnable() {
            @Override
            public void run() {
                if (detailDialog != null) detailDialog.dismiss();
                confirmDelete(d.id, d.title);
            }
        });

        final ScrollView scroll = Ui.scroll(this, box);
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll).create();
        detailDialog = dlg;
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), WindowManager.LayoutParams.WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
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
        new AlertDialog.Builder(this)
                .setTitle("حذف بدهی")
                .setMessage("آیا «" + title + "» و همه اقساط آن حذف شود؟ این عمل قابل بازگشت نیست.")
                .setPositiveButton("حذف", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        db.deleteDebt(id);
                        Reminders.rescheduleAll(MainActivity.this);
                        refresh();
                        Ui.toast(MainActivity.this, "بدهی حذف شد");
                    }
                })
                .setNegativeButton("انصراف", null)
                .show();
    }
}
