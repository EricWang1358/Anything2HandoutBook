import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Lab {
    enum BookState { PUBLISHED, UNPUBLISHED }
    enum UserType { GUEST, MEMBER }
    enum PayType { COD, CARD }
    enum GatewayResult { ACCEPT, DECLINE }
    enum Outcome { ACCEPTED, REJECTED }

    static class Catalog {
        private final Map<String, BookState> books = new LinkedHashMap<>();

        Catalog() {
            books.put("B1", BookState.PUBLISHED);
            books.put("B2", BookState.UNPUBLISHED);
        }

        BookState stateOf(String bookId) {
            return books.get(bookId);
        }
    }

    static class OrderStore {
        private final List<String> orders = new ArrayList<>();

        void add(String order) {
            orders.add(order);
        }

        int count() {
            return orders.size();
        }

        List<String> snapshot() {
            return Collections.unmodifiableList(new ArrayList<>(orders));
        }
    }

    static class PaymentGateway {
        private final GatewayResult fixed;
        private int calls;

        PaymentGateway(GatewayResult fixed) {
            this.fixed = fixed;
        }

        GatewayResult request(String order) {
            calls++;
            return fixed;
        }

        int calls() {
            return calls;
        }
    }

    static class Decision {
        final boolean allowed;
        final String reason;

        Decision(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason;
        }
    }

    static class Bookstore {
        final Catalog catalog = new Catalog();
        final OrderStore orders = new OrderStore();

        Decision admission(String bookId, UserType user, PayType pay) {
            BookState state = catalog.stateOf(bookId);
            if (state == null) {
                return new Decision(false, "UNKNOWN_BOOK");
            }
            if (state == BookState.PUBLISHED && pay == PayType.COD) {
                return new Decision(true, "PUBLISHED_COD");
            }
            if (state == BookState.UNPUBLISHED
                    && user == UserType.MEMBER
                    && pay == PayType.COD) {
                return new Decision(true, "MEMBER_RESERVE");
            }
            return new Decision(false, "ADMISSION_DENIED");
        }

        Outcome publicBuy(String bookId, UserType user, PayType pay) {
            Decision d = admission(bookId, user, pay);
            if (!d.allowed) {
                return Outcome.REJECTED;
            }
            orders.add(bookId + "|" + user + "|" + pay + "|" + d.reason);
            return Outcome.ACCEPTED;
        }

        Outcome ownAppBuy(String bookId, UserType user, PayType pay) {
            return publicBuy(bookId, user, pay);
        }

        List<String> partnerBrowse(String keyword) {
            List<String> result = new ArrayList<>();
            for (String id : catalog.books.keySet()) {
                if (id.startsWith(keyword)) {
                    result.add(id + ":" + catalog.stateOf(id));
                }
            }
            return result;
        }

        Outcome cardWriteFirst(String bookId, UserType user, PaymentGateway gateway) {
            boolean memberRule = user == UserType.MEMBER
                    && catalog.stateOf(bookId) == BookState.PUBLISHED;
            if (!memberRule) {
                return Outcome.REJECTED;
            }
            orders.add(bookId + "|" + user + "|CARD|WRITE_FIRST");
            GatewayResult gatewayResult = gateway.request(bookId);
            return gatewayResult == GatewayResult.ACCEPT
                    ? Outcome.ACCEPTED : Outcome.REJECTED;
        }

        Outcome cardAcceptFirst(String bookId, UserType user, PaymentGateway gateway) {
            boolean memberRule = user == UserType.MEMBER
                    && catalog.stateOf(bookId) == BookState.PUBLISHED;
            if (!memberRule) {
                return Outcome.REJECTED;
            }
            GatewayResult gatewayResult = gateway.request(bookId);
            if (gatewayResult != GatewayResult.ACCEPT) {
                return Outcome.REJECTED;
            }
            orders.add(bookId + "|" + user + "|CARD|ACCEPT_FIRST");
            return Outcome.ACCEPTED;
        }
    }

    static class CheckFailed extends RuntimeException {
        CheckFailed(String message) {
            super(message);
        }
    }

    static void check(boolean condition, String label) {
        if (!condition) {
            throw new CheckFailed("FAIL: " + label);
        }
        System.out.println("PASS: " + label);
    }

    static void runCorrectPath() {
        Bookstore first = new Bookstore();
        Outcome b1Public = first.publicBuy("B1", UserType.GUEST, PayType.COD);
        System.out.println("b1Public=" + b1Public + " orders=" + first.orders.count());
        check(b1Public == Outcome.ACCEPTED, "B1 guest COD accepted");
        check(first.orders.count() == 1, "B1 guest COD wrote exactly one order");

        Bookstore second = new Bookstore();
        Outcome b2Guest = second.publicBuy("B2", UserType.GUEST, PayType.COD);
        System.out.println("b2Guest=" + b2Guest + " orders=" + second.orders.count());
        check(b2Guest == Outcome.REJECTED, "B2 guest reservation rejected");
        check(second.orders.count() == 0, "B2 guest wrote no order");

        Bookstore reserve = new Bookstore();
        Outcome b2Member = reserve.ownAppBuy("B2", UserType.MEMBER, PayType.COD);
        System.out.println("b2Member=" + b2Member + " orders=" + reserve.orders.count());
        check(b2Member == Outcome.ACCEPTED, "B2 member reservation accepted");
        check(reserve.orders.count() == 1, "B2 member wrote exactly one order");

        Bookstore browse = new Bookstore();
        List<String> list = browse.partnerBrowse("B");
        System.out.println("browse=" + list + " orders=" + browse.orders.count());
        check(list.size() == 2, "partner browse sees B1 and B2");
        check(browse.orders.count() == 0, "partner browse writes no order");

        Bookstore guestDecline = new Bookstore();
        PaymentGateway guestGateway = new PaymentGateway(GatewayResult.ACCEPT);
        Outcome guestB1Card = guestDecline.cardAcceptFirst(
                "B1", UserType.GUEST, guestGateway);
        System.out.println("guestB1Card=" + guestB1Card
                + " orders=" + guestDecline.orders.count()
                + " calls=" + guestGateway.calls());
        check(guestB1Card == Outcome.REJECTED, "B1 guest card rejected");
        check(guestDecline.orders.count() == 0, "B1 guest card wrote no order");
        check(guestGateway.calls() == 0, "B1 guest card did not call gateway");

        Bookstore right = new Bookstore();
        PaymentGateway declineTwo = new PaymentGateway(GatewayResult.DECLINE);
        Outcome rightResult = right.cardAcceptFirst(
                "B1", UserType.MEMBER, declineTwo);
        System.out.println("acceptFirst=" + rightResult
                + " orders=" + right.orders.count()
                + " calls=" + declineTwo.calls());
        check(rightResult == Outcome.REJECTED, "accept-first returns declined");
        check(right.orders.count() == 0, "accept-first writes no order on decline");
        check(declineTwo.calls() == 1, "accept-first called gateway once");

        Bookstore predict = new Bookstore();
        PaymentGateway acceptOnce = new PaymentGateway(GatewayResult.ACCEPT);
        Outcome b2Card = predict.cardAcceptFirst(
                "B2", UserType.MEMBER, acceptOnce);
        System.out.println("b2Card=" + b2Card
                + " orders=" + predict.orders.count()
                + " calls=" + acceptOnce.calls());
        check(b2Card == Outcome.REJECTED, "B2 card rejected by local admission rule");
        check(predict.orders.count() == 0, "B2 card wrote no order");
        check(acceptOnce.calls() == 0, "B2 card did not call gateway");

        System.out.println("ALL CORRECT-PATH CHECKS PASSED");
    }

    static void runBrokenPath() {
        Bookstore wrong = new Bookstore();
        PaymentGateway declineOne = new PaymentGateway(GatewayResult.DECLINE);
        Outcome wrongResult = wrong.cardWriteFirst(
                "B1", UserType.MEMBER, declineOne);
        System.out.println("writeFirst=" + wrongResult
                + " orders=" + wrong.orders.count()
                + " calls=" + declineOne.calls());
        check(wrongResult == Outcome.REJECTED, "write-first returns declined");
        check(declineOne.calls() == 1, "write-first called gateway once");
        check(wrong.orders.count() == 0, "write-first leaves no order on decline");
    }

    public static void main(String[] args) {
        boolean broken = args.length == 1 && "--broken".equals(args[0]);
        if (args.length > 1 || (args.length == 1 && !broken)) {
            throw new CheckFailed("FAIL: usage: java Lab [--broken]");
        }
        if (broken) {
            runBrokenPath();
        } else {
            runCorrectPath();
        }
    }
}
