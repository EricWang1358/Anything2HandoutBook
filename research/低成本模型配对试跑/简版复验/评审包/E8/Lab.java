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

    static int regularPriceCentsByRule(int days) {
        int result = 200;
        if (days > 2) {
            result += (days - 2) * 150;
        }
        return result;
    }

    static int childrenPriceCentsByRule(int days) {
        int result = 150;
        if (days > 3) {
            result += (days - 3) * 150;
        }
        return result;
    }

    static int newReleasePriceCentsByRule(int days) {
        return days * 300;
    }

    static int pointsByRule(int priceCode, int days) {
        int points = 1;
        if (priceCode == NEW_RELEASE && days >= 2) {
            points += 1;
        }
        return points;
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

        int priceCents(int priceCode, int days) {
            if (priceCode == REGULAR) {
                return regularPriceCentsByRule(days);
            }
            if (priceCode == CHILDREN) {
                return childrenPriceCentsByRule(days);
            }
            if (priceCode == NEW_RELEASE) {
                return newReleasePriceCentsByRule(days);
            }
            return 0;
        }

        int points(int priceCode, int days) {
            return pointsByRule(priceCode, days);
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
                    price = priceCents(rental.movie.priceCode, rental.days);
                    rentalPoints = points(rental.movie.priceCode, rental.days);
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

        // 版本 B：提炼方法，但 getPriceCents 仍在 CustomerRental 中。
        int getPriceCents(int priceCode, int days) {
            if (priceCode == REGULAR) {
                return regularPriceCentsByRule(days);
            }
            if (priceCode == CHILDREN) {
                return childrenPriceCentsByRule(days);
            }
            if (priceCode == NEW_RELEASE) {
                return newReleasePriceCentsByRule(days);
            }
            return 0;
        }

        int getPoints(int priceCode, int days) {
            return pointsByRule(priceCode, days);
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

        // 版本 C：移动方法后，getPriceCents 出现在 Rental 中。
        int getPriceCents() {
            if (movie.priceCode == REGULAR) {
                return regularPriceCentsByRule(days);
            }
            if (movie.priceCode == CHILDREN) {
                return childrenPriceCentsByRule(days);
            }
            if (movie.priceCode == NEW_RELEASE) {
                return newReleasePriceCentsByRule(days);
            }
            return 0;
        }

        int getPoints() {
            return pointsByRule(movie.priceCode, days);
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

        printThree("COURSE_PACKAGE", v1.statement(), v2.statement(), v3.statement());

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

        printThree("BOUNDARY_INPUTS", b1.statement(), b2.statement(), b3.statement());

        CustomerRentalV1 i1 = new CustomerRentalV1("Cindy");
        i1.addRental(new Rental(new Movie("Broken", REGULAR), 0));

        CustomerRentalV2 i2 = new CustomerRentalV2("Cindy");
        i2.addRental(new Rental(new Movie("Broken", REGULAR), 0));

        CustomerRentalV3 i3 = new CustomerRentalV3("Cindy");
        i3.addRental(new RentalV3(new Movie("Broken", REGULAR), 0));

        printThree("INVALID_DAYS_TEACHING_RULE", i1.statement(), i2.statement(), i3.statement());
    }
}
