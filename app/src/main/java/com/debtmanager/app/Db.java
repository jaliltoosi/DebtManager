package com.debtmanager.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.debtmanager.app.Models.CatSum;
import com.debtmanager.app.Models.Category;
import com.debtmanager.app.Models.Debt;
import com.debtmanager.app.Models.Inst;
import com.debtmanager.app.Models.Sum;

import java.util.ArrayList;
import java.util.List;

/** پایگاه داده SQLite برنامه */
public class Db extends SQLiteOpenHelper {

    private static final String NAME = "debt_manager.db";
    private static final int VERSION = 5;
    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, NAME, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE categories(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "color INTEGER NOT NULL, " +
                "debt_type INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE debts(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT NOT NULL, " +
                "category_id INTEGER NOT NULL, " +
                "total INTEGER NOT NULL, " +
                "notes TEXT, " +
                "kind INTEGER NOT NULL DEFAULT 0, " +
                "interval_months INTEGER NOT NULL DEFAULT 1, " +
                "first_due INTEGER NOT NULL, " +
                "reminder_at INTEGER NOT NULL DEFAULT 0, " +
                "reminder_text TEXT NOT NULL DEFAULT '', " +
                "reminder_phone TEXT NOT NULL DEFAULT '', " +
                "debt_type INTEGER NOT NULL DEFAULT 0, " +
                "created_at INTEGER NOT NULL, " +
                "archived INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE installments(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "debt_id INTEGER NOT NULL, " +
                "seq INTEGER NOT NULL, " +
                "amount INTEGER NOT NULL, " +
                "due_at INTEGER NOT NULL, " +
                "paid INTEGER NOT NULL DEFAULT 0, " +
                "paid_at INTEGER NOT NULL DEFAULT 0, " +
                "FOREIGN KEY(debt_id) REFERENCES debts(_id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX idx_inst_debt ON installments(debt_id)");
        db.execSQL("CREATE INDEX idx_inst_due ON installments(due_at)");
        seedCategories(db);
    }

    /** چهار سرفصل پیش‌فرض قسط، یکی برای هر نوع بدهی (۰ یک‌جا، ۱ ماهانه، ۲ بانکی ماهانه، ۳ اقساط متفاوت) */
    private void seedCategories(SQLiteDatabase db) {
        Object[][] seed = {
                {T.t("قسط یک‌جا"), Col.PRIMARY, 0},
                {T.t("قسط ماهانه"), Col.TEAL, 1},
                {T.t("قسط بانکی ماهانه"), Col.VIOLET, 2},
                {T.t("قسط اقساط متفاوت"), Col.ORANGE, 3},
        };
        for (Object[] s : seed) {
            ContentValues v = new ContentValues();
            v.put("name", (String) s[0]);
            v.put("color", (Integer) s[1]);
            v.put("debt_type", (Integer) s[2]);
            db.insert("categories", null, v);
        }
    }

    /**
     * جایگزینی همه سرفصل‌های قبلی با چهار سرفصل پیش‌فرض (یکی برای هر نوع بدهی).
     * بدهی‌های موجود بر اساس نوع بدهی خود به سرفصل متناظر منتقل می‌شوند تا داده‌ای از دست نرود.
     */
    private void replaceWithTestCategories(SQLiteDatabase db) {
        db.execSQL("DELETE FROM categories");
        try {
            db.execSQL("DELETE FROM sqlite_sequence WHERE name='categories'");
        } catch (Exception ignored) {
        }
        seedCategories(db);
        for (int type = 0; type < 4; type++) {
            Cursor c = db.rawQuery("SELECT _id FROM categories WHERE debt_type=? ORDER BY _id ASC LIMIT 1",
                    new String[]{String.valueOf(type)});
            long newId = -1;
            if (c.moveToFirst()) newId = c.getLong(0);
            c.close();
            if (newId > 0) {
                ContentValues v = new ContentValues();
                v.put("category_id", newId);
                db.update("debts", v, "debt_type=?", new String[]{String.valueOf(type)});
            }
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // نسخه ۲: نوع بدهی و تنظیمات یادآوری (متن دلخواه و شماره پیامک)
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE debts ADD COLUMN reminder_text TEXT NOT NULL DEFAULT ''");
            } catch (Exception ignored) {
            }
            try {
                db.execSQL("ALTER TABLE debts ADD COLUMN reminder_phone TEXT NOT NULL DEFAULT ''");
            } catch (Exception ignored) {
            }
            try {
                db.execSQL("ALTER TABLE debts ADD COLUMN debt_type INTEGER NOT NULL DEFAULT 0");
                db.execSQL("UPDATE debts SET debt_type = CASE WHEN kind=1 THEN 1 ELSE 0 END");
            } catch (Exception ignored) {
            }
        }
        // نسخه ۳: نوع بدهی پیش‌فرض برای هر سرفصل
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE categories ADD COLUMN debt_type INTEGER NOT NULL DEFAULT 0");
            } catch (Exception ignored) {
            }
            try {
                db.execSQL("UPDATE categories SET debt_type=2 WHERE name LIKE '%بانک%' OR name LIKE '%وام%' OR name LIKE '%تسهیلات%'");
                db.execSQL("UPDATE categories SET debt_type=1 WHERE debt_type=0 AND (name LIKE '%اینترنت%' OR name LIKE '%سرویس%' OR name LIKE '%قبض%' OR name LIKE '%اجاره%')");
            } catch (Exception ignored) {
            }
        }
        // نسخه ۴: پاک‌سازی سرفصل‌های قبلی و درج چهار سرفصل پیش‌فرض برای چهار نوع بدهی
        if (oldVersion < 4) {
            replaceWithTestCategories(db);
        }
        // نسخه ۵: تغییر عنوان «تست …» به «قسط …» در سرفصل‌های پیش‌فرض نسخه ۴
        if (oldVersion < 5) {
            try {
                db.execSQL("UPDATE categories SET name = 'قسط' || substr(name, 4) WHERE name LIKE 'تست %'");
            } catch (Exception ignored) {
            }
        }
    }

    // ---------------- سرفصل‌ها ----------------

    private Category readCategory(Cursor c) {
        int type = c.getColumnCount() > 3 ? c.getInt(3) : Debt.suggestTypeForCategory(c.getString(1));
        return new Category(c.getLong(0), c.getString(1), c.getInt(2), type);
    }

    /** تغییر نام یک سرفصل (برای محلی‌سازی نام سرفصل‌های پیش‌فرض هنگام تغییر زبان) */
    public int renameCategory(String from, String to) {
        if (from == null || to == null || from.equals(to)) return 0;
        ContentValues v = new ContentValues();
        v.put("name", to);
        return getWritableDatabase().update("categories", v, "name=?", new String[]{from});
    }

    public List<Category> categories() {
        List<Category> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT _id, name, color, debt_type FROM categories ORDER BY _id ASC", null);
        while (c.moveToNext()) out.add(readCategory(c));
        c.close();
        return out;
    }

    public Category category(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT _id, name, color, debt_type FROM categories WHERE _id=?", new String[]{String.valueOf(id)});
        Category cat = c.moveToFirst() ? readCategory(c) : null;
        c.close();
        return cat;
    }

    public long addCategory(String name, int color) {
        return addCategory(name, color, Debt.suggestTypeForCategory(name));
    }

    public long addCategory(String name, int color, int debtType) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("color", color);
        v.put("debt_type", Math.max(0, Math.min(3, debtType)));
        return getWritableDatabase().insert("categories", null, v);
    }

    public void updateCategory(long id, String name, int color) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("color", color);
        getWritableDatabase().update("categories", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public void updateCategory(long id, String name, int color, int debtType) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("color", color);
        v.put("debt_type", Math.max(0, Math.min(3, debtType)));
        getWritableDatabase().update("categories", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public void deleteCategory(long id) {
        long fallback = 1;
        Cursor c = getReadableDatabase().rawQuery("SELECT _id FROM categories WHERE _id<>? ORDER BY _id ASC LIMIT 1", new String[]{String.valueOf(id)});
        if (c.moveToFirst()) fallback = c.getLong(0);
        c.close();
        ContentValues v = new ContentValues();
        v.put("category_id", fallback);
        getWritableDatabase().update("debts", v, "category_id=?", new String[]{String.valueOf(id)});
        getWritableDatabase().delete("categories", "_id=?", new String[]{String.valueOf(id)});
    }

    public int countDebtsInCategory(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM debts WHERE archived=0 AND category_id=?", new String[]{String.valueOf(id)});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ---------------- بدهی‌ها ----------------

    private static final String DEBT_COLS =
            "d._id, d.title, d.category_id, d.total, IFNULL(d.notes,''), d.kind, d.interval_months, d.first_due, d.reminder_at, d.created_at, " +
                    "IFNULL(c.name,''), IFNULL(c.color, " + Col.PRIMARY + "), " +
                    "(SELECT IFNULL(SUM(amount),0) FROM installments i WHERE i.debt_id=d._id AND i.paid=1) AS paid, " +
                    "(SELECT IFNULL(MIN(due_at),0) FROM installments i WHERE i.debt_id=d._id AND i.paid=0) AS next_due, " +
                    "(SELECT COUNT(*) FROM installments i WHERE i.debt_id=d._id) AS cnt, " +
                    "(SELECT COUNT(*) FROM installments i WHERE i.debt_id=d._id AND i.paid=1) AS pcnt, " +
                    "d.debt_type, IFNULL(d.reminder_text,''), IFNULL(d.reminder_phone,''), " +
                    "(SELECT IFNULL(i.amount,0) FROM installments i WHERE i.debt_id=d._id AND i.paid=0 ORDER BY i.due_at ASC, i._id ASC LIMIT 1) AS next_amt ";

    private Debt readDebt(Cursor c) {
        Debt d = new Debt();
        d.id = c.getLong(0);
        d.title = c.getString(1);
        d.categoryId = c.getLong(2);
        d.total = c.getLong(3);
        d.notes = c.getString(4);
        d.kind = c.getInt(5);
        d.interval = Math.max(1, c.getInt(6));
        d.firstDue = c.getLong(7);
        d.reminderAt = c.getLong(8);
        d.createdAt = c.getLong(9);
        d.categoryName = c.getString(10);
        d.color = c.getInt(11);
        d.paid = c.getLong(12);
        d.nextDue = c.getLong(13);
        d.count = c.getInt(14);
        d.paidCount = c.getInt(15);
        if (c.getColumnCount() > 18) {
            d.debtType = c.getInt(16);
            d.reminderText = c.getString(17);
            d.reminderPhone = c.getString(18);
            if (d.debtType <= 0 && d.kind == 1) d.debtType = 1;
        }
        if (c.getColumnCount() > 19) d.nextDueAmount = c.getLong(19);
        if (d.reminderText == null) d.reminderText = "";
        if (d.reminderPhone == null) d.reminderPhone = "";
        return d;
    }

    public List<Debt> debts(String query, long categoryId) {
        StringBuilder sql = new StringBuilder("SELECT " + DEBT_COLS +
                "FROM debts d LEFT JOIN categories c ON c._id=d.category_id WHERE d.archived=0");
        List<String> args = new ArrayList<>();
        if (categoryId > 0) {
            sql.append(" AND d.category_id=?");
            args.add(String.valueOf(categoryId));
        }
        if (query != null && query.trim().length() > 0) {
            sql.append(" AND (d.title LIKE ? OR IFNULL(d.notes,'') LIKE ?)");
            String q = "%" + query.trim() + "%";
            args.add(q);
            args.add(q);
        }
        sql.append(" ORDER BY CASE WHEN next_due=0 THEN 1 ELSE 0 END, next_due ASC, d._id DESC");
        List<Debt> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) out.add(readDebt(c));
        c.close();
        return out;
    }

    public Debt debt(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT " + DEBT_COLS +
                "FROM debts d LEFT JOIN categories c ON c._id=d.category_id WHERE d._id=?", new String[]{String.valueOf(id)});
        Debt d = c.moveToFirst() ? readDebt(c) : null;
        c.close();
        return d;
    }

    public long addDebt(Debt d) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("title", d.title);
            v.put("category_id", d.categoryId);
            v.put("total", d.total);
            v.put("notes", d.notes == null ? "" : d.notes);
            v.put("kind", d.kind);
            v.put("interval_months", d.kind == 1 ? Math.max(1, d.interval) : 1);
            v.put("first_due", d.firstDue);
            v.put("reminder_at", d.reminderAt);
            v.put("reminder_text", d.reminderText == null ? "" : d.reminderText);
            v.put("reminder_phone", d.reminderPhone == null ? "" : d.reminderPhone);
            v.put("debt_type", d.debtType);
            v.put("created_at", d.createdAt > 0 ? d.createdAt : System.currentTimeMillis());
            v.put("archived", 0);
            long id = db.insert("debts", null, v);
            d.id = id;
            createInstallments(db, d);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    /** درج بدهی با اقساط مشخص (برای بارگذاری از فایل خروجی) */
    public long importDebt(Debt d, List<Inst> insts) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("title", d.title);
            v.put("category_id", d.categoryId);
            v.put("total", d.total);
            v.put("notes", d.notes == null ? "" : d.notes);
            v.put("kind", d.kind);
            v.put("interval_months", d.kind == 1 ? Math.max(1, d.interval) : 1);
            v.put("first_due", d.firstDue);
            v.put("reminder_at", d.reminderAt);
            v.put("reminder_text", d.reminderText == null ? "" : d.reminderText);
            v.put("reminder_phone", d.reminderPhone == null ? "" : d.reminderPhone);
            v.put("debt_type", d.debtType);
            v.put("created_at", d.createdAt > 0 ? d.createdAt : System.currentTimeMillis());
            v.put("archived", 0);
            long id = db.insert("debts", null, v);
            d.id = id;
            if (insts != null && !insts.isEmpty()) {
                long now = System.currentTimeMillis();
                for (Inst i : insts) {
                    ContentValues iv = new ContentValues();
                    iv.put("debt_id", id);
                    iv.put("seq", i.seq);
                    iv.put("amount", i.amount);
                    iv.put("due_at", i.dueAt);
                    iv.put("paid", i.paid ? 1 : 0);
                    iv.put("paid_at", i.paid ? (i.paidAt > 0 ? i.paidAt : now) : 0);
                    db.insert("installments", null, iv);
                }
            } else {
                createInstallments(db, d);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    /** همه اقساط یک بدهی همراه با زمان پرداخت (برای خروجی گرفتن) */
    public List<Inst> installmentsForBackup(long debtId) {
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, debt_id, seq, amount, due_at, paid, paid_at FROM installments WHERE debt_id=? ORDER BY seq ASC",
                new String[]{String.valueOf(debtId)});
        while (c.moveToNext()) {
            Inst i = new Inst();
            i.id = c.getLong(0);
            i.debtId = c.getLong(1);
            i.seq = c.getInt(2);
            i.amount = c.getLong(3);
            i.dueAt = c.getLong(4);
            i.paid = c.getInt(5) == 1;
            i.paidAt = c.getLong(6);
            out.add(i);
        }
        c.close();
        return out;
    }

    private void createInstallments(SQLiteDatabase db, Debt d) {
        int n = d.kind == 1 ? Math.max(1, d.count) : 1;
        long base = d.total / n;
        for (int i = 0; i < n; i++) {
            long amount = (i == n - 1) ? (d.total - base * (n - 1)) : base;
            long due = i == 0 ? d.firstDue : Jalali.plusMonths(d.firstDue, i * Math.max(1, d.interval));
            ContentValues v = new ContentValues();
            v.put("debt_id", d.id);
            v.put("seq", i + 1);
            v.put("amount", amount);
            v.put("due_at", due);
            v.put("paid", 0);
            v.put("paid_at", 0);
            db.insert("installments", null, v);
        }
    }

    /**
     * @return true اگر اقساط بازسازی شدند (هیچ قسط پرداخت‌شده‌ای وجود نداشت)
     */
    public boolean updateDebt(Debt d) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            int paid = 0;
            Cursor c = db.rawQuery("SELECT COUNT(*) FROM installments WHERE debt_id=? AND paid=1", new String[]{String.valueOf(d.id)});
            if (c.moveToFirst()) paid = c.getInt(0);
            c.close();
            ContentValues v = new ContentValues();
            v.put("title", d.title);
            v.put("category_id", d.categoryId);
            v.put("notes", d.notes == null ? "" : d.notes);
            v.put("reminder_at", d.reminderAt);
            v.put("reminder_text", d.reminderText == null ? "" : d.reminderText);
            v.put("reminder_phone", d.reminderPhone == null ? "" : d.reminderPhone);
            boolean regen = paid == 0;
            if (regen) {
                v.put("total", d.total);
                v.put("kind", d.kind);
                v.put("debt_type", d.debtType);
                v.put("interval_months", d.kind == 1 ? Math.max(1, d.interval) : 1);
                v.put("first_due", d.firstDue);
                db.update("debts", v, "_id=?", new String[]{String.valueOf(d.id)});
                db.delete("installments", "debt_id=?", new String[]{String.valueOf(d.id)});
                createInstallments(db, d);
            } else {
                db.update("debts", v, "_id=?", new String[]{String.valueOf(d.id)});
            }
            db.setTransactionSuccessful();
            return regen;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * مثل updateDebt اما در صورت نبود قسط پرداخت‌شده، اقساط را با لیست داده‌شده جایگزین می‌کند
     * (برای انواع بدهی با مبالغ یا تاریخ‌های متفاوت).
     *
     * @return true اگر اقساط بازسازی شدند
     */
    public boolean updateDebtFull(Debt d, List<Inst> insts) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            int paid = 0;
            Cursor c = db.rawQuery("SELECT COUNT(*) FROM installments WHERE debt_id=? AND paid=1", new String[]{String.valueOf(d.id)});
            if (c.moveToFirst()) paid = c.getInt(0);
            c.close();
            ContentValues v = new ContentValues();
            v.put("title", d.title);
            v.put("category_id", d.categoryId);
            v.put("notes", d.notes == null ? "" : d.notes);
            v.put("reminder_at", d.reminderAt);
            v.put("reminder_text", d.reminderText == null ? "" : d.reminderText);
            v.put("reminder_phone", d.reminderPhone == null ? "" : d.reminderPhone);
            boolean regen = paid == 0;
            if (regen) {
                v.put("total", d.total);
                v.put("kind", d.kind);
                v.put("debt_type", d.debtType);
                v.put("interval_months", d.kind == 1 ? Math.max(1, d.interval) : 1);
                v.put("first_due", d.firstDue);
                db.update("debts", v, "_id=?", new String[]{String.valueOf(d.id)});
                db.delete("installments", "debt_id=?", new String[]{String.valueOf(d.id)});
                if (insts != null && !insts.isEmpty()) {
                    int seq = 1;
                    for (Inst i : insts) {
                        ContentValues iv = new ContentValues();
                        iv.put("debt_id", d.id);
                        iv.put("seq", i.seq > 0 ? i.seq : seq);
                        iv.put("amount", i.amount);
                        iv.put("due_at", i.dueAt);
                        iv.put("paid", 0);
                        iv.put("paid_at", 0);
                        db.insert("installments", null, iv);
                        seq++;
                    }
                } else {
                    createInstallments(db, d);
                }
            } else {
                db.update("debts", v, "_id=?", new String[]{String.valueOf(d.id)});
            }
            db.setTransactionSuccessful();
            return regen;
        } finally {
            db.endTransaction();
        }
    }

    public void deleteDebt(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("installments", "debt_id=?", new String[]{String.valueOf(id)});
        db.delete("debts", "_id=?", new String[]{String.valueOf(id)});
    }

    // ---------------- اقساط ----------------

    private Inst readInst(Cursor c) {
        Inst i = new Inst();
        i.id = c.getLong(0);
        i.debtId = c.getLong(1);
        i.seq = c.getInt(2);
        i.amount = c.getLong(3);
        i.dueAt = c.getLong(4);
        i.paid = c.getInt(5) == 1;
        if (c.getColumnCount() > 8) {
            i.title = c.getString(6);
            i.categoryName = c.getString(7);
            i.color = c.getInt(8);
            if (c.getColumnCount() > 9) i.catId = c.getLong(9);
        }
        return i;
    }

    public List<Inst> installments(long debtId) {
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, debt_id, seq, amount, due_at, paid FROM installments WHERE debt_id=? ORDER BY seq ASC",
                new String[]{String.valueOf(debtId)});
        while (c.moveToNext()) out.add(readInst(c));
        c.close();
        return out;
    }

    public Inst installment(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT i._id, i.debt_id, i.seq, i.amount, i.due_at, i.paid, d.title, IFNULL(cat.name,''), IFNULL(cat.color, " + Col.PRIMARY + "), IFNULL(cat._id,0) " +
                        "FROM installments i JOIN debts d ON d._id=i.debt_id LEFT JOIN categories cat ON cat._id=d.category_id WHERE i._id=?",
                new String[]{String.valueOf(id)});
        Inst i = c.moveToFirst() ? readInst(c) : null;
        c.close();
        return i;
    }

    public void setPaid(long instId, boolean paid) {
        ContentValues v = new ContentValues();
        v.put("paid", paid ? 1 : 0);
        v.put("paid_at", paid ? System.currentTimeMillis() : 0);
        getWritableDatabase().update("installments", v, "_id=?", new String[]{String.valueOf(instId)});
    }

    private static final String RANGE_COLS =
            "i._id, i.debt_id, i.seq, i.amount, i.due_at, i.paid, d.title, IFNULL(cat.name,''), IFNULL(cat.color, " + Col.PRIMARY + "), IFNULL(cat._id,0) ";

    public List<Inst> range(long from, long to, int limit) {
        String sql = "SELECT " + RANGE_COLS +
                "FROM installments i JOIN debts d ON d._id=i.debt_id LEFT JOIN categories cat ON cat._id=d.category_id " +
                "WHERE d.archived=0 AND i.due_at>=? AND i.due_at<? ORDER BY i.due_at ASC, i._id ASC" +
                (limit > 0 ? " LIMIT " + limit : "");
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(from), String.valueOf(to)});
        while (c.moveToNext()) out.add(readInst(c));
        c.close();
        return out;
    }

    public List<Inst> upcoming(long from, int limit) {
        String sql = "SELECT " + RANGE_COLS +
                "FROM installments i JOIN debts d ON d._id=i.debt_id LEFT JOIN categories cat ON cat._id=d.category_id " +
                "WHERE d.archived=0 AND i.paid=0 AND i.due_at>=? ORDER BY i.due_at ASC, i._id ASC LIMIT " + limit;
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(from)});
        while (c.moveToNext()) out.add(readInst(c));
        c.close();
        return out;
    }

    /** همه اقساط پرداخت‌نشده با سررسید در بازه [from, to) — برای بخش «اقساط پیش رو» صفحه اصلی */
    public List<Inst> unpaidRange(long from, long to) {
        String sql = "SELECT " + RANGE_COLS +
                "FROM installments i JOIN debts d ON d._id=i.debt_id LEFT JOIN categories cat ON cat._id=d.category_id " +
                "WHERE d.archived=0 AND i.paid=0 AND i.due_at>=? AND i.due_at<? ORDER BY i.due_at ASC, i._id ASC";
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(from), String.valueOf(to)});
        while (c.moveToNext()) out.add(readInst(c));
        c.close();
        return out;
    }

    public List<Inst> overdueInsts(long before) {
        String sql = "SELECT " + RANGE_COLS +
                "FROM installments i JOIN debts d ON d._id=i.debt_id LEFT JOIN categories cat ON cat._id=d.category_id " +
                "WHERE d.archived=0 AND i.paid=0 AND i.due_at<? ORDER BY i.due_at ASC, i._id ASC";
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(before)});
        while (c.moveToNext()) out.add(readInst(c));
        c.close();
        return out;
    }

    // ---------------- گزارش‌ها ----------------

    public Sum sum(long from, long to) {
        Sum s = new Sum();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(i.amount),0), IFNULL(SUM(CASE WHEN i.paid=1 THEN i.amount ELSE 0 END),0) " +
                        "FROM installments i JOIN debts d ON d._id=i.debt_id WHERE d.archived=0 AND i.due_at>=? AND i.due_at<?",
                new String[]{String.valueOf(from), String.valueOf(to)});
        if (c.moveToFirst()) {
            s.total = c.getLong(0);
            s.paid = c.getLong(1);
        }
        c.close();
        return s;
    }

    public Sum sumAll() {
        return sum(0, Long.MAX_VALUE);
    }

    public List<CatSum> catSums(long from, long to) {
        List<CatSum> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT cat._id, cat.name, cat.color, SUM(i.amount), SUM(CASE WHEN i.paid=1 THEN i.amount ELSE 0 END) " +
                        "FROM installments i JOIN debts d ON d._id=i.debt_id JOIN categories cat ON cat._id=d.category_id " +
                        "WHERE d.archived=0 AND i.due_at>=? AND i.due_at<? GROUP BY cat._id ORDER BY 4 DESC",
                new String[]{String.valueOf(from), String.valueOf(to)});
        while (c.moveToNext()) {
            CatSum cs = new CatSum();
            cs.id = c.getLong(0);
            cs.name = c.getString(1);
            cs.color = c.getInt(2);
            cs.total = c.getLong(3);
            cs.paid = c.getLong(4);
            out.add(cs);
        }
        c.close();
        return out;
    }

    public int countActiveDebts() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM debts d WHERE d.archived=0 AND EXISTS(SELECT 1 FROM installments i WHERE i.debt_id=d._id AND i.paid=0)", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public int countUnpaid() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM installments i JOIN debts d ON d._id=i.debt_id WHERE d.archived=0 AND i.paid=0", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public List<Long> unpaidReminderIds() {
        List<Long> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT i._id FROM installments i JOIN debts d ON d._id=i.debt_id WHERE d.archived=0 AND i.paid=0", null);
        while (c.moveToNext()) out.add(c.getLong(0));
        c.close();
        return out;
    }

    /** اقساط پرداخت‌نشده با شناسه، بدهی و سررسید برای زمان‌بندی یکجای یادآوری‌ها (بدون پرس‌وجوی جداگانه برای هر قسط) */
    public List<Inst> unpaidReminderInsts() {
        List<Inst> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT i._id, i.debt_id, i.due_at FROM installments i JOIN debts d ON d._id=i.debt_id " +
                        "WHERE d.archived=0 AND i.paid=0", null);
        while (c.moveToNext()) {
            Inst i = new Inst();
            i.id = c.getLong(0);
            i.debtId = c.getLong(1);
            i.dueAt = c.getLong(2);
            out.add(i);
        }
        c.close();
        return out;
    }

    public List<Long> debtsWithReminder() {
        List<Long> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT _id FROM debts WHERE archived=0 AND reminder_at>0", null);
        while (c.moveToNext()) out.add(c.getLong(0));
        c.close();
        return out;
    }

    /** بدهی‌های دارای یادآوری همراه با مبلغ کل و پرداخت‌شده (برای بررسی تسویه بدون پرس‌وجوی جداگانه) */
    public List<Debt> debtsReminderInfo() {
        List<Debt> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d._id, d.total, d.reminder_at, " +
                        "(SELECT IFNULL(SUM(i.amount),0) FROM installments i WHERE i.debt_id=d._id AND i.paid=1) " +
                        "FROM debts d WHERE d.archived=0 AND d.reminder_at>0", null);
        while (c.moveToNext()) {
            Debt d = new Debt();
            d.id = c.getLong(0);
            d.total = c.getLong(1);
            d.reminderAt = c.getLong(2);
            d.paid = c.getLong(3);
            out.add(d);
        }
        c.close();
        return out;
    }

    /** حذف کامل داده‌ها و بازگردانی سرفصل‌های پیش‌فرض */
    public void wipe() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("installments", null, null);
            db.delete("debts", null, null);
            db.delete("categories", null, null);
            db.execSQL("DELETE FROM sqlite_sequence WHERE name IN ('debts','installments','categories')");
            seedCategories(db);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
