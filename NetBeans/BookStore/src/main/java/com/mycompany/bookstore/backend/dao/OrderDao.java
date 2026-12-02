package com.mycompany.bookstore.backend.dao;

import com.mycompany.bookstore.backend.model.Order;
import com.mycompany.bookstore.backend.model.OrderItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQL for Orders and OrderItems. */
public class OrderDao {

    private static final String SELECT_ORDERS = """
            SELECT o.OrderID, o.CustomerID, c.Name AS CustomerName, o.OrderDate, o.Status, o.ShippingAddress
            FROM Orders o
            JOIN Customers c ON c.CustomerID = o.CustomerID
            """;

    public int insertOrder(Connection conn, int customerId, String orderDate, String status,
                           String shippingAddress) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO Orders (CustomerID, OrderDate, Status, ShippingAddress) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, orderDate);
            ps.setString(3, status);
            ps.setString(4, shippingAddress);
            ps.executeUpdate();
            return BookDao.generatedId(ps);
        }
    }

    public void insertItem(Connection conn, int orderId, int bookId, int quantity, int unitPriceCents)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO OrderItems (OrderID, BookID, Quantity, UnitPriceCents) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, orderId);
            ps.setInt(2, bookId);
            ps.setInt(3, quantity);
            ps.setInt(4, unitPriceCents);
            ps.executeUpdate();
        }
    }

    public Optional<Order> findById(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ORDERS + " WHERE o.OrderID = ?")) {
            ps.setInt(1, orderId);
            List<Order> orders = withItems(conn, ps);
            return orders.stream().findFirst();
        }
    }

    public List<Order> findByCustomer(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_ORDERS + " WHERE o.CustomerID = ? ORDER BY o.OrderDate DESC, o.OrderID DESC")) {
            ps.setInt(1, customerId);
            return withItems(conn, ps);
        }
    }

    public List<Order> findAll(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_ORDERS + " ORDER BY o.OrderDate DESC, o.OrderID DESC")) {
            return withItems(conn, ps);
        }
    }

    public boolean updateStatus(Connection conn, int orderId, String status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE Orders SET Status = ? WHERE OrderID = ?")) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            return ps.executeUpdate() == 1;
        }
    }

    public List<OrderItem> findItems(Connection conn, int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT oi.BookID, b.Title, oi.Quantity, oi.UnitPriceCents
                FROM OrderItems oi
                JOIN Books b ON b.BookID = oi.BookID
                WHERE oi.OrderID = ?
                ORDER BY b.Title
                """)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new OrderItem(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                }
            }
        }
        return items;
    }

    private List<Order> withItems(Connection conn, PreparedStatement ps) throws SQLException {
        List<Order> headers = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                headers.add(new Order(rs.getInt("OrderID"), rs.getInt("CustomerID"), rs.getString("CustomerName"),
                        rs.getString("OrderDate"), rs.getString("Status"), rs.getString("ShippingAddress"),
                        List.of()));
            }
        }
        List<Order> orders = new ArrayList<>();
        for (Order o : headers) {
            orders.add(new Order(o.orderId(), o.customerId(), o.customerName(), o.orderDate(), o.status(),
                    o.shippingAddress(), findItems(conn, o.orderId())));
        }
        return orders;
    }
}
