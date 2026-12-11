import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Lab {
    enum Category {
        REGULAR, CHILDRENS, NEW_RELEASE
    }

    static final class Movie {
        private final String title;
        private final Category category;

        Movie(String title, Category category) {
            this.title = title;
            this.category = category;
        }

        String title() {
            return title;
        }

        Category category() {
            return category;
        }
    }

    static void requirePositiveDays(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("days must be positive: " + days);
        }
    }

    static String money(int cents) {
        return String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100);
    }

    static void printStage(String title, String statement) {
        System.out.println(title);
        System.out.println(statement);
    }

    // 阶段一：账单工作集中在 CustomerRental.statement()
    static final class OriginalRental {
        private final Movie movie;
        private final int days;

        OriginalRental(Movie movie, int days) {
            requirePositiveDays(days);
            this.movie = movie;
            this.days = days;
        }

        Movie movie() {
            return movie;
        }

        int days() {
            return days;
        }
    }

    static final class OriginalCustomerRental {
        private final String customerName;
        private final List<OriginalRental> rentals = new ArrayList<>();

        OriginalCustomerRental(String customerName) {
            this.customerName = customerName;
        }

        void addRental(Movie movie, int days) {
            rentals.add(new OriginalRental(movie, days));
        }

        String statement() {
            StringBuilder out = new StringBuilder();
            out.append("租赁账单：").append(customerName).append('\n');

            int total = 0;
            int points = 0;

            for (OriginalRental rental : rentals) {
                Movie movie = rental.movie();
                int days = rental.days();
                Category category = movie.category();
                int price = 0;

                if (category == Category.REGULAR) {
                    price = 200;
                    if (days > 2) {
                        price += (days - 2) * 150;
                    }
                } else if (category == Category.CHILDRENS) {
                    price = 150;
                    if (days > 3) {
                        price += (days - 3) * 150;
                    }
                } else if (category == Category.NEW_RELEASE) {
                    price = days * 300;
                } else {
                    throw new IllegalStateException("unknown category: " + category);
                }

                int onePoints = 1;
                if (category == Category.NEW_RELEASE && days >= 2) {
                    onePoints += 1;
                }

                out.append("  ").append(movie.title())
                        .append(": ").append(money(price)).append('\n');
                total += price;
                points += onePoints;
            }

            out.append("总金额：").append(money(total)).append('\n');
            out.append("总积分：").append(points).append('\n');
            return out.toString();
        }
    }

    // 阶段二：提炼 getPrice()，但方法仍在 CustomerRental
    static final class ExtractedRental {
        private final Movie movie;
        private final int days;

        ExtractedRental(Movie movie, int days) {
            requirePositiveDays(days);
            this.movie = movie;
            this.days = days;
        }

        Movie movie() {
            return movie;
        }

        int days() {
            return days;
        }
    }

    static final class ExtractedCustomerRental {
        private final String customerName;
        private final List<ExtractedRental> rentals = new ArrayList<>();

        ExtractedCustomerRental(String customerName) {
            this.customerName = customerName;
        }

        void addRental(Movie movie, int days) {
            rentals.add(new ExtractedRental(movie, days));
        }

        int getPrice(Movie movie, int days) {
            requirePositiveDays(days);
            Category category = movie.category();

            if (category == Category.REGULAR) {
                int price = 200;
                if (days > 2) {
                    price += (days - 2) * 150;
                }
                return price;
            }
            if (category == Category.CHILDRENS) {
                int price = 150;
                if (days > 3) {
                    price += (days - 3) * 150;
                }
                return price;
            }
            if (category == Category.NEW_RELEASE) {
                return days * 300;
            }
            throw new IllegalStateException("unknown category: " + category);
        }

        int getPoints(Movie movie, int days) {
            requirePositiveDays(days);
            int points = 1;
            if (movie.category() == Category.NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }

        String statement() {
            StringBuilder out = new StringBuilder();
            out.append("租赁账单：").append(customerName).append('\n');

            int total = 0;
            int points = 0;

            for (ExtractedRental rental : rentals) {
                Movie movie = rental.movie();
                int days = rental.days();
                int price = getPrice(movie, days);
                int onePoints = getPoints(movie, days);

                out.append("  ").append(movie.title())
                        .append(": ").append(money(price)).append('\n');
                total += price;
                points += onePoints;
            }

            out.append("总金额：").append(money(total)).append('\n');
            out.append("总积分：").append(points).append('\n');
            return out.toString();
        }
    }

    // 阶段三：getPrice() 移到 Rental；CustomerRental 继续组装账单
    static final class MovedRental {
        private final Movie movie;
        private final int days;

        MovedRental(Movie movie, int days) {
            requirePositiveDays(days);
            this.movie = movie;
            this.days = days;
        }

        int getPrice() {
            Category category = movie.category();

            if (category == Category.REGULAR) {
                int price = 200;
                if (days > 2) {
                    price += (days - 2) * 150;
                }
                return price;
            }
            if (category == Category.CHILDRENS) {
                int price = 150;
                if (days > 3) {
                    price += (days - 3) * 150;
                }
                return price;
            }
            if (category == Category.NEW_RELEASE) {
                return days * 300;
            }
            throw new IllegalStateException("unknown category: " + category);
        }

        int getPoints() {
            int points = 1;
            if (movie.category() == Category.NEW_RELEASE && days >= 2) {
                points += 1;
            }
            return points;
        }
    }

    static final class MovedCustomerRental {
        private final String customerName;
        private final List<MovedRental> rentals = new ArrayList<>();

        MovedCustomerRental(String customerName) {
            this.customerName = customerName;
        }

        void addRental(Movie movie, int days) {
            rentals.add(new MovedRental(movie, days));
        }

        String statement() {
            StringBuilder out = new StringBuilder();
            out.append("租赁账单：").append(customerName).append('\n');

            int total = 0;
            int points = 0;

            for (MovedRental rental : rentals) {
                int price = rental.getPrice();
                int onePoints = rental.getPoints();

                out.append("  ").append(rental.movieTitle())
                        .append(": ").append(money(price)).append('\n');
                total += price;
                points += onePoints;
            }

            out.append("总金额：").append(money(total)).append('\n');
            out.append("总积分：").append(points).append('\n');
            return out.toString();
        }
    }

    public static void main(String[] args) {
        String customer = "林岚";
        Movie regular = new Movie("普通片A", Category.REGULAR);
        Movie children = new Movie("儿童片B", Category.CHILDRENS);
        Movie newRelease = new Movie("新片C", Category.NEW_RELEASE);

        OriginalCustomerRental original = new OriginalCustomerRental(customer);
        original.addRental(regular, 1);
        original.addRental(children, 5);
        original.addRental(newRelease, 3);
        String first = original.statement();
        printStage("阶段一：原账单方法", first);

        ExtractedCustomerRental extracted = new ExtractedCustomerRental(customer);
        extracted.addRental(regular, 1);
        extracted.addRental(children, 5);
        extracted.addRental(newRelease, 3);
        String second = extracted.statement();
        printStage("阶段二：提炼方法但未移动", second);

        MovedCustomerRental moved = new MovedCustomerRental(customer);
        moved.addRental(regular, 1);
        moved.addRental(children, 5);
        moved.addRental(newRelease, 3);
        String third = moved.statement();
        printStage("阶段三：移动计算职责后", third);

        System.out.println("三版逐项与汇总一致：" + (first.equals(second) && second.equals(third)));
    }
}
