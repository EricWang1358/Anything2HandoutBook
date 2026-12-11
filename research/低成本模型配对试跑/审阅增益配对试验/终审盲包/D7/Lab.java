import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Lab {
    enum BookState { PUBLISHED, UNPUBLISHED }

    enum PayMethod {
        CASH_ON_DELIVERY,
        CARD
    }

    enum Result {
        ACCEPTED,
        REJECTED
    }

    static final class Book {
        final String id;
        final BookState state;
        final String title;

        Book(String id, BookState state, String title) {
            this.id = id;
            this.state = state;
            this.title = title;
        }

        @Override
        public String toString() {
            return id + "(" + state + ")";
        }
    }

    static final class Order {
        final String orderId;
        final String bookId;
        final String source;
        final String memberId;
        final PayMethod method;

        Order(String orderId, String bookId, String source,
              String memberId, PayMethod method) {
            this.orderId = orderId;
            this.bookId = bookId;
            this.source = source;
            this.memberId = memberId;
            this.method = method;
        }

        @Override
        public String toString() {
            String who = memberId == null ? "guest" : memberId;
            return orderId + ":" + bookId + ":" + source
                    + ":" + who + ":" + method;
        }
    }

    static final class Catalog {
        private final List<Book> books = new ArrayList<>();

        Catalog() {
            books.add(new Book("B1", BookState.PUBLISHED, "已出版示例书"));
            books.add(new Book("B2", BookState.UNPUBLISHED, "即将出版示例书"));
        }

        Book find(String bookId) {
            for (Book book : books) {
                if (book.id.equals(bookId)) {
                    return book;
                }
            }
            return null;
        }

        List<Book> browse() {
            return Collections.unmodifiableList(books);
        }

        List<Book> browsePublishedOnly() {
            List<Book> out = new ArrayList<>();
            for (Book book : books) {
                if (book.state == BookState.PUBLISHED) {
                    out.add(book);
                }
            }
            return Collections.unmodifiableList(out);
        }
    }

    static final class OrderStore {
        private final List<Order> orders = new ArrayList<>();
        private int next = 1;

        void add(String bookId, String source, String memberId, PayMethod method) {
            String id = "O" + next++;
            orders.add(new Order(id, bookId, source, memberId, method));
        }

        int count() {
            return orders.size();
        }

        List<Order> snapshot() {
            return Collections.unmodifiableList(new ArrayList<>(orders));
        }
    }

    interface Gateway {
        Result request(String memberId, String bookId);
    }

    static final class LocalGateway implements Gateway {
        private final Result fixed;
        private int calls;

        LocalGateway(Result fixed) {
            this.fixed = Objects.requireNonNull(fixed);
        }

        @Override
        public Result request(String memberId, String bookId) {
            calls++;
            return fixed;
        }

        int calls() {
            return calls;
        }
    }

    static final class DecideResult {
        final Result result;
        final String reason;

        DecideResult(Result result, String reason) {
            this.result = result;
            this.reason = reason;
        }

        @Override
        public String toString() {
            return result + "(" + reason + ")";
        }
    }

    static final class OrderService {
        private final Catalog catalog;
        private final OrderStore store;
        private final Gateway gateway;

        OrderService(Catalog catalog, OrderStore store, Gateway gateway) {
            this.catalog = Objects.requireNonNull(catalog);
            this.store = Objects.requireNonNull(store);
            this.gateway = Objects.requireNonNull(gateway);
        }

        DecideResult place(String bookId, String source, String memberId,
                           PayMethod method) {
            Book book = catalog.find(bookId);
            if (book == null) {
                return new DecideResult(Result.REJECTED, "UNKNOWN_BOOK");
            }

            if (method == PayMethod.CASH_ON_DELIVERY) {
                if (book.state != BookState.PUBLISHED) {
                    return new DecideResult(Result.REJECTED, "UNPUBLISHED_CASH_ORDER");
                }
                store.add(bookId, source, memberId, method);
                return new DecideResult(Result.ACCEPTED, "CASH_ORDER_SAVED");
            }

            if (memberId == null || memberId.isEmpty()) {
                return new DecideResult(Result.REJECTED, "CARD_NEEDS_MEMBER");
            }

            if (method == PayMethod.CARD) {
                if (book.state != BookState.PUBLISHED) {
                    return new DecideResult(Result.REJECTED, "CARD_NEEDS_PUBLISHED_BOOK");
                }
                Result paid = gateway.request(memberId, bookId);
                if (paid != Result.ACCEPTED) {
                    return new DecideResult(Result.REJECTED, "GATEWAY_REJECTED");
                }
                store.add(bookId, source, memberId, method);
                return new DecideResult(Result.ACCEPTED, "CARD_ORDER_SAVED");
            }

            return new DecideResult(Result.REJECTED, "UNSUPPORTED_METHOD");
        }

        DecideResult reserve(String bookId, String source, String memberId) {
            Book book = catalog.find(bookId);
            if (book == null) {
                return new DecideResult(Result.REJECTED, "UNKNOWN_BOOK");
            }
            if (book.state != BookState.UNPUBLISHED) {
                return new DecideResult(Result.REJECTED, "NOT_UNPUBLISHED");
            }
            if (memberId == null || memberId.isEmpty()) {
                return new DecideResult(Result.REJECTED, "RESERVE_NEEDS_MEMBER");
            }
            store.add(bookId, source, memberId, PayMethod.CASH_ON_DELIVERY);
            return new DecideResult(Result.ACCEPTED, "RESERVATION_SAVED");
        }
    }

    static void show(String label, Object value) {
        System.out.println(label + " = " + value);
    }

    static void expect(String label, Object actual, Object expected) {
        if (!Objects.equals(actual, expected)) {
            throw new AssertionError(
                    label + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    static void showBeforeAfter(String label, Runnable action,
                                OrderStore store, int before) {
        System.out.println("--- " + label + " ---");
        action.run();
        show("beforeOrders", before);
        show("afterOrders", store.count());
        show("delta", store.count() - before);
        show("orders", store.snapshot());
    }

    public static void main(String[] args) {
        Catalog catalog = new Catalog();

        System.out.println("=== 目录浏览 ===");
        show("all", catalog.browse());
        show("publishedOnly", catalog.browsePublishedOnly());
        show("publishedOnlyCount", catalog.browsePublishedOnly().size());
        expect("browsePublishedOnlyCount",
                catalog.browsePublishedOnly().size(), 1);
        expect("browsePublishedOnlyContainsB1",
                catalog.browsePublishedOnly().get(0).id, "B1");
        expect("browseAllCount", catalog.browse().size(), 2);

        OrderStore s1 = new OrderStore();
        LocalGateway acceptGateway = new LocalGateway(Result.ACCEPTED);
        OrderService accepting = new OrderService(catalog, s1, acceptGateway);

        int before = s1.count();
        showBeforeAfter("访客货到付款购买 B1",
                () -> show("result", accepting.place(
                        "B1", "bookstore-web", null,
                        PayMethod.CASH_ON_DELIVERY)),
                s1, before);
        expect("guestCashB1Delta", s1.count() - before, 1);

        before = s1.count();
        int nonMemberReserveCalls = acceptGateway.calls();
        showBeforeAfter("非会员预订 B2",
                () -> show("result", accepting.reserve(
                        "B2", "bookstore-web", null)),
                s1, before);
        expect("guestReserveB2Reason",
                accepting.reserve("B2", "bookstore-web", null).reason,
                "RESERVE_NEEDS_MEMBER");
        expect("guestReserveB2Delta", s1.count() - before, 0);
        expect("guestReserveB2NoGatewayCall",
                acceptGateway.calls() - nonMemberReserveCalls, 0);

        before = s1.count();
        showBeforeAfter("会员预订 B2",
                () -> show("result", accepting.reserve(
                        "B2", "bookstore-web", "M001")),
                s1, before);
        expect("memberReserveB2Delta", s1.count() - before, 1);

        before = s1.count();
        showBeforeAfter("自家应用入口：会员货到付款购买 B1",
                () -> show("result", accepting.place(
                        "B1", "own-app", "M001",
                        PayMethod.CASH_ON_DELIVERY)),
                s1, before);
        expect("ownAppCashB1Delta", s1.count() - before, 1);
        expect("ownAppSourceKept",
                s1.snapshot().get(s1.count() - 1).source, "own-app");
        expect("ownAppBookKept",
                s1.snapshot().get(s1.count() - 1).bookId, "B1");

        before = s1.count();
        showBeforeAfter("非会员卡付 B1",
                () -> show("result", accepting.place(
                        "B1", "bookstore-web", null, PayMethod.CARD)),
                s1, before);
        expect("guestCardB1Delta", s1.count() - before, 0);
        expect("guestCardB1NoGatewayCall", acceptGateway.calls(), 0);

        before = s1.count();
        int callsBeforeMemberCardB1 = acceptGateway.calls();
        showBeforeAfter("会员卡付 B1，网关接受",
                () -> show("result", accepting.place(
                        "B1", "bookstore-web", "M001", PayMethod.CARD)),
                s1, before);
        expect("memberCardB1AcceptedDelta", s1.count() - before, 1);
        expect("memberCardB1GatewayCallIncrement",
                acceptGateway.calls() - callsBeforeMemberCardB1, 1);

        OrderStore s2 = new OrderStore();
        LocalGateway declineGateway = new LocalGateway(Result.REJECTED);
        OrderService declining = new OrderService(catalog, s2, declineGateway);
        before = s2.count();
        showBeforeAfter("会员卡付 B1，网关拒绝",
                () -> show("result", declining.place(
                        "B1", "bookstore-web", "M001", PayMethod.CARD)),
                s2, before);
        expect("gatewayRejectedDelta", s2.count() - before, 0);
        expect("gatewayRejectedCalls", declineGateway.calls(), 1);

        OrderStore s3 = new OrderStore();
        LocalGateway acceptedButBadBookGateway = new LocalGateway(Result.ACCEPTED);
        OrderService accepting2 = new OrderService(
                catalog, s3, acceptedButBadBookGateway);
        before = s3.count();
        int callsBeforeCardB2 = acceptedButBadBookGateway.calls();
        showBeforeAfter("会员卡付 B2，网关接受",
                () -> show("result", accepting2.place(
                        "B2", "partner-like-entry", "M001", PayMethod.CARD)),
                s3, before);
        expect("memberCardB2Reason",
                accepting2.place("B2", "partner-like-entry", "M001",
                        PayMethod.CARD).reason,
                "CARD_NEEDS_PUBLISHED_BOOK");
        expect("memberCardB2Delta", s3.count() - before, 0);
        expect("memberCardB2NoGatewayCall",
                acceptedButBadBookGateway.calls() - callsBeforeCardB2, 0);

        System.out.println("ALL_ASSERTIONS_PASSED");
    }
}
