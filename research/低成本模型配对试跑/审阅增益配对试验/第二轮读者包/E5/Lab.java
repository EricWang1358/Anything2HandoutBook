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
        return String.format("%d.%02d", cents / 100, cents % 100);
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

    // 用同一组租赁输入分别填充三个版本，返回三段账单文本
    static String[] buildThreeStatements() {
        Movie reg1   = new Movie("Regular One", MovieType.REGULAR);
        Movie kid5   = new Movie("Kids Five",  MovieType.CHILDREN);
        Movie new3   = new Movie("New Three",  MovieType.NEW_RELEASE);

        V1Start v1 = new V1Start("Alice");
        V2Extract v2 = new V2Extract("Alice");
        V3Move v3 = new V3Move("Alice");
        for (Variant v : new Variant[]{new Variant(v1, v2, v3)}) {
            v.v1.add(new Rental(reg1, 1));
            v.v1.add(new Rental(kid5, 5));
            v.v1.add(new Rental(new3, 3));
            v.v2.add(new Rental(reg1, 1));
            v.v2.add(new Rental(kid5, 5));
            v.v2.add(new Rental(new3, 3));
            v.v3.add(new Rental(reg1, 1));
            v.v3.add(new Rental(kid5, 5));
            v.v3.add(new Rental(new3, 3));
        }
        return new String[]{ v1.statement(), v2.statement(), v3.statement() };
    }
    static final class Variant {
        final V1Start v1; final V2Extract v2; final V3Move v3;
        Variant(V1Start v1, V2Extract v2, V3Move v3) { this.v1 = v1; this.v2 = v2; this.v3 = v3; }
    }

    static void goldenAcrossVersions() {
        String[] s = buildThreeStatements();
        System.out.println("--- V1 statement ---");
        System.out.print(s[0]);
        System.out.println("--- V2 statement ---");
        System.out.print(s[1]);
        System.out.println("--- V3 statement ---");
        System.out.print(s[2]);

        // 三版文本必须逐字符相等
        check(s[0].equals(s[1]), "V1 vs V2 text mismatch");
        check(s[1].equals(s[2]), "V2 vs V3 text mismatch");

        // 金标准文本逐行核对（直接盯账单文本，而非旁路计算）
        String expected =
            "Rental Record for Alice\n" +
            "  Regular One\t2.00\t1 days\n" +
            "  Kids Five\t4.50\t5 days\n" +
            "  New Three\t9.00\t3 days\n" +
            "Amount owed is 15.50\n" +
            "You earned 4 frequent renter points\n";
        check(expected.equals(s[2]), "golden statement text mismatch, got:\n" + s[2]);
        System.out.println("GOLDEN TEXT OK (V1==V2==V3, expected 15.50 / 4 points)");
    }

    static void boundaryCases() {
        Rental r2 = new Rental(new Movie("R2", MovieType.REGULAR), 2);
        check(200 == r2.getPrice(), "regular 2d expected=200 actual=" + r2.getPrice());
        Rental r3 = new Rental(new Movie("R3", MovieType.REGULAR), 3);
        check(350 == r3.getPrice(), "regular 3d expected=350 actual=" + r3.getPrice());
        Rental c3 = new Rental(new Movie("C3", MovieType.CHILDREN), 3);
        check(150 == c3.getPrice(), "children 3d expected=150 actual=" + c3.getPrice());
        Rental c4 = new Rental(new Movie("C4", MovieType.CHILDREN), 4);
        check(300 == c4.getPrice(), "children 4d expected=300 actual=" + c4.getPrice());
        Rental n1 = new Rental(new Movie("N1", MovieType.NEW_RELEASE), 1);
        check(300 == n1.getPrice(), "new 1d price expected=300 actual=" + n1.getPrice());
        check(1 == n1.getPoints(), "new 1d points expected=1 actual=" + n1.getPoints());
        Rental n2 = new Rental(new Movie("N2", MovieType.NEW_RELEASE), 2);
        check(600 == n2.getPrice(), "new 2d price expected=600 actual=" + n2.getPrice());
        check(2 == n2.getPoints(), "new 2d points expected=2 actual=" + n2.getPoints());
        System.out.println("BOUNDARY OK");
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

    public static void main(String[] args) {
        goldenAcrossVersions();
        boundaryCases();
        illegalCases();
        System.out.println("ALL OK");
    }
}
