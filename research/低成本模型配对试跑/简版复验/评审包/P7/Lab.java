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
        Result(Decision decision, int orders) { this.decision = decision; this.orders = orders; }
        public String toString() { return decision + ", orders=" + orders; }
    }

    // ---------- 支付网关（本地桩） ----------
    interface PaymentGateway {
        boolean charge(String bookId);
    }

    static final class StubGateway implements PaymentGateway {
        private final boolean accept;
        StubGateway(boolean accept) { this.accept = accept; }
        public boolean charge(String bookId) { return accept; }
    }

    // ---------- 下单服务 ----------
    static final class ShopService {
        private final Catalog catalog;
        private final OrderStore store;

        ShopService(Catalog catalog, OrderStore store) {
            this.catalog = catalog;
            this.store = store;
        }

        // 业务准入：未出版仅会员；卡付仅会员。通过返回 true。
        private boolean admit(Book book, boolean member, PayMethod pay) {
            if (!book.published && !member) return false;
            if (pay == PayMethod.CARD && !member) return false;
            return true;
        }

        // 货到付款 / 会员预订：无外部网关
        Result placeCod(String bookId, boolean member) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.COD)) {
                return new Result(Decision.REJECT, store.size());
            }
            store.add("COD " + bookId + " member=" + member);
            return new Result(Decision.ACCEPT, store.size());
        }

        // 卡付，先写后问
        Result placeCardWriteFirst(String bookId, boolean member, PaymentGateway gateway) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.CARD)) {
                return new Result(Decision.REJECT, store.size());
            }
            store.add("CARD-WF " + bookId);
            boolean ok = gateway.charge(bookId);
            return new Result(ok ? Decision.ACCEPT : Decision.REJECT, store.size());
        }

        // 卡付，先问后写
        Result placeCardCheckFirst(String bookId, boolean member, PaymentGateway gateway) {
            Book book = catalog.byId(bookId);
            if (!admit(book, member, PayMethod.CARD)) {
                return new Result(Decision.REJECT, store.size());
            }
            boolean ok = gateway.charge(bookId);
            if (!ok) {
                return new Result(Decision.REJECT, store.size());
            }
            store.add("CARD-CF " + bookId);
            return new Result(Decision.ACCEPT, store.size());
        }
    }

    // ---------- 场景 ----------
    public static void main(String[] args) {
        Catalog catalog = new Catalog();

        // 每条场景用新的订单存储，避免互相污染
        System.out.println("s1 visitor B1 COD: "
                + new ShopService(catalog, new OrderStore()).placeCod("B1", false));
        System.out.println("s2 visitor B2 COD: "
                + new ShopService(catalog, new OrderStore()).placeCod("B2", false));
        System.out.println("s3 member B2 COD: "
                + new ShopService(catalog, new OrderStore()).placeCod("B2", true));
        System.out.println("s4 visitor B1 CARD (no gateway call): "
                + new ShopService(catalog, new OrderStore())
                    .placeCardWriteFirst("B1", false, new StubGateway(true)));

        System.out.println("s5 member B1 CARD reject write-first: "
                + new ShopService(catalog, new OrderStore())
                    .placeCardWriteFirst("B1", true, new StubGateway(false)));
        System.out.println("s6 member B1 CARD reject check-first: "
                + new ShopService(catalog, new OrderStore())
                    .placeCardCheckFirst("B1", true, new StubGateway(false)));
        System.out.println("s7 member B1 CARD accept write-first: "
                + new ShopService(catalog, new OrderStore())
                    .placeCardWriteFirst("B1", true, new StubGateway(true)));
        System.out.println("s8 member B1 CARD accept check-first: "
                + new ShopService(catalog, new OrderStore())
                    .placeCardCheckFirst("B1", true, new StubGateway(true)));
    }
}
