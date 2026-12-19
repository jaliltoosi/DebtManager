package com.debtmanager.app;

/** مدل‌های داده برنامه */
public final class Models {

    private Models() {
    }

    public static class Category {
        public long id;
        public String name;
        public int color;

        public Category(long id, String name, int color) {
            this.id = id;
            this.name = name;
            this.color = color;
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

        public String typeName() {
            return TYPE_NAMES[Math.max(0, Math.min(3, debtType))];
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
