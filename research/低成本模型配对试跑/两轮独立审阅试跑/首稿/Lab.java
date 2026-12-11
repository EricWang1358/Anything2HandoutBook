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

        // 移动职责后的计算：Rental 知道天数，并能取得 Movie 分类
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

        String statementOld() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                int price = priceInCustomer(rental.getMovie(), rental.getDays());
                totalCents += price;
                totalPoints += pointsInCustomer(rental.getMovie(), rental.getDays());
                out.append(rental.getMovie().getName())
                   .append(' ')
                   .append(rental.getDays())
                   .append(" days: ")
                   .append(money(price))
                   .append('\n');
            }
            out.append("Total: ").append(money(totalCents)).append('\n');
            out.append("Points: ").append(totalPoints).append('\n');
            return out.toString();
        }

        // 旧形态：价格和积分规则留在 CustomerRental
        private int priceInCustomer(Movie movie, int days) {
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

        private int pointsInCustomer(Movie movie, int days) {
            int points = 1;
            if (movie.getPriceCode() == NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }

        // 提炼后：方法名出现，但方法仍在 CustomerRental
        String statementExtracted() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                int price = getPrice(rental.getMovie(), rental.getDays());
                totalCents += price;
                totalPoints += pointsInCustomer(rental.getMovie(), rental.getDays());
                out.append(rental.getMovie().getName())
                   .append(' ')
                   .append(rental.getDays())
                   .append(" days: ")
                   .append(money(price))
                   .append('\n');
            }
            out.append("Total: ").append(money(totalCents)).append('\n');
            out.append("Points: ").append(totalPoints).append('\n');
            return out.toString();
        }

        private int getPrice(Movie movie, int days) {
            return priceInCustomer(movie, days);
        }

        // 移动后：CustomerRental 只请求结果并组装账单
        String statementMoved() {
            StringBuilder out = new StringBuilder();
            out.append("Customer: ").append(name).append('\n');
            int totalCents = 0;
            int totalPoints = 0;

            for (Rental rental : rentals) {
                int price = rental.getPriceCents();
                totalCents += price;
                totalPoints += rental.getPoints();
                out.append(rental.getMovie().getName())
                   .append(' ')
                   .append(rental.getDays())
                   .append(" days: ")
                   .append(money(price))
                   .append('\n');
            }
            out.append("Total: ").append(money(totalCents)).append('\n');
            out.append("Points: ").append(totalPoints).append('\n');
            return out.toString();
        }
    }

    private static String money(int cents) {
        return String.format(Locale.ROOT, "%.2f", cents / 100.0);
    }

    private static void printBlock(String title, String text) {
        System.out.println("== " + title + " ==");
        System.out.print(text);
    }

    private static void checkSame(String a, String b, String label) {
        if (!a.equals(b)) {
            throw new AssertionError("Different statements: " + label);
        }
    }

    public static void main(String[] args) {
        Rental[] packageRentals = {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie("Alice", CHILDREN), 5),
            new Rental(new Movie("Nova", NEW_RELEASE), 3)
        };

        CustomerRental customer = new CustomerRental("Lin", packageRentals);
        String oldStatement = customer.statementOld();
        String extractedStatement = customer.statementExtracted();
        String movedStatement = customer.statementMoved();

        checkSame(oldStatement, extractedStatement, "old vs extracted");
        checkSame(oldStatement, movedStatement, "old vs moved");

        printBlock("OLD", oldStatement);
        printBlock("EXTRACTED", extractedStatement);
        printBlock("MOVED", movedStatement);

        Rental[] boundaryRentals = {
            new Rental(new Movie("Casablanca", REGULAR), 1),
            new Rental(new Movie("Alice", CHILDREN), 3),
            new Rental(new Movie("Nova", NEW_RELEASE), 3)
        };
        CustomerRental boundary = new CustomerRental("Lin", boundaryRentals);
        printBlock("CHILDREN-3 BOUNDARY", boundary.statementMoved());

        try {
            new Rental(new Movie("Nova", NEW_RELEASE), 0);
            System.out.println("Invalid-days check: NO EXCEPTION");
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid-days check: " + ex.getMessage());
        }
    }
}
