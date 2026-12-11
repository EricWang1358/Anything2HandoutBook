import java.util.Locale;

public class Lab {
    static final int REGULAR = 0;
    static final int CHILDREN = 1;
    static final int NEW_RELEASE = 2;

    static class Movie {
        private final String name;
        private final int priceCode;

        Movie(String name, int priceCode) {
            this.name = name;
            this.priceCode = priceCode;
        }

        String getName() {
            return name;
        }

        int getPriceCode() {
            return priceCode;
        }
    }

    static class Rental {
        private final Movie movie;
        private final int days;

        Rental(Movie movie, int days) {
            if (days <= 0) {
                throw new IllegalArgumentException("days must be positive");
            }
            this.movie = movie;
            this.days = days;
        }

        Movie getMovie() {
            return movie;
        }

        int getDays() {
            return days;
        }

        // 移动职责后：价格规则位于 Rental
        int getPriceCents() {
            int code = movie.getPriceCode();
            if (code == REGULAR) {
                int price = 200;
                if (days > 2) {
                    price += (days - 2) * 150;
                }
                return price;
            }
            if (code == CHILDREN) {
                int price = 150;
                if (days > 3) {
                    price += (days - 3) * 150;
                }
                return price;
            }
            if (code == NEW_RELEASE) {
                return days * 300;
            }
            throw new IllegalArgumentException("unknown price code");
        }

        // 本章实验扩展：积分请求也随 Rental 走
        int getPoints() {
            int points = 1;
            if (movie.getPriceCode() == NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }
    }

    static class CustomerRental {
        private final String name;
        private final Rental[] rentals;

        CustomerRental(String name, Rental[] rentals) {
            this.name = name;
            this.rentals = rentals;
        }

        // 旧版：价格和积分判断都内联在账单方法内
        String statementOld() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                Movie movie = rental.getMovie();
                int days = rental.getDays();
                int code = movie.getPriceCode();

                int price;
                if (code == REGULAR) {
                    price = 200;
                    if (days > 2) {
                        price += (days - 2) * 150;
                    }
                } else if (code == CHILDREN) {
                    price = 150;
                    if (days > 3) {
                        price += (days - 3) * 150;
                    }
                } else if (code == NEW_RELEASE) {
                    price = days * 300;
                } else {
                    throw new IllegalArgumentException("unknown price code");
                }

                int points = 1;
                if (code == NEW_RELEASE && days >= 2) {
                    points += 1;
                }

                totalCents += price;
                totalPoints += points;
                appendLine(out, movie, days, price);
            }

            appendTotal(out, totalCents, totalPoints);
            return out.toString();
        }

        // 提炼版：价格方法仍在 CustomerRental
        String statementExtracted() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                Movie movie = rental.getMovie();
                int days = rental.getDays();
                int code = movie.getPriceCode();

                int price = getPriceCents(movie, days);

                int points = 1;
                if (code == NEW_RELEASE && days >= 2) {
                    points += 1;
                }

                totalCents += price;
                totalPoints += points;
                appendLine(out, movie, days, price);
            }

            appendTotal(out, totalCents, totalPoints);
            return out.toString();
        }

        private int getPriceCents(Movie movie, int days) {
            int code = movie.getPriceCode();
            if (code == REGULAR) {
                int price = 200;
                if (days > 2) {
                    price += (days - 2) * 150;
                }
                return price;
            }
            if (code == CHILDREN) {
                int price = 150;
                if (days > 3) {
                    price += (days - 3) * 150;
                }
                return price;
            }
            if (code == NEW_RELEASE) {
                return days * 300;
            }
            throw new IllegalArgumentException("unknown price code");
        }

        // 移动版：CustomerRental 只请求结果并组装账单
        String statementMoved() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                int price = rental.getPriceCents();
                int points = rental.getPoints();
                totalCents += price;
                totalPoints += points;
                appendLine(out, rental.getMovie(), rental.getDays(), price);
            }

            appendTotal(out, totalCents, totalPoints);
            return out.toString();
        }

        private static void appendLine(StringBuilder out, Movie movie, int days, int price) {
            out.append(movie.getName())
               .append(' ')
               .append(days)
               .append(" days: ")
               .append(money(price))
               .append('\n');
        }

        private static void appendTotal(StringBuilder out, int totalCents, int totalPoints) {
            out.append("Total: ").append(money(totalCents)).append('\n');
            out.append("Points: ").append(totalPoints).append('\n');
        }
    }

    private static String money(int cents) {
        return String.format(Locale.ROOT, "%.2f", cents / 100.0);
    }

    private static String statement(String movieName, int code, int days) {
        Rental[] rentals = {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie(movieName, code), days),
            new Rental(new Movie("Nova", NEW_RELEASE), 3)
        };
        return new CustomerRental("Lin", rentals).statementMoved();
    }

    private static void checkSame(String oldText, String extractedText, String movedText, String label) {
        if (!oldText.equals(extractedText)) {
            fail("Different statements: old vs extracted @ " + label);
        }
        if (!oldText.equals(movedText)) {
            fail("Different statements: old vs moved @ " + label);
        }
    }

    private static void checkExpected(String actual, String expected, String label) {
        if (!actual.equals(expected)) {
            fail("Unexpected statement @ " + label
                    + "\n--- expected ---\n" + expected
                    + "--- actual ---\n" + actual);
        }
    }

    private static void fail(String message) {
        System.out.println("ASSERTION FAILED: " + message);
        System.exit(1);
    }

    private static void expectInvalidDays(int days) {
        try {
            new Rental(new Movie("Nova", NEW_RELEASE), days);
            fail("Expected IllegalArgumentException for days=" + days);
        } catch (IllegalArgumentException ex) {
            if (!"days must be positive".equals(ex.getMessage())) {
                fail("Unexpected exception message for days=" + days + ": " + ex.getMessage());
            }
            System.out.println("Invalid-days " + days + ": " + ex.getMessage());
        }
    }

    private static void printBlock(String title, String text) {
        System.out.println("== " + title + " ==");
        System.out.print(text);
    }

    public static void main(String[] args) {
        Rental[] packageRentals = {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie("Alice", CHILDREN), 5),
            new Rental(new Movie("Nova", NEW_RELEASE), 3)
        };
        CustomerRental packageCustomer = new CustomerRental("Lin", packageRentals);

        String oldPackage = packageCustomer.statementOld();
        String extractedPackage = packageCustomer.statementExtracted();
        String movedPackage = packageCustomer.statementMoved();
        checkSame(oldPackage, extractedPackage, movedPackage, "package");

        String expectedPackage =
            "Customer: Lin\n"
          + "Casablanca 1 days: 2.00\n"
          + "Alice 5 days: 4.50\n"
          + "Nova 3 days: 9.00\n"
          + "Total: 15.50\n"
          + "Points: 4\n";
        checkExpected(oldPackage, expectedPackage, "package expected");

        printBlock("OLD PACKAGE", oldPackage);
        printBlock("EXTRACTED PACKAGE", extractedPackage);
        printBlock("MOVED PACKAGE", movedPackage);

        String oldChildren3 = statement("Alice", CHILDREN, 3).replace("MOVED", "X");
        Rental[] children3Rentals = rentalsFor("Alice", CHILDREN, 3);
        CustomerRental children3Customer = new CustomerRental("Lin", children3Rentals);
        oldChildren3 = children3Customer.statementOld();
        String extractedChildren3 = children3Customer.statementExtracted();
        String movedChildren3 = children3Customer.statementMoved();
        checkSame(oldChildren3, extractedChildren3, movedChildren3, "children-3");

        String expectedChildren3 =
            "Customer: Lin\n"
          + "Casablanca 1 days: 2.00\n"
          + "Alice 3 days: 1.50\n"
          + "Nova 3 days: 9.00\n"
          + "Total: 12.50\n"
          + "Points: 4\n";
        checkExpected(movedChildren3, expectedChildren3, "children-3 expected");
        printBlock("CHILDREN-3 THREE VERSIONS", movedChildren3);

        Rental[] children4Rentals = rentalsFor("Alice", CHILDREN, 4);
        CustomerRental children4Customer = new CustomerRental("Lin", children4Rentals);
        String oldChildren4 = children4Customer.statementOld();
        String extractedChildren4 = children4Customer.statementExtracted();
        String movedChildren4 = children4Customer.statementMoved();
        checkSame(oldChildren4, extractedChildren4, movedChildren4, "children-4");

        String expectedChildren4 =
            "Customer: Lin\n"
          + "Casablanca 1 days: 2.00\n"
          + "Alice 4 days: 3.00\n"
          + "Nova 3 days: 9.00\n"
          + "Total: 14.00\n"
          + "Points: 4\n";
        checkExpected(movedChildren4, expectedChildren4, "children-4 expected");
        printBlock("CHILDREN-4 THREE VERSIONS", movedChildren4);

        checkNewReleaseBoundary(1, "3.00", "9.50", 3);
        checkNewReleaseBoundary(2, "6.00", "12.50", 4);

        expectInvalidDays(0);
        expectInvalidDays(-1);

        System.out.println("ALL CHECKS PASSED");
    }

    private static Rental[] rentalsFor(String movieName, int code, int days) {
        return new Rental[] {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie(movieName, code), days),
            new Rental(new Movie("Nova", NEW_RELEASE), 3)
        };
    }

    private static void checkNewReleaseBoundary(int days, String lineAmount, String total, int points) {
        Rental[] rentals = {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie("Alice", CHILDREN), 5),
            new Rental(new Movie("Nova", NEW_RELEASE), days)
        };
        CustomerRental customer = new CustomerRental("Lin", rentals);

        String oldText = customer.statementOld();
        String extractedText = customer.statementExtracted();
        String movedText = customer.statementMoved();
        checkSame(oldText, extractedText, movedText, "new-release-" + days);

        String expected =
            "Customer: Lin\n"
          + "Casablanca 1 days: 2.00\n"
          + "Alice 5 days: 4.50\n"
          + "Nova " + days + " days: " + lineAmount + "\n"
          + "Total: " + total + "\n"
          + "Points: " + points + "\n";
        checkExpected(movedText, expected, "new-release-" + days + " expected");
        printBlock("NEW-RELEASE-" + days + " THREE VERSIONS", movedText);
    }
}
