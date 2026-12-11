import java.util.*;

public class BookstoreDemo {
    record Book(String id, String title, int price, boolean published) {}
    record Order(String bookId, String status, int cents) {}
    interface PaymentGateway { boolean charge(int cents); }
    static class FakeGateway implements PaymentGateway {
        final boolean approve;
        int calls;
        FakeGateway(boolean approve) { this.approve = approve; }
        public boolean charge(int cents) { calls++; return approve; }
    }
    static class Store {
        final List<Book> books = List.of(
            new Book("B1", "Architecture", 2500, true),
            new Book("B2", "Agile Design", 3000, false));
        final Set<String> members = new HashSet<>();
        final List<Order> orders = new ArrayList<>();
        final PaymentGateway gateway;
        Store(PaymentGateway gateway) { this.gateway = gateway; }
        void register(String user) { members.add(user); }
        List<Book> search(String word) {
            return books.stream().filter(b -> b.published()
                && b.title().toLowerCase(Locale.ROOT)
                    .contains(word.toLowerCase(Locale.ROOT))).toList();
        }
        Book book(String id) {
            return books.stream().filter(b -> b.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown book"));
        }
        String cash(String id) {
            Book b = book(id);
            if (!b.published()) return "NOT_PUBLISHED";
            orders.add(new Order(id, "CASH_ON_DELIVERY", b.price()));
            return "CASH_ON_DELIVERY";
        }
        String advance(String user, String id) {
            if (!members.contains(user)) return "MEMBER_REQUIRED";
            Book b = book(id);
            if (b.published()) return "ALREADY_PUBLISHED";
            orders.add(new Order(id, "ADVANCE", b.price()));
            return "ADVANCE";
        }
        String card(String user, String id) {
            if (!members.contains(user)) return "MEMBER_REQUIRED";
            Book b = book(id);
            if (!b.published()) return "NOT_PUBLISHED";
            if (!gateway.charge(b.price())) return "DECLINED";
            orders.add(new Order(id, "PAID", b.price()));
            return "PAID";
        }
    }
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }
    public static void main(String[] args) {
        FakeGateway gateway = new FakeGateway(true);
        Store s = new Store(gateway);
        check(s.search("architecture").size() == 1, "browse published");
        check(s.search("agile").isEmpty(), "hide unpublished");
        check(s.cash("B1").equals("CASH_ON_DELIVERY"), "cash order");
        check(s.cash("B2").equals("NOT_PUBLISHED"), "cash rejects future book");
        check(s.advance("lin", "B2").equals("MEMBER_REQUIRED"), "advance needs member");
        s.register("lin");
        check(s.advance("lin", "B2").equals("ADVANCE"), "member advance");
        check(s.advance("lin", "B1").equals("ALREADY_PUBLISHED"), "advance rejects published");
        check(s.card("guest", "B1").equals("MEMBER_REQUIRED") && gateway.calls == 0,
              "guest card never calls gateway");
        check(s.card("lin", "B1").equals("PAID") && gateway.calls == 1,
              "member card approved");
        FakeGateway decline = new FakeGateway(false);
        Store s2 = new Store(decline); s2.register("lin");
        check(s2.card("lin", "B1").equals("DECLINED") && s2.orders.isEmpty(),
              "decline creates no order");
        check(s.orders.size() == 3, "three successful orders");
        System.out.println("ALL CHECKS PASSED");
    }
}
