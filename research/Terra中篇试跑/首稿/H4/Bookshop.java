import java.util.*;

public class Bookshop {
    record Book(String id, String title, boolean published) {}
    record Result(String status, String detail) {}
    interface Gateway { boolean charge(int cents); }
    static class Store {
        final List<Book> books = List.of(
            new Book("B1", "Architecture", true),
            new Book("B2", "Future Design", false));
        final List<String> orders = new ArrayList<>();
        List<Book> search(String word) {
            return books.stream().filter(b -> b.title().contains(word)).toList();
        }
        Result order(String id, boolean member, String payment, Gateway gateway) {
            Book b = books.stream().filter(x -> x.id().equals(id))
                .findFirst().orElse(null);
            if (b == null) return new Result("REJECTED", "unknown book");
            if (!b.published() && !member)
                return new Result("REJECTED", "members only");
            if (!payment.equals("CASH") && !payment.equals("CARD"))
                return new Result("REJECTED", "unknown payment");
            if (payment.equals("CARD") && !member)
                return new Result("REJECTED", "members only");
            if (payment.equals("CARD") && !gateway.charge(2500))
                return new Result("REJECTED", "payment declined");
            orders.add(id);
            return new Result("ACCEPTED", payment);
        }
    }
    // Old implementation: it records an order before knowing payment result.
    static Result oldCard(Store store, Gateway gateway) {
        store.orders.add("B1");
        if (!gateway.charge(2500)) return new Result("REJECTED", "payment declined");
        return new Result("ACCEPTED", "CARD");
    }
    static void show(String label, Result result, Store s) {
        System.out.println(label + " " + result.status() + " "
            + result.detail() + " orders=" + s.orders.size());
    }
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("old")) {
            Store s = new Store();
            show("old-decline", oldCard(s, cents -> false), s);
            if (!s.orders.isEmpty()) {
                System.out.println("FAIL: declined payment left an order");
                System.exit(1);
            }
            return;
        }
        Store s = new Store();
        System.out.println("search=" + s.search("Architecture").get(0).id());
        show("cash", s.order("B1", false, "CASH", cents -> false), s);
        show("advance-guest", s.order("B2", false, "CASH", cents -> true), s);
        show("advance-member", s.order("B2", true, "CASH", cents -> true), s);
        show("card-decline", s.order("B1", true, "CARD", cents -> false), s);
        show("card-accept", s.order("B1", true, "CARD", cents -> true), s);
        if (s.orders.size() != 3) throw new AssertionError("order count");
    }
}
