import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Lab {
    static final int REGULAR = 0;
    static final int CHILDREN = 1;
    static final int NEW_RELEASE = 2;

    static final class Movie {
        final String title;
        final int category;

        Movie(String title, int category) {
            this.title = title;
            this.category = category;
        }
    }

    static final class Rental {
        final Movie movie;
        final int days;

        Rental(Movie movie, int days) {
            if (days <= 0) {
                throw new IllegalArgumentException("days must be positive: " + days);
            }
            this.movie = movie;
            this.days = days;
        }

        // 移动方法后，价格计算职责位于 Rental。
        int priceCents() {
            switch (movie.category) {
                case REGULAR:
                    return days > 2 ? 200 + (days - 2) * 150 : 200;
                case CHILDREN:
                    return days > 3 ? 150 + (days - 3) * 150 : 150;
                case NEW_RELEASE:
                    return days * 300;
                default:
                    throw new IllegalArgumentException("unknown category: " + movie.category);
            }
        }

        // 积分规则：普通与儿童每次 1 分；新片至少 2 天再得 1 分。
        int frequentRenterPointsDelta() {
            int points = 1;
            if (movie.category == NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }
    }

    static final class BillResult {
        final List<Integer> linePrices;
        final int totalCents;
        final int points;
        final String statement;

        BillResult(List<Integer> linePrices, int totalCents, int points, String statement) {
            this.linePrices = linePrices;
            this.totalCents = totalCents;
            this.points = points;
            this.statement = statement;
        }
    }

    static String categoryName(int category) {
        switch (category) {
            case REGULAR: return "普通片";
            case CHILDREN: return "儿童片";
            case NEW_RELEASE: return "新片";
            default: throw new IllegalArgumentException("unknown category: " + category);
        }
    }

    static String money(int cents) {
        return (cents / 100) + "." + String.format("%02d", cents % 100);
    }

    static String appendLine(StringBuilder out, Rental rental, int priceCents) {
        out.append("  ")
           .append(categoryName(rental.movie.category))
           .append("《").append(rental.movie.title).append("》 ")
           .append(rental.days).append(" 天: ")
           .append(money(priceCents))
           .append('\n');
        return out.toString();
    }

    // 原始集中式账单：所有判断都在 statement 中。
    static final class OriginalBill {
        String statement(String customerName, List<Rental> rentals) {
            StringBuilder out = new StringBuilder();
            out.append("客户：").append(customerName).append('\n');
            out.append("明细：\n");

            List<Integer> lines = new ArrayList<>();
            int total = 0;
            int points = 0;

            for (Rental rental : rentals) {
                int price;
                switch (rental.movie.category) {
                    case REGULAR:
                        price = rental.days > 2 ? 200 + (rental.days - 2) * 150 : 200;
                        break;
                    case CHILDREN:
                        price = rental.days > 3 ? 150 + (rental.days - 3) * 150 : 150;
                        break;
                    case NEW_RELEASE:
                        price = rental.days * 300;
                        break;
                    default:
                        throw new IllegalArgumentException("unknown category: " + rental.movie.category);
                }

                int delta = 1;
                if (rental.movie.category == NEW_RELEASE && rental.days >= 2) {
                    delta += 1;
                }

                lines.add(price);
                total += price;
                points += delta;
                appendLine(out, rental, price);
            }

            out.append("总金额: ").append(money(total)).append('\n');
            out.append("积分: ").append(points).append('\n');
            return out.toString();
        }
    }

    // 提炼方法后，价格方法仍在账单类。
    static final class ExtractedBill {
        int priceCents(Rental rental) {
            switch (rental.movie.category) {
                case REGULAR:
                    return rental.days > 2 ? 200 + (rental.days - 2) * 150 : 200;
                case CHILDREN:
                    return rental.days > 3 ? 150 + (rental.days - 3) * 150 : 150;
                case NEW_RELEASE:
                    return rental.days * 300;
                default:
                    throw new IllegalArgumentException("unknown category: " + rental.movie.category);
            }
        }

        int frequentRenterPointsDelta(Rental rental) {
            int points = 1;
            if (rental.movie.category == NEW_RELEASE && rental.days >= 2) {
                points += 1;
            }
            return points;
        }

        BillResult bill(String customerName, List<Rental> rentals) {
            StringBuilder out = new StringBuilder();
            out.append("客户：").append(customerName).append('\n');
            out.append("明细：\n");

            List<Integer> lines = new ArrayList<>();
            int total = 0;
            int points = 0;

            for (Rental rental : rentals) {
                int price = priceCents(rental);
                int delta = frequentRenterPointsDelta(rental);
                lines.add(price);
                total += price;
                points += delta;
                appendLine(out, rental, price);
            }

            out.append("总金额: ").append(money(total)).append('\n');
            out.append("积分: ").append(points).append('\n');
            return new BillResult(lines, total, points, out.toString());
        }
    }

    // 移动方法后，账单类向 Rental 请求价格与积分增量。
    static final class MovedBill {
        BillResult bill(String customerName, List<Rental> rentals) {
            StringBuilder out = new StringBuilder();
            out.append("客户：").append(customerName).append('\n');
            out.append("明细：\n");

            List<Integer> lines = new ArrayList<>();
            int total = 0;
            int points = 0;

            for (Rental rental : rentals) {
                int price = rental.priceCents();
                int delta = rental.frequentRenterPointsDelta();
                lines.add(price);
                total += price;
                points += delta;
                appendLine(out, rental, price);
            }

            out.append("总金额: ").append(money(total)).append('\n');
            out.append("积分: ").append(points).append('\n');
            return new BillResult(lines, total, points, out.toString());
        }
    }

    static final class Checker {
        static int failures = 0;

        static void check(boolean condition, String label, String expected, String actual) {
            if (!condition) {
                failures++;
                System.out.println("FAIL " + label);
                System.out.println("  expected: " + expected);
                System.out.println("  actual:   " + actual);
            }
        }

        static void checkInt(int expected, int actual, String label) {
            check(expected == actual, label, String.valueOf(expected), String.valueOf(actual));
        }

        static void checkList(List<Integer> expected, List<Integer> actual, String label) {
            check(expected.equals(actual), label, expected.toString(), actual.toString());
        }

        static void checkString(String expected, String actual, String label) {
            check(expected.equals(actual), label, "<" + expected + ">", "<" + actual + ">");
        }

        static int finish() {
            if (failures != 0) {
                System.out.println("FAILED checks: " + failures);
                return 1;
            }
            return 0;
        }
    }

    static List<Rental> courseBundle() {
        return Arrays.asList(
            new Rental(new Movie("城市路灯", REGULAR), 1),
            new Rental(new Movie("纸船", CHILDREN), 5),
            new Rental(new Movie("轨道边缘", NEW_RELEASE), 3)
        );
    }

    static String courseStatement() {
        return "客户：小林\n"
             + "明细：\n"
             + "  普通片《城市路灯》 1 天: 2.00\n"
             + "  儿童片《纸船》 5 天: 4.50\n"
             + "  新片《轨道边缘》 3 天: 9.00\n"
             + "总金额: 15.50\n"
             + "积分: 4\n";
    }

    static void checkPackageBill(String label, BillResult result) {
        Checker.checkList(Arrays.asList(200, 450, 900), result.linePrices, label + ".linePrices");
        Checker.checkInt(1550, result.totalCents, label + ".totalCents");
        Checker.checkInt(4, result.points, label + ".points");
        Checker.checkString(courseStatement(), result.statement, label + ".statement");
    }

    static void checkPriceAndPoints(String label, Rental rental, int expectedPrice, int expectedPoints) {
        Checker.checkInt(expectedPrice, rental.priceCents(), label + ".Rental.priceCents");
        Checker.checkInt(expectedPoints, rental.frequentRenterPointsDelta(),
                         label + ".Rental.pointsDelta");
    }

    static void expectIllegalDays(String label, Runnable action) {
        boolean thrown = false;
        try {
            action.run();
        } catch (IllegalArgumentException ex) {
            thrown = true;
        }
        Checker.check(thrown, label, "IllegalArgumentException", "no exception");
    }

    public static void main(String[] args) {
        List<Rental> bundle = courseBundle();

        String originalText = new OriginalBill().statement("小林", bundle);
        BillResult extracted = new ExtractedBill().bill("小林", bundle);
        BillResult moved = new MovedBill().bill("小林", bundle);

        Checker.checkString(courseStatement(), originalText, "OriginalBill.statement");
        checkPackageBill("ExtractedBill", extracted);
        checkPackageBill("MovedBill", moved);

        // 三套实现返回值互相一致；固定期望在上面的 checkPackageBill 中独立检查。
        BillResult originalResult = new BillResult(
            Arrays.asList(200, 450, 900), 1550, 4, originalText
        );
        Checker.checkList(originalResult.linePrices, extracted.linePrices,
                          "same.linePrices.ExtractedBill");
        Checker.checkList(originalResult.linePrices, moved.linePrices,
                          "same.linePrices.MovedBill");
        Checker.checkInt(originalResult.totalCents, moved.totalCents, "same.totalCents");
        Checker.checkInt(originalResult.points, moved.points, "same.points");
        Checker.checkString(originalResult.statement, moved.statement, "same.statement");

        // 提炼版仍在账单类。这里单独调用它，确认其价格方法与移动后的 Rental 一致。
        ExtractedBill extractedBill = new ExtractedBill();
        for (int i = 0; i < bundle.size(); i++) {
            Checker.checkInt(extractedBill.priceCents(bundle.get(i)),
                             bundle.get(i).priceCents(),
                             "same.price.method." + i);
        }

        // 边界：儿童 3 天仍在前 3 天内；普通 2 天仍在前 2 天内；新片 2 天得额外积分。
        Rental children3 = new Rental(new Movie("纸船", CHILDREN), 3);
        Rental regular2 = new Rental(new Movie("城市路灯", REGULAR), 2);
        Rental new2 = new Rental(new Movie("轨道边缘", NEW_RELEASE), 2);
        checkPriceAndPoints("boundary.children3", children3, 150, 1);
        checkPriceAndPoints("boundary.regular2", regular2, 200, 1);
        checkPriceAndPoints("boundary.new2", new2, 600, 2);
        Checker.checkInt(150, extractedBill.priceCents(children3),
                         "boundary.children3.ExtractedBill.priceCents");

        // 跨过边界的补充检查：普通 3 天、儿童 4 天。
        Rental regular3 = new Rental(new Movie("城市路灯", REGULAR), 3);
        Rental children4 = new Rental(new Movie("纸船", CHILDREN), 4);
        checkPriceAndPoints("boundary.regular3", regular3, 350, 1);
        checkPriceAndPoints("boundary.children4", children4, 300, 1);

        // 本章补充设定：非法天数必须抛异常。
        expectIllegalDays("illegalDays.zero",
            () -> new Rental(new Movie("纸船", CHILDREN), 0));
        expectIllegalDays("illegalDays.negative",
            () -> new Rental(new Movie("纸船", CHILDREN), -1));

        int code = Checker.finish();
        if (code == 0) {
            System.out.println("ALL EXPECTED CHECKS PASSED");
        }
        System.exit(code);
    }
}
