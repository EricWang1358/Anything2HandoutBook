public class Lab {

    // ---------- 公共数据：电影、租赁 ----------
    static class Movie {
        static final int REGULAR = 0, CHILDREN = 1, NEW_RELEASE = 2;
        final String title;
        final int priceCode;
        Movie(String title, int priceCode) { this.title = title; this.priceCode = priceCode; }
    }

    static class Rental {
        final Movie movie;
        final int days;
        Rental(Movie movie, int days) {
            if (days <= 0) throw new IllegalArgumentException("租赁天数必须为正: " + days);
            this.movie = movie; this.days = days;
        }
        // 移动后的价格方法（第三版使用）
        int getPrice() {
            if (movie.priceCode == Movie.REGULAR) {
                int amount = 200;
                if (days > 2) amount += (days - 2) * 150;
                return amount;
            } else if (movie.priceCode == Movie.CHILDREN) {
                int amount = 150;
                if (days > 3) amount += (days - 3) * 150;
                return amount;
            } else {
                return days * 300;
            }
        }
    }

    // ---------- 第一版：全内联 ----------
    static class V1 {
        static String statement(String name, Rental[] rentals) {
            int total = 0, points = 0;
            StringBuilder sb = new StringBuilder("Rental Record for " + name + "\n");
            for (Rental r : rentals) {
                int amount;
                if (r.movie.priceCode == Movie.REGULAR) {
                    amount = 200;
                    if (r.days > 2) amount += (r.days - 2) * 150;
                } else if (r.movie.priceCode == Movie.CHILDREN) {
                    amount = 150;
                    if (r.days > 3) amount += (r.days - 3) * 150;
                } else {
                    amount = r.days * 300;
                }
                total += amount;
                points += 1;
                if (r.movie.priceCode == Movie.NEW_RELEASE && r.days >= 2) points += 1;
                sb.append("\t").append(r.movie.title).append("\t").append(yuan(amount)).append("\n");
            }
            sb.append("Amount owed is ").append(yuan(total)).append("\n");
            sb.append("You earned ").append(points).append(" frequent renter points");
            return sb.toString();
        }
        static String yuan(int cents) { return (cents / 100) + "." + String.format("%02d", cents % 100); }
    }

    // ---------- 第二版：提炼 getPrice(Rental) ----------
    static class V2 {
        static int getPrice(Rental r) {
            if (r.movie.priceCode == Movie.REGULAR) {
                int amount = 200;
                if (r.days > 2) amount += (r.days - 2) * 150;
                return amount;
            } else if (r.movie.priceCode == Movie.CHILDREN) {
                int amount = 150;
                if (r.days > 3) amount += (r.days - 3) * 150;
                return amount;
            } else {
                return r.days * 300;
            }
        }
        static String statement(String name, Rental[] rentals) {
            int total = 0, points = 0;
            StringBuilder sb = new StringBuilder("Rental Record for " + name + "\n");
            for (Rental r : rentals) {
                int amount = getPrice(r);
                total += amount;
                points += 1;
                if (r.movie.priceCode == Movie.NEW_RELEASE && r.days >= 2) points += 1;
                sb.append("\t").append(r.movie.title).append("\t").append(yuan(amount)).append("\n");
            }
            sb.append("Amount owed is ").append(yuan(total)).append("\n");
            sb.append("You earned ").append(points).append(" frequent renter points");
            return sb.toString();
        }
        static String yuan(int cents) { return (cents / 100) + "." + String.format("%02d", cents % 100); }
    }

    // ---------- 第三版：移动到 Rental.getPrice() ----------
    static class V3 {
        static String statement(String name, Rental[] rentals) {
            int total = 0, points = 0;
            StringBuilder sb = new StringBuilder("Rental Record for " + name + "\n");
            for (Rental r : rentals) {
                int amount = r.getPrice();
                total += amount;
                points += 1;
                if (r.movie.priceCode == Movie.NEW_RELEASE && r.days >= 2) points += 1;
                sb.append("\t").append(r.movie.title).append("\t").append(yuan(amount)).append("\n");
            }
            sb.append("Amount owed is ").append(yuan(total)).append("\n");
            sb.append("You earned ").append(points + " frequent renter points");
            return sb.toString();
        }
        static String yuan(int cents) { return (cents / 100) + "." + String.format("%02d", cents % 100); }
    }

    // ---------- 断言与运行 ----------
    static void check(String label, String actual, String expected) {
        if (actual.equals(expected)) {
            System.out.println("[PASS] " + label);
        } else {
            System.out.println("[FAIL] " + label);
            System.out.println("  expected: " + expected.replace("\n", "\\n"));
            System.out.println("  actual:   " + actual.replace("\n", "\\n"));
        }
    }

    public static void main(String[] args) {
        // 课件套餐：普通1天、儿童5天、新片3天
        Rental[] bundle = {
            new Rental(new Movie("普通片", Movie.REGULAR), 1),
            new Rental(new Movie("儿童片", Movie.CHILDREN), 5),
            new Rental(new Movie("新片", Movie.NEW_RELEASE), 3)
        };
        String expectedBundle =
            "Rental Record for 张三\n" +
            "\t普通片\t2.00\n" +
            "\t儿童片\t4.50\n" +
            "\t新片\t9.00\n" +
            "Amount owed is 15.50\n" +
            "You earned 4 frequent renter points";

        check("V1 bundle", V1.statement("张三", bundle), expectedBundle);
        check("V2 bundle", V2.statement("张三", bundle), expectedBundle);
        check("V3 bundle", V3.statement("张三", bundle), expectedBundle);

        // 边界：儿童3天 + 普通2天
        Rental[] edge = {
            new Rental(new Movie("儿童片", Movie.CHILDREN), 3),
            new Rental(new Movie("普通片", Movie.REGULAR), 2)
        };
        String expectedEdge =
            "Rental Record for 李四\n" +
            "\t儿童片\t1.50\n" +
            "\t普通片\t2.00\n" +
            "Amount owed is 3.50\n" +
            "You earned 2 frequent renter points";

        check("V1 edge", V1.statement("李四", edge), expectedEdge);
        check("V2 edge", V2.statement("李四", edge), expectedEdge);
        check("V3 edge", V3.statement("李四", edge), expectedEdge);

        // 新片2天：触发额外积分
        Rental[] bonus = { new Rental(new Movie("新片", Movie.NEW_RELEASE), 2) };
        String expectedBonus =
            "Rental Record for 王五\n" +
            "\t新片\t6.00\n" +
            "Amount owed is 6.00\n" +
            "You earned 2 frequent renter points";
        check("V1 bonus", V1.statement("王五", bonus), expectedBonus);
        check("V2 bonus", V2.statement("王五", bonus), expectedBonus);
        check("V3 bonus", V3.statement("王五", bonus), expectedBonus);

        // 非法天数：构造时抛异常
        try {
            new Rental(new Movie("普通片", Movie.REGULAR), 0);
            System.out.println("[FAIL] illegal days did not throw");
        } catch (IllegalArgumentException e) {
            System.out.println("[PASS] illegal days -> " + e.getMessage());
        }
    }
}
