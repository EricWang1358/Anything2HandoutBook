import java.util.ArrayList;
import java.util.List;

public class Lab {

    enum MovieType { REGULAR, CHILDREN, NEW_RELEASE }

    static final class Movie {
        private final String title;
        private final MovieType type;
        Movie(String title, MovieType type) {
            this.title = title;
            this.type = type;
        }
        String getTitle() { return title; }
        MovieType getType() { return type; }
    }

    // 第二步重构后的形态：价格与积分由 Rental 自己回答。
    static final class Rental {
        private final Movie movie;
        private final int days;
        Rental(Movie movie, int days) {
            if (days <= 0) {                       // 补充设定：非法天数
                throw new IllegalArgumentException("days must be > 0: " + days);
            }
            this.movie = movie;
            this.days = days;
        }
        Movie getMovie() { return movie; }
        int getDays() { return days; }

        // 返回“分”，对外格式化时再除以 100。
        int getPrice() {
            switch (movie.getType()) {
                case REGULAR:
                    return 200 + (days > 2 ? 150 * (days - 2) : 0);
                case CHILDREN:
                    return 150 + (days > 3 ? 150 * (days - 3) : 0);
                case NEW_RELEASE:
                    return 300 * days;
                default:
                    throw new IllegalStateException("unknown type");
            }
        }

        int getPoints() {
            int p = 1;
            if (movie.getType() == MovieType.NEW_RELEASE && days >= 2) {
                p += 1;
            }
            return p;
        }
    }

    static final class CustomerRental {
        private final String name;
        private final List<Rental> rentals = new ArrayList<>();
        CustomerRental(String name) { this.name = name; }
        void addRental(Rental r) { rentals.add(r); }

        String statement() {
            StringBuilder sb = new StringBuilder();
            int total = 0;
            int points = 0;
            sb.append("Rental Record for ").append(name).append('\n');
            for (Rental r : rentals) {
                int price = r.getPrice();          // 向对象请求价格
                total += price;
                points += r.getPoints();
                sb.append("  ").append(r.getMovie().getTitle())
                  .append("\t").append(fmt(price))
                  .append("\t(").append(r.getDays()).append(" days)\n");
            }
            sb.append("Amount owed is ").append(fmt(total)).append('\n');
            sb.append("You earned ").append(points).append(" frequent renter points\n");
            return sb.toString();
        }

        int totalCents() {
            int t = 0;
            for (Rental r : rentals) t += r.getPrice();
            return t;
        }

        int totalPoints() {
            int p = 0;
            for (Rental r : rentals) p += r.getPoints();
            return p;
        }

        List<Integer> linePrices() {
            List<Integer> out = new ArrayList<>();
            for (Rental r : rentals) out.add(r.getPrice());
            return out;
        }
    }

    static String fmt(int cents) {
        return String.format("%d.%02d", cents / 100, cents % 100);
    }

    // 断言辅助：失败即停。
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void checkCents(int expected, int actual, String msg) {
        check(expected == actual, msg + " expected=" + expected + " actual=" + actual);
    }

    // ---- 1) 课件金标准套餐 ----
    static void goldenCase() {
        CustomerRental c = new CustomerRental("Alice");
        c.addRental(new Rental(new Movie("Regular One", MovieType.REGULAR), 1));
        c.addRental(new Rental(new Movie("Kids Five", MovieType.CHILDREN), 5));
        c.addRental(new Rental(new Movie("New Three", MovieType.NEW_RELEASE), 3));

        List<Integer> lines = c.linePrices();
        checkCents(200, lines.get(0), "golden line1");
        checkCents(450, lines.get(1), "golden line2");
        checkCents(900, lines.get(2), "golden line3");
        checkCents(1550, c.totalCents(), "golden total");
        check(4 == c.totalPoints(), "golden points");
        System.out.println("GOLDEN OK");
        System.out.print(c.statement());
    }

    // ---- 2) 边界：恰好不超期的一侧 ----
    static void boundaryCases() {
        // 普通 2 天：恰好不超，应为 2.00
        Rental r1 = new Rental(new Movie("R2", MovieType.REGULAR), 2);
        checkCents(200, r1.getPrice(), "regular 2d");
        // 普通 3 天：超一天，2.00 + 1.50
        Rental r2 = new Rental(new Movie("R3", MovieType.REGULAR), 3);
        checkCents(350, r2.getPrice(), "regular 3d");
        // 儿童 3 天：恰好不超，应为 1.50
        Rental r3 = new Rental(new Movie("C3", MovieType.CHILDREN), 3);
        checkCents(150, r3.getPrice(), "children 3d");
        // 儿童 4 天：超一天，1.50 + 1.50
        Rental r4 = new Rental(new Movie("C4", MovieType.CHILDREN), 4);
        checkCents(300, r4.getPrice(), "children 4d");
        // 新片 1 天：无额外积分
        Rental r5 = new Rental(new Movie("N1", MovieType.NEW_RELEASE), 1);
        checkCents(300, r5.getPrice(), "new 1d price");
        check(1 == r5.getPoints(), "new 1d points");
        // 新片 2 天：额外积分生效
        Rental r6 = new Rental(new Movie("N2", MovieType.NEW_RELEASE), 2);
        checkCents(600, r6.getPrice(), "new 2d price");
        check(2 == r6.getPoints(), "new 2d points");
        System.out.println("BOUNDARY OK");
    }

    // ---- 3) 补充设定：非法天数 ----
    static void illegalCases() {
        int caught = 0;
        try {
            new Rental(new Movie("Bad", MovieType.REGULAR), 0);
        } catch (IllegalArgumentException e) { caught++; }
        try {
            new Rental(new Movie("Bad", MovieType.REGULAR), -1);
        } catch (IllegalArgumentException e) { caught++; }
        check(2 == caught, "illegal days should throw");
        System.out.println("ILLEGAL OK (teaching rule, not from slides)");
    }

    public static void main(String[] args) {
        goldenCase();
        boundaryCases();
        illegalCases();
        System.out.println("ALL OK");
    }
}
