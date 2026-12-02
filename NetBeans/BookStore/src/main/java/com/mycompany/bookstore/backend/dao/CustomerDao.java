package com.mycompany.bookstore.backend.dao;

import com.mycompany.bookstore.backend.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQL for the Customers table. */
public class CustomerDao {

    private static final String COLUMNS = "CustomerID, Name, Email, ShippingAddress, Role";

    public Optional<Customer> findById(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT " + COLUMNS + " FROM Customers WHERE CustomerID = ?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Customer> findByEmail(Connection conn, String email) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT " + COLUMNS + " FROM Customers WHERE Email = ? COLLATE NOCASE")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Only used to check a password at login. */
    public Optional<String> findPasswordHash(Connection conn, String email) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT PasswordHash FROM Customers WHERE Email = ? COLLATE NOCASE")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }

    public List<Customer> findAll(Connection conn) throws SQLException {
        List<Customer> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT " + COLUMNS + " FROM Customers ORDER BY Name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public int insert(Connection conn, String name, String email, String passwordHash,
                      String shippingAddress, String role) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO Customers (Name, Email, PasswordHash, ShippingAddress, Role) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, shippingAddress);
            ps.setString(5, role);
            ps.executeUpdate();
            return BookDao.generatedId(ps);
        }
    }

    public void updateProfile(Connection conn, int customerId, String name, String shippingAddress)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Customers SET Name = ?, ShippingAddress = ? WHERE CustomerID = ?")) {
            ps.setString(1, name);
            ps.setString(2, shippingAddress);
            ps.setInt(3, customerId);
            ps.executeUpdate();
        }
    }

    public void updatePasswordHash(Connection conn, int customerId, String passwordHash) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Customers SET PasswordHash = ? WHERE CustomerID = ?")) {
            ps.setString(1, passwordHash);
            ps.setInt(2, customerId);
            ps.executeUpdate();
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt("CustomerID"), rs.getString("Name"), rs.getString("Email"),
                rs.getString("ShippingAddress"), rs.getString("Role"));
    }
}
