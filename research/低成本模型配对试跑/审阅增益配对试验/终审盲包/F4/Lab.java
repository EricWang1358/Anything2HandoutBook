import java.util.ArrayList;
import java.util.List;

public class Lab {

    // ---------- 领域对象 ----------
    static final class Book {
        final String id;
        final boolean published;
        Book(String id, boolean published) { this.id = id; this.published = published; }
    }

    static final class Catalog {
        final Book b1 = new Book("B1", true);
        final Book b2 = new Book("B2", false);
        Book byId(String id) {
            if ("B1".equals(id)) return b1;
            if ("B2".equals(id)) return b2;
            throw new IllegalArgumentException("unknown book: " + id);
        }
    }

    static final class OrderStore {
        private final List<String> orders = new ArrayList<>();
        void add(String note) { orders.add(note); }
        int size() { return orders.size(); }
    }

    enum PayMethod { COD, CARD }
    enum Decision { ACCEPT, REJECT }

    static final class Result {
        final Decision decision;
        final int orders;
        final int gatewayCalls;
        Result(Decision decision, int orders, int gatewayCalls) {
            this.decision = decision;
            this.orders = orders;
            this.gatewayCalls = gatewayCalls;
        }
        public String toString() {
            return decision + ", orders=" + orders + ", gatewayCalls=" + gatewayCalls;
        }
    }

    // ---------- 支付网关（本地桩，记录调用次数） ----------
    interface PaymentGateway {
        boolean charge(String bookId);
        int callCount();
    }

    static final class StubGateway implements PaymentGateway {
        private final boolean accept;
        private int calls = 0;
        StubGateway(boolean accept) { this.accept = accept; }
        public boolean charge(String bookId) { calls++; return accept; }
        public int callCount() { return calls; }
    }

    // ---------- 下单服务 ----------
    static final class ShopService {
        private final Catalog catalog;
        private final OrderStore store;

        ShopService(Catalog catalog, OrderStore store) {
            this.catalog = catalog;
            this.store = store;
        }

        // 业务准入：未出版仅会员；卡付仅会员；卡付不用于预订（未出版）。
        // 三种失败都在触达网关之前返回 false。
        private boolean admit(Book book, boolean member, PayMethod pay) {
            if (!book.published && !member) return false;
            if (pay == PayMethod.CARD && !member) return false;
            if (pay == PayMethod.CARD && !book.published) return false;
            return true;
        }

        // 货到付款 / 会员预订：无外部网关
        Result placeCod(String bookId, boolean member) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.COD)) {
                return new Result(Decision.REJECT, store.size(), 0);
            }
            store.add("COD " + bookId + " member=" + member);
            return new Result(Decision.ACCEPT, store.size(), 0);
        }

        // 卡付，先写后问
        Result placeCardWriteFirst(String bookId, boolean member, PaymentGateway gateway) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.CARD)) {
                return new Result(Decision.REJECT, store.size(), gateway.callCount());
            }
            store.add("CARD-WF " + bookId);
            boolean ok = gateway.charge(bookId);
            return new Result(ok ? Decision.ACCEPT : Decision.REJECT,
                             store.size(), gateway.callCount());
        }

        // 卡付，先问后写
        Result placeCardCheckFirst(String bookId, boolean member, PaymentGateway gateway) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.CARD)) {
                return new Result(Decision.REJECT, store.size(), gateway.callCount());
            }
            boolean ok = gateway.charge(bookId);
            if (!ok) {
                return new Result(Decision.REJECT, store.size(), gateway.callCount());
            }
            store.add("CARD-CF " + bookId);
            return new Result(Decision.ACCEPT, store.size(), gateway.callCount());
        }
    }

    // ---------- 场景 ----------
    public static void main(String[] args) {
        Catalog catalog = new Catalog();
        List<String> failures = new ArrayList<>();

        // s1 访客 B1 货到付款
        {
            OrderStore store = new OrderStore();
            Result r = new ShopService(catalog, store).placeCod("B1", false);
            System.out.println("s1 visitor B1 COD: " + r);
            expect(failures, "s1", r.decision == Decision.ACCEPT && r.orders == 1 && r.gatewayCalls == 0);
        }
        // s2 访客 B2 货到付款
        {
            OrderStore store = new OrderStore();
            Result r = new ShopService(catalog, store).placeCod("B2", false);
            System.out.println("s2 visitor B2 COD: " + r);
            expect(failures, "s2", r.decision == Decision.REJECT && r.orders == 0 && r.gatewayCalls == 0);
        }
        // s3 会员 B2 货到付款（预订）
        {
            OrderStore store = new OrderStore();
            Result r = new ShopService(catalog, store).placeCod("B2", true);
            System.out.println("s3 member B2 COD: " + r);
            expect(failures, "s3", r.decision == Decision.ACCEPT && r.orders == 1 && r.gatewayCalls == 0);
        }
        // s4 访客 B1 卡付：准入即拒，网关零调用
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(true);
            Result r = new ShopService(catalog, store).placeCardWriteFirst("B1", false, gw);
            System.out.println("s4 visitor B1 CARD: " + r);
            expect(failures, "s4", r.decision == Decision.REJECT && r.orders == 0
                                   && r.gatewayCalls == 0 && gw.callCount() == 0);
        }
        // s5 会员 B1 卡付，网关拒，先写后问
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(false);
            Result r = new ShopService(catalog, store).placeCardWriteFirst("B1", true, gw);
            System.out.println("s5 member B1 CARD reject write-first: " + r);
            expect(failures, "s5", r.decision == Decision.REJECT && r.orders == 1
                                   && r.gatewayCalls == 1 && gw.callCount() == 1);
        }
        // s6 会员 B1 卡付，网关拒，先问后写
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(false);
            Result r = new ShopService(catalog, store).placeCardCheckFirst("B1", true, gw);
            System.out.println("s6 member B1 CARD reject check-first: " + r);
            expect(failures, "s6", r.decision == Decision.REJECT && r.orders == 0
                                   && r.gatewayCalls == 1 && gw.callCount() == 1);
        }
        // s7 会员 B1 卡付，网关接受，先写后问
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(true);
            Result r = new ShopService(catalog, store).placeCardWriteFirst("B1", true, gw);
            System.out.println("s7 member B1 CARD accept write-first: " + r);
            expect(failures, "s7", r.decision == Decision.ACCEPT && r.orders == 1
                                   && r.gatewayCalls == 1 && gw.callCount() == 1);
        }
        // s8 会员 B1 卡付，网关接受，先问后写
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(true);
            Result r = new ShopService(catalog, store).placeCardCheckFirst("B1", true, gw);
            System.out.println("s8 member B1 CARD accept check-first: " + r);
            expect(failures, "s8", r.decision == Decision.ACCEPT && r.orders == 1
                                   && r.gatewayCalls == 1 && gw.callCount() == 1);
        }
        // s9 会员 B2 卡付：预订只走 COD，准入即拒，网关零调用
        {
            OrderStore store = new OrderStore();
            StubGateway gw = new StubGateway(true);
            Result r = new ShopService(catalog, store).placeCardCheckFirst("B2", true, gw);
            System.out.println("s9 member B2 CARD (preorder is COD-only): " + r);
            expect(failures, "s9", r.decision == Decision.REJECT && r.orders == 0
                                   && r.gatewayCalls == 0 && gw.callCount() == 0);
        }

        if (!failures.isEmpty()) {
            System.err.println("VIOLATIONS: " + failures);
            System.exit(1);
        }
    }

    // 关键承诺逐个核对；任一不满足则计入失败，主程序最终以非零码退出
    static void expect(List<String> failures, String tag, boolean ok) {
        if (!ok) failures.add(tag);
    }
}
