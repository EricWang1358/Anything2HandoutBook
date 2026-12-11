import java.util.ArrayList;
import java.util.List;

public class Lab {
    static final int REGULAR = 0;
    static final int CHILDREN = 1;
    static final int NEW_RELEASE = 2;

    static class Movie {
        final String name;
        final int priceCode;

        Movie(String name, int priceCode) {
            this.name = name;
            this.priceCode = priceCode;
        }
    }

    static class Rental {
        final Movie movie;
        final int days;

        Rental(Movie movie, int days) {
            this.movie = movie;
            this.days = days;
        }

        boolean invalid() {
            return days <= 0;
        }
    }

    static String money(int cents) {
        return String.format("%d.%02d", cents / 100, cents % 100);
    }

    static class CustomerRentalV1 {
        final String name;
        final List<Rental> rentals = new ArrayList<>();

        CustomerRentalV1(String name) {
            this.name = name;
        }

        void addRental(Rental rental) {
            rentals.add(rental);
        }

        String statement() {
            StringBuilder sb = new StringBuilder();
            sb.append("Customer: ").append(name).append('\n');
            int total = 0;
            int points = 0;

            for (Rental rental : rentals) {
                int price;
                int rentalPoints;

                if (rental.invalid()) {
                    price = 0;
                    rentalPoints = 0;
                } else if (rental.movie.priceCode == REGULAR) {
                    price = 200;
                    if (rental.days > 2) {
                        price += (rental.days - 2) * 150;
                    }
                    rentalPoints = 1;
                } else if (rental.movie.priceCode == CHILDREN) {
                    price = 150;
                    if (rental.days > 3) {
                        price += (rental.days - 3) * 150;
                    }
                    rentalPoints = 1;
                } else if (rental.movie.priceCode == NEW_RELEASE) {
                    price = rental.days * 300;
                    rentalPoints = 1;
                    if (rental.days >= 2) {
                        rentalPoints += 1;
                    }
                } else {
                    price = 0;
                    rentalPoints = 0;
                }

                total += price;
                points += rentalPoints;
                sb.append("  ")
                  .append(rental.movie.name)
                  .append(": ")
                  .append(money(price));
                if (rental.invalid()) {
                    sb.append(" INVALID_DAYS");
                }
                sb.append('\n');
            }

            sb.append("Total: ").append(money(total)).append('\n');
            sb.append("Points: ").append(points);
            return sb.toString();
        }
    }

    static class CustomerRentalV2 {
        final String name;
        final List<Rental> rentals = new ArrayList<>();

        CustomerRentalV2(String name) {
            this.name = name;
        }

        void addRental(Rental rental) {
            rentals.add(rental);
        }

        int getPriceCents(int priceCode, int days) {
            if (priceCode == REGULAR) {
                int result = 200;
                if (days > 2) {
                    result += (days - 2) * 150;
                }
                return result;
            }
            if (priceCode == CHILDREN) {
                int result = 150;
                if (days > 3) {
                    result += (days - 3) * 150;
                }
                return result;
            }
            if (priceCode == NEW_RELEASE) {
                return days * 300;
            }
            return 0;
        }

        int getPoints(int priceCode, int days) {
            int points = 1;
            if (priceCode == NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }

        String statement() {
            StringBuilder sb = new StringBuilder();
            sb.append("Customer: ").append(name).append('\n');
            int total = 0;
            int points = 0;

            for (Rental rental : rentals) {
                int price;
                int rentalPoints;
                if (rental.invalid()) {
                    price = 0;
                    rentalPoints = 0;
                } else {
                    price = getPriceCents(rental.movie.priceCode, rental.days);
                    rentalPoints = getPoints(rental.movie.priceCode, rental.days);
                }
                total += price;
                points += rentalPoints;
                sb.append("  ")
                  .append(rental.movie.name)
                  .append(": ")
                  .append(money(price));
                if (rental.invalid()) {
                    sb.append(" INVALID_DAYS");
                }
                sb.append('\n');
            }

            sb.append("Total: ").append(money(total)).append('\n');
            sb.append("Points: ").append(points);
            return sb.toString();
        }
    }

    static class RentalV3 {
        final Movie movie;
        final int days;

        RentalV3(Movie movie, int days) {
            this.movie = movie;
            this.days = days;
        }

        boolean invalid() {
            return days <= 0;
        }

        int getPriceCents() {
            if (movie.priceCode == REGULAR) {
                int result = 200;
                if (days > 2) {
                    result += (days - 2) * 150;
                }
                return result;
            }
            if (movie.priceCode == CHILDREN) {
                int result = 150;
                if (days > 3) {
                    result += (days - 3) * 150;
                }
                return result;
            }
            if (movie.priceCode == NEW_RELEASE) {
                return days * 300;
            }
            return 0;
        }

        int getPoints() {
            int points = 1;
            if (movie.priceCode == NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }
    }

    static class CustomerRentalV3 {
        final String name;
        final List<RentalV3> rentals = new ArrayList<>();

        CustomerRentalV3(String name) {
            this.name = name;
        }

        void addRental(RentalV3 rental) {
            rentals.add(rental);
        }

        String statement() {
            StringBuilder sb = new StringBuilder();
            sb.append("Customer: ").append(name).append('\n');
            int total = 0;
            int points = 0;

            for (RentalV3 rental : rentals) {
                int price;
                int rentalPoints;
                if (rental.invalid()) {
                    price = 0;
                    rentalPoints = 0;
                } else {
                    price = rental.getPriceCents();
                    rentalPoints = rental.getPoints();
                }
                total += price;
                points += rentalPoints;
                sb.append("  ")
                  .append(rental.movie.name)
                  .append(": ")
                  .append(money(price));
                if (rental.invalid()) {
                    sb.append(" INVALID_DAYS");
                }
                sb.append('\n');
            }

            sb.append("Total: ").append(money(total)).append('\n');
            sb.append("Points: ").append(points);
            return sb.toString();
        }
    }

    static final class CentsRow {
        final int priceCents;
        final int points;

        CentsRow(int priceCents, int points) {
            this.priceCents = priceCents;
            this.points = points;
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            System.out.println("ASSERTION_FAILED: " + message);
            System.exit(1);
        }
    }

    static void requireEqual(String expected, String actual, String label) {
        if (!expected.equals(actual)) {
            System.out.println("ASSERTION_FAILED: " + label);
            System.out.println("EXPECTED:");
            System.out.println(expected);
            System.out.println("ACTUAL:");
            System.out.println(actual);
            System.exit(1);
        }
    }

    static void printThree(String title, String a, String b, String c) {
        System.out.println("=== " + title + " ===");
        System.out.println("--- V1 ---");
        System.out.println(a);
        System.out.println("--- V2 ---");
        System.out.println(b);
        System.out.println("--- V3 ---");
        System.out.println(c);
        System.out.println("SAME_V1_V2: " + a.equals(b));
        System.out.println("SAME_V1_V3: " + a.equals(c));
        System.out.println();
    }

    static void assertThreeSame(String a, String b, String c, String label) {
        requireEqual(a, b, label + " V1_V2");
        requireEqual(a, c, label + " V1_V3");
    }

    static String courseExpected() {
        return "Customer: Alice\n"
             + "  Casablanca: 2.00\n"
             + "  Finding Nemo: 4.50\n"
             + "  Avatar: 9.00\n"
             + "Total: 15.50\n"
             + "Points: 4";
    }

    static String boundaryExpected() {
        return "Customer: Bob\n"
             + "  Children Four: 3.00\n"
             + "  New Two: 6.00\n"
             + "Total: 9.00\n"
             + "Points: 3";
    }

    static String invalidExpected() {
        return "Customer: Cindy\n"
             + "  Broken: 0.00 INVALID_DAYS\n"
             + "Total: 0.00\n"
             + "Points: 0";
    }

    static CentsRow v1CourseRow(String customer, String movieName, int priceCode, int days) {
        CustomerRentalV1 c = new CustomerRentalV1(customer);
        c.addRental(new Rental(new Movie(movieName, priceCode), days));
        String[] lines = c.statement().split("\\R");
        return new CentsRow(parseMoneyCents(lines[1]), parsePoints(lines[2]));
    }

    static CentsRow v2CourseRow(String customer, String movieName, int priceCode, int days) {
        CustomerRentalV2 c = new CustomerRentalV2(customer);
        c.addRental(new Rental(new Movie(movieName, priceCode), days));
        String[] lines = c.statement().split("\\R");
        return new CentsRow(parseMoneyCents(lines[1]), parsePoints(lines[2]));
    }

    static CentsRow v3CourseRow(String customer, String movieName, int priceCode, int days) {
        CustomerRentalV3 c = new CustomerRentalV3(customer);
        c.addRental(new RentalV3(new Movie(movieName, priceCode), days));
        String[] lines = c.statement().split("\\R");
        return new CentsRow(parseMoneyCents(lines[1]), parsePoints(lines[2]));
    }

    static int parseMoneyCents(String detailLine) {
        String value = detailLine.substring(detailLine.lastIndexOf(' ') + 1).trim();
        int dot = value.indexOf('.');
        require(dot > 0 && value.length() - dot - 1 == 2, "money format: " + detailLine);
        int yuan = Integer.parseInt(value.substring(0, dot));
        int cents = Integer.parseInt(value.substring(dot + 1));
        return yuan * 100 + cents;
    }

    static int parsePoints(String pointsLine) {
        String prefix = "Points: ";
        require(pointsLine.startsWith(prefix), "points line: " + pointsLine);
        return Integer.parseInt(pointsLine.substring(prefix.length()));
    }

    static void assertRow(String label, CentsRow row, int priceCents, int points) {
        require(row.priceCents == priceCents,
                label + " priceCents expected " + priceCents + " but got " + row.priceCents);
        require(row.points == points,
                label + " points expected " + points + " but got " + row.points);
    }

    public static void main(String[] args) {
        Movie regular = new Movie("Casablanca", REGULAR);
        Movie children = new Movie("Finding Nemo", CHILDREN);
        Movie newRelease = new Movie("Avatar", NEW_RELEASE);

        CustomerRentalV1 v1 = new CustomerRentalV1("Alice");
        v1.addRental(new Rental(regular, 1));
        v1.addRental(new Rental(children, 5));
        v1.addRental(new Rental(newRelease, 3));

        CustomerRentalV2 v2 = new CustomerRentalV2("Alice");
        v2.addRental(new Rental(regular, 1));
        v2.addRental(new Rental(children, 5));
        v2.addRental(new Rental(newRelease, 3));

        CustomerRentalV3 v3 = new CustomerRentalV3("Alice");
        v3.addRental(new RentalV3(regular, 1));
        v3.addRental(new RentalV3(children, 5));
        v3.addRental(new RentalV3(newRelease, 3));

        String packageV1 = v1.statement();
        String packageV2 = v2.statement();
        String packageV3 = v3.statement();

        printThree("COURSE_PACKAGE", packageV1, packageV2, packageV3);
        assertThreeSame(packageV1, packageV2, packageV3, "COURSE_PACKAGE_SAME");
        requireEqual(courseExpected(), packageV1, "COURSE_PACKAGE_ABSOLUTE_V1");
        requireEqual(courseExpected(), packageV2, "COURSE_PACKAGE_ABSOLUTE_V2");
        requireEqual(courseExpected(), packageV3, "COURSE_PACKAGE_ABSOLUTE_V3");

        Movie children2 = new Movie("Children Four", CHILDREN);
        Movie new2 = new Movie("New Two", NEW_RELEASE);

        CustomerRentalV1 b1 = new CustomerRentalV1("Bob");
        b1.addRental(new Rental(children2, 4));
        b1.addRental(new Rental(new2, 2));

        CustomerRentalV2 b2 = new CustomerRentalV2("Bob");
        b2.addRental(new Rental(children2, 4));
        b2.addRental(new Rental(new2, 2));

        CustomerRentalV3 b3 = new CustomerRentalV3("Bob");
        b3.addRental(new RentalV3(children2, 4));
        b3.addRental(new RentalV3(new2, 2));

        String boundaryV1 = b1.statement();
        String boundaryV2 = b2.statement();
        String boundaryV3 = b3.statement();

        printThree("BOUNDARY_INPUTS", boundaryV1, boundaryV2, boundaryV3);
        assertThreeSame(boundaryV1, boundaryV2, boundaryV3, "BOUNDARY_INPUTS_SAME");
        requireEqual(boundaryExpected(), boundaryV1, "BOUNDARY_INPUTS_ABSOLUTE_V1");
        requireEqual(boundaryExpected(), boundaryV2, "BOUNDARY_INPUTS_ABSOLUTE_V2");
        requireEqual(boundaryExpected(), boundaryV3, "BOUNDARY_INPUTS_ABSOLUTE_V3");

        CustomerRentalV1 i1 = new CustomerRentalV1("Cindy");
        i1.addRental(new Rental(new Movie("Broken", REGULAR), 0));

        CustomerRentalV2 i2 = new CustomerRentalV2("Cindy");
        i2.addRental(new Rental(new Movie("Broken", REGULAR), 0));

        CustomerRentalV3 i3 = new CustomerRentalV3("Cindy");
        i3.addRental(new RentalV3(new Movie("Broken", REGULAR), 0));

        String invalidV1 = i1.statement();
        String invalidV2 = i2.statement();
        String invalidV3 = i3.statement();

        printThree("INVALID_DAYS_TEACHING_RULE", invalidV1, invalidV2, invalidV3);
        assertThreeSame(invalidV1, invalidV2, invalidV3, "INVALID_DAYS_SAME");
        requireEqual(invalidExpected(), invalidV1, "INVALID_DAYS_ABSOLUTE_V1");
        requireEqual(invalidExpected(), invalidV2, "INVALID_DAYS_ABSOLUTE_V2");
        requireEqual(invalidExpected(), invalidV3, "INVALID_DAYS_ABSOLUTE_V3");

        assertRow("V1_CHILDREN_4", v1CourseRow("x", "c", CHILDREN, 4), 300, 1);
        assertRow("V2_CHILDREN_4", v2CourseRow("x", "c", CHILDREN, 4), 300, 1);
        assertRow("V3_CHILDREN_4", v3CourseRow("x", "c", CHILDREN, 4), 300, 1);

        assertRow("V1_NEW_2", v1CourseRow("x", "n", NEW_RELEASE, 2), 600, 2);
        assertRow("V2_NEW_2", v2CourseRow("x", "n", NEW_RELEASE, 2), 600, 2);
        assertRow("V3_NEW_2", v3CourseRow("x", "n", NEW_RELEASE, 2), 600, 2);

        System.out.println("ALL_ASSERTIONS_PASSED");
    }
}
