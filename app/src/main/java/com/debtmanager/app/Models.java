package com.debtmanager.app;

/** مدل‌های داده برنامه */
public final class Models {

    private Models() {
    }

    public static class Category {
        public long id;
        public String name;
        public int color;
        public int debtType; // نوع بدهی پیش‌فرض این سرفصل (۰ تا ۳)

        public Category(long id, String name, int color) {
            this(id, name, color, 0);
        }

        public Category(long id, String name, int color, int debtType) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.debtType = Math.max(0, Math.min(3, debtType));
        }

        public String typeName() {
            return T.t(Debt.TYPE_NAMES[Math.max(0, Math.min(3, debtType))]);
        }

        public String typeDescription() {
            return T.t(Debt.TYPE_DESCRIPTIONS[Math.max(0, Math.min(3, debtType))]);
        }
    }

    public static class Debt {
        public long id;
        public String title = "";
        public long categoryId;
        public String categoryName = "";
        public int color = 0xFF4C6FFF;
        public long total;
        public long paid;
        public long nextDue;
        public long nextDueAmount;
        public long firstDue;
        public String notes = "";
        public int kind; // 0 = یکجا ، 1 = اقساط
        public int count = 1;
        public int paidCount;
        public int interval = 1; // فاصله ماهانه اقساط
        public int debtType; // 0 = یکجا، 1 = ماهانه، 2 = بانکی ماهانه، 3 = اقساط متفاوت
        public long reminderAt; // 0 = بدون یادآوری
        public String reminderText = ""; // متن دلخواه یادآوری
        public String reminderPhone = ""; // شماره پیامک یادآوری
        public long createdAt;

        public static final String[] TYPE_NAMES = {"یک‌جا", "ماهانه", "بانکی ماهانه", "اقساط متفاوت"};

        /** توضیح نحوه کار هر نوع بدهی برای نمایش به کاربر */
        public static final String[] TYPE_DESCRIPTIONS = {
                "بدهی با یک قسط: مبلغ کل، تاریخ سررسید و توضیحات را وارد می‌کنید. مناسب بدهی‌هایی که یک‌باره پرداخت می‌شوند.",
                "مبلغ ثابتی که هر ماه پرداخت می‌کنید، تعداد ماه‌ها و تاریخ اولین سررسید را وارد می‌کنید؛ اقساط مساوی ماهانه به‌صورت خودکار ساخته می‌شوند.",
                "کل مبلغ وام، درصد وام (اختیاری)، تعداد اقساط و فاصله آن‌ها و تاریخ اولین قسط را وارد می‌کنید؛ مبلغ هر قسط به‌صورت خودکار محاسبه می‌شود.",
                "تعداد ماه‌ها را وارد می‌کنید و برای هر قسط، مبلغ و تاریخ سررسید آن را جداگانه تعیین می‌کنید؛ مناسب اقساطی که مبلغ یا تاریخشان متفاوت است."
        };

        /** پیشنهاد نوع بدهی بر اساس نام سرفصل (برای سرفصل‌های قدیمی یا بدون نوع) */
        public static int suggestTypeForCategory(String name) {
            String n = name == null ? "" : name;
            String low = n.toLowerCase(java.util.Locale.US);
            if (n.contains("بانک") || n.contains("وام") || n.contains("تسهیلات")
                    || low.contains("bank") || low.contains("loan") || low.contains("finance")
                    || n.contains("بنك") || n.contains("قرض") || n.contains("تمويل")) return 2;
            if (n.contains("اینترنت") || n.contains("سرویس") || n.contains("قبض") || n.contains("اجاره")
                    || low.contains("internet") || low.contains("service") || low.contains("bill") || low.contains("rent")
                    || n.contains("إنترنت") || n.contains("انترنت") || n.contains("خدمة") || n.contains("فاتورة") || n.contains("إيجار")) return 1;
            return 0;
        }

        public String typeName() {
            return T.t(TYPE_NAMES[Math.max(0, Math.min(3, debtType))]);
        }

        public long remaining() {
            return Math.max(0, total - paid);
        }

        public int progress() {
            if (total <= 0) return 0;
            return (int) Math.min(100, Math.round(paid * 100.0 / total));
        }

        public boolean settled() {
            return paid >= total && total > 0;
        }
    }

    public static class Inst {
        public long id;
        public long debtId;
        public int seq;
        public long amount;
        public long dueAt;
        public boolean paid;
        public long paidAt;
        public String title = "";
        public String categoryName = "";
        public int color = 0xFF4C6FFF;
        public long catId;
    }

    public static class Sum {
        public long total;
        public long paid;

        public long remaining() {
            return Math.max(0, total - paid);
        }
    }

    public static class CatSum {
        public long id;
        public String name;
        public int color;
        public long total;
        public long paid;
    }
}
