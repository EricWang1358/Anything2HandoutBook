import java.util.ArrayList;
import java.util.List;

public class Lab {

    // ===== 1. 内存目录 =====
    static class Book {
        final String id;
        final boolean published;
        Book(String id, boolean published) {
            this.id = id;
            this.published = published;
        }
        public String toString() {
            return id + (published ? "(已出版)" : "(未出版)");
        }
    }

    // ===== 2. 订单 =====
    static class Order {
        final String bookId;
        final String payment;
        final boolean member;
        Order(String bookId, String payment, boolean member) {
            this.bookId = bookId;
            this.payment = payment;
            this.member = member;
        }
        public String toString() {
            return "Order{" + bookId + ", " + payment + ", 会员=" + member + "}";
        }
    }

    // ===== 3. 固定网关：accept 为 true 则接受，否则拒绝 =====
    static class Gateway {
        final boolean accept;
        Gateway(boolean accept) { this.accept = accept; }
        boolean charge() { return accept; }
    }

    // ===== 4. 书店状态 =====
    static final List<Book> catalog = new ArrayList<>();
    static final List<Order> orders = new ArrayList<>();

    static {
        catalog.add(new Book("B1", true));
        catalog.add(new Book("B2", false));
    }

    // ===== 5. 下单：返回 "接受" 或 "拒绝" =====
    static String placeOrder(String bookId, boolean member, String payment, Gateway gateway) {
        Book book = find(bookId);

        // 书不存在
        if (book == null) {
            return "拒绝:无此书";
        }
        // 未出版书：仅会员可预订
        if (!book.published && !member) {
            return "拒绝:未出版仅限会员预订";
        }
        // 卡付：仅会员
        if ("card".equals(payment) && !member) {
            return "拒绝:卡付仅限会员";
        }
        // 卡付：先请求网关，接受才写单
        if ("card".equals(payment)) {
            if (!gateway.charge()) {
                return "拒绝:网关拒付";
            }
        }
        // 写单
        orders.add(new Order(bookId, payment, member));
        return "接受";
    }

    static Book find(String id) {
        for (Book b : catalog) {
            if (b.id.equals(id)) return b;
        }
        return null;
    }

    // ===== 6. 一组可复现的输入 =====
    static void run(String label, String bookId, boolean member, String payment, boolean gatewayAccept) {
        int before = orders.size();
        String result = placeOrder(bookId, member, payment, new Gateway(gatewayAccept));
        int after = orders.size();
        System.out.println(label + " -> " + result
                + " | 订单数 " + before + "->" + after
                + " | 当前订单: " + orders);
    }

    public static void main(String[] args) {
        System.out.println("目录: " + catalog);

        run("访客买B1货到付款", "B1", false, "cod",  true);
        run("访客买B2",       "B2", false, "cod",  true);
        run("会员预订B2",     "B2", true,  "cod",  true);
        run("访客卡付B1",     "B1", false, "card", true);
        run("会员卡付B1(网关拒付)", "B1", true, "card", false);
        run("会员卡付B1(网关接受)", "B1", true, "card", true);
        run("买不存在的B9",   "B9", true,  "cod",  true);
    }
}
