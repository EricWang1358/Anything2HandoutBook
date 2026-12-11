import java.util.*;

public class Lab {

    enum Result { OK, REJECTED_NOT_FOUND, REJECTED_NOT_PUBLISHED,
                  REJECTED_NOT_MEMBER, REJECTED_DECLINED }

    record Book(String id, boolean published, int priceCents) {}
    record Member(String name, boolean member) {}
    record Order(String bookId, String payer, String payMode) {}

    interface Gateway { boolean authorize(String bookId, int cents); }

    static class FixedGateway implements Gateway {
        private final boolean accept;
        int calls = 0;
        FixedGateway(boolean accept) { this.accept = accept; }
        public boolean authorize(String bookId, int cents) { calls++; return accept; }
    }

    static Map<String, Book> catalog = new HashMap<>();
    static List<Order> orders = new ArrayList<>();
    static boolean failed = false;

    static void reset() {
        orders.clear(); catalog.clear();
        catalog.put("B1", new Book("B1", true, 3000));
        catalog.put("B2", new Book("B2", false, 2500));
    }

    static Result checkoutCod(String bookId, String payer) {
        Book b = catalog.get(bookId);
        if (b == null) return Result.REJECTED_NOT_FOUND;
        if (!b.published()) return Result.REJECTED_NOT_PUBLISHED;
        orders.add(new Order(bookId, payer, "COD"));
        return Result.OK;
    }

    static Result reserve(Member m, String bookId) {
        Book b = catalog.get(bookId);
        if (b == null) return Result.REJECTED_NOT_FOUND;
        if (!m.member()) return Result.REJECTED_NOT_MEMBER;
        if (b.published()) return Result.REJECTED_NOT_PUBLISHED;
        orders.add(new Order(bookId, m.name(), "RESERVE"));
        return Result.OK;
    }

    static Result writeThenPay(Gateway gw, Member m, String bookId) {
        Book b = catalog.get(bookId);
        if (b == null) return Result.REJECTED_NOT_FOUND;
        if (!m.member()) return Result.REJECTED_NOT_MEMBER;
        if (!b.published()) return Result.REJECTED_NOT_PUBLISHED;
        Order o = new Order(bookId, m.name(), "CARD");
        orders.add(o);
        boolean ok = gw.authorize(bookId, b.priceCents());
        if (!ok) { orders.remove(o); return Result.REJECTED_DECLINED; }
        return Result.OK;
    }

    static Result payThenWrite(Gateway gw, Member m, String bookId) {
        Book b = catalog.get(bookId);
        if (b == null) return Result.REJECTED_NOT_FOUND;
        if (!m.member()) return Result.REJECTED_NOT_MEMBER;
        if (!b.published()) return Result.REJECTED_NOT_PUBLISHED;
        boolean ok = gw.authorize(bookId, b.priceCents());
        if (!ok) return Result.REJECTED_DECLINED;
        orders.add(new Order(bookId, m.name(), "CARD"));
        return Result.OK;
    }

    static void check(String label, Object want, Object got) {
        boolean ok = Objects.equals(want, got);
        System.out.println((ok ? "PASS " : "FAIL ") + label
            + " | want=" + want + " got=" + got);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        Member v1 = new Member("v1", false);
        Member m1 = new Member("m1", true);
        Member m2 = new Member("m2", true);

        // 第一节：COD
        reset();
        check("COD v1 B1 result", Result.OK, checkoutCod("B1", "v1"));
        check("COD v1 B1 orders", 1, orders.size());
        check("COD v1 B2 result", Result.REJECTED_NOT_PUBLISHED, checkoutCod("B2", "v1"));
        check("COD v1 B2 orders", 1, orders.size());
        check("COD missing result", Result.REJECTED_NOT_FOUND, checkoutCod("B9", "v1"));

        // 第二节：会籍与预订
        reset();
        check("reserve v1 B2 result", Result.REJECTED_NOT_MEMBER, reserve(v1, "B2"));
        check("reserve v1 B2 orders", 0, orders.size());
        check("reserve m1 B2 result", Result.OK, reserve(m1, "B2"));
        check("reserve m1 B2 orders", 1, orders.size());
        check("reserve m1 B1 result", Result.REJECTED_NOT_PUBLISHED, reserve(m1, "B1"));

        // 第三节：卡付被拒，两种顺序并列
        reset();
        FixedGateway declineA = new FixedGateway(false);
        check("writeThenPay decline result", Result.REJECTED_DECLINED,
              writeThenPay(declineA, m2, "B1"));
        check("writeThenPay decline orders", 0, orders.size());
        check("writeThenPay decline gateway calls", 1, declineA.calls);

        reset();
        FixedGateway declineB = new FixedGateway(false);
        check("payThenWrite decline result", Result.REJECTED_DECLINED,
              payThenWrite(declineB, m2, "B1"));
        check("payThenWrite decline orders", 0, orders.size());
        check("payThenWrite decline gateway calls", 1, declineB.calls);

        // 第三节：卡付被接受的成功路径
        reset();
        FixedGateway accept = new FixedGateway(true);
        check("writeThenPay accept result", Result.OK, writeThenPay(accept, m2, "B1"));
        check("writeThenPay accept orders", 1, orders.size());
        check("writeThenPay accept gateway calls", 1, accept.calls);

        // 非会员卡付在触达网关前被拒
        reset();
        FixedGateway unused = new FixedGateway(true);
        check("writeThenPay non-member result", Result.REJECTED_NOT_MEMBER,
              writeThenPay(unused, v1, "B1"));
        check("writeThenPay non-member orders", 0, orders.size());
        check("writeThenPay non-member gateway calls", 0, unused.calls);

        System.out.println(failed ? "OVERALL FAIL" : "OVERALL PASS");
        System.exit(failed ? 1 : 0);
    }
}
