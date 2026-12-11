import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

    // ---- 数据载体：三版共用 ----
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

        // V3 终态：价格与积分由租赁项自己回答
        int getPrice() {
            switch (movie.getType()) {
                case REGULAR:    return 200 + (days > 2 ? 150 * (days - 2) : 0);
                case CHILDREN:   return 150 + (days > 3 ? 150 * (days - 3) : 0);
                case NEW_RELEASE:return 300 * days;
                default: throw new IllegalStateException("unknown type");
            }
        }
        int getPoints() {
            int p = 1;
            if (movie.getType() == MovieType.NEW_RELEASE && days >= 2) p += 1;
            return p;
        }
    }

    static String fmt(int cents) {
        // Locale.ROOT 固定数字形态，避免区域设置影响文本比对
        return String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100);
    }

    // ---- V1 起点：statement 内联计价、积分、拼接 ----
    static final class V1Start {
        private final String name;
        private final List<Rental> rentals = new ArrayList<>();
        V1Start(String name) { this.name = name; }
        void add(Rental r) { rentals.add(r); }

        String statement() {
            StringBuilder sb = new StringBuilder();
            int total = 0, points = 0;
            sb.append("Rental Record for ").append(name).append('\n');
            for (Rental r : rentals) {
                int price;
                switch (r.getMovie().getType()) {
                    case REGULAR:    price = 200 + (r.getDays() > 2 ? 150 * (r.getDays() - 2) : 0); break;
                    case CHILDREN:   price = 150 + (r.getDays() > 3 ? 150 * (r.getDays() - 3) : 0); break;
                    case NEW_RELEASE:price = 300 * r.getDays(); break;
                    default: throw new IllegalStateException("unknown type");
                }
                int p = 1;
                if (r.getMovie().getType() == MovieType.NEW_RELEASE && r.getDays() >= 2) p += 1;
                total += price;
                points += p;
                sb.append("  ").append(r.getMovie().getTitle()).append('\t')
                  .append(fmt(price)).append('\t').append(r.getDays()).append(" days\n");
            }
            sb.append("Amount owed is ").append(fmt(total)).append('\n');
            sb.append("You earned ").append(points).append(" frequent renter points\n");
            return sb.toString();
        }
    }

    // ---- V2 第一步：提炼方法，仍在 CustomerRental ----
    static final class V2Extract {
        private final String name;
        private final List<Rental> rentals = new ArrayList<>();
        V2Extract(String name) { this.name = name; }
        void add(Rental r) { rentals.add(r); }

        private int getPrice(Rental r) {
            switch (r.getMovie().getType()) {
                case REGULAR:    return 200 + (r.getDays() > 2 ? 150 * (r.getDays() - 2) : 0);
                case CHILDREN:   return 150 + (r.getDays() > 3 ? 150 * (r.getDays() - 3) : 0);
                case NEW_RELEASE:return 300 * r.getDays();
                default: throw new IllegalStateException("unknown type");
            }
        }
        private int getPoints(Rental r) {
            int p = 1;
            if (r.getMovie().getType() == MovieType.NEW_RELEASE && r.getDays() >= 2) p += 1;
            return p;
        }
        String statement() {
            StringBuilder sb = new StringBuilder();
            int total = 0, points = 0;
            sb.append("Rental Record for ").append(name).append('\n');
            for (Rental r : rentals) {
                int price = getPrice(r);
                int p = getPoints(r);
                total += price;
                points += p;
                sb.append("  ").append(r.getMovie().getTitle()).append('\t')
                  .append(fmt(price)).append('\t').append(r.getDays()).append(" days\n");
            }
            sb.append("Amount owed is ").append(fmt(total)).append('\n');
            sb.append("You earned ").append(points).append(" frequent renter points\n");
            return sb.toString();
        }
    }

    // ---- V3 第二步：向 Rental 请求价格与积分 ----
    static final class V3Move {
        private final String name;
        private final List<Rental> rentals = new ArrayList<>();
        V3Move(String name) { this.name = name; }
        void add(Rental r) { rentals.add(r); }
        String statement() {
            StringBuilder sb = new StringBuilder();
            int total = 0, points = 0;
            sb.append("Rental Record for ").append(name).append('\n');
            for (Rental r : rentals) {
                int price = r.getPrice();
                int p = r.getPoints();
                total += price;
                points += p;
                sb.append("  ").append(r.getMovie().getTitle()).append('\t')
                  .append(fmt(price)).append('\t').append(r.getDays()).append(" days\n");
            }
            sb.append("Amount owed is ").append(fmt(total)).append('\n');
            sb.append("You earned ").append(points).append(" frequent renter points\n");
            return sb.toString();
        }
    }

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    // ---- 金标准套餐的绝对期望文本 ----
    static String goldenExpected() {
        return "Rental Record for Alice\n" +
               "  Regular One\t2.00\t1 days\n" +
               "  Kids Five\t4.50\t5 days\n" +
               "  New Three\t9.00\t3 days\n" +
               "Amount owed is 15.50\n" +
               "You earned 4 frequent renter points\n";
    }

    // 把金标准套餐填入 V1
    static V1Start fillV1() {
        V1Start v1 = new V1Start("Alice");
        v1.add(new Rental(new Movie("Regular One", MovieType.REGULAR), 1));
        v1.add(new Rental(new Movie("Kids Five",   MovieType.CHILDREN), 5));
        v1.add(new Rental(new Movie("New Three",   MovieType.NEW_RELEASE), 3));
        return v1;
    }
    static V2Extract fillV2() {
        V2Extract v2 = new V2Extract("Alice");
        v2.add(new Rental(new Movie("Regular One", MovieType.REGULAR), 1));
        v2.add(new Rental(new Movie("Kids Five",   MovieType.CHILDREN), 5));
        v2.add(new Rental(new Movie("New Three",   MovieType.NEW_RELEASE), 3));
        return v2;
    }
    static V3Move fillV3() {
        V3Move v3 = new V3Move("Alice");
        v3.add(new Rental(new Movie("Regular One", MovieType.REGULAR), 1));
        v3.add(new Rental(new Movie("Kids Five",   MovieType.CHILDREN), 5));
        v3.add(new Rental(new Movie("New Three",   MovieType.NEW_RELEASE), 3));
        return v3;
    }

    // ---- 默认入口：三版金标准 + 边界 + 非法 + 失败演示 ----
    static void goldenAcrossVersions() {
        String s1 = fillV1().statement();
        String s2 = fillV2().statement();
        String s3 = fillV3().statement();

        System.out.println("--- V1 statement ---");
        System.out.print(s1);
        System.out.println("--- V2 statement ---");
        System.out.print(s2);
        System.out.println("--- V3 statement ---");
        System.out.print(s3);

        // 三版文本必须逐字符相等
        check(s1.equals(s2), "V1 vs V2 text mismatch");
        check(s2.equals(s3), "V2 vs V3 text mismatch");

        // 金标准文本逐行核对（直接盯账单文本，而非旁路计算）
        String expected = goldenExpected();
        check(expected.equals(s3), "golden statement text mismatch, got:\n" + s3);
        System.out.println("GOLDEN TEXT OK (V1==V2==V3, expected 15.50 / 4 points)");
    }

    // 边界：每个片型的关键天数，都通过各版 statement() 走完整账单
    static void boundaryCases() {
        // 普通 2 天：2.00（不超期）；普通 3 天：3.50（超 1 天加 1.50）
        check(boundaryStatement(MovieType.REGULAR, 2, "2.00", 1), "regular 2d boundary");
        check(boundaryStatement(MovieType.REGULAR, 3, "3.50", 1), "regular 3d boundary");
        // 儿童 3 天：1.50（不超期）；儿童 4 天：3.00（超 1 天加 1.50）
        check(boundaryStatement(MovieType.CHILDREN, 3, "1.50", 1), "children 3d boundary");
        check(boundaryStatement(MovieType.CHILDREN, 4, "3.00", 1), "children 4d boundary");
        // 新片 1 天：3.00，1 分；新片 2 天：6.00，2 分（额外积分门槛）
        check(boundaryStatement(MovieType.NEW_RELEASE, 1, "3.00", 1), "new 1d boundary");
        check(boundaryStatement(MovieType.NEW_RELEASE, 2, "6.00", 2), "new 2d boundary");
        System.out.println("BOUNDARY OK (regular 2/3d, children 3/4d, new 1/2d via all three statement())");
    }

    // 用同一输入分别走 V1/V2/V3 的 statement()，断言三版金额/积分都与绝对期望一致
    static boolean boundaryStatement(MovieType type, int days, String priceText, int points) {
        Movie m = new Movie("B", type);
        V1Start v1 = new V1Start("Bob");
        v1.add(new Rental(m, days));
        V2Extract v2 = new V2Extract("Bob");
        v2.add(new Rental(m, days));
        V3Move v3 = new V3Move("Bob");
        v3.add(new Rental(m, days));

        String e1 = v1.statement();
        String e2 = v2.statement();
        String e3 = v3.statement();
        String tail = "Amount owed is " + priceText + "\n" +
                      "You earned " + points + " frequent renter points\n";
        check(e1.endsWith(tail), "V1 boundary " + type + " " + days + "d: got\n" + e1);
        check(e2.endsWith(tail), "V2 boundary " + type + " " + days + "d: got\n" + e2);
        check(e3.endsWith(tail), "V3 boundary " + type + " " + days + "d: got\n" + e3);
        check(e1.equals(e2) && e2.equals(e3), "boundary text mismatch across versions");
        return true;
    }

    // ---- 分步专用：新片 2 天的真实 statement() 边界，独立绝对期望（600 分 / 2 积分） ----
    static String newRelease2DayExpected(String name) {
        return "Rental Record for " + name + "\n" +
               "  B\t6.00\t2 days\n" +
               "Amount owed is 6.00\n" +
               "You earned 2 frequent renter points\n";
    }

    static void step1NewRelease2DayBoundary() {
        Movie m1 = new Movie("B", MovieType.NEW_RELEASE);
        V1Start v1 = new V1Start("Bob");
        v1.add(new Rental(m1, 2));
        String e1 = v1.statement();

        Movie m2 = new Movie("B", MovieType.NEW_RELEASE);
        V2Extract v2 = new V2Extract("Bob");
        v2.add(new Rental(m2, 2));
        String e2 = v2.statement();

        String expected = newRelease2DayExpected("Bob");
        check(expected.equals(e1), "STEP1 V1 new 2d boundary mismatch, got:\n" + e1);
        check(expected.equals(e2), "STEP1 V2 new 2d boundary mismatch, got:\n" + e2);
        check(e1.equals(e2), "STEP1 V1 vs V2 new 2d text mismatch");
        System.out.println("STEP1 BOUNDARY OK (new 2d via V1/V2 statement(), expected 6.00 / 2 points)");
    }

    static void step2NewRelease2DayBoundary() {
        Movie m2 = new Movie("B", MovieType.NEW_RELEASE);
        V2Extract v2 = new V2Extract("Bob");
        v2.add(new Rental(m2, 2));
        String e2 = v2.statement();

        Movie m3 = new Movie("B", MovieType.NEW_RELEASE);
        V3Move v3 = new V3Move("Bob");
        v3.add(new Rental(m3, 2));
        String e3 = v3.statement();

        String expected = newRelease2DayExpected("Bob");
        check(expected.equals(e2), "STEP2 V2 new 2d boundary mismatch, got:\n" + e2);
        check(expected.equals(e3), "STEP2 V3 new 2d boundary mismatch, got:\n" + e3);
        check(e2.equals(e3), "STEP2 V2 vs V3 new 2d text mismatch");
        System.out.println("STEP2 BOUNDARY OK (new 2d via V2/V3 statement(), expected 6.00 / 2 points)");
    }

    static void illegalCases() {
        int caught = 0;
        try { new Rental(new Movie("Bad", MovieType.REGULAR), 0); }
        catch (IllegalArgumentException e) { caught++; }
        try { new Rental(new Movie("Bad", MovieType.REGULAR), -1); }
        catch (IllegalArgumentException e) { caught++; }
        check(2 == caught, "illegal days should throw twice, actual=" + caught);
        System.out.println("ILLEGAL OK (teaching rule, not from slides)");
    }

    // 失败演示：故意用“每项固定 1 分”的错误账单，验证断言确实有牙
    static void failureDemo() {
        String wrong = fillV3().statement().replace(
            "You earned 4 frequent renter points",
            "You earned 3 frequent renter points");
        boolean caught = false;
        try {
            check(goldenExpected().equals(wrong), "golden statement text mismatch");
        } catch (AssertionError e) {
            caught = true;
        }
        check(caught, "failure demo must be caught by text assertion");
        System.out.println("FAILURE DEMO OK (wrong 3 points rejected)");
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--step1")) {
            // 只比较 V1 与 V2：验证“提炼方法”没有改变输出
            String s1 = fillV1().statement();
            String s2 = fillV2().statement();
            check(goldenExpected().equals(s1), "STEP1 V1 golden mismatch, got:\n" + s1);
            check(goldenExpected().equals(s2), "STEP1 V2 golden mismatch, got:\n" + s2);
            check(s1.equals(s2), "STEP1 V1 vs V2 text mismatch");
            step1NewRelease2DayBoundary();
            System.out.println("STEP1 OK (V1==V2, got 15.50 / 4 points)");
            return;
        }
        if (args.length > 0 && args[0].equals("--step2")) {
            // 只比较 V2 与 V3：验证“移动职责”没有改变输出
            String s2 = fillV2().statement();
            String s3 = fillV3().statement();
            check(goldenExpected().equals(s2), "STEP2 V2 golden mismatch, got:\n" + s2);
            check(goldenExpected().equals(s3), "STEP2 V3 golden mismatch, got:\n" + s3);
            check(s2.equals(s3), "STEP2 V2 vs V3 text mismatch");
            step2NewRelease2DayBoundary();
            System.out.println("STEP2 OK (V2==V3, got 15.50 / 4 points)");
            return;
        }
        goldenAcrossVersions();
        boundaryCases();
        illegalCases();
        failureDemo();
        System.out.println("ALL OK");
    }
}
