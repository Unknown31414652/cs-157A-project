package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.BookDao;
import com.mycompany.bookstore.backend.dao.OrderDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Book;
import com.mycompany.bookstore.backend.model.Cart;
import com.mycompany.bookstore.backend.model.Customer;
import com.mycompany.bookstore.backend.model.Order;
import com.mycompany.bookstore.backend.model.OrderItem;

import java.util.List;
import java.util.Map;

/** Checkout, order history and order status. */
public class OrderService extends BaseService {

    private final BookDao books = new BookDao();
    private final OrderDao orders = new OrderDao();

    public OrderService(Database db) {
        super(db);
    }

    /** Current total of the cart using today's prices (for showing on the cart screen). */
    public long cartTotalCents(Cart cart) {
        return read(conn -> {
            long total = 0;
            for (Map.Entry<Integer, Integer> e : cart.items().entrySet()) {
                Book b = books.findById(conn, e.getKey())
                        .orElseThrow(() -> new BookstoreException("A book in your cart no longer exists."));
                total += (long) b.priceCents() * e.getValue();
            }
            return total;
        });
    }

    /**
     * Places an order for everything in the cart, as ONE transaction:
     *   1. insert the Orders row
     *   2. for each book: take it out of stock (only if enough), insert the OrderItems row
     *      with the current price
     * If any book doesn't have enough stock, everything is rolled back: no order,
     * no items, and no stock changes. On success the cart is emptied.
     */
    public Order placeOrder(Customer user, Cart cart, String shippingAddress) {
        requireLoggedIn(user);
        if (cart == null || cart.isEmpty()) {
            throw new BookstoreException("Your cart is empty.");
        }
        String address = (shippingAddress == null || shippingAddress.isBlank())
                ? user.shippingAddress() : shippingAddress.trim();

        Order order = inTransaction(conn -> {
            int orderId = orders.insertOrder(conn, user.customerId(), now(), Order.PLACED, address);
            for (Map.Entry<Integer, Integer> e : cart.items().entrySet()) {
                int bookId = e.getKey();
                int quantity = e.getValue();
                Book book = books.findById(conn, bookId)
                        .orElseThrow(() -> new BookstoreException("A book in your cart no longer exists."));
                if (!books.decreaseStock(conn, bookId, quantity)) {
                    throw new BookstoreException("Not enough stock for \"" + book.title() + "\": only "
                            + book.stockQuantity() + " left, you asked for " + quantity + ".");
                }
                // Save the price now, so later price changes don't change old orders.
                orders.insertItem(conn, orderId, bookId, quantity, book.priceCents());
            }
            return orders.findById(conn, orderId).orElseThrow();
        });
        cart.clear();
        return order;
    }

    /** The logged-in customer's own orders, newest first. */
    public List<Order> myOrders(Customer user) {
        requireLoggedIn(user);
        return read(conn -> orders.findByCustomer(conn, user.customerId()));
    }

    /** One order. Customers can only see their own; admins can see any. */
    public Order getOrder(Customer user, int orderId) {
        requireLoggedIn(user);
        Order order = read(conn -> orders.findById(conn, orderId))
                .orElseThrow(() -> new BookstoreException("Order not found."));
        if (!user.isAdmin() && order.customerId() != user.customerId()) {
            throw new BookstoreException("Order not found.");
        }
        return order;
    }

    /** Admin: every order in the store. */
    public List<Order> allOrders(Customer admin) {
        requireAdmin(admin);
        return read(orders::findAll);
    }

    /**
     * Admin: change an order's status.
     * Allowed: PLACED -> SHIPPED or CANCELLED, SHIPPED -> DELIVERED.
     * Cancelling puts the books back in stock.
     */
    public Order updateStatus(Customer admin, int orderId, String newStatus) {
        requireAdmin(admin);
        String status = required(newStatus, "Status").toUpperCase();
        if (!Order.STATUSES.contains(status)) {
            throw new BookstoreException("Unknown status: " + newStatus);
        }
        return inTransaction(conn -> {
            Order order = orders.findById(conn, orderId)
                    .orElseThrow(() -> new BookstoreException("Order not found."));
            checkTransition(order.status(), status);
            if (status.equals(Order.CANCELLED)) {
                restock(conn, order);
            }
            orders.updateStatus(conn, orderId, status);
            return orders.findById(conn, orderId).orElseThrow();
        });
    }

    /** Customer cancels their own order. Only possible before it ships. */
    public Order cancelOrder(Customer user, int orderId) {
        requireLoggedIn(user);
        return inTransaction(conn -> {
            Order order = orders.findById(conn, orderId)
                    .orElseThrow(() -> new BookstoreException("Order not found."));
            if (!user.isAdmin() && order.customerId() != user.customerId()) {
                throw new BookstoreException("Order not found.");
            }
            checkTransition(order.status(), Order.CANCELLED);
            restock(conn, order);
            orders.updateStatus(conn, orderId, Order.CANCELLED);
            return orders.findById(conn, orderId).orElseThrow();
        });
    }

    private void restock(java.sql.Connection conn, Order order) throws java.sql.SQLException {
        for (OrderItem item : order.items()) {
            books.increaseStock(conn, item.bookId(), item.quantity());
        }
    }

    private static void checkTransition(String from, String to) {
        boolean ok = switch (from) {
            case Order.PLACED -> to.equals(Order.SHIPPED) || to.equals(Order.CANCELLED);
            case Order.SHIPPED -> to.equals(Order.DELIVERED);
            default -> false;
        };
        if (!ok) {
            throw new BookstoreException("Can't change an order from " + from + " to " + to + ".");
        }
    }
}
