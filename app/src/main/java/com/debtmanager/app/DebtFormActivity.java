package com.debtmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;

import java.util.Calendar;
import java.util.List;

/** فرم ثبت و ویرایش بدهی */
public class DebtFormActivity extends Activity {

    private static final long DAY = 86400000L;
    private static final int[] INTERVAL_VALUES = {1, 2, 3, 6, 12};
    private static final String[] INTERVAL_NAMES = {"ماهانه (هر ۱ ماه)", "هر ۲ ماه", "هر ۳ ماه", "هر ۶ ماه", "سالانه (هر ۱۲ ماه)"};

    private Db db;
    private List<Category> cats;
    private long editId = 0;
    private Debt editing;

    private EditText etTitle, etAmount, etCount, etNotes;
    private TextView tvCat, tvInterval;
    private View catDot;
    private int selCat = 0, selInterval = 0;
    private TextView tvKindSingle, tvKindInstall, tvDue, tvDueLabel, tvReminder, tvSummary, tvSave;
    private LinearLayout boxInstall, reminderBox;
    private Switch swRemind;

    private int kind = 0;
    private long dueAt;
    private long reminderAt = 0;
    private boolean reminderOn = false, reminderTouched = false, formatting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        db = Db.get(this);
        cats = db.categories();
        editId = getIntent().getLongExtra("debtId", 0);
        if (editId > 0) {
            editing = db.debt(editId);
            if (editing == null) {
                finish();
                return;
            }
        }
        dueAt = Jalali.startOfDay(System.currentTimeMillis()) + 7 * DAY + 12 * 3600000L;

        setContentView(buildUi());
        if (editing != null) fill();
        attachListeners();
        syncUi();
    }

    private View buildUi() {
        LinearLayout root = Ui.col(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Col.BG);

        // نوار بالا
        FrameLayout header = new FrameLayout(this);
        header.setBackground(Ui.headerBg(this));
        header.setPadding(Ui.dp(this, 14), Ui.statusBar(this) + Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 16));
        LinearLayout hrow = Ui.row(this);
        FrameLayout back = new FrameLayout(this);
        back.setBackground(Ui.round(this, 0x33FFFFFF, 20));
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        back.addView(Ui.icon(this, R.drawable.ic_arrow_back, Color.WHITE, 22), new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER));
        Ui.click(back, new Runnable() {
            @Override
            public void run() {
                finish();
            }
        });
        hrow.addView(back);
        TextView title = Ui.text(this, editing == null ? "ثبت بدهی جدید" : "ویرایش بدهی", 17, Color.WHITE, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 12));
        title.setLayoutParams(tlp);
        hrow.addView(title);
        header.addView(hrow);
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scroll.setLayoutParams(slp);
        LinearLayout page = Ui.page(this);
        scroll.addView(page, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);

        // ---------- کارت اطلاعات بدهی ----------
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "اطلاعات بدهی", 14, Col.TEXT, true));
        card.addView(Ui.space(this, 4));

        addField(card, "عنوان بدهی *");
        etTitle = Ui.input(this, "مثلاً: قسط وام مسکن");
        etTitle.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        card.addView(etTitle);

        addField(card, "سرفصل بدهی *");
        // کادر انتخاب سرفصل: برخلاف EditText، سفید با حاشیه، نقطه رنگی، فلش رو به پایین و راهنمای لمس است
        LinearLayout catBox = Ui.row(this);
        catBox.setBackground(selectBg());
        Ui.pad(catBox, 14, 10, 12, 10);
        catDot = new View(this);
        catDot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
        catBox.addView(catDot);
        LinearLayout catCol = Ui.col(this);
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cclp.setMarginStart(Ui.dp(this, 10));
        catCol.setLayoutParams(cclp);
        tvCat = Ui.text(this, "", 15, Col.TEXT, true);
        catCol.addView(tvCat);
        TextView catHint = Ui.text(this, "برای انتخاب سرفصل، این کادر را بزنید", 10.5f, Col.MUTED, false);
        Ui.pad(catHint, 0, 4, 0, 0);
        catCol.addView(catHint);
        catBox.addView(catCol);
        catBox.addView(Ui.icon(this, R.drawable.ic_expand_more, Col.PRIMARY, 26));
        Ui.click(catBox, new Runnable() {
            @Override
            public void run() {
                pickCategory();
            }
        });
        card.addView(catBox);

        addField(card, "نوع بدهی");
        LinearLayout kindRow = Ui.row(this);
        tvKindSingle = Ui.text(this, "یکجا (یک قسط)", 13, Col.TEXT, false);
        tvKindSingle.setGravity(Gravity.CENTER);
        Ui.pad(tvKindSingle, 8, 12, 8, 12);
        kindRow.addView(tvKindSingle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvKindInstall = Ui.text(this, "اقساط ماهانه", 13, Col.TEXT, false);
        tvKindInstall.setGravity(Gravity.CENTER);
        Ui.pad(tvKindInstall, 8, 12, 8, 12);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        klp.setMarginStart(Ui.dp(this, 8));
        kindRow.addView(tvKindInstall, klp);
        card.addView(kindRow);

        addField(card, "مبلغ کل (تومان) *");
        etAmount = Ui.numberInput(this, "مثلاً: 12,000,000");
        etAmount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        card.addView(etAmount);

        tvDueLabel = addField(card, "تاریخ سررسید *");
        LinearLayout dueBox = Ui.row(this);
        dueBox.setBackground(Ui.round(this, Col.SOFT, 14));
        Ui.pad(dueBox, 14, 13, 14, 13);
        dueBox.addView(Ui.icon(this, R.drawable.ic_calendar, Col.PRIMARY, 19));
        tvDue = Ui.text(this, "", 15, Col.TEXT, true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.setMarginStart(Ui.dp(this, 10));
        tvDue.setLayoutParams(dlp);
        dueBox.addView(tvDue);
        Ui.click(dueBox, new Runnable() {
            @Override
            public void run() {
                pickDue();
            }
        });
        card.addView(dueBox);

        boxInstall = Ui.col(this);
        LinearLayout rowI = Ui.row(this);
        LinearLayout colCount = Ui.col(this);
        colCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addField(colCount, "تعداد اقساط *");
        etCount = Ui.numberInput(this, "مثلاً: ۱۲");
        etCount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        colCount.addView(etCount);
        rowI.addView(colCount);
        LinearLayout colInt = Ui.col(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.setMarginStart(Ui.dp(this, 10));
        colInt.setLayoutParams(ilp);
        addField(colInt, "فاصله اقساط");
        LinearLayout intBox = Ui.row(this);
        intBox.setBackground(selectBg());
        Ui.pad(intBox, 12, 12, 8, 12);
        tvInterval = Ui.text(this, "", 13, Col.TEXT, true);
        tvInterval.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        intBox.addView(tvInterval);
        intBox.addView(Ui.icon(this, R.drawable.ic_expand_more, Col.PRIMARY, 22));
        Ui.click(intBox, new Runnable() {
            @Override
            public void run() {
                pickInterval();
            }
        });
        colInt.addView(intBox);
        rowI.addView(colInt);
        boxInstall.addView(rowI);
        tvSummary = Ui.text(this, "", 12, Col.PRIMARY, true);
        Ui.pad(tvSummary, 2, 10, 2, 0);
        boxInstall.addView(tvSummary);
        card.addView(boxInstall);

        addField(card, "توضیحات (اختیاری)");
        etNotes = Ui.input(this, "هر توضیح دیگری درباره این بدهی...");
        etNotes.setSingleLine(false);
        etNotes.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etNotes.setGravity(Gravity.TOP | Gravity.START);
        etNotes.setMinLines(2);
        etNotes.setMaxLines(4);
        etNotes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        card.addView(etNotes);
        page.addView(card);

        // ---------- کارت یادآوری ----------
        page.addView(Ui.space(this, 12));
        LinearLayout rem = Ui.card(this);
        LinearLayout r1 = Ui.row(this);
        LinearLayout rc = Ui.col(this);
        rc.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rc.addView(Ui.text(this, "یادآوری قبل از سررسید", 13.5f, Col.TEXT, true));
        TextView rsub = Ui.text(this, "در تاریخ و ساعت دلخواه، اعلان یادآوری ارسال می‌شود", 11, Col.MUTED, false);
        Ui.pad(rsub, 0, 4, 0, 0);
        rc.addView(rsub);
        r1.addView(rc);
        swRemind = new Switch(this);
        r1.addView(swRemind);
        rem.addView(r1);

        reminderBox = Ui.col(this);
        LinearLayout rb = Ui.row(this);
        rb.setBackground(Ui.round(this, Col.SOFT, 12));
        Ui.pad(rb, 12, 12, 12, 12);
        rb.addView(Ui.icon(this, R.drawable.ic_bell, Col.ORANGE, 18));
        tvReminder = Ui.text(this, "", 13, Col.TEXT, true);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rlp.setMarginStart(Ui.dp(this, 9));
        tvReminder.setLayoutParams(rlp);
        rb.addView(tvReminder);
        rb.addView(Ui.icon(this, R.drawable.ic_edit, Col.MUTED, 16));
        Ui.click(rb, new Runnable() {
            @Override
            public void run() {
                pickReminder();
            }
        });
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rblp.topMargin = Ui.dp(this, 10);
        reminderBox.addView(rb, rblp);
        TextView rhint = Ui.text(this, "برای تغییر تاریخ و ساعت یادآوری روی کادر بالا بزنید.", 11, Col.MUTED, false);
        Ui.pad(rhint, 2, 7, 0, 0);
        reminderBox.addView(rhint);
        rem.addView(reminderBox);
        page.addView(rem);

        // ---------- هشدار ویرایش اقساط پرداخت‌شده ----------
        if (editing != null && editing.paidCount > 0) {
            page.addView(Ui.space(this, 12));
            LinearLayout warn = Ui.col(this);
            warn.setBackground(Ui.round(this, 0xFFFFF6E5, 14));
            Ui.pad(warn, 14, 12, 14, 12);
            TextView wt = Ui.text(this, "این بدهی " + Jalali.faNum(editing.paidCount) + " قسط پرداخت‌شده دارد. با ذخیره تغییرات، فقط عنوان، سرفصل، توضیحات و یادآوری به‌روزرسانی می‌شود و مبلغ، تعداد و تاریخ اقساط تغییری نمی‌کند.", 11.5f, 0xFF8A5A00, false);
            warn.addView(wt);
            page.addView(warn);
        }

        page.addView(Ui.space(this, 18));
        tvSave = Ui.button(this, "ذخیره بدهی", Col.PRIMARY, Color.WHITE);
        Ui.click(tvSave, new Runnable() {
            @Override
            public void run() {
                save();
            }
        });
        page.addView(tvSave, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (editing != null) {
            page.addView(Ui.space(this, 10));
            TextView del = Ui.outlineButton(this, "حذف بدهی", Col.RED);
            Ui.click(del, new Runnable() {
                @Override
                public void run() {
                    confirmDelete();
                }
            });
            page.addView(del, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        page.addView(Ui.space(this, 24));
        return root;
    }

    private TextView addField(LinearLayout parent, String label) {
        TextView t = Ui.text(this, label, 12, Col.TEXT, true);
        Ui.pad(t, 2, 14, 0, 6);
        parent.addView(t);
        return t;
    }

    private void fill() {
        etTitle.setText(editing.title);
        etNotes.setText(editing.notes);
        for (int i = 0; i < cats.size(); i++) {
            if (cats.get(i).id == editing.categoryId) selCat = i;
        }
        kind = editing.kind == 1 ? 1 : 0;
        dueAt = editing.firstDue;
        reminderOn = editing.reminderAt > 0;
        reminderAt = editing.reminderAt;
        reminderTouched = reminderOn;
        etAmount.setText(Fmt.group(editing.total));
        if (editing.count > 1) etCount.setText(String.valueOf(editing.count));
        for (int i = 0; i < INTERVAL_VALUES.length; i++) {
            if (INTERVAL_VALUES[i] == editing.interval) selInterval = i;
        }
        swRemind.setChecked(reminderOn);
        tvSave.setText("ذخیره تغییرات");
    }

    private void attachListeners() {
        tvKindSingle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                kind = 0;
                syncUi();
            }
        });
        tvKindInstall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                kind = 1;
                syncUi();
            }
        });
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (formatting) return;
                long v = Fmt.parse(s.toString());
                String f = v == 0 ? "" : Fmt.group(v);
                if (!f.equals(s.toString())) {
                    formatting = true;
                    etAmount.setText(f);
                    etAmount.setSelection(f.length());
                    formatting = false;
                }
                updateSummary();
            }
        });
        etCount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSummary();
            }
        });
        swRemind.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                reminderOn = isChecked;
                if (reminderOn && reminderAt == 0) reminderAt = defaultReminder(dueAt);
                syncReminder();
            }
        });
    }

    private void syncUi() {
        // نوع بدهی
        boolean single = kind == 0;
        tvKindSingle.setBackground(single ? Ui.round(this, Col.PRIMARY, 12) : Ui.round(this, Col.SOFT, 12));
        tvKindSingle.setTextColor(single ? Color.WHITE : Col.TEXT);
        tvKindSingle.setTypeface(single ? Ui.BOLD : Ui.REG);
        tvKindInstall.setBackground(!single ? Ui.round(this, Col.PRIMARY, 12) : Ui.round(this, Col.SOFT, 12));
        tvKindInstall.setTextColor(!single ? Color.WHITE : Col.TEXT);
        tvKindInstall.setTypeface(!single ? Ui.BOLD : Ui.REG);
        boxInstall.setVisibility(single ? View.GONE : View.VISIBLE);
        tvDueLabel.setText(single ? "تاریخ سررسید *" : "تاریخ اولین قسط *");
        tvDue.setText(Jalali.withWeekday(dueAt));
        syncSelects();
        syncReminder();
        updateSummary();
    }

    private android.graphics.drawable.GradientDrawable selectBg() {
        return Ui.roundStroke(this, Col.CARD, 0xFFD3DAE8, 1.2f, 14);
    }

    private void syncSelects() {
        if (selCat >= cats.size()) selCat = 0;
        if (selInterval < 0 || selInterval >= INTERVAL_NAMES.length) selInterval = 0;
        Category c = cats.get(selCat);
        tvCat.setText(c.name);
        catDot.setBackground(Ui.round(this, c.color, 6));
        tvInterval.setText(INTERVAL_NAMES[selInterval]);
    }

    /** دیالوگ انتخاب سرفصل با نمایش رنگ و علامت انتخاب */
    private void pickCategory() {
        LinearLayout box = Ui.col(this);
        Ui.pad(box, 8, 6, 8, 6);
        final int n = cats.size();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            final Category c = cats.get(i);
            boolean selected = idx == selCat;
            LinearLayout r = Ui.row(this);
            r.setBackground(Ui.round(this, selected ? Ui.alpha(Col.PRIMARY, 0.09f) : Color.TRANSPARENT, 12));
            Ui.pad(r, 12, 11, 12, 11);
            View dot = new View(this);
            dot.setBackground(Ui.round(this, c.color, 6));
            dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
            r.addView(dot);
            TextView nm = Ui.text(this, c.name, 14, Col.TEXT, selected);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.setMarginStart(Ui.dp(this, 10));
            nm.setLayoutParams(nlp);
            r.addView(nm);
            if (selected) r.addView(Ui.icon(this, R.drawable.ic_check, Col.PRIMARY, 20));
            Ui.click(r, new Runnable() {
                @Override
                public void run() {
                    selCat = idx;
                    syncSelects();
                    lastPickDialog.dismiss();
                }
            });
            box.addView(r);
        }
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("انتخاب سرفصل بدهی")
                .setView(sv)
                .setNegativeButton("انصراف", null)
                .create();
        lastPickDialog = dlg;
        dlg.show();
        if (dlg.getWindow() != null) dlg.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    private AlertDialog lastPickDialog;

    private void pickInterval() {
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("انتخاب فاصله اقساط")
                .setSingleChoiceItems(INTERVAL_NAMES, selInterval, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        selInterval = which;
                        syncSelects();
                        updateSummary();
                        d.dismiss();
                    }
                })
                .setNegativeButton("انصراف", null)
                .create();
        dlg.show();
        if (dlg.getWindow() != null) dlg.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    private void syncReminder() {
        swRemind.setChecked(reminderOn);
        reminderBox.setVisibility(reminderOn ? View.VISIBLE : View.GONE);
        if (reminderAt > 0) {
            tvReminder.setText(Jalali.withWeekday(reminderAt) + " • ساعت " + Jalali.formatTime(reminderAt));
        }
    }

    private long defaultReminder(long due) {
        long t = Jalali.startOfDay(due) - Reminders.defaultDays(this) * DAY;
        int[] j = Jalali.of(t);
        return Jalali.millis(j[0], j[1], j[2], Reminders.defaultHour(this), Reminders.defaultMinute(this));
    }

    private void updateSummary() {
        if (tvSummary == null) return;
        if (kind != 1) {
            tvSummary.setVisibility(View.GONE);
            return;
        }
        tvSummary.setVisibility(View.VISIBLE);
        long total = Fmt.parse(etAmount.getText().toString());
        int count = (int) Fmt.parse(etCount.getText().toString());
        int pos = Math.max(0, Math.min(selInterval, INTERVAL_VALUES.length - 1));
        int interval = INTERVAL_VALUES[pos];
        if (total <= 0 || count < 2) {
            tvSummary.setText("برای مشاهده مبلغ هر قسط، مبلغ کل و تعداد اقساط را وارد کنید.");
            return;
        }
        long per = total / count;
        long last = Jalali.plusMonths(dueAt, (count - 1) * interval);
        tvSummary.setText("مبلغ هر قسط: " + Fmt.money(per) + "\nآخرین قسط: " + Jalali.format(last));
    }

    private void pickDue() {
        JalaliPicker.pick(this, "انتخاب تاریخ سررسید", dueAt, new JalaliPicker.Callback() {
            @Override
            public void onPick(long millis) {
                dueAt = millis;
                if (!reminderTouched) reminderAt = defaultReminder(dueAt);
                syncUi();
            }
        });
    }

    private void pickReminder() {
        final long base = reminderAt > 0 ? reminderAt : defaultReminder(dueAt);
        JalaliPicker.pick(this, "تاریخ یادآوری", base, new JalaliPicker.Callback() {
            @Override
            public void onPick(final long millis) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(base);
                new TimePickerDialog(DebtFormActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        int[] j = Jalali.of(millis);
                        reminderAt = Jalali.millis(j[0], j[1], j[2], hourOfDay, minute);
                        reminderTouched = true;
                        reminderOn = true;
                        syncReminder();
                    }
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
            }
        });
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        if (title.length() == 0) {
            etTitle.setError("عنوان بدهی را وارد کنید");
            etTitle.requestFocus();
            return;
        }
        boolean lockedInstallments = editing != null && editing.paidCount > 0;
        long total = Fmt.parse(etAmount.getText().toString());
        int count = 1;
        int interval = 1;
        if (!lockedInstallments) {
            if (total <= 0) {
                etAmount.setError("مبلغ کل را به تومان وارد کنید");
                etAmount.requestFocus();
                return;
            }
            if (kind == 1) {
                count = (int) Fmt.parse(etCount.getText().toString());
                if (count < 2 || count > 360) {
                    etCount.setError("تعداد اقساط باید بین ۲ تا ۳۶۰ باشد");
                    etCount.requestFocus();
                    return;
                }
                interval = INTERVAL_VALUES[Math.max(0, Math.min(selInterval, INTERVAL_VALUES.length - 1))];
            }
        }
        if (reminderOn && reminderAt <= System.currentTimeMillis()) {
            new AlertDialog.Builder(this)
                    .setTitle("زمان یادآوری گذشته است")
                    .setMessage("تاریخ و ساعت یادآوری انتخابی قبل از زمان فعلی است و اعلانی ارسال نمی‌شود. آیا بدهی ذخیره شود؟")
                    .setPositiveButton("ذخیره", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            persist();
                        }
                    })
                    .setNegativeButton("تغییر یادآوری", null)
                    .show();
            return;
        }
        persist();
    }

    private void persist() {
        String title = etTitle.getText().toString().trim();
        long total = Fmt.parse(etAmount.getText().toString());
        int count = 1;
        int interval = 1;
        if (kind == 1) {
            count = (int) Fmt.parse(etCount.getText().toString());
            if (count < 2) count = 1;
            interval = INTERVAL_VALUES[Math.max(0, Math.min(selInterval, INTERVAL_VALUES.length - 1))];
        }
        int catPos = Math.max(0, Math.min(selCat, cats.size() - 1));
        long catId = cats.get(catPos).id;

        Debt d = editing != null ? editing : new Debt();
        d.title = title;
        d.categoryId = catId;
        d.total = total;
        d.notes = etNotes.getText().toString().trim();
        d.kind = kind == 1 && count > 1 ? 1 : 0;
        d.count = count;
        d.interval = interval;
        d.firstDue = dueAt;
        d.reminderAt = reminderOn ? reminderAt : 0;

        if (editing != null) {
            boolean regen = db.updateDebt(d);
            Ui.toast(this, regen ? "بدهی به‌روزرسانی شد" : "اطلاعات به‌روزرسانی شد؛ اقساط پرداخت‌شده حفظ شد");
        } else {
            db.addDebt(d);
            Ui.toast(this, "بدهی با موفقیت ثبت شد");
        }
        Reminders.rescheduleAll(this);
        setResult(RESULT_OK);
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("حذف بدهی")
                .setMessage("آیا «" + editing.title + "» و همه اقساط آن حذف شود؟ این عمل قابل بازگشت نیست.")
                .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        db.deleteDebt(editId);
                        Reminders.rescheduleAll(DebtFormActivity.this);
                        Ui.toast(DebtFormActivity.this, "بدهی حذف شد");
                        setResult(RESULT_OK);
                        finish();
                    }
                })
                .setNegativeButton("انصراف", null)
                .show();
    }
}
