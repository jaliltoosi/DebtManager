package com.debtmanager.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** خروجی گرفتن و اشتراک‌گذاری بدهی‌ها (متن و CSV) */
public final class Export {

    private static final String FOOTER = "\n\n— ارسال‌شده از برنامه «مدیریت بدهی»";

    private Export() {
    }

    private static String status(Debt d) {
        if (d.settled()) return T.t("تسویه‌شده ✅");
        long today = Jalali.startOfDay(System.currentTimeMillis());
        if (d.nextDue > 0 && d.nextDue < today) return T.t("معوق ⚠️");
        return T.t("فعال");
    }

    /** متن قابل اشتراک‌گذاری یک بدهی به همراه اقساط */
    public static String debtText(Context c, Debt d, List<Inst> insts) {
        StringBuilder b = new StringBuilder();
        b.append("📌 ").append(d.title).append("\n");
        b.append(T.t("سرفصل: ")).append(d.categoryName).append(T.t(" • نوع: ")).append(d.typeName()).append("\n");
        b.append(T.t("وضعیت: ")).append(status(d)).append("\n");
        b.append(T.t("مبلغ کل: ")).append(Fmt.money(d.total)).append("\n");
        b.append(T.t("به حروف: ")).append(Words.money(d.total)).append("\n");
        b.append(T.t("پرداخت‌شده: ")).append(Fmt.money(d.paid)).append(" (").append(Jalali.faNum(d.progress())).append(T.t("٪)\n"));
        b.append(T.t("باقی‌مانده: ")).append(Fmt.money(d.remaining())).append("\n");
        if (d.nextDue > 0) {
            b.append(T.t("سررسید بعدی: ")).append(Jalali.withWeekday(d.nextDue))
                    .append(" (").append(Jalali.relative(Jalali.daysUntil(d.nextDue))).append(")\n");
        } else {
            b.append(T.t("همه اقساط پرداخت شده است ✅\n"));
        }
        if (d.reminderAt > 0) {
            b.append(T.t("یادآوری: ")).append(Jalali.formatDateTime(d.reminderAt)).append("\n");
        }
        if (d.reminderText != null && d.reminderText.trim().length() > 0) {
            b.append(T.t("متن یادآوری: ")).append(d.reminderText.trim()).append("\n");
        }
        if (d.reminderPhone != null && d.reminderPhone.trim().length() > 0) {
            b.append(T.t("پیامک یادآوری به: ")).append(d.reminderPhone.trim()).append("\n");
        }
        if (d.notes != null && d.notes.trim().length() > 0) {
            b.append(T.t("توضیحات: ")).append(d.notes.trim()).append("\n");
        }
        b.append(T.t("\nاقساط (")).append(Jalali.faNum(d.paidCount)).append(T.t(" از ")).append(Jalali.faNum(d.count)).append(T.t(" پرداخت‌شده):\n"));
        for (Inst i : insts) {
            b.append(T.t("• قسط ")).append(Jalali.faNum(i.seq)).append(" — ").append(Jalali.format(i.dueAt))
                    .append(" — ").append(Fmt.money(i.amount)).append(" — ")
                    .append(i.paid ? T.t("پرداخت‌شده") : T.t("پرداخت‌نشده"));
            if (!i.paid) b.append(" (").append(Jalali.relative(Jalali.daysUntil(i.dueAt))).append(")");
            b.append("\n");
        }
        b.append(T.t(FOOTER));
        return b.toString();
    }

    /** متن قابل اشتراک‌گذاری فهرست بدهی‌ها با جمع‌های کلی */
    public static String allText(Context c, List<Debt> list) {
        return allText(c, list, null);
    }

    /** مثل allText ولی با عنوان دلخواه (مثلاً برای اشتراک‌گذاری یک سرفصل خاص) */
    public static String allText(Context c, List<Debt> list, String heading) {
        StringBuilder b = new StringBuilder();
        long now = System.currentTimeMillis();
        b.append(T.t("📋 گزارش بدهی‌ها")).append(heading != null && heading.length() > 0 ? " — " + heading : "").append("\n");
        b.append(Jalali.withWeekday(now)).append(T.t(" • ساعت ")).append(Jalali.formatTime(now)).append("\n");
        b.append("──────────────────\n");
        long total = 0, paid = 0;
        int settled = 0;
        for (Debt d : list) {
            total += d.total;
            paid += d.paid;
            if (d.settled()) settled++;
            b.append("\n▪ ").append(d.title).append("\n");
            b.append(T.t("   سرفصل: ")).append(d.categoryName).append(T.t(" • نوع: ")).append(d.typeName()).append(T.t(" • وضعیت: ")).append(status(d)).append("\n");
            b.append(T.t("   کل: ")).append(Fmt.money(d.total)).append("\n");
            b.append(T.t("   پرداخت‌شده: ")).append(Fmt.money(d.paid)).append(" (").append(Jalali.faNum(d.progress())).append(T.t("٪)\n"));
            b.append(T.t("   باقی‌مانده: ")).append(Fmt.money(d.remaining())).append("\n");
            if (d.nextDue > 0) {
                b.append(T.t("   سررسید بعدی: ")).append(Jalali.format(d.nextDue))
                        .append(" (").append(Jalali.relative(Jalali.daysUntil(d.nextDue))).append(")\n");
            } else {
                b.append(T.t("   همه اقساط پرداخت شده ✅\n"));
            }
            if (d.reminderAt > 0) {
                b.append(T.t("   یادآوری: ")).append(Jalali.formatDateTime(d.reminderAt)).append("\n");
            }
            if (d.reminderText != null && d.reminderText.trim().length() > 0) {
                b.append(T.t("   متن یادآوری: ")).append(d.reminderText.trim()).append("\n");
            }
            if (d.reminderPhone != null && d.reminderPhone.trim().length() > 0) {
                b.append(T.t("   پیامک یادآوری به: ")).append(d.reminderPhone.trim()).append("\n");
            }
            if (d.notes != null && d.notes.trim().length() > 0) {
                b.append(T.t("   توضیحات: ")).append(d.notes.trim()).append("\n");
            }
        }
        b.append("\n──────────────────\n");
        b.append(T.t("تعداد بدهی‌ها: ")).append(Jalali.faNum(list.size())).append(T.t(" (تسویه‌شده: ")).append(Jalali.faNum(settled)).append(")\n");
        b.append(T.t("جمع کل: ")).append(Fmt.money(total)).append("\n");
        b.append(T.t("جمع پرداخت‌شده: ")).append(Fmt.money(paid)).append("\n");
        b.append(T.t("جمع باقی‌مانده: ")).append(Fmt.money(Math.max(0, total - paid))).append("\n");
        b.append(T.t(FOOTER));
        return b.toString();
    }

    public static void shareText(Activity a, String chooserTitle, String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, chooserTitle);
        i.putExtra(Intent.EXTRA_TEXT, text);
        try {
            a.startActivity(Intent.createChooser(i, chooserTitle));
        } catch (Throwable t) {
            Ui.toast(a, T.t("امکان اشتراک‌گذاری در این دستگاه وجود ندارد"));
        }
    }

    // ---------------- خروجی CSV ----------------

    private static String csv(String s) {
        if (s == null) return "";
        String v = s.replace("\"", "\"\"");
        return "\"" + v + "\"";
    }

    private static String jDate(long ms) {
        int[] j = Jalali.of(ms);
        return String.format(Locale.US, "%04d/%02d/%02d", j[0], j[1], j[2]);
    }

    /** CSV همه اقساط همه بدهی‌ها (سازگار با اکسل) */
    public static String buildCsv(Db db) {
        StringBuilder b = new StringBuilder();
        b.append(T.withCurrency(T.t("عنوان بدهی,سرفصل,نوع,شماره قسط,تعداد اقساط,مبلغ قسط (تومان),تاریخ سررسید (شمسی),وضعیت,مبلغ کل (تومان),پرداخت‌شده (تومان),باقی‌مانده (تومان),یادآوری,متن یادآوری,شماره پیامک یادآوری,توضیحات\n")));
        List<Debt> list = db.debts("", 0);
        for (Debt d : list) {
            List<Inst> insts = db.installments(d.id);
            String kind = d.typeName();
            String rem = d.reminderAt > 0 ? jDate(d.reminderAt) + " " + Jalali.formatTime(d.reminderAt) : "";
            String remText = d.reminderText == null ? "" : d.reminderText.replace("\r", " ").replace("\n", " ").trim();
            String remPhone = d.reminderPhone == null ? "" : d.reminderPhone.trim();
            String notes = d.notes == null ? "" : d.notes.replace("\r", " ").replace("\n", " ").trim();
            for (Inst i : insts) {
                b.append(csv(d.title)).append(',')
                        .append(csv(d.categoryName)).append(',')
                        .append(csv(kind)).append(',')
                        .append(i.seq).append(',')
                        .append(d.count).append(',')
                        .append(i.amount).append(',')
                        .append(csv(jDate(i.dueAt))).append(',')
                        .append(csv(i.paid ? T.t("پرداخت‌شده") : T.t("پرداخت‌نشده"))).append(',')
                        .append(d.total).append(',')
                        .append(d.paid).append(',')
                        .append(d.remaining()).append(',')
                        .append(csv(rem)).append(',')
                        .append(csv(remText)).append(',')
                        .append(csv(remPhone)).append(',')
                        .append(csv(notes)).append('\n');
            }
        }
        return b.toString();
    }

    /** ذخیره فایل CSV و بازگرداندن مسیر/URI برای نمایش به کاربر */
    public static void exportCsv(Activity a, Db db) {
        String name = "debts-" + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".csv";
        // BOM برای نمایش صحیح فارسی در اکسل
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = buildCsv(db).getBytes(java.nio.charset.Charset.forName("UTF-8"));
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DebtManager");
                Uri uri = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) throw new IllegalStateException(T.t("خطا در ساخت فایل"));
                OutputStream os = a.getContentResolver().openOutputStream(uri);
                if (os == null) throw new IllegalStateException(T.t("خطا در باز کردن فایل"));
                os.write(bom);
                os.write(body);
                os.flush();
                os.close();
                Ui.toast(a, T.t("خروجی CSV ذخیره شد: Download/DebtManager/") + name);
                shareCsvUri(a, uri, name);
            } else {
                File dir = a.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                if (dir == null) dir = a.getFilesDir();
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(bom);
                fos.write(body);
                fos.flush();
                fos.close();
                Ui.toast(a, T.t("خروجی CSV ذخیره شد: ") + f.getAbsolutePath());
            }
        } catch (Throwable t) {
            Ui.toast(a, T.t("خطا در ذخیره خروجی: ") + t.getMessage());
        }
    }

    private static void shareCsvUri(Activity a, Uri uri, String name) {
        shareFile(a, uri, name, "text/csv");
    }

    private static void shareFile(Activity a, Uri uri, String name, String mime) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, T.t("خروجی مدیریت بدهی — ") + name);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, T.t("ارسال یا ذخیره فایل خروجی")));
        } catch (Throwable ignored) {
            // فایل ذخیره شده است؛ ارسال فایل اجباری نیست
        }
    }

    // =====================================================================
    //  خروجی گرفتن و بارگذاری بدهی‌ها و سرفصل‌ها (فایل JSON با فرمت مشخص)
    // =====================================================================

    public static final String BACKUP_FORMAT = "debtmanager-backup";
    public static final int BACKUP_VERSION = 4;

    public static class BackupCat {
        public long id;
        public String name = "";
        public int color = Col.PRIMARY;
        public int debtType = 0;
        public int debtsCount;
        public int order;
    }

    public static class BackupInst {
        public int seq;
        public long amount;
        public long dueAt;
        public boolean paid;
        public long paidAt;
    }

    public static class BackupDebt {
        public long id;
        public String title = "";
        public String category = "";
        public long categoryId;
        public String notes = "";
        public long total;
        public int kind;
        public int debtType;
        public int months;
        public int count = 1;
        public int interval = 1;
        public long firstDue;
        public int paymentDay;
        public long reminderAt;
        public String reminderText = "";
        public String reminderPhone = "";
        public long createdAt;
        public List<BackupInst> insts = new ArrayList<>();
    }

    public static class Backup {
        public List<BackupCat> cats = new ArrayList<>();
        public List<BackupDebt> debts = new ArrayList<>();
    }

    /** نرمال‌سازی نام برای مقایسه تکراری بودن */
    private static String norm(String s) {
        if (s == null) return "";
        return s.trim().replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' ')
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** ساخت محتوای فایل خروجی (JSON) شامل سرفصل‌ها، بدهی‌ها و همه اقساط */
    public static String buildBackupJson(Db db) throws Exception {
        return buildBackupJson(db, 0);
    }

    /** تعداد ماه‌های بدهی: برای وام بانکی تعداد اقساط × فاصله اقساط، برای بقیه تعداد اقساط/ماه‌ها */
    public static int monthsOf(Debt d) {
        int cnt = Math.max(1, d.count);
        if (d.debtType == 2) return cnt * Math.max(1, d.interval);
        return cnt;
    }

    private static String hexColor(int color) {
        return String.format(Locale.US, "#%08X", color);
    }

    private static int parseHexColor(String hex, int fallback) {
        try {
            if (hex != null) {
                String h = hex.trim();
                if (h.startsWith("#")) h = h.substring(1);
                if (h.length() == 6) h = "FF" + h;
                if (h.length() == 8) return (int) Long.parseLong(h, 16);
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    /**
     * ساخت محتوای خروجی JSON برای همه بدهی‌ها (onlyDebtId=0)
     * یا فقط یک بدهی مشخص (onlyDebtId>0).
     * نسخه ۴: جزییات کامل سرفصل‌ها (شناسه، نام، رنگ، نوع)، تعداد ماه‌ها، خلاصه وضعیت
     * و فهرست کامل همه اقساط هر بدهی (پرداخت‌شده و پرداخت‌نشده) را شامل می‌شود.
     */
    public static String buildBackupJson(Db db, long onlyDebtId) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "DebtManager");
        root.put("app_name", "Qistly");
        root.put("format", BACKUP_FORMAT);
        root.put("version", BACKUP_VERSION);
        long now = System.currentTimeMillis();
        root.put("exported_at", now);
        root.put("exported_at_text", Jalali.formatDateTime(now));
        root.put("lang", T.lang());
        root.put("calendar", T.isJalali() ? "jalali" : "gregorian");
        root.put("export_type", onlyDebtId > 0 ? "single_debt" : "all");

        List<Debt> debts = db.debts("", 0);
        if (onlyDebtId > 0) {
            List<Debt> one = new ArrayList<>();
            for (Debt d : debts) if (d.id == onlyDebtId) one.add(d);
            debts = one;
        }

        List<Category> allCats = db.categories();
        JSONArray jc = new JSONArray();
        int order = 0;
        for (Category c : allCats) {
            if (onlyDebtId > 0) {
                boolean used = false;
                for (Debt d : debts) if (d.categoryId == c.id) used = true;
                if (!used) continue;
            }
            JSONObject o = new JSONObject();
            o.put("id", c.id);
            o.put("name", c.name);
            o.put("color", c.color);
            o.put("color_hex", hexColor(c.color));
            int ct = Math.max(0, Math.min(3, c.debtType));
            o.put("debt_type", ct);
            o.put("type_name", T.t(Debt.TYPE_NAMES[ct]));
            o.put("debts_count", db.countDebtsInCategory(c.id));
            o.put("order", order++);
            jc.put(o);
        }
        root.put("categories", jc);

        JSONArray jd = new JSONArray();
        long today = Jalali.startOfDay(now);
        for (Debt d : debts) {
            JSONObject o = new JSONObject();
            o.put("id", d.id);
            o.put("title", d.title);
            o.put("category", d.categoryName);
            o.put("category_id", d.categoryId);
            o.put("total", d.total);
            o.put("notes", d.notes == null ? "" : d.notes);
            o.put("kind", d.kind);
            int dt = Math.max(0, Math.min(3, d.debtType));
            o.put("debt_type", dt);
            o.put("type_name", d.typeName());
            o.put("months", monthsOf(d));
            o.put("count", d.count);
            o.put("interval", d.interval);
            o.put("first_due", d.firstDue);
            o.put("first_due_text", Jalali.format(d.firstDue));
            o.put("payment_day", Jalali.of(d.firstDue)[2]);
            o.put("reminder_at", d.reminderAt);
            o.put("reminder_text", d.reminderText == null ? "" : d.reminderText);
            o.put("reminder_phone", d.reminderPhone == null ? "" : d.reminderPhone);
            o.put("created_at", d.createdAt);
            JSONArray ji = new JSONArray();
            long paidSum = 0;
            int paidCnt = 0;
            for (Inst i : db.installmentsForBackup(d.id)) {
                JSONObject io = new JSONObject();
                io.put("seq", i.seq);
                io.put("amount", i.amount);
                io.put("due_at", i.dueAt);
                io.put("due_at_text", Jalali.format(i.dueAt));
                io.put("paid", i.paid);
                io.put("paid_at", i.paidAt);
                ji.put(io);
                if (i.paid) {
                    paidSum += i.amount;
                    paidCnt++;
                }
            }
            int instCount = ji.length();
            o.put("installments_count", instCount);
            o.put("paid_count", paidCnt);
            o.put("paid_amount", paidSum);
            o.put("remaining_amount", Math.max(0, d.total - paidSum));
            String st;
            if (instCount > 0 && paidCnt >= instCount) st = "settled";
            else if (d.nextDue > 0 && d.nextDue < today) st = "overdue";
            else st = "active";
            o.put("status", st);
            o.put("installments", ji);
            jd.put(o);
        }
        root.put("debts", jd);
        return root.toString(2);
    }

    /** ذخیره فایل خروجی JSON همه بدهی‌ها در Downloads/DebtManager (اندروید ۱۰+) یا پوشه برنامه */
    public static void exportBackup(Activity a, Db db) {
        exportBackup(a, db, 0);
    }

    /** ذخیره فایل خروجی JSON یک بدهی مشخص (debtId>0) یا همه بدهی‌ها (debtId=0) */
    public static void exportBackup(Activity a, Db db, long debtId) {
        String prefix = debtId > 0 ? "debtmanager-debt-" : "debtmanager-backup-";
        String name = prefix + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".json";
        String what = debtId > 0 ? T.t("خروجی بدهی") : T.t("خروجی بدهی‌ها و سرفصل‌ها");
        try {
            byte[] body = buildBackupJson(db, debtId).getBytes(java.nio.charset.Charset.forName("UTF-8"));
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DebtManager");
                Uri uri = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) throw new IllegalStateException(T.t("خطا در ساخت فایل"));
                OutputStream os = a.getContentResolver().openOutputStream(uri);
                if (os == null) throw new IllegalStateException(T.t("خطا در باز کردن فایل"));
                os.write(body);
                os.flush();
                os.close();
                Ui.toast(a, what + T.t(" ذخیره شد: Download/DebtManager/") + name);
                shareFile(a, uri, name, "application/json");
            } else {
                File dir = a.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                if (dir == null) dir = a.getFilesDir();
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(body);
                fos.flush();
                fos.close();
                Ui.toast(a, what + T.t(" ذخیره شد: ") + f.getAbsolutePath());
                shareFile(a, Uri.fromFile(f), name, "application/json");
            }
        } catch (Throwable t) {
            Ui.toast(a, T.t("خطا در ذخیره خروجی: ") + t.getMessage());
        }
    }

    /** خواندن فایل خروجی JSON و تبدیل به مدل داخلی */
    public static Backup parseBackup(String text) throws Exception {
        if (text == null) throw new IllegalArgumentException(T.t("فایل خالی است"));
        if (text.length() > 0 && text.charAt(0) == '\uFEFF') text = text.substring(1);
        JSONObject root = new JSONObject(text);
        if (!BACKUP_FORMAT.equals(root.optString("format", ""))) {
            throw new IllegalArgumentException(T.t("فرمت فایل معتبر نیست؛ فایل خروجی برنامه «مدیریت بدهی» را انتخاب کنید"));
        }
        if (root.optInt("version", 1) > BACKUP_VERSION) {
            throw new IllegalArgumentException(T.t("این فایل با نسخه جدیدتری از برنامه ساخته شده است"));
        }
        Backup b = new Backup();
        JSONArray jc = root.optJSONArray("categories");
        if (jc != null) {
            for (int i = 0; i < jc.length(); i++) {
                JSONObject o = jc.optJSONObject(i);
                if (o == null) continue;
                BackupCat bc = new BackupCat();
                bc.id = o.optLong("id", 0);
                bc.name = o.optString("name", "").trim();
                bc.color = o.has("color") ? o.optInt("color", Col.PRIMARY)
                        : parseHexColor(o.optString("color_hex", ""), Col.PRIMARY);
                bc.debtsCount = o.optInt("debts_count", 0);
                bc.order = o.optInt("order", b.cats.size());
                int dt = o.optInt("debt_type", -1);
                if ((dt < 0 || dt > 3) && o.has("type_name")) {
                    String tn = o.optString("type_name", "");
                    for (int t = 0; t < Debt.TYPE_NAMES.length; t++) {
                        if (tn.equals(Debt.TYPE_NAMES[t]) || tn.equals(T.trInLang(Debt.TYPE_NAMES[t], T.EN))
                                || tn.equals(T.trInLang(Debt.TYPE_NAMES[t], T.AR))) dt = t;
                    }
                }
                if (dt < 0 || dt > 3) dt = Debt.suggestTypeForCategory(bc.name);
                bc.debtType = dt;
                if (bc.name.length() > 0) b.cats.add(bc);
            }
        }
        JSONArray jd = root.optJSONArray("debts");
        if (jd != null) {
            for (int i = 0; i < jd.length(); i++) {
                JSONObject o = jd.optJSONObject(i);
                if (o == null) continue;
                BackupDebt bd = new BackupDebt();
                bd.id = o.optLong("id", 0);
                bd.title = o.optString("title", "").trim();
                if (bd.title.length() == 0) continue;
                bd.category = o.optString("category", "").trim();
                bd.categoryId = o.optLong("category_id", 0);
                bd.notes = o.optString("notes", "");
                bd.total = o.optLong("total", 0);
                bd.kind = o.optInt("kind", 0) == 1 ? 1 : 0;
                bd.months = Math.max(0, o.optInt("months", 0));
                bd.count = Math.max(1, o.optInt("count", o.optInt("installments_count", 1)));
                bd.interval = Math.max(1, o.optInt("interval", 1));
                bd.firstDue = o.optLong("first_due", 0);
                bd.paymentDay = o.optInt("payment_day", 0);
                bd.reminderAt = o.optLong("reminder_at", 0);
                bd.reminderText = o.optString("reminder_text", "");
                bd.reminderPhone = o.optString("reminder_phone", "");
                bd.createdAt = o.optLong("created_at", 0);
                // نسخه ۱ فایل خروجی فیلد debt_type نداشت؛ نوع از روی سرفصل درون فایل، سپس kind و فاصله اقساط حدس زده می‌شود
                int dt = o.optInt("debt_type", -1);
                if (dt < 0 || dt > 3) {
                    for (BackupCat bc : b.cats) {
                        if (norm(bc.name).equals(norm(bd.category))) {
                            dt = bc.debtType;
                            break;
                        }
                    }
                }
                if (dt < 0 || dt > 3) {
                    if (bd.kind == 0 && bd.count <= 1) dt = 0;
                    else dt = bd.interval > 1 ? 2 : 1;
                }
                bd.debtType = dt;
                JSONArray ji = o.optJSONArray("installments");
                if (ji != null) {
                    for (int k = 0; k < ji.length(); k++) {
                        JSONObject io = ji.optJSONObject(k);
                        if (io == null) continue;
                        BackupInst bi = new BackupInst();
                        bi.seq = io.optInt("seq", k + 1);
                        bi.amount = io.optLong("amount", 0);
                        bi.dueAt = io.optLong("due_at", 0);
                        bi.paid = io.optBoolean("paid", false);
                        bi.paidAt = io.optLong("paid_at", 0);
                        if (bi.amount > 0 && bi.dueAt > 0) bd.insts.add(bi);
                    }
                }
                if (!bd.insts.isEmpty()) {
                    // همه اقساط فایل حفظ می‌شوند؛ تعداد اقساط/ماه‌ها از روی همان‌ها تعیین می‌شود
                    bd.count = bd.insts.size();
                    if (bd.count > 1 || bd.debtType != 0) bd.kind = 1;
                } else if (bd.total > 0) {
                    // فایل‌های قدیمی بدون اقساط: اقساط هنگام درج به صورت خودکار ساخته می‌شوند
                    int n;
                    if (bd.debtType == 0) n = 1;
                    else if (bd.months > 0) n = (bd.debtType == 2 && bd.interval > 1) ? bd.months / bd.interval : bd.months;
                    else n = bd.count;
                    if (n > 360) n = 360;
                    if (n < 1) n = 1;
                    bd.count = n;
                    bd.kind = n > 1 ? 1 : 0;
                    if (bd.debtType == 0) bd.count = 1;
                } else {
                    bd.count = 1;
                    bd.kind = 0;
                }
                if (bd.firstDue <= 0) {
                    bd.firstDue = !bd.insts.isEmpty() ? bd.insts.get(0).dueAt : Jalali.startOfDay(System.currentTimeMillis());
                }
                if (bd.total <= 0 && !bd.insts.isEmpty()) {
                    long s = 0;
                    for (BackupInst bi : bd.insts) s += bi.amount;
                    bd.total = s;
                }
                if (bd.total <= 0) continue;
                b.debts.add(bd);
            }
        }
        if (b.cats.isEmpty() && b.debts.isEmpty()) {
            throw new IllegalArgumentException(T.t("فایل خروجی هیچ سرفصل یا بدهی‌ای ندارد"));
        }
        return b;
    }

    /** نام متعارف سرفصل: نام‌های پیش‌فرض در هر سه زبان به نام زبان فعلی برنامه نگاشت می‌شوند */
    private static String canonCat(String name) {
        if (name == null) return "";
        String n = name.trim();
        if (T.isDefaultCategoryName(n)) return T.categoryName(n);
        return n;
    }

    private static String catKey(String name) {
        return norm(canonCat(name));
    }

    private static Category findCategory(Db db, String key) {
        if (key.length() == 0) return null;
        for (Category c : db.categories()) if (norm(c.name).equals(key)) return c;
        return null;
    }

    private static Debt findDebt(Db db, String key) {
        if (key.length() == 0) return null;
        for (Debt d : db.debts("", 0)) if (norm(d.title).equals(key)) return d;
        return null;
    }

    /** بررسی موارد تکراری (با داده‌های فعلی برنامه و تکرار درون خود فایل) — null یعنی تکراری نیست */
    public static String duplicatesReport(Db db, Backup b) {
        Set<String> catKeys = new HashSet<>();
        for (Category c : db.categories()) catKeys.add(catKey(c.name));
        List<String> dupCats = new ArrayList<>();
        Set<String> reportedCats = new HashSet<>();
        Set<String> seenCats = new HashSet<>();
        for (BackupCat bc : b.cats) {
            String k = catKey(bc.name);
            if (catKeys.contains(k) || seenCats.contains(k)) {
                if (reportedCats.add(k)) dupCats.add(canonCat(bc.name));
            }
            seenCats.add(k);
        }
        Set<String> debtKeys = new HashSet<>();
        for (Debt d : db.debts("", 0)) debtKeys.add(norm(d.title));
        List<String> dupDebts = new ArrayList<>();
        Set<String> reportedDebts = new HashSet<>();
        Set<String> seenDebts = new HashSet<>();
        for (BackupDebt bd : b.debts) {
            String k = norm(bd.title);
            if (debtKeys.contains(k) || seenDebts.contains(k)) {
                if (reportedDebts.add(k)) dupDebts.add(bd.title);
            }
            seenDebts.add(k);
        }
        if (dupCats.isEmpty() && dupDebts.isEmpty()) return null;
        StringBuilder s = new StringBuilder();
        if (!dupCats.isEmpty()) {
            s.append(T.t("• سرفصل‌های تکراری (")).append(Jalali.faNum(dupCats.size())).append("): ");
            s.append(join(dupCats)).append("\n");
        }
        if (!dupDebts.isEmpty()) {
            s.append(T.t("• بدهی‌های با عنوان تکراری (")).append(Jalali.faNum(dupDebts.size())).append("): ");
            s.append(join(dupDebts)).append("\n");
        }
        return s.toString().trim();
    }

    private static boolean containsNorm(List<String> list, String key) {
        for (String s : list) if (norm(s).equals(key)) return true;
        return false;
    }

    private static String join(List<String> list) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (String s : list) {
            if (n > 0) b.append(n < list.size() ? T.t("، ") : T.t(" و "));
            b.append(s);
            n++;
            if (n == 8 && list.size() > 8) {
                b.append(T.t(" و ")).append(Jalali.faNum(list.size() - 8)).append(T.t(" مورد دیگر"));
                break;
            }
        }
        return b.toString();
    }

    private static String uniqueName(Db db, String base, boolean category) {
        Set<String> used = new HashSet<>();
        if (category) {
            for (Category c : db.categories()) used.add(norm(c.name));
        } else {
            for (Debt d : db.debts("", 0)) used.add(norm(d.title));
        }
        String candidate = base + T.t(" (تکراری)");
        int n = 2;
        while (used.contains(norm(candidate))) {
            candidate = base + T.t(" (تکراری ") + Jalali.faNum(n) + ")";
            n++;
        }
        return candidate;
    }

    private static long resolveCategory(Db db, String catName, long oldCatId, Map<String, Long> map, Map<Long, Long> oldIds) {
        if (oldCatId > 0 && oldIds != null && oldIds.containsKey(oldCatId)) return oldIds.get(oldCatId);
        String cn = canonCat(catName);
        String k = norm(cn);
        if (k.length() > 0 && map.containsKey(k)) return map.get(k);
        String fallback = norm(T.t("سایر"));
        Category ex = findCategory(db, k.length() > 0 ? k : fallback);
        if (ex == null && k.length() > 0) ex = findCategory(db, fallback);
        if (ex != null) return ex.id;
        List<Category> cats = db.categories();
        if (!cats.isEmpty()) return cats.get(0).id;
        return db.addCategory(T.t("سایر"), Col.GRAY);
    }

    /**
     * اعمال فایل خروجی روی پایگاه داده.
     * replace=true: موارد تکراری (سرفصل یا عنوان بدهی) با نسخه فایل جایگزین می‌شوند.
     * replace=false: موارد موجود حفظ و نسخه تکراری با پسوند «(تکراری)» اضافه می‌شود.
     * همه اقساط موجود در فایل (با وضعیت پرداخت) برای هر بدهی درج می‌شوند.
     */
    public static String applyBackup(Db db, Backup b, boolean replace) {
        int catsAdded = 0, catsReplaced = 0, catsRenamed = 0;
        int debtsAdded = 0, debtsReplaced = 0, debtsRenamed = 0;
        int instCount = 0;
        Map<String, Long> catIds = new HashMap<>();
        Map<Long, Long> oldCatIds = new HashMap<>();

        // ---------- سرفصل‌ها (با جزییات کامل: نام، رنگ، نوع) ----------
        for (BackupCat bc : b.cats) {
            String name = canonCat(bc.name).trim();
            if (name.length() == 0) continue;
            String key = norm(name);
            Category ex = findCategory(db, key);
            long id;
            if (ex != null) {
                if (replace) {
                    db.updateCategory(ex.id, name, bc.color, bc.debtType);
                    id = ex.id;
                    catsReplaced++;
                } else {
                    String nn = uniqueName(db, name, true);
                    id = db.addCategory(nn, bc.color, bc.debtType);
                    catsRenamed++;
                    catsAdded++;
                }
            } else {
                id = db.addCategory(name, bc.color, bc.debtType);
                catsAdded++;
            }
            catIds.put(key, id);
            if (bc.id > 0) oldCatIds.put(bc.id, id);
        }

        // ---------- بدهی‌ها و اقساط ----------
        for (BackupDebt bd : b.debts) {
            String title = bd.title.trim();
            if (title.length() == 0) continue;
            Debt d = new Debt();
            d.title = title;
            d.categoryId = resolveCategory(db, bd.category, bd.categoryId, catIds, oldCatIds);
            d.total = bd.total;
            d.notes = bd.notes == null ? "" : bd.notes;
            d.kind = bd.kind;
            d.debtType = Math.max(0, Math.min(3, bd.debtType));
            d.count = Math.max(1, bd.count);
            d.interval = Math.max(1, bd.interval);
            d.firstDue = bd.firstDue;
            d.reminderAt = bd.reminderAt;
            d.reminderText = bd.reminderText == null ? "" : bd.reminderText;
            d.reminderPhone = bd.reminderPhone == null ? "" : bd.reminderPhone;
            d.createdAt = bd.createdAt;
            List<Inst> list = new ArrayList<>();
            int seq = 1;
            for (BackupInst bi : bd.insts) {
                Inst i = new Inst();
                i.seq = bi.seq > 0 ? bi.seq : seq;
                i.amount = bi.amount;
                i.dueAt = bi.dueAt;
                i.paid = bi.paid;
                i.paidAt = bi.paidAt;
                list.add(i);
                seq++;
            }
            if (!list.isEmpty()) d.count = list.size();
            Debt ex = findDebt(db, norm(title));
            if (ex != null) {
                if (replace) {
                    db.deleteDebt(ex.id);
                    db.importDebt(d, list);
                    debtsReplaced++;
                } else {
                    String nn = uniqueName(db, title, false);
                    d.title = nn;
                    db.importDebt(d, list);
                    debtsRenamed++;
                    debtsAdded++;
                }
            } else {
                db.importDebt(d, list);
                debtsAdded++;
            }
            instCount += list.isEmpty() ? d.count : list.size();
        }

        // ---------- خلاصه ----------
        StringBuilder s = new StringBuilder(T.t("بارگذاری انجام شد • "));
        s.append(Jalali.faNum(catsAdded)).append(T.t(" سرفصل افزوده شد"));
        if (catsReplaced > 0) s.append(T.t("، ")).append(Jalali.faNum(catsReplaced)).append(T.t(" سرفصل جایگزین شد"));
        if (catsRenamed > 0) s.append(T.t("، ")).append(Jalali.faNum(catsRenamed)).append(T.t(" سرفصل با نام «تکراری» اضافه شد"));
        s.append(" • ").append(Jalali.faNum(debtsAdded)).append(T.t(" بدهی با ")).append(Jalali.faNum(instCount)).append(T.t(" قسط افزوده شد"));
        if (debtsReplaced > 0) s.append(T.t("، ")).append(Jalali.faNum(debtsReplaced)).append(T.t(" بدهی جایگزین شد"));
        if (debtsRenamed > 0) s.append(T.t("، ")).append(Jalali.faNum(debtsRenamed)).append(T.t(" بدهی با نام «تکراری» اضافه شد"));
        return s.toString();
    }
}
