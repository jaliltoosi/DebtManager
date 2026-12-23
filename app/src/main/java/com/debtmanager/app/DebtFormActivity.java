package com.debtmanager.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * فرم ثبت و ویرایش بدهی با چهار نوع بدهی:
 * ۱) یک‌جا: مبلغ، تاریخ سررسید، توضیحات
 * ۲) ماهانه: مبلغ پرداختی هر ماه، تعداد ماه، تاریخ سررسید، توضیحات
 * ۳) بانکی ماهانه: کل مبلغ وام، درصد وام، تعداد و فاصله اقساط، تاریخ سررسید اولین قسط (مبلغ هر قسط خودکار)
 * ۴) ماهانه با اقساط متفاوت: تعداد ماه و برای هر ماه مبلغ و تاریخ سررسید جداگانه
 * در همه انواع: یادآوری با متن دلخواه و ارسال پیامک به شماره انتخابی
 */
public class DebtFormActivity extends Activity {

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(T.wrap(base));
    }

    private static String[] translateAll(String[] items) {
        String[] out = new String[items.length];
        for (int i = 0; i < items.length; i++) out[i] = T.t(items[i]);
        return out;
    }

    private static final long DAY = 86400000L;
    private static final int[] INTERVAL_VALUES = {1, 2, 3, 6, 12};
    private static final String[] INTERVAL_NAMES = {"ماهانه (هر ۱ ماه)", "هر ۲ ماه", "هر ۳ ماه", "هر ۶ ماه", "سالانه (هر ۱۲ ماه)"};
    private static final int REQ_SMS = 701;

    private Db db;
    private List<Category> cats;
    private long editId = 0;
    private Debt editing;

    private EditText etTitle, etAmount, etCount, etRate, etNotes, etReminderText, etReminderPhone, etDay;
    private TextView tvCat, tvCatHint, tvInterval, tvDue, tvDueLabel, tvReminder, tvSummary, tvSave, tvAmountLabel, tvAmountWords, tvCountLabel, tvTypeHint, tvCountHint, btnCountPlus, btnCountMinus, tvDayLabel, tvDayHint;
    private View catDot;
    private FrameLayout catBadge;
    private TextView tvTypeTitle;
    private LinearLayout boxAmount, boxCount, boxBank, boxVary, varyBox, dueBoxOuter, dayBoxOuter;
    private LinearLayout reminderBox, phoneBox;
    private Switch swRemind, swSms;
    private View headerView;

    private int selCat = 0, selInterval = 0, type = 0;
    private boolean smsOn = false;
    private long dueAt;
    private long reminderAt = 0;
    private boolean reminderOn = false, reminderTouched = false, formatting = false, filling = false, pendingSave = false, varySyncing = false;
    private AlertDialog lastPickDialog;

    private static class VaryRow {
        EditText amount;
        TextView dueTv;
        long dueAt;
        String amountText = "";
    }

    private final List<VaryRow> varyRows = new ArrayList<>();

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
        dueAt = Jalali.startOfDay(System.currentTimeMillis()) + 7 * DAY;
        if (editing == null) {
            type = cats.isEmpty() ? 0 : cats.get(0).debtType;
        }

        View rootView = buildUi();
        setContentView(rootView);
        Ui.applyEdgeToEdge(this, rootView, headerView, null, true);
        if (editing != null) fill();
        attachListeners();
        syncUi();
    }

    private View buildUi() {
        LinearLayout root = Ui.col(this);
        root.setLayoutDirection(T.dir());
        root.setBackgroundColor(Col.BG);

        // نوار بالا
        FrameLayout header = new FrameLayout(this);
        headerView = header;
        header.setBackground(Ui.headerBg(this));
        header.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 16));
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
        TextView title = Ui.text(this, editing == null ? T.t("ثبت بدهی جدید") : T.t("ویرایش بدهی"), 17, Color.WHITE, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 12));
        title.setLayoutParams(tlp);
        hrow.addView(title);

        FrameLayout help = new FrameLayout(this);
        help.setBackground(Ui.round(this, 0x33FFFFFF, 20));
        LinearLayout.LayoutParams helpLp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        helpLp.setMarginStart(Ui.dp(this, 8));
        help.setLayoutParams(helpLp);
        help.addView(Ui.icon(this, R.drawable.ic_help, Color.WHITE, 22),
                new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER));
        Ui.click(help, new Runnable() {
            @Override
            public void run() {
                Help.show(DebtFormActivity.this, T.t("راهنمای ثبت بدهی"), Help.FORM);
            }
        });
        hrow.addView(help);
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
        LinearLayout infoHead = Ui.row(this);
        TextView infoTitle = Ui.text(this, T.t("اطلاعات بدهی"), 14, Col.TEXT, true);
        infoTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoHead.addView(infoTitle);
        infoHead.addView(Help.iconButton(this, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 28, T.t("راهنمای ثبت بدهی"), Help.FORM));
        card.addView(infoHead);
        card.addView(Ui.space(this, 4));

        addField(card, T.t("عنوان بدهی *"));
        etTitle = Ui.input(this, T.t("مثلاً: قسط وام مسکن"));
        etTitle.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        card.addView(etTitle);

        addField(card, T.t("سرفصل بدهی *"));
        LinearLayout catBox = Ui.row(this);
        catBox.setLayoutDirection(T.dir());
        catBox.setBackground(Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.05f), Ui.alpha(Col.PRIMARY, 0.22f), 1.2f, 16));
        Ui.pad(catBox, 12, 10, 12, 10);
        catBadge = new FrameLayout(this);
        catBadge.setBackground(Ui.round(this, Col.SOFT, 11));
        catBadge.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        catDot = new View(this);
        catBadge.addView(catDot, new FrameLayout.LayoutParams(Ui.dp(this, 14), Ui.dp(this, 14), Gravity.CENTER));
        catBox.addView(catBadge);
        LinearLayout catCol = Ui.col(this);
        catCol.setLayoutDirection(T.dir());
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cclp.setMarginStart(Ui.dp(this, 10));
        cclp.setMarginEnd(Ui.dp(this, 8));
        catCol.setLayoutParams(cclp);
        tvCat = Ui.text(this, "", 15, Col.TEXT, true);
        tvCat.setGravity(Gravity.START);
        tvCat.setTextDirection(T.textDir());
        catCol.addView(tvCat);
        tvCatHint = Ui.text(this, "", 10.5f, Col.MUTED, false);
        tvCatHint.setGravity(Gravity.START);
        tvCatHint.setTextDirection(T.textDir());
        Ui.pad(tvCatHint, 0, 4, 0, 0);
        catCol.addView(tvCatHint);
        catBox.addView(catCol);
        catBox.addView(Ui.icon(this, R.drawable.ic_expand_more, Col.PRIMARY, 26));
        Ui.click(catBox, new Runnable() {
            @Override
            public void run() {
                pickCategory();
            }
        });
        card.addView(catBox);

        // نوع بدهی (فقط خواندنی؛ بر اساس نوع سرفصل انتخابی تعیین می‌شود)
        addField(card, T.t("نوع بدهی"));
        TextView typeSub = Ui.text(this, T.t("نوع بدهی به‌صورت خودکار از روی نوع سرفصل انتخاب‌شده تعیین می‌شود و در این فرم قابل انتخاب دستی نیست؛ برای تغییر نوع، سرفصل را عوض کنید یا نوع سرفصل را از تنظیمات ویرایش کنید."), 11, Col.MUTED, false);
        typeSub.setGravity(Gravity.START);
        typeSub.setTextDirection(T.textDir());
        Ui.pad(typeSub, 2, 0, 0, 8);
        card.addView(typeSub);
        LinearLayout typeInfo = Ui.col(this);
        typeInfo.setLayoutDirection(T.dir());
        typeInfo.setBackground(Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.06f), Ui.alpha(Col.PRIMARY, 0.20f), 1.2f, 14));
        Ui.pad(typeInfo, 12, 10, 12, 10);
        tvTypeTitle = Ui.text(this, "", 12.5f, Col.PRIMARY, true);
        tvTypeTitle.setGravity(Gravity.START);
        tvTypeTitle.setTextDirection(T.textDir());
        typeInfo.addView(tvTypeTitle);
        tvTypeHint = Ui.text(this, "", 11.5f, Col.TEXT, false);
        tvTypeHint.setGravity(Gravity.START);
        tvTypeHint.setTextDirection(T.textDir());
        Ui.pad(tvTypeHint, 0, 5, 0, 0);
        typeInfo.addView(tvTypeHint);
        LinearLayout.LayoutParams tilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tilp.topMargin = Ui.dp(this, 4);
        card.addView(typeInfo, tilp);

        // مبلغ (یک‌جا / ماهانه / بانکی)
        boxAmount = Ui.col(this);
        tvAmountLabel = addField(boxAmount, T.withCurrency(T.t("مبلغ (تومان) *")));
        etAmount = Ui.numberInput(this, T.t("مثلاً: 12,000,000"));
        etAmount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        boxAmount.addView(etAmount);
        // نمایش زنده مبلغ به حروف
        tvAmountWords = Ui.text(this, "", 11.5f, Col.PRIMARY, true);
        tvAmountWords.setGravity(Gravity.START);
        tvAmountWords.setTextDirection(T.textDir());
        Ui.pad(tvAmountWords, 2, 6, 2, 2);
        tvAmountWords.setVisibility(View.GONE);
        boxAmount.addView(tvAmountWords);
        card.addView(boxAmount);

        // تعداد ماه / تعداد اقساط (قابل تایپ یا کم/زیاد کردن با دکمه‌ها)
        boxCount = Ui.col(this);
        tvCountLabel = addField(boxCount, T.t("تعداد ماه *"));
        LinearLayout countRow = Ui.row(this);
        countRow.setLayoutDirection(T.dir());
        countRow.setBackground(Ui.roundStroke(this, Col.CARD, 0xFFD3DAE8, 1.2f, 14));
        Ui.pad(countRow, 8, 7, 8, 7);
        btnCountPlus = stepButton("+", Col.PRIMARY);
        countRow.addView(btnCountPlus);
        etCount = Ui.numberInput(this, T.t("مثلاً: ۱۲"));
        etCount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        etCount.setGravity(Gravity.CENTER);
        etCount.setTextDirection(View.TEXT_DIRECTION_LTR);
        etCount.setTextColor(Col.PRIMARY);
        etCount.setTypeface(Ui.BOLD);
        etCount.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17);
        etCount.setBackground(Ui.round(this, Col.SOFT, 12));
        Ui.pad(etCount, 8, 11, 8, 11);
        LinearLayout.LayoutParams eclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        eclp.setMarginStart(Ui.dp(this, 8));
        eclp.setMarginEnd(Ui.dp(this, 8));
        countRow.addView(etCount, eclp);
        btnCountMinus = stepButton("−", Col.PRIMARY);
        countRow.addView(btnCountMinus);
        boxCount.addView(countRow);
        tvCountHint = Ui.text(this, "", 10.5f, Col.MUTED, false);
        tvCountHint.setGravity(Gravity.START);
        tvCountHint.setTextDirection(T.textDir());
        Ui.pad(tvCountHint, 2, 7, 2, 0);
        boxCount.addView(tvCountHint);
        card.addView(boxCount);

        // بانکی: درصد وام + فاصله اقساط
        boxBank = Ui.row(this);
        LinearLayout colRate = Ui.col(this);
        colRate.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addField(colRate, T.t("درصد وام (اختیاری)"));
        etRate = Ui.numberInput(this, T.t("مثلاً: 18"));
        etRate.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        etRate.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        colRate.addView(etRate);
        boxBank.addView(colRate);
        LinearLayout colInt = Ui.col(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.setMarginStart(Ui.dp(this, 10));
        colInt.setLayoutParams(ilp);
        addField(colInt, T.t("فاصله اقساط"));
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
        boxBank.addView(colInt);
        card.addView(boxBank);

        // اقساط متفاوت
        boxVary = Ui.col(this);
        TextView varyHint = Ui.text(this, T.t("برای هر ماه/قسط، مبلغ و تاریخ سررسید آن را وارد کنید:"), 11.5f, Col.MUTED, false);
        Ui.pad(varyHint, 2, 6, 0, 6);
        boxVary.addView(varyHint);
        varyBox = Ui.col(this);
        boxVary.addView(varyBox);
        card.addView(boxVary);

        // تاریخ سررسید (یک‌جا / ماهانه / بانکی)
        dueBoxOuter = Ui.col(this);
        tvDueLabel = addField(dueBoxOuter, T.t("تاریخ سررسید *"));
        LinearLayout dueBox = Ui.row(this);
        dueBox.setLayoutDirection(T.dir());
        dueBox.setBackground(Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.06f), Ui.alpha(Col.PRIMARY, 0.22f), 1.2f, 16));
        Ui.pad(dueBox, 12, 11, 12, 11);
        FrameLayout dueIcon = new FrameLayout(this);
        dueIcon.setBackground(Ui.round(this, Ui.alpha(Col.PRIMARY, 0.12f), 11));
        dueIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        dueIcon.addView(Ui.icon(this, R.drawable.ic_calendar, Col.PRIMARY, 19),
                new FrameLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19), Gravity.CENTER));
        dueBox.addView(dueIcon);
        tvDue = Ui.text(this, "", 15, Col.TEXT, true);
        tvDue.setGravity(Gravity.START);
        tvDue.setTextDirection(T.textDir());
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.setMarginStart(Ui.dp(this, 10));
        dlp.setMarginEnd(Ui.dp(this, 8));
        tvDue.setLayoutParams(dlp);
        dueBox.addView(tvDue);
        dueBox.addView(Ui.pill(this, T.t("تغییر"), Col.PRIMARY));
        Ui.click(dueBox, new Runnable() {
            @Override
            public void run() {
                pickDue();
            }
        });
        dueBoxOuter.addView(dueBox);
        card.addView(dueBoxOuter);

        // روز پرداخت قسط (فقط برای نوع ماهانه): دریافت شماره روز ۱ تا ۳۱
        dayBoxOuter = Ui.col(this);
        tvDayLabel = addField(dayBoxOuter, T.t("روز پرداخت قسط *"));
        LinearLayout dayRow = Ui.row(this);
        dayRow.setLayoutDirection(T.dir());
        dayRow.setBackground(Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.06f), Ui.alpha(Col.PRIMARY, 0.22f), 1.2f, 16));
        Ui.pad(dayRow, 12, 9, 12, 9);
        FrameLayout dayIcon = new FrameLayout(this);
        dayIcon.setBackground(Ui.round(this, Ui.alpha(Col.PRIMARY, 0.12f), 11));
        dayIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        dayIcon.addView(Ui.icon(this, R.drawable.ic_calendar, Col.PRIMARY, 19),
                new FrameLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19), Gravity.CENTER));
        dayRow.addView(dayIcon);
        etDay = Ui.numberInput(this, T.t("مثلاً: ۵"));
        etDay.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        etDay.setGravity(Gravity.CENTER);
        etDay.setTextDirection(View.TEXT_DIRECTION_LTR);
        etDay.setTextColor(Col.PRIMARY);
        etDay.setTypeface(Ui.BOLD);
        etDay.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17);
        etDay.setBackground(Ui.round(this, Col.SOFT, 12));
        Ui.pad(etDay, 8, 10, 8, 10);
        LinearLayout.LayoutParams edlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        edlp.setMarginStart(Ui.dp(this, 10));
        edlp.setMarginEnd(Ui.dp(this, 8));
        dayRow.addView(etDay, edlp);
        dayRow.addView(Ui.pill(this, T.t("روز"), Col.PRIMARY));
        dayBoxOuter.addView(dayRow);
        tvDayHint = Ui.text(this, "", 11, Col.MUTED, false);
        tvDayHint.setGravity(Gravity.START);
        tvDayHint.setTextDirection(T.textDir());
        Ui.pad(tvDayHint, 2, 7, 2, 0);
        dayBoxOuter.addView(tvDayHint);
        card.addView(dayBoxOuter);
        // روز پیش‌فرض: روز تاریخ سررسید پیش‌فرض (امروز + ۷ روز)
        etDay.setText(Jalali.faNum(Jalali.of(dueAt)[2]));

        tvSummary = Ui.text(this, "", 12, Col.PRIMARY, true);
        Ui.pad(tvSummary, 2, 10, 2, 0);
        card.addView(tvSummary);

        addField(card, T.t("توضیحات (اختیاری)"));
        etNotes = Ui.input(this, T.t("هر توضیح دیگری درباره این بدهی..."));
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
        rc.addView(Ui.text(this, T.t("یادآوری قبل از سررسید"), 13.5f, Col.TEXT, true));
        TextView rsub = Ui.text(this, T.t("در تاریخ و ساعت دلخواه، آلارم و اعلان با متن دلخواه شما ارسال می‌شود"), 11, Col.MUTED, false);
        Ui.pad(rsub, 0, 4, 0, 0);
        rc.addView(rsub);
        r1.addView(rc);
        View remHelp = Help.iconButton(this, Col.PRIMARY, Ui.alpha(Col.PRIMARY, 0.08f), 30, T.t("راهنمای یادآوری"), Help.FORM_REMINDER);
        LinearLayout.LayoutParams rhlp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        rhlp.setMarginEnd(Ui.dp(this, 8));
        remHelp.setLayoutParams(rhlp);
        r1.addView(remHelp);
        swRemind = new Switch(this);
        r1.addView(swRemind);
        rem.addView(r1);

        reminderBox = Ui.col(this);
        LinearLayout rb = Ui.row(this);
        rb.setLayoutDirection(T.dir());
        rb.setBackground(Ui.roundStroke(this, Ui.alpha(Col.ORANGE, 0.08f), Ui.alpha(Col.ORANGE, 0.28f), 1.2f, 14));
        Ui.pad(rb, 10, 10, 10, 10);
        FrameLayout rbIcon = new FrameLayout(this);
        rbIcon.setBackground(Ui.round(this, Ui.alpha(Col.ORANGE, 0.15f), 10));
        rbIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        rbIcon.addView(Ui.icon(this, R.drawable.ic_bell, Col.ORANGE, 18),
                new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18), Gravity.CENTER));
        rb.addView(rbIcon);
        tvReminder = Ui.text(this, "", 13, Col.TEXT, true);
        tvReminder.setGravity(Gravity.START);
        tvReminder.setTextDirection(T.textDir());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rlp.setMarginStart(Ui.dp(this, 9));
        rlp.setMarginEnd(Ui.dp(this, 8));
        tvReminder.setLayoutParams(rlp);
        rb.addView(tvReminder);
        rb.addView(Ui.pill(this, T.t("تغییر"), Col.ORANGE));
        Ui.click(rb, new Runnable() {
            @Override
            public void run() {
                pickReminder();
            }
        });
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rblp.topMargin = Ui.dp(this, 10);
        reminderBox.addView(rb, rblp);
        TextView rhint = Ui.text(this, T.t("برای تغییر تاریخ و ساعت یادآوری روی کادر بالا بزنید."), 11, Col.MUTED, false);
        Ui.pad(rhint, 2, 7, 0, 0);
        reminderBox.addView(rhint);

        TextView ctLabel = Ui.text(this, T.t("متن دلخواه یادآوری (اختیاری)"), 12, Col.TEXT, true);
        Ui.pad(ctLabel, 2, 12, 0, 6);
        reminderBox.addView(ctLabel);
        etReminderText = Ui.input(this, T.t("مثلاً: قسط وام مسکن را پرداخت کن"));
        etReminderText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
        reminderBox.addView(etReminderText);

        LinearLayout smsRow = Ui.row(this);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = Ui.dp(this, 12);
        LinearLayout srl = Ui.col(this);
        srl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        srl.addView(Ui.text(this, T.t("ارسال پیامک یادآوری"), 13, Col.TEXT, true));
        TextView smsHint = Ui.text(this, T.t("در زمان یادآوری، پیامک به شماره زیر ارسال می‌شود"), 11, Col.MUTED, false);
        Ui.pad(smsHint, 0, 4, 0, 0);
        srl.addView(smsHint);
        smsRow.addView(srl);
        swSms = new Switch(this);
        smsRow.addView(swSms);
        reminderBox.addView(smsRow, srlp);

        phoneBox = Ui.col(this);
        etReminderPhone = Ui.input(this, T.t("شماره موبایل، مثلاً 09121234567"));
        etReminderPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etReminderPhone.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        etReminderPhone.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        phoneBox.addView(etReminderPhone);
        LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phlp.topMargin = Ui.dp(this, 8);
        reminderBox.addView(phoneBox, phlp);

        rem.addView(reminderBox);
        page.addView(rem);

        // ---------- هشدار ویرایش اقساط پرداخت‌شده ----------
        if (editing != null && editing.paidCount > 0) {
            page.addView(Ui.space(this, 12));
            LinearLayout warn = Ui.col(this);
            warn.setBackground(Ui.round(this, 0xFFFFF6E5, 14));
            Ui.pad(warn, 14, 12, 14, 12);
            TextView wt = Ui.text(this, T.t("این بدهی ") + Jalali.faNum(editing.paidCount) + T.t(" قسط پرداخت‌شده دارد. با ذخیره تغییرات، فقط عنوان، سرفصل، توضیحات و یادآوری به‌روزرسانی می‌شود و مبلغ، تعداد و تاریخ اقساط تغییری نمی‌کند."), 11.5f, 0xFF8A5A00, false);
            warn.addView(wt);
            page.addView(warn);
        }

        page.addView(Ui.space(this, 18));
        tvSave = Ui.button(this, T.t("ذخیره بدهی"), Col.PRIMARY, Color.WHITE);
        Ui.click(tvSave, new Runnable() {
            @Override
            public void run() {
                save();
            }
        });
        page.addView(tvSave, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (editing != null) {
            page.addView(Ui.space(this, 10));
            TextView del = Ui.outlineButton(this, T.t("حذف بدهی"), Col.RED);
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

    private TextView stepButton(String label, int color) {
        TextView b = Ui.text(this, label, 21, color, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(this, Ui.alpha(color, 0.12f), 12));
        Ui.pad(b, 0, 0, 0, 2);
        b.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        return b;
    }

    /** تغییر تعداد ماه با دکمه‌های + و − (۲ تا ۱۲۰ برای اقساط متفاوت، تا ۳۶۰ برای سایر انواع) */
    private void nudgeCount(int delta) {
        int max = type == 3 ? 120 : 360;
        int cur = (int) Fmt.parse(etCount.getText().toString());
        int base = cur <= 0 ? 12 : cur;
        int next = Math.max(2, Math.min(max, base + delta));
        etCount.setText(Jalali.faNum(next));
        etCount.setSelection(etCount.getText().length());
    }

    private TextView addField(LinearLayout parent, String label) {
        TextView t = Ui.text(this, label, 12, Col.TEXT, true);
        Ui.pad(t, 2, 14, 0, 6);
        parent.addView(t);
        return t;
    }

    // ---------------- پر کردن فرم در حالت ویرایش ----------------

    private void fill() {
        filling = true;
        etTitle.setText(editing.title);
        etNotes.setText(editing.notes);
        for (int i = 0; i < cats.size(); i++) {
            if (cats.get(i).id == editing.categoryId) selCat = i;
        }
        type = Math.max(0, Math.min(3, editing.debtType));
        dueAt = editing.firstDue;
        etDay.setText(Jalali.faNum(Jalali.of(dueAt)[2]));
        reminderOn = editing.reminderAt > 0;
        reminderAt = editing.reminderAt;
        reminderTouched = reminderOn;
        etReminderText.setText(editing.reminderText == null ? "" : editing.reminderText);
        smsOn = editing.reminderPhone != null && editing.reminderPhone.trim().length() > 0;
        etReminderPhone.setText(editing.reminderPhone == null ? "" : editing.reminderPhone);
        for (int i = 0; i < INTERVAL_VALUES.length; i++) {
            if (INTERVAL_VALUES[i] == editing.interval) selInterval = i;
        }
        if (type == 0) {
            etAmount.setText(Fmt.group(editing.total));
        } else if (type == 1) {
            int m = Math.max(1, editing.count);
            etCount.setText(Jalali.faNum(m));
            etAmount.setText(Fmt.group(editing.total / m));
        } else if (type == 2) {
            etCount.setText(Jalali.faNum(Math.max(2, editing.count)));
            etAmount.setText(Fmt.group(editing.total));
            etRate.setText("");
        } else {
            int m = Math.max(1, editing.count);
            etCount.setText(Jalali.faNum(m));
            varyRows.clear();
            for (Inst i : db.installments(editing.id)) {
                VaryRow r = new VaryRow();
                r.dueAt = i.dueAt;
                r.amountText = Fmt.group(i.amount);
                varyRows.add(r);
            }
            if (varyRows.isEmpty() && !cats.isEmpty()) {
                // بدون قسط: ردیف‌های پیش‌فرض
                for (int i = 0; i < m; i++) {
                    VaryRow r = new VaryRow();
                    r.dueAt = i == 0 ? dueAt : Jalali.plusMonths(dueAt, i);
                    varyRows.add(r);
                }
            }
            rebuildVaryViews();
        }
        tvSave.setText(T.t("ذخیره تغییرات"));
        filling = false;
    }

    private void attachListeners() {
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
                updateAmountWords();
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
                if (filling) return;
                if (type == 3) {
                    int n = monthsValue();
                    if (n >= 2 && n <= 120) {
                        etCount.setError(null);
                        syncVaryRows(n);
                    } else if (n > 120) {
                        etCount.setError(T.t("حداکثر ۱۲۰ ماه"));
                    }
                }
                updateSummary();
            }
        });
        Ui.click(btnCountPlus, new Runnable() {
            @Override
            public void run() {
                nudgeCount(1);
            }
        });
        Ui.click(btnCountMinus, new Runnable() {
            @Override
            public void run() {
                nudgeCount(-1);
            }
        });
        etRate.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (filling) return;
                updateSummary();
            }
        });
        etDay.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (filling) return;
                if (type != 1) return;
                int d = dayValue();
                if (d >= 1 && d <= 31) {
                    etDay.setError(null);
                    dueAt = monthlyDueAt(d);
                    if (!reminderTouched) reminderAt = defaultReminder(dueAt);
                } else if (d > 31) {
                    etDay.setError(T.t("روز باید بین ۱ تا ۳۱ باشد"));
                }
                updateDayHint();
                syncReminder();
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
        swSms.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                smsOn = isChecked;
                syncReminder();
            }
        });
    }

    private android.graphics.drawable.GradientDrawable selectBg() {
        return Ui.roundStroke(this, Col.CARD, 0xFFD3DAE8, 1.2f, 14);
    }

    // ---------------- همگام‌سازی رابط کاربری ----------------

    /** نوع بدهی برای بدهی جدید (یا ویرایش بدون قسط پرداخت‌شده) از روی نوع سرفصل انتخابی تعیین می‌شود */
    private void applyCategoryType(Category c) {
        if (editing != null && editing.paidCount > 0) return;
        if (c.debtType != type) {
            type = c.debtType;
            if (type == 3) {
                int cur = (int) Fmt.parse(etCount.getText().toString());
                if (cur < 2 || cur > 120) etCount.setText(Jalali.faNum(12));
            } else if (type != 0 && etCount.getText().toString().trim().length() == 0) {
                etCount.setText(Jalali.faNum(12));
            }
        }
    }

    private int dayValue() {
        if (etDay == null) return 0;
        return (int) Fmt.parse(etDay.getText().toString());
    }

    /**
     * تاریخ اولین قسط برای نوع ماهانه بر اساس «روز پرداخت قسط» (۱ تا ۳۱).
     * بدهی جدید: نزدیک‌ترین روز انتخابی از امروز به بعد؛ ویرایش: همان ماه اولین قسط قبلی.
     */
    private long monthlyDueAt(int day) {
        int d = Math.max(1, Math.min(31, day));
        if (editing != null) {
            if (editing.paidCount > 0) return editing.firstDue;
            int[] e = Jalali.of(editing.firstDue);
            int dd = Math.min(d, Jalali.monthDays(e[0], e[1]));
            return Jalali.millis(e[0], e[1], dd, 12, 0);
        }
        long today = Jalali.startOfDay(System.currentTimeMillis());
        int[] j = Jalali.of(today);
        int dd = Math.min(d, Jalali.monthDays(j[0], j[1]));
        long cand = Jalali.millis(j[0], j[1], dd, 12, 0);
        if (cand < today) {
            int[] n = Jalali.addMonth(j[0], j[1], 1);
            dd = Math.min(d, Jalali.monthDays(n[0], n[1]));
            cand = Jalali.millis(n[0], n[1], dd, 12, 0);
        }
        return cand;
    }

    /** تاریخ قسط شماره offset از ماه اولین قسط، با حفظ «روز پرداخت» و اصلاح برای ماه‌های کوتاه‌تر */
    private long monthlyAt(int offset, int day) {
        int[] j = Jalali.of(dueAt);
        int[] n = Jalali.addMonth(j[0], j[1], offset);
        int dd = Math.min(Math.max(1, Math.min(31, day)), Jalali.monthDays(n[0], n[1]));
        return Jalali.millis(n[0], n[1], dd, 12, 0);
    }

    private List<Inst> monthlyInsts(long total, int count, int day) {
        List<Inst> out = new ArrayList<>();
        long base = total / count;
        int[] j = Jalali.of(dueAt);
        for (int i = 0; i < count; i++) {
            Inst ins = new Inst();
            ins.seq = i + 1;
            ins.amount = (i == count - 1) ? (total - base * (count - 1)) : base;
            int[] n = Jalali.addMonth(j[0], j[1], i);
            int dd = Math.min(Math.max(1, Math.min(31, day)), Jalali.monthDays(n[0], n[1]));
            ins.dueAt = Jalali.millis(n[0], n[1], dd, 12, 0);
            out.add(ins);
        }
        return out;
    }

    private void updateDayHint() {
        if (tvDayHint == null) return;
        int d = dayValue();
        if (d < 1 || d > 31) {
            tvDayHint.setText(T.t("روز پرداخت قسط را به‌صورت عددی بین ۱ تا ۳۱ وارد کنید."));
            return;
        }
        int[] fd = Jalali.of(dueAt);
        String note = d > Jalali.monthDays(fd[0], fd[1]) ? T.t(" • در ماه‌های کوتاه‌تر، آخرین روز ماه محاسبه می‌شود") : "";
        tvDayHint.setText(T.t("روز ") + Jalali.faNum(d) + T.t(" هر ماه • اولین قسط: ") + Jalali.withWeekday(dueAt) + note);
    }

    private void syncUi() {
        boolean single = type == 0, monthly = type == 1, bank = type == 2, vary = type == 3;
        if (tvTypeTitle != null) tvTypeTitle.setText(T.t("نوع بدهی: ") + T.t(Debt.TYPE_NAMES[type]));
        tvTypeHint.setText(T.t(Debt.TYPE_DESCRIPTIONS[type]));
        boxAmount.setVisibility(vary ? View.GONE : View.VISIBLE);
        boxCount.setVisibility(single ? View.GONE : View.VISIBLE);
        boxBank.setVisibility(bank ? View.VISIBLE : View.GONE);
        boxVary.setVisibility(vary ? View.VISIBLE : View.GONE);
        dueBoxOuter.setVisibility((vary || monthly) ? View.GONE : View.VISIBLE);
        dayBoxOuter.setVisibility(monthly ? View.VISIBLE : View.GONE);
        tvAmountLabel.setText(single ? T.withCurrency(T.t("مبلغ (تومان) *")) : monthly ? T.withCurrency(T.t("مبلغ پرداختی هر ماه (تومان) *")) : T.withCurrency(T.t("کل مبلغ وام (تومان) *")));
        tvCountLabel.setText((monthly || vary) ? T.t("تعداد ماه *") : T.t("تعداد اقساط *"));
        if (vary) {
            tvCountHint.setText(T.t("تعداد ماه را می‌توانید تایپ کنید یا با دکمه‌های + و − تغییر دهید؛ با تغییر آن، ردیف‌های اقساط خودکار اضافه یا کم می‌شوند."));
        } else if (monthly) {
            tvCountHint.setText(T.t("تعداد ماه را می‌توانید تایپ کنید یا با دکمه‌های + و − تغییر دهید (۲ تا ۳۶۰ ماه)."));
        } else if (bank) {
            tvCountHint.setText(T.t("تعداد اقساط را می‌توانید تایپ کنید یا با دکمه‌های + و − تغییر دهید (۲ تا ۳۶۰ قسط)."));
        } else {
            tvCountHint.setText("");
        }
        tvCountHint.setVisibility(single ? View.GONE : View.VISIBLE);
        tvDueLabel.setText(single ? T.t("تاریخ سررسید *") : T.t("تاریخ سررسید اولین قسط *"));
        tvDue.setText(Jalali.withWeekday(dueAt));
        if (monthly) {
            int d = dayValue();
            if (d >= 1 && d <= 31) {
                dueAt = monthlyDueAt(d);
                if (!reminderTouched && reminderOn) reminderAt = defaultReminder(dueAt);
            }
            updateDayHint();
        }
        syncSelects();
        if (vary) {
            int n = monthsValue();
            if (n >= 2 && n <= 120) syncVaryRows(n);
        }
        syncReminder();
        updateSummary();
    }

    private void syncSelects() {
        if (cats.isEmpty()) cats = db.categories();
        if (selCat >= cats.size()) selCat = 0;
        if (selInterval < 0 || selInterval >= INTERVAL_NAMES.length) selInterval = 0;
        if (cats.isEmpty()) {
            tvCat.setText("");
            tvCatHint.setText(T.t("سرفصلی تعریف نشده است • برای افزودن بزنید"));
            catDot.setBackground(Ui.round(this, Col.GRAY, 7));
            tvInterval.setText(T.t(INTERVAL_NAMES[selInterval]));
            return;
        }
        Category c = cats.get(selCat);
        tvCat.setText(c.name);
        tvCatHint.setText(T.t("نوع این سرفصل: ") + c.typeName() + T.t(" • برای تغییر سرفصل بزنید"));
        catDot.setBackground(Ui.round(this, c.color, 7));
        if (catBadge != null) catBadge.setBackground(Ui.round(this, Ui.alpha(c.color, 0.16f), 11));
        tvInterval.setText(T.t(INTERVAL_NAMES[selInterval]));
    }

    private void syncReminder() {
        if (swRemind.isChecked() != reminderOn) swRemind.setChecked(reminderOn);
        reminderBox.setVisibility(reminderOn ? View.VISIBLE : View.GONE);
        if (reminderAt > 0) {
            tvReminder.setText(Jalali.withWeekday(reminderAt) + T.t(" • ساعت ") + Jalali.formatTime(reminderAt));
        }
        if (swSms.isChecked() != smsOn) swSms.setChecked(smsOn);
        phoneBox.setVisibility(smsOn ? View.VISIBLE : View.GONE);
    }

    // ---------------- انتخاب‌گرها ----------------

    /** دیالوگ انتخاب سرفصل با نمایش رنگ و نوع بدهی، همراه با امکان افزودن سرفصل جدید با تعیین نوع */
    private void pickCategory() {
        cats = db.categories();
        if (cats.isEmpty()) {
            CategoryEditor.show(this, db, null, new CategoryEditor.OnSaved() {
                @Override
                public void onSaved(Category c) {
                    cats = db.categories();
                    selCat = 0;
                    for (int i = 0; i < cats.size(); i++) {
                        if (cats.get(i).id == c.id) selCat = i;
                    }
                    applyCategoryType(c);
                    syncUi();
                }
            });
            return;
        }
        LinearLayout box = Ui.col(this);
        box.setLayoutDirection(T.dir());
        Ui.pad(box, 0, 2, 0, 2);
        final int n = cats.size();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            final Category c = cats.get(i);
            boolean selected = idx == selCat;
            LinearLayout r = Ui.row(this);
            r.setLayoutDirection(T.dir());
            r.setBackground(selected
                    ? Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.08f), Col.PRIMARY, 1.6f, 14)
                    : Ui.round(this, Col.SOFT, 14));
            Ui.pad(r, 13, 11, 13, 11);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = Ui.dp(this, 8);
            View dot = new View(this);
            dot.setBackground(Ui.round(this, c.color, 6));
            dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
            r.addView(dot);
            LinearLayout nameCol = Ui.col(this);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.setMarginStart(Ui.dp(this, 10));
            nameCol.setLayoutParams(nlp);
            TextView nm = Ui.text(this, c.name, 14, selected ? Col.PRIMARY : Col.TEXT, selected);
            nm.setGravity(Gravity.START);
            nm.setTextDirection(T.textDir());
            nameCol.addView(nm);
            TextView typeTv = Ui.text(this, T.t("نوع بدهی: ") + c.typeName(), 10.5f, Col.MUTED, false);
            typeTv.setGravity(Gravity.START);
            typeTv.setTextDirection(T.textDir());
            Ui.pad(typeTv, 0, 3, 0, 0);
            nameCol.addView(typeTv);
            r.addView(nameCol);
            if (selected) r.addView(Ui.icon(this, R.drawable.ic_check, Col.PRIMARY, 20));
            Ui.click(r, new Runnable() {
                @Override
                public void run() {
                    selCat = idx;
                    if (lastPickDialog != null) lastPickDialog.dismiss();
                    // نوع بدهی از روی نوع تعریف‌شده برای سرفصل انتخابی تعیین می‌شود
                    applyCategoryType(c);
                    syncUi();
                }
            });
            box.addView(r, rlp);
        }

        // افزودن سرفصل جدید همراه با تعیین نوع بدهی، در همان فرم ثبت بدهی
        TextView addCat = Ui.outlineButton(this, T.t("+ افزودن سرفصل جدید با تعیین نوع بدهی"), Col.PRIMARY);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addLp.topMargin = Ui.dp(this, 12);
        Ui.click(addCat, new Runnable() {
            @Override
            public void run() {
                if (lastPickDialog != null) lastPickDialog.dismiss();
                CategoryEditor.show(DebtFormActivity.this, db, null, new CategoryEditor.OnSaved() {
                    @Override
                    public void onSaved(Category c) {
                        cats = db.categories();
                        selCat = 0;
                        for (int i = 0; i < cats.size(); i++) {
                            if (cats.get(i).id == c.id) selCat = i;
                        }
                        applyCategoryType(c);
                        syncUi();
                    }
                });
            }
        });
        box.addView(addCat, addLp);

        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        lastPickDialog = Dialogs.sheet(this, R.drawable.ic_label, Col.PRIMARY, T.t("انتخاب سرفصل بدهی"),
                T.t("نوع بدهی برای بدهی جدید از روی نوع سرفصل انتخاب‌شده تعیین می‌شود"), sv, 0.56f, T.t("انصراف"));
    }

    private void pickInterval() {
        Dialogs.list(this, R.drawable.ic_calendar, Col.PRIMARY, T.t("انتخاب فاصله اقساط"),
                T.t("فاصله زمانی بین اقساط را انتخاب کنید"), translateAll(INTERVAL_NAMES), selInterval, new Dialogs.OnPick() {
                    @Override
                    public void onPick(int index) {
                        selInterval = index;
                        syncSelects();
                        updateSummary();
                    }
                });
    }

    private int monthsValue() {
        return (int) Fmt.parse(etCount.getText().toString());
    }

    private int intervalValue() {
        return INTERVAL_VALUES[Math.max(0, Math.min(selInterval, INTERVAL_VALUES.length - 1))];
    }

    private double rateValue() {
        String s = etRate.getText().toString();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') b.append(ch);
            else if (ch >= '۰' && ch <= '۹') b.append((char) ('0' + (ch - '۰')));
            else if (ch >= '٠' && ch <= '٩') b.append((char) ('0' + (ch - '٠')));
            else if (ch == '.' || ch == '٫' || ch == ',') {
                if (b.indexOf(".") < 0) b.append('.');
            }
        }
        if (b.length() == 0) return 0;
        try {
            return Double.parseDouble(b.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------------- ردیف‌های اقساط متفاوت ----------------

    private void syncVaryRows(int n) {
        int target = Math.max(0, Math.min(n, 120));
        long base = dueAt > 0 ? dueAt : Jalali.startOfDay(System.currentTimeMillis());
        varySyncing = true;
        // فقط ردیف‌های انتهایی اضافه/حذف می‌شوند تا با هر تغییر تعداد، همه نمایش‌ها از نو ساخته نشوند
        while (varyRows.size() > target) {
            varyRows.remove(varyRows.size() - 1);
            if (varyBox != null && varyBox.getChildCount() > varyRows.size()) {
                varyBox.removeViewAt(varyBox.getChildCount() - 1);
            }
        }
        while (varyRows.size() < target) {
            int idx = varyRows.size();
            VaryRow r = new VaryRow();
            r.dueAt = idx == 0 ? base : Jalali.plusMonths(base, idx);
            varyRows.add(r);
            if (varyBox != null) addVaryRowView(idx, r);
        }
        varySyncing = false;
    }

    private void rebuildVaryViews() {
        if (varyBox == null) return;
        varySyncing = true;
        varyBox.removeAllViews();
        for (int i = 0; i < varyRows.size(); i++) {
            addVaryRowView(i, varyRows.get(i));
        }
        varySyncing = false;
    }

    private void addVaryRowView(final int idx, final VaryRow r) {
        LinearLayout row = Ui.row(this);
        row.setLayoutDirection(T.dir());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);
        TextView num = Ui.text(this, T.t("قسط ") + Jalali.faNum(idx + 1), 11.5f, Col.MUTED, true);
        num.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 50), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(num);
        final EditText amt = Ui.numberInput(this, T.t("مبلغ"));
        amt.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.5f);
        amt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)});
        amt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                r.amountText = s.toString();
                if (!varySyncing) updateSummary();
            }
        });
        if (r.amountText.length() > 0) amt.setText(r.amountText);
        r.amount = amt;
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(amt, alp);

        final LinearLayout chip = Ui.row(this);
        chip.setLayoutDirection(T.dir());
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(Ui.roundStroke(this, Ui.alpha(Col.PRIMARY, 0.07f), Ui.alpha(Col.PRIMARY, 0.22f), 1.2f, 11));
        Ui.pad(chip, 8, 9, 8, 9);
        chip.addView(Ui.icon(this, R.drawable.ic_calendar, Col.PRIMARY, 14));
        final TextView dt = Ui.text(this, Jalali.formatShort(r.dueAt), 12, Col.PRIMARY, true);
        dt.setGravity(Gravity.CENTER);
        dt.setTextDirection(T.textDir());
        LinearLayout.LayoutParams dtlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dtlp.setMarginStart(Ui.dp(this, 5));
        chip.addView(dt, dtlp);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.setMarginStart(Ui.dp(this, 8));
        row.addView(chip, dlp);
        r.dueTv = dt;
        Ui.click(chip, new Runnable() {
            @Override
            public void run() {
                pickVaryDate(idx);
            }
        });
        varyBox.addView(row);
    }

    private void pickVaryDate(final int idx) {
        if (idx < 0 || idx >= varyRows.size()) return;
        final VaryRow r = varyRows.get(idx);
        JalaliPicker.pick(this, T.t("تاریخ سررسید قسط ") + Jalali.faNum(idx + 1), r.dueAt, new JalaliPicker.Callback() {
            @Override
            public void onPick(long millis) {
                r.dueAt = millis;
                if (r.dueTv != null) r.dueTv.setText(Jalali.formatShort(r.dueAt));
                if (idx == 0) {
                    dueAt = millis;
                    if (reminderOn && !reminderTouched) reminderAt = defaultReminder(dueAt);
                    syncReminder();
                }
                updateSummary();
            }
        });
    }

    // ---------------- خلاصه و محاسبات ----------------

    /** نمایش زنده مبلغ واردشده به حروف زیر کادر مبلغ */
    private void updateAmountWords() {
        if (tvAmountWords == null) return;
        if (type == 3) {
            tvAmountWords.setVisibility(View.GONE);
            return;
        }
        long v = Fmt.parse(etAmount.getText().toString());
        if (v <= 0) {
            tvAmountWords.setVisibility(View.GONE);
            return;
        }
        tvAmountWords.setText(T.t("به حروف: ") + Words.toman(v));
        tvAmountWords.setVisibility(View.VISIBLE);
    }

    private void updateSummary() {
        if (tvSummary == null) return;
        updateAmountWords();
        if (type == 0) {
            tvSummary.setVisibility(View.GONE);
            return;
        }
        tvSummary.setVisibility(View.VISIBLE);
        if (type == 1) {
            long per = Fmt.parse(etAmount.getText().toString());
            int months = monthsValue();
            if (per <= 0 || months < 2) {
                tvSummary.setText(T.t("برای مشاهده مبلغ کل و آخرین قسط، مبلغ هر ماه و تعداد ماه را وارد کنید."));
                return;
            }
            long total = per * months;
            int day = dayValue();
            long last = (day >= 1 && day <= 31) ? monthlyAt(months - 1, day) : Jalali.plusMonths(dueAt, months - 1);
            String dayLine = (day >= 1 && day <= 31) ? T.t("روز پرداخت قسط: روز ") + Jalali.faNum(day) + T.t(" هر ماه") + "\n" : "";
            tvSummary.setText(T.t("مبلغ کل: ") + Fmt.money(total) + T.t("\nمبلغ هر قسط: ") + Fmt.money(per) + "\n" + dayLine + T.t("آخرین قسط: ") + Jalali.format(last));
        } else if (type == 2) {
            long loan = Fmt.parse(etAmount.getText().toString());
            int n = monthsValue();
            int interval = intervalValue();
            double rate = rateValue();
            if (loan <= 0 || n < 2) {
                tvSummary.setText(T.t("برای محاسبه خودکار مبلغ هر قسط، کل مبلغ وام، تعداد اقساط و درصد وام را وارد کنید."));
                return;
            }
            long total = Math.round(loan * (1.0 + rate / 100.0));
            long base = total / n;
            long lastAmt = total - base * (n - 1);
            long lastDue = Jalali.plusMonths(dueAt, (n - 1) * interval);
            StringBuilder sb = new StringBuilder();
            sb.append(T.t("مبلغ هر قسط: ")).append(Fmt.money(base));
            if (lastAmt != base) sb.append(T.t("  |  آخرین قسط: ")).append(Fmt.money(lastAmt));
            sb.append(T.t("\nکل مبلغ بازپرداخت: ")).append(Fmt.money(total));
            if (rate > 0) sb.append(T.t("  |  درصد وام: ")).append(Jalali.faNum(trimNum(rate))).append(T.t("٪"));
            sb.append(T.t("\nآخرین قسط: ")).append(Jalali.format(lastDue));
            tvSummary.setText(sb.toString());
        } else if (type == 3) {
            long sum = 0;
            int filled = 0;
            for (VaryRow r : varyRows) {
                long a = Fmt.parse(r.amountText);
                if (a > 0) {
                    sum += a;
                    filled++;
                }
            }
            if (varyRows.isEmpty()) {
                tvSummary.setText(T.t("تعداد ماه را وارد کنید تا ردیف‌های هر قسط نمایش داده شود."));
            } else {
                String varyText = T.t("تعداد اقساط: ") + Jalali.faNum(varyRows.size()) + T.t("  •  جمع مبالغ واردشده: ") + Fmt.money(sum)
                        + " (" + Jalali.faNum(filled) + T.t(" از ") + Jalali.faNum(varyRows.size()) + ")";
                if (sum > 0) varyText += "\n" + T.t("به حروف: ") + Words.toman(sum);
                tvSummary.setText(varyText);
            }
        }
    }

    private static String trimNum(double d) {
        if (d == Math.rint(d)) return String.valueOf((long) d);
        return String.valueOf(d);
    }

    private long defaultReminder(long due) {
        long t = Jalali.startOfDay(due) - Reminders.defaultDays(this) * DAY;
        int[] j = Jalali.of(t);
        return Jalali.millis(j[0], j[1], j[2], Reminders.defaultHour(this), Reminders.defaultMinute(this));
    }

    private void pickDue() {
        JalaliPicker.pick(this, T.t("انتخاب تاریخ سررسید"), dueAt, new JalaliPicker.Callback() {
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
        JalaliPicker.pick(this, T.t("تاریخ یادآوری"), base, new JalaliPicker.Callback() {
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

    // ---------------- اعتبارسنجی و ذخیره ----------------

    private boolean validateFields() {
        boolean locked = editing != null && editing.paidCount > 0;
        if (locked) return true;
        if (type == 0) {
            if (Fmt.parse(etAmount.getText().toString()) <= 0) {
                etAmount.setError(T.t("مبلغ بدهی را وارد کنید"));
                etAmount.requestFocus();
                return false;
            }
        } else if (type == 1) {
            if (Fmt.parse(etAmount.getText().toString()) <= 0) {
                etAmount.setError(T.t("مبلغ پرداختی هر ماه را وارد کنید"));
                etAmount.requestFocus();
                return false;
            }
            int m = monthsValue();
            if (m < 2 || m > 360) {
                etCount.setError(T.t("تعداد ماه باید بین ۲ تا ۳۶۰ باشد"));
                etCount.requestFocus();
                return false;
            }
            int day = dayValue();
            if (day < 1 || day > 31) {
                etDay.setError(T.t("روز پرداخت قسط باید بین ۱ تا ۳۱ باشد"));
                etDay.requestFocus();
                return false;
            }
        } else if (type == 2) {
            if (Fmt.parse(etAmount.getText().toString()) <= 0) {
                etAmount.setError(T.t("کل مبلغ وام را وارد کنید"));
                etAmount.requestFocus();
                return false;
            }
            int n = monthsValue();
            if (n < 2 || n > 360) {
                etCount.setError(T.t("تعداد اقساط باید بین ۲ تا ۳۶۰ باشد"));
                etCount.requestFocus();
                return false;
            }
            double rate = rateValue();
            if (rate < 0 || rate > 300) {
                etRate.setError(T.t("درصد وام باید بین ۰ تا ۳۰۰ باشد"));
                etRate.requestFocus();
                return false;
            }
        } else if (type == 3) {
            int m = monthsValue();
            if (m < 2 || m > 120) {
                etCount.setError(T.t("تعداد ماه باید بین ۲ تا ۱۲۰ باشد"));
                etCount.requestFocus();
                return false;
            }
            if (varyRows.size() != m) syncVaryRows(m);
            for (int i = 0; i < varyRows.size(); i++) {
                VaryRow r = varyRows.get(i);
                if (Fmt.parse(r.amountText) <= 0) {
                    String msg = T.t("مبلغ قسط ") + Jalali.faNum(i + 1) + T.t(" را وارد کنید");
                    if (r.amount != null) {
                        r.amount.setError(msg);
                        r.amount.requestFocus();
                    }
                    Ui.toast(this, msg);
                    return false;
                }
                if (r.dueAt <= 0) {
                    Ui.toast(this, T.t("تاریخ سررسید قسط ") + Jalali.faNum(i + 1) + T.t(" را انتخاب کنید"));
                    return false;
                }
            }
        }
        return true;
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        if (title.length() == 0) {
            etTitle.setError(T.t("عنوان بدهی را وارد کنید"));
            etTitle.requestFocus();
            return;
        }
        cats = db.categories();
        if (cats.isEmpty()) {
            Ui.toast(this, T.t("ابتدا یک سرفصل بدهی تعریف کنید"));
            pickCategory();
            return;
        }
        if (!validateFields()) return;

        // بررسی پیامک یادآوری و مجوز ارسال پیامک
        if (reminderOn && smsOn) {
            String phone = etReminderPhone.getText().toString().trim();
            if (!Sms.isValidPhone(phone)) {
                etReminderPhone.setError(T.t("شماره موبایل معتبر وارد کنید (مثلاً 09121234567)"));
                etReminderPhone.requestFocus();
                Ui.toast(this, T.t("شماره پیامک یادآوری معتبر نیست"));
                return;
            }
            if (!Sms.hasPermission(this)) {
                pendingSave = true;
                requestPermissions(new String[]{Manifest.permission.SEND_SMS}, REQ_SMS);
                return;
            }
        }
        if (reminderOn && reminderAt <= System.currentTimeMillis()) {
            Dialogs.confirm(this, R.drawable.ic_clock, Col.ORANGE, T.t("زمان یادآوری گذشته است"),
                    T.t("تاریخ و ساعت یادآوری انتخابی قبل از زمان فعلی است و اعلان/پیامکی ارسال نمی‌شود. آیا بدهی ذخیره شود؟"),
                    T.t("ذخیره"), Col.PRIMARY, new Runnable() {
                        @Override
                        public void run() {
                            persist();
                        }
                    }, T.t("تغییر یادآوری"));
            return;
        }
        persist();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_SMS && pendingSave) {
            pendingSave = false;
            boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (!ok) Ui.toast(this, T.t("مجوز ارسال پیامک داده نشد؛ یادآوری پیامکی ارسال نمی‌شود"));
            persist();
        }
    }

    private List<Inst> evenInsts(long total, int count, int interval, long firstDue) {
        List<Inst> out = new ArrayList<>();
        long base = total / count;
        for (int i = 0; i < count; i++) {
            Inst ins = new Inst();
            ins.seq = i + 1;
            ins.amount = (i == count - 1) ? (total - base * (count - 1)) : base;
            ins.dueAt = i == 0 ? firstDue : Jalali.plusMonths(firstDue, i * interval);
            out.add(ins);
        }
        return out;
    }

    private void persist() {
        boolean locked = editing != null && editing.paidCount > 0;
        String title = etTitle.getText().toString().trim();
        long total;
        int count = 1;
        int interval = 1;
        long firstDue = dueAt;
        List<Inst> insts = new ArrayList<>();

        if (locked) {
            total = editing.total;
            count = editing.count;
            interval = editing.interval;
            firstDue = editing.firstDue;
        } else if (type == 0) {
            total = Fmt.parse(etAmount.getText().toString());
            insts = evenInsts(total, 1, 1, dueAt);
        } else if (type == 1) {
            long per = Fmt.parse(etAmount.getText().toString());
            count = monthsValue();
            total = per * count;
            int day = Math.max(1, Math.min(31, dayValue()));
            dueAt = monthlyDueAt(day);
            firstDue = dueAt;
            insts = monthlyInsts(total, count, day);
        } else if (type == 2) {
            long loan = Fmt.parse(etAmount.getText().toString());
            count = monthsValue();
            interval = intervalValue();
            double rate = rateValue();
            total = Math.round(loan * (1.0 + rate / 100.0));
            insts = evenInsts(total, count, interval, dueAt);
        } else {
            count = varyRows.size();
            interval = 1;
            long sum = 0;
            for (int i = 0; i < varyRows.size(); i++) {
                VaryRow r = varyRows.get(i);
                long a = Fmt.parse(r.amountText);
                sum += a;
                Inst ins = new Inst();
                ins.seq = i + 1;
                ins.amount = a;
                ins.dueAt = r.dueAt;
                insts.add(ins);
            }
            total = sum;
            firstDue = varyRows.isEmpty() ? dueAt : varyRows.get(0).dueAt;
        }

        int catPos = Math.max(0, Math.min(selCat, cats.size() - 1));
        long catId = cats.get(catPos).id;

        Debt d = editing != null ? editing : new Debt();
        d.title = title;
        d.categoryId = catId;
        d.total = total;
        d.notes = etNotes.getText().toString().trim();
        d.kind = type == 0 ? 0 : 1;
        d.debtType = type;
        d.count = Math.max(1, count);
        d.interval = Math.max(1, interval);
        d.firstDue = firstDue;
        d.reminderAt = reminderOn ? reminderAt : 0;
        d.reminderText = reminderOn ? etReminderText.getText().toString().trim() : "";
        d.reminderPhone = (reminderOn && smsOn) ? Sms.normalizePhone(etReminderPhone.getText().toString().trim()) : "";

        if (editing != null) {
            boolean regen = db.updateDebtFull(d, insts);
            Ui.toast(this, regen ? T.t("بدهی به‌روزرسانی شد") : T.t("اطلاعات به‌روزرسانی شد؛ اقساط پرداخت‌شده حفظ شد"));
        } else {
            db.importDebt(d, insts);
            Ui.toast(this, T.t("بدهی با موفقیت ثبت شد"));
        }
        // زمان‌بندی یادآوری‌ها پس از بازگشت به صفحه اصلی و در پس‌زمینه انجام می‌شود
        android.content.Intent savedResult = new android.content.Intent();
        savedResult.putExtra("debtsaved", true);
        setResult(RESULT_OK, savedResult);
        finish();
    }

    private void confirmDelete() {
        Dialogs.confirm(this, R.drawable.ic_trash, Col.RED, T.t("حذف بدهی"),
                T.t("آیا «") + editing.title + T.t("» و همه اقساط آن حذف شود؟ این عمل قابل بازگشت نیست."),
                T.t("حذف"), Col.RED, new Runnable() {
                    @Override
                    public void run() {
                        db.deleteDebt(editId);
                        Ui.toast(DebtFormActivity.this, T.t("بدهی حذف شد"));
                        setResult(RESULT_OK);
                        finish();
                    }
                }, T.t("انصراف"));
    }
}
