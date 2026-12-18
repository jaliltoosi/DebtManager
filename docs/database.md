# پایگاه داده و مدل داده

فایل: `debt_manager.db` (SQLite، نسخه ۱) — پیاده‌سازی در `Db.java`.

## نمودار رابطه‌ها

```
categories (1) ────< (N) debts (1) ────< (N) installments
```

- هر **بدهی** متعلق به یک **سرفصل** است.
- هر بدهی یک یا چند **قسط** دارد (بدهی یک‌جا = یک قسط؛ بدهی اقساطی = N قسط).

## جدول `categories` — سرفصل‌ها

| ستون | نوع | توضیح |
|------|-----|-------|
| `_id` | INTEGER PK AUTOINCREMENT | شناسه |
| `name` | TEXT NOT NULL | نام سرفصل |
| `color` | INTEGER NOT NULL | رنگ ARGB (برای نمایش در فهرست‌ها و گزارش) |

سرفصل‌های پیش‌فرض هنگام ساخت دیتابیس درج می‌شوند:
بدهی به اشخاص (`#4C6FFF`)، اقساط بانکی (`#00C2A8`)، سرویس‌های اینترنتی (`#FF9F43`)، وام و تسهیلات (`#A55EEA`)، اجاره و قبوض (`#E5484D`)، سایر (`#7A869A`).

**عملیات:** `categories()`، `category(id)`، `addCategory`، `updateCategory`، `deleteCategory` (بدهی‌های سرفصل حذفشده به اولین سرفصل دیگر منتقل می‌شوند؛ حذف آخرین سرفصل در UI مجاز نیست)، `countDebtsInCategory`.

## جدول `debts` — بدهی‌ها

| ستون | نوع | توضیح |
|------|-----|-------|
| `_id` | INTEGER PK AUTOINCREMENT | شناسه |
| `title` | TEXT NOT NULL | عنوان بدهی |
| `category_id` | INTEGER NOT NULL | سرفصل |
| `total` | INTEGER NOT NULL | مبلغ کل (تومان) |
| `notes` | TEXT | توضیحات |
| `kind` | INTEGER | `0` = یک‌جا، `1` = اقساطی |
| `interval_months` | INTEGER | فاصله اقساط (۱، ۲، ۳، ۶ یا ۱۲ ماه) |
| `first_due` | INTEGER | تاریخ اولین سررسید (میلی‌ثانیه) |
| `reminder_at` | INTEGER | زمان یادآوری انتخابی کاربر (۰ = بدون یادآوری) |
| `created_at` | INTEGER | زمان ثبت |
| `archived` | INTEGER | رزرو برای آرشیو (فعلاً همیشه ۰) |

## جدول `installments` — اقساط

| ستون | نوع | توضیح |
|------|-----|-------|
| `_id` | INTEGER PK AUTOINCREMENT | شناسه |
| `debt_id` | INTEGER NOT NULL FK → `debts(_id)` ON DELETE CASCADE | بدهی |
| `seq` | INTEGER NOT NULL | شماره قسط (از ۱) |
| `amount` | INTEGER NOT NULL | مبلغ قسط |
| `due_at` | INTEGER NOT NULL | تاریخ سررسید (میلی‌ثانیه) |
| `paid` | INTEGER NOT NULL DEFAULT 0 | پرداخت‌شده؟ |
| `paid_at` | INTEGER NOT NULL DEFAULT 0 | زمان پرداخت |

ایندکس‌ها: `idx_inst_debt(debt_id)` و `idx_inst_due(due_at)`.

### تولید اقساط
برای بدهی با مبلغ `total`، تعداد `n` و فاصله `k` ماه:
- مبلغ پایه هر قسط: `base = total / n` (تقسیم صحیح)
- اقساط ۱ تا n−1: `base`؛ قسط n: `total − base × (n−1)` (باقی‌مانده گرد کردن)
- سررسید قسط i (از ۰): `Jalali.plusMonths(first_due, i × k)` — اگر روز ماه مقصد کمتر باشد، به آخرین روز همان ماه تنظیم می‌شود (مثلاً ۳۱ فروردین + ۱ ماه → ۳۱ اردیبهشت).

## کوئری‌های کلیدی

### فهرست بدهی‌ها با آمار تجمعی (`debts(query, categoryId)`)
برای هر بدهی این مقادیر با زیرکوئری محاسبه می‌شوند: `paid` (جمع پرداختی)، `next_due` (نزدیک‌ترین قسط پرداخت‌نشده)، `count` (تعداد اقساط)، `paidCount` (تعداد پرداخت‌شده). مرتب‌سازی: بدهی‌های دارای قسط باقی‌مانده بر اساس نزدیک‌ترین سررسید، سپس تسویه‌شده‌ها. جستجو روی عنوان و توضیحات با `LIKE` و فیلتر سرفصل با `category_id`.

### جمع در بازه (`sum(from, to)`)
```sql
SELECT IFNULL(SUM(i.amount),0),
       IFNULL(SUM(CASE WHEN i.paid=1 THEN i.amount ELSE 0 END),0)
FROM installments i JOIN debts d ON d._id = i.debt_id
WHERE d.archived = 0 AND i.due_at >= ? AND i.due_at < ?
```
- `sumAll()` = `sum(0, Long.MAX_VALUE)`
- `sum(0, startOfToday)` = مبلغ معوق

### جمع به تفکیک سرفصل (`catSums(from, to)`)
گروه‌بندی بر اساس `cat._id` و مرتب‌سازی نزولی بر اساس جمع کل.

### ریز اقلام (`range(from, to, limit)`)
همه اقساط بازه به همراه عنوان بدهی، نام و رنگ و شناسه سرفصل (`Inst`)، مرتب بر اساس سررسید. `upcoming(from, limit)` اقساط پرداخت‌نشده از تاریخ مشخص و `overdueInsts(today)` اقساط معوق را برمی‌گرداند.

## قوانین به‌روزرسانی
- **`setPaid(instId, paid)`**: وضعیت پرداخت و `paid_at` را تغییر می‌دهد.
- **`updateDebt(d)`**: اگر `COUNT(*)` اقساط پرداخت‌شده صفر باشد، مقادیر مالی/زمانی به‌روزرسانی و اقساط بازسازی می‌شوند (`true`)؛ در غیر این صورت فقط فیلدهای متنی و یادآوری تغییر می‌کنند (`false`).
- **`deleteDebt(id)`**: اقساط و سپس بدهی حذف می‌شوند.
- **`wipe()`**: همه جداول خالی، شمارنده‌های AUTOINCREMENT صفر و سرفصل‌های پیش‌فرض دوباره درج می‌شوند.

## پشتیبان‌گیری
دیتابیس در مسیر خصوصی برنامه (`/data/data/com.debtmanager.app/databases/debt_manager.db`) قرار دارد. در صورت نیاز به پشتیبان‌گیری دستی، از طریق ADB Run-as یا ابزارهای پشتیبان‌گیری اندروید قابل استخراج است.
