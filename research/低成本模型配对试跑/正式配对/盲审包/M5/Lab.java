import java.util.HashMap;
import java.util.Map;

public class Lab {
    enum BookState { PUBLISHED, UNPUBLISHED }
    enum Decision { ACCEPT, REJECT }
    enum GatewayResult { APPROVE, REJECT }
    enum OrderMode { WRITE_BEFORE_GATEWAY, GATEWAY_BEFORE_WRITE }

    static class Book {
        final String id;
        final BookState state;

        Book(String id, BookState state) {
            this.id = id;
            this.state = state;
        }
    }

    static class Request {
        final String bookId;
        final boolean isMember;
        final boolean cardPayment;

        Request(String bookId, boolean isMember, boolean cardPayment) {
            this.bookId = bookId;
            this.isMember = isMember;
            this.cardPayment = cardPayment;
        }
    }

    static class GatewayReply {
        final GatewayResult result;

        GatewayReply(GatewayResult result) {
            this.result = result;
        }
    }

    // 固定网关：只返回测试指定的结果，不访问网络。
    static class FixedGateway {
        final GatewayResult fixedResult;

        FixedGateway(GatewayResult fixedResult) {
            this.fixedResult = fixedResult;
        }

        GatewayReply charge(Request request) {
            return new GatewayReply(fixedResult);
        }
    }

    static class OrderBook {
        int count;

        void addOne(String reason) {
            count++;
            System.out.println("  [账本] 新增订单：1；原因=" + reason);
        }
    }

    static class BookstoreRules {
        final Map<String, Book> catalog = new HashMap<>();

        BookstoreRules() {
            catalog.put("B1", new Book("B1", BookState.PUBLISHED));
            catalog.put("B2", new Book("B2", BookState.UNPUBLISHED));
        }

        boolean basicEligible(Request request) {
            Book book = catalog.get(request.bookId);
            if (book == null) {
                return false;
            }
            if (book.state == BookState.PUBLISHED) {
                return true;
            }
            return request.isMember;
        }

        Decision place(Request request, FixedGateway gateway,
                       OrderBook orders, OrderMode mode) {
            if (!basicEligible(request)) {
                System.out.println("  [规则] 基本条件不满足，未进入支付");
                return Decision.REJECT;
            }

            if (!request.cardPayment) {
                orders.addOne("货到付款或预订基本条件通过");
                return Decision.ACCEPT;
            }

            if (mode == OrderMode.WRITE_BEFORE_GATEWAY) {
                orders.addOne("先写单，后请求网关");
                GatewayReply reply = gateway.charge(request);
                if (reply.result == GatewayResult.APPROVE) {
                    return Decision.ACCEPT;
                }
                return Decision.REJECT;
            }

            GatewayReply reply = gateway.charge(request);
            if (reply.result == GatewayResult.REJECT) {
                return Decision.REJECT;
            }
            orders.addOne("网关接受后才写单");
            return Decision.ACCEPT;
        }
    }

    static void run(String title, Request request, GatewayResult gatewayResult,
                    OrderMode mode) {
        BookstoreRules rules = new BookstoreRules();
        OrderBook orders = new OrderBook();
        FixedGateway gateway = new FixedGateway(gatewayResult);

        System.out.println();
        System.out.println(title);
        Decision decision = rules.place(request, gateway, orders, mode);
        System.out.println("  [结果] " + decision + "；订单增量=" + orders.count);
    }

    public static void main(String[] args) {
        run("A：访客货到付款买 B1",
            new Request("B1", false, false),
            GatewayResult.APPROVE,
            OrderMode.GATEWAY_BEFORE_WRITE);

        run("B：会员预订 B2",
            new Request("B2", true, false),
            GatewayResult.APPROVE,
            OrderMode.GATEWAY_BEFORE_WRITE);

        run("C：访客预订 B2",
            new Request("B2", false, false),
            GatewayResult.APPROVE,
            OrderMode.GATEWAY_BEFORE_WRITE);

        run("D：会员卡付 B1，先写单，网关接受",
            new Request("B1", true, true),
            GatewayResult.APPROVE,
            OrderMode.WRITE_BEFORE_GATEWAY);

        run("E：会员卡付 B1，先写单，网关拒绝",
            new Request("B1", true, true),
            GatewayResult.REJECT,
            OrderMode.WRITE_BEFORE_GATEWAY);

        run("F：会员卡付 B1，先请求网关，网关接受后写单，网关接受",
            new Request("B1", true, true),
            GatewayResult.APPROVE,
            OrderMode.GATEWAY_BEFORE_WRITE);

        run("G：会员卡付 B1，先请求网关，网关接受后写单，网关拒绝",
            new Request("B1", true, true),
            GatewayResult.REJECT,
            OrderMode.GATEWAY_BEFORE_WRITE);
    }
}
