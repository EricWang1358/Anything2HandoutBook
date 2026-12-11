import java.util.ArrayList;
import java.util.List;

public class Lab {

    static final int NORMAL = 0, CHILDREN = 1, NEW = 2;

    static class Movie {
        String title; int type;
        Movie(String t, int ty) { title = t; type = ty; }
    }

    static class Rental {
        Movie movie; int days;
        Rental(Movie m, int d) { movie = m; days = d; }

        int getPrice() {
            if (days <= 0) return -1;
            if (movie.type == NORMAL) {
                int p = 200;
                if (days > 2) p += (days - 2) * 150;
                return p;
            } else if (movie.type == CHILDREN) {
                int p = 150;
                if (days > 3) p += (days - 3) * 150;
                return p;
            } else {
                return days * 300;
            }
        }

        boolean givesExtraPoint() {
            return days > 0 && movie.type == NEW && days >= 2;
        }
    }

    static String fmt(int cents) { return String.format("%.2f", cents / 100.0); }

    // 第 1、2 节的状态：价格判断留在 CustomerRental 自身
    static class OldCustomerRental {
        String name; List<Rental> rentals = new ArrayList<>();
        OldCustomerRental(String n) { name = n; }

        int oldGetPrice(Rental r) {
            if (r.days <= 0) return -1;
            if (r.movie.type == NORMAL) {
                int p = 200;
                if (r.days > 2) p += (r.days - 2) * 150;
                return p;
            } else if (r.movie.type == CHILDREN) {
                int p = 150;
                if (r.days > 3) p += (r.days - 3) * 150;
                return p;
            } else {
                return r.days * 300;
            }
        }

        String statement() {
            int total = 0, points = 0;
            StringBuilder s = new StringBuilder("Rental Record for " + name + "\n");
            for (Rental r : rentals) {
                int price = oldGetPrice(r);
                s.append(r.movie.title).append("\t")
                 .append(price < 0 ? "INVALID" : fmt(price)).append("\n");
                if (price >= 0) {
                    total += price;
                    points += 1;
                    if (r.movie.type == NEW && r.days >= 2) points += 1;
                }
            }
            s.append("Amount owed is ").append(fmt(total)).append("\n");
            s.append("You earned ").append(points).append(" points\n");
            return s.toString();
        }
    }

    // 第 3 节的状态：计算搬到 Rental
    static class CustomerRental {
        String name; List<Rental> rentals = new ArrayList<>();
        CustomerRental(String n) { name = n; }

        String statement() {
            int total = 0, points = 0;
            StringBuilder s = new StringBuilder("Rental Record for " + name + "\n");
            for (Rental r : rentals) {
                int price = r.getPrice();
                s.append(r.movie.title).append("\t")
                 .append(price < 0 ? "INVALID" : fmt(price)).append("\n");
                if (price >= 0) {
                    total += price;
                    points += 1 + (r.givesExtraPoint() ? 1 : 0);
                }
            }
            s.append("Amount owed is ").append(fmt(total)).append("\n");
            s.append("You earned ").append(points).append(" points\n");
            return s.toString();
        }
    }

    static int failures = 0;

    static void check(String label, Object expected, Object actual) {
        boolean ok = expected.equals(actual);
        System.out.println((ok ? "PASS " : "FAIL ") + label
                + "  expected=" + expected + " actual=" + actual);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        Movie normal = new Movie("A", NORMAL);
        Movie children = new Movie("B", CHILDREN);
        Movie newFilm = new Movie("C", NEW);

        // 固定数据集（课件样例 1/5/3）
        OldCustomerRental oldC = new OldCustomerRental("Reader");
        CustomerRental newC = new CustomerRental("Reader");
        Rental[] rs = { new Rental(normal, 1), new Rental(children, 5), new Rental(newFilm, 3) };
        for (Rental r : rs) { oldC.rentals.add(r); newC.rentals.add(r); }

        String oldBill = oldC.statement();
        String newBill = newC.statement();

        check("A price", 200, rs[0].getPrice());
        check("B price", 450, rs[1].getPrice());
        check("C price", 900, rs[2].getPrice());
        check("total", 1550, rs[0].getPrice() + rs[1].getPrice() + rs[2].getPrice());
        check("new bill == old bill", oldBill, newBill);
        check("points line", true, newBill.contains("You earned 4 points"));

        // 边界：儿童 3 天 vs 4 天
        check("children 3 days", 150, new Rental(children, 3).getPrice());
        check("children 4 days", 300, new Rental(children, 4).getPrice());
        // 新片积分边界：1 天 vs 2 天
        check("new 1 day extra point", false, new Rental(newFilm, 1).givesExtraPoint());
        check("new 2 days extra point", true, new Rental(newFilm, 2).givesExtraPoint());
        // 非法天数（教学补充设定）
        check("invalid days price", -1, new Rental(normal, 0).getPrice());
        check("invalid days no point", false, new Rental(newFilm, 0).givesExtraPoint());

        System.out.println("\n--- 账单（重构后）---\n" + newBill);
        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        if (failures > 0) System.exit(1);
    }
}
