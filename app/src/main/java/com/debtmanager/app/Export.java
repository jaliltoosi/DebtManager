package com.debtmanager.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** خروجی گرفتن و اشتراک‌گذاری بدهی‌ها (متن و CSV) */
public final class Export {

    private static final String FOOTER = "\n\n— ارسال‌شده از برنامه «مدیریت بدهی»";

    private Export() {
    }

    private static String status(Debt d) {
        if (d.settled()) return "تسویه‌شده ✅";
        long today = Jalali.startOfDay(System.currentTimeMillis());
        if (d.nextDue > 0 && d.nextDue < today) return "معوق ⚠️";
        return "فعال";
    }

    /** متن قابل اشتراک‌گذاری یک بدهی به همراه اقساط */
    public static String debtText(Context c, Debt d, List<Inst> insts) {
        StringBuilder b = new StringBuilder();
        b.append("📌 ").append(d.title).append("\n");
        b.append("سرفصل: ").append(d.categoryName).append("\n");
        b.append("وضعیت: ").append(status(d)).append("\n");
        b.append("مبلغ کل: ").append(Fmt.money(d.total)).append("\n");
        b.append("پرداخت‌شده: ").append(Fmt.money(d.paid)).append(" (").append(Jalali.faNum(d.progress())).append("٪)\n");
        b.append("باقی‌مانده: ").append(Fmt.money(d.remaining())).append("\n");
        if (d.nextDue > 0) {
            b.append("سررسید بعدی: ").append(Jalali.withWeekday(d.nextDue))
                    .append(" (").append(Jalali.relative(Jalali.daysUntil(d.nextDue))).append(")\n");
        } else {
            b.append("همه اقساط پرداخت شده است ✅\n");
        }
        if (d.reminderAt > 0) {
            b.append("یادآوری: ").append(Jalali.formatDateTime(d.reminderAt)).append("\n");
        }
        if (d.notes != null && d.notes.trim().length() > 0) {
            b.append("توضیحات: ").append(d.notes.trim()).append("\n");
        }
        b.append("\nاقساط (").append(Jalali.faNum(d.paidCount)).append(" از ").append(Jalali.faNum(d.count)).append(" پرداخت‌شده):\n");
        for (Inst i : insts) {
            b.append("• قسط ").append(Jalali.faNum(i.seq)).append(" — ").append(Jalali.format(i.dueAt))
                    .append(" — ").append(Fmt.money(i.amount)).append(" — ")
                    .append(i.paid ? "پرداخت‌شده" : "پرداخت‌نشده");
            if (!i.paid) b.append(" (").append(Jalali.relative(Jalali.daysUntil(i.dueAt))).append(")");
            b.append("\n");
        }
        b.append(FOOTER);
        return b.toString();
    }

    /** متن قابل اشتراک‌گذاری فهرست بدهی‌ها با جمع‌های کلی */
    public static String allText(Context c, List<Debt> list) {
        StringBuilder b = new StringBuilder();
        long now = System.currentTimeMillis();
        b.append("📋 گزارش بدهی‌ها\n");
        b.append(Jalali.withWeekday(now)).append(" • ساعت ").append(Jalali.formatTime(now)).append("\n");
        b.append("──────────────────\n");
        long total = 0, paid = 0;
        int settled = 0;
        for (Debt d : list) {
            total += d.total;
            paid += d.paid;
            if (d.settled()) settled++;
            b.append("\n▪ ").append(d.title).append("\n");
            b.append("   سرفصل: ").append(d.categoryName).append(" • وضعیت: ").append(status(d)).append("\n");
            b.append("   کل: ").append(Fmt.money(d.total)).append("\n");
            b.append("   پرداخت‌شده: ").append(Fmt.money(d.paid)).append(" (").append(Jalali.faNum(d.progress())).append("٪)\n");
            b.append("   باقی‌مانده: ").append(Fmt.money(d.remaining())).append("\n");
            if (d.nextDue > 0) {
                b.append("   سررسید بعدی: ").append(Jalali.format(d.nextDue))
                        .append(" (").append(Jalali.relative(Jalali.daysUntil(d.nextDue))).append(")\n");
            } else {
                b.append("   همه اقساط پرداخت شده ✅\n");
            }
            if (d.reminderAt > 0) {
                b.append("   یادآوری: ").append(Jalali.formatDateTime(d.reminderAt)).append("\n");
            }
            if (d.notes != null && d.notes.trim().length() > 0) {
                b.append("   توضیحات: ").append(d.notes.trim()).append("\n");
            }
        }
        b.append("\n──────────────────\n");
        b.append("تعداد بدهی‌ها: ").append(Jalali.faNum(list.size())).append(" (تسویه‌شده: ").append(Jalali.faNum(settled)).append(")\n");
        b.append("جمع کل: ").append(Fmt.money(total)).append("\n");
        b.append("جمع پرداخت‌شده: ").append(Fmt.money(paid)).append("\n");
        b.append("جمع باقی‌مانده: ").append(Fmt.money(Math.max(0, total - paid))).append("\n");
        b.append(FOOTER);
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
            Ui.toast(a, "امکان اشتراک‌گذاری در این دستگاه وجود ندارد");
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
        b.append("عنوان بدهی,سرفصل,نوع,شماره قسط,تعداد اقساط,مبلغ قسط (تومان),تاریخ سررسید (شمسی),وضعیت,مبلغ کل (تومان),پرداخت‌شده (تومان),باقی‌مانده (تومان),یادآوری,توضیحات\n");
        List<Debt> list = db.debts("", 0);
        for (Debt d : list) {
            List<Inst> insts = db.installments(d.id);
            String kind = d.kind == 1 ? "اقساطی" : "یکجا";
            String rem = d.reminderAt > 0 ? jDate(d.reminderAt) + " " + Jalali.formatTime(d.reminderAt) : "";
            String notes = d.notes == null ? "" : d.notes.replace("\r", " ").replace("\n", " ").trim();
            for (Inst i : insts) {
                b.append(csv(d.title)).append(',')
                        .append(csv(d.categoryName)).append(',')
                        .append(csv(kind)).append(',')
                        .append(i.seq).append(',')
                        .append(d.count).append(',')
                        .append(i.amount).append(',')
                        .append(csv(jDate(i.dueAt))).append(',')
                        .append(csv(i.paid ? "پرداخت‌شده" : "پرداخت‌نشده")).append(',')
                        .append(d.total).append(',')
                        .append(d.paid).append(',')
                        .append(d.remaining()).append(',')
                        .append(csv(rem)).append(',')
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
                if (uri == null) throw new IllegalStateException("خطا در ساخت فایل");
                OutputStream os = a.getContentResolver().openOutputStream(uri);
                if (os == null) throw new IllegalStateException("خطا در باز کردن فایل");
                os.write(bom);
                os.write(body);
                os.flush();
                os.close();
                Ui.toast(a, "خروجی CSV ذخیره شد: Download/DebtManager/" + name);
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
                Ui.toast(a, "خروجی CSV ذخیره شد: " + f.getAbsolutePath());
            }
        } catch (Throwable t) {
            Ui.toast(a, "خطا در ذخیره خروجی: " + t.getMessage());
        }
    }

    private static void shareCsvUri(Activity a, Uri uri, String name) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/csv");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, "خروجی بدهی‌ها — " + name);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "ارسال یا ذخیره فایل خروجی"));
        } catch (Throwable ignored) {
            // فایل ذخیره شده است؛ ارسال فایل اجباری نیست
        }
    }
}
