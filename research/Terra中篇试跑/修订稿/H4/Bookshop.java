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
    static Result oldCard(Store store, Gateway gateway) {
        store.orders.add("B1");
        if (!gateway.charge(2500)) return new Result("REJECTED", "payment declined");
        return new Result("ACCEPTED", "CARD");
    }
    static void check(String label, Store s, int before, Result r,
                      String status, String detail, int added) {
        int delta = s.orders.size() - before;
        if (!r.status().equals(status) || !r.detail().equals(detail) || delta != added)
            throw new AssertionError(label + ": got " + r.status() + " "
                + r.detail() + " added=" + delta);
        System.out.println("PASS " + label + " " + status + " "
            + detail + " added=" + delta);
    }
    static void decline(boolean old) {
        Store s = new Store();
        Gateway reject = cents -> false;
        int before = s.orders.size();
        Result r = old ? oldCard(s, reject) : s.order("B1", true, "CARD", reject);
        check("decline", s, before, r, "REJECTED", "payment declined", 0);
    }
    static void suite() {
        Store s = new Store();
        if (!s.search("Architecture").get(0).id().equals("B1"))
            throw new AssertionError("search");
        System.out.println("PASS search B1");
        int n = s.orders.size();
        check("cash", s, n, s.order("B1", false, "CASH", c -> false),
            "ACCEPTED", "CASH", 1);
        n = s.orders.size();
        check("advance-guest", s, n, s.order("B2", false, "CASH", c -> true),
            "REJECTED", "members only", 0);
        n = s.orders.size();
        check("advance-member", s, n, s.order("B2", true, "CASH", c -> true),
            "ACCEPTED", "CASH", 1);
        n = s.orders.size();
        check("card-decline", s, n, s.order("B1", true, "CARD", c -> false),
            "REJECTED", "payment declined", 0);
        n = s.orders.size();
        check("card-accept", s, n, s.order("B1", true, "CARD", c -> true),
            "ACCEPTED", "CARD", 1);
    }
    public static void main(String[] args) {
        if (args.length == 0) suite();
        else if (args[0].equals("old")) decline(true);
        else if (args[0].equals("new")) decline(false);
        else throw new IllegalArgumentException("use old or new");
    }
}
