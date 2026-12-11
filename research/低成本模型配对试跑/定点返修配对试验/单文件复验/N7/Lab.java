import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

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
            books.add(new Book("B1", BookState.PUBLISHED, "published sample"));
            books.add(new Book("B2", BookState.UNPUBLISHED, "coming sample"));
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
        Result request(String memberId, String bookId,
                       int orderCountAtRequestEntry);
        int calls();
        boolean lastOrderPresentAtRequest();
    }

    static final class LocalGateway implements Gateway {
        private final Result fixed;
        private final OrderStore store;
        private int calls;
        private boolean lastOrderPresentAtRequest;

        LocalGateway(Result fixed, OrderStore store) {
            this.fixed = Objects.requireNonNull(fixed);
            this.store = Objects.requireNonNull(store);
        }

        @Override
        public Result request(String memberId, String bookId,
                              int orderCountAtRequestEntry) {
            calls++;
            int orderCountAtRequest = store.count();
            lastOrderPresentAtRequest =
                    orderCountAtRequest != orderCountAtRequestEntry;
            return fixed;
        }

        @Override
        public int calls() {
            return calls;
        }

        @Override
        public boolean lastOrderPresentAtRequest() {
            return lastOrderPresentAtRequest;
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
            int orderCountAtRequestEntry = store.count();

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
                Result paid = gateway.request(
                        memberId, bookId, orderCountAtRequestEntry);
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

    static void runCase(String label, Supplier<DecideResult> action,
                        OrderStore store, Gateway gateway,
                        Result expectedResult, String expectedReason,
                        int expectedDelta, int expectedGatewayCallDelta,
                        boolean expectedOrderPresentAtRequest) {
        System.out.println("--- " + label + " ---");

        int beforeOrders = store.count();
        int gatewayCallsBefore = gateway.calls();

        DecideResult decision = action.get();

        int afterOrders = store.count();
        int delta = afterOrders - beforeOrders;
        int gatewayCallsAfter = gateway.calls();
        int gatewayCallDelta = gatewayCallsAfter - gatewayCallsBefore;
        boolean orderPresentAtRequest =
                gateway.lastOrderPresentAtRequest();

        show("result", decision);
        show("beforeOrders", beforeOrders);
        show("afterOrders", afterOrders);
        show("delta", delta);
        show("gatewayCallsBefore", gatewayCallsBefore);
        show("gatewayCallsAfter", gatewayCallsAfter);
        show("gatewayCallDelta", gatewayCallDelta);
        show("orderPresentAtRequest", orderPresentAtRequest);
        show("orders", store.snapshot());

        expect(label + "Result", decision.result, expectedResult);
        expect(label + "Reason", decision.reason, expectedReason);
        expect(label + "Delta", delta, expectedDelta);
        expect(label + "GatewayCallDelta",
                gatewayCallDelta, expectedGatewayCallDelta);
        if (expectedGatewayCallDelta > 0) {
            expect(label + "OrderPresentAtRequest",
                    orderPresentAtRequest, expectedOrderPresentAtRequest);
        }
    }

    static void runCase(String label, Supplier<DecideResult> action,
                        OrderStore store, Gateway gateway,
                        Result expectedResult, String expectedReason,
                        int expectedDelta, int expectedGatewayCallDelta) {
        runCase(label, action, store, gateway, expectedResult, expectedReason,
                expectedDelta, expectedGatewayCallDelta, false);
    }

    public static void main(String[] args) {
        Catalog catalog = new Catalog();

        System.out.println("=== Catalog browse ===");
        show("all", catalog.browse());
        show("publishedOnly", catalog.browsePublishedOnly());
        show("publishedOnlyCount", catalog.browsePublishedOnly().size());
        expect("browseAll", catalog.browse().toString(),
                "[B1(PUBLISHED), B2(UNPUBLISHED)]");
        expect("browsePublishedOnly", catalog.browsePublishedOnly().toString(),
                "[B1(PUBLISHED)]");
        expect("browsePublishedOnlyCount",
                catalog.browsePublishedOnly().size(), 1);

        OrderStore s1 = new OrderStore();
        LocalGateway acceptGateway = new LocalGateway(Result.ACCEPTED, s1);
        OrderService accepting = new OrderService(catalog, s1, acceptGateway);

        runCase("guest cash B1",
                () -> accepting.place(
                        "B1", "bookstore-web", null, PayMethod.CASH_ON_DELIVERY),
                s1, acceptGateway,
                Result.ACCEPTED, "CASH_ORDER_SAVED", 1, 0);
        expect("guestCashB1Book", s1.snapshot().get(0).bookId, "B1");
        expect("guestCashB1Source", s1.snapshot().get(0).source, "bookstore-web");

        runCase("guest cash B2",
                () -> accepting.place(
                        "B2", "bookstore-web", null, PayMethod.CASH_ON_DELIVERY),
                s1, acceptGateway,
                Result.REJECTED, "UNPUBLISHED_CASH_ORDER", 0, 0);

        runCase("guest reserve B2",
                () -> accepting.reserve("B2", "bookstore-web", null),
                s1, acceptGateway,
                Result.REJECTED, "RESERVE_NEEDS_MEMBER", 0, 0);

        runCase("member reserve B2",
                () -> accepting.reserve("B2", "bookstore-web", "M001"),
                s1, acceptGateway,
                Result.ACCEPTED, "RESERVATION_SAVED", 1, 0);
        expect("memberReserveB2Book", s1.snapshot().get(1).bookId, "B2");
        expect("memberReserveB2Source", s1.snapshot().get(1).source, "bookstore-web");
        expect("memberReserveB2Method",
                s1.snapshot().get(1).method, PayMethod.CASH_ON_DELIVERY);

        runCase("own app cash B1",
                () -> accepting.place(
                        "B1", "own-app", "M001", PayMethod.CASH_ON_DELIVERY),
                s1, acceptGateway,
                Result.ACCEPTED, "CASH_ORDER_SAVED", 1, 0);
        expect("ownAppCashB1Source", s1.snapshot().get(2).source, "own-app");

        runCase("guest card B1",
                () -> accepting.place(
                        "B1", "bookstore-web", null, PayMethod.CARD),
                s1, acceptGateway,
                Result.REJECTED, "CARD_NEEDS_MEMBER", 0, 0);

        runCase("member card B1 accepted",
                () -> accepting.place(
                        "B1", "bookstore-web", "M001", PayMethod.CARD),
                s1, acceptGateway,
                Result.ACCEPTED, "CARD_ORDER_SAVED", 1, 1);
        expect("memberCardB1Source", s1.snapshot().get(3).source, "bookstore-web");

        runCase("member card B1 accepted again",
                () -> accepting.place(
                        "B1", "bookstore-web", "M001", PayMethod.CARD),
                s1, acceptGateway,
                Result.ACCEPTED, "CARD_ORDER_SAVED", 1, 1);
        expect("memberCardB1SecondBook", s1.snapshot().get(4).bookId, "B1");
        expect("memberCardB1SecondSource", s1.snapshot().get(4).source, "bookstore-web");
        expect("memberCardB1SecondMember", s1.snapshot().get(4).memberId, "M001");
        expect("memberCardB1SecondMethod",
                s1.snapshot().get(4).method, PayMethod.CARD);
        expect("acceptGatewayTotalCallsAfterRepeat", acceptGateway.calls(), 2);

        runCase("member cash unknown B9",
                () -> accepting.place(
                        "B9", "bookstore-web", "M001", PayMethod.CASH_ON_DELIVERY),
                s1, acceptGateway,
                Result.REJECTED, "UNKNOWN_BOOK", 0, 0);
        expect("s1FinalCount", s1.count(), 5);

        OrderStore s2 = new OrderStore();
        LocalGateway declineGateway = new LocalGateway(Result.REJECTED, s2);
        OrderService declining = new OrderService(catalog, s2, declineGateway);

        runCase("member card B1 gateway rejected",
                () -> declining.place(
                        "B1", "bookstore-web", "M001", PayMethod.CARD),
                s2, declineGateway,
                Result.REJECTED, "GATEWAY_REJECTED", 0, 1, false);
        expect("s2FinalCount", s2.count(), 0);
        expect("declineGatewayTotalCalls", declineGateway.calls(), 1);
        expect("declineOrderPresentAtRequest",
                declineGateway.lastOrderPresentAtRequest(), false);

        OrderStore s3 = new OrderStore();
        LocalGateway acceptedButBadBookGateway =
                new LocalGateway(Result.ACCEPTED, s3);
        OrderService accepting2 = new OrderService(
                catalog, s3, acceptedButBadBookGateway);

        runCase("member card B2 gateway accepted",
                () -> accepting2.place(
                        "B2", "partner-like-entry", "M001", PayMethod.CARD),
                s3, acceptedButBadBookGateway,
                Result.REJECTED, "CARD_NEEDS_PUBLISHED_BOOK", 0, 0);
        expect("s3FinalCount", s3.count(), 0);
        expect("acceptedButBadBookGatewayTotalCalls",
                acceptedButBadBookGateway.calls(), 0);

        System.out.println("ALL_ASSERTIONS_PASSED");
    }
}
