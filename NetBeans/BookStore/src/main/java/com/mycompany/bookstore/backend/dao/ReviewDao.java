package com.mycompany.bookstore.backend.dao;

import com.mycompany.bookstore.backend.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQL for the Reviews table. */
public class ReviewDao {

    private static final String SELECT_REVIEWS = """
            SELECT r.ReviewID, r.CustomerID, c.Name AS CustomerName, r.BookID, b.Title AS BookTitle,
                   r.Rating, r.Comment, r.ReviewDate
            FROM Reviews r
            JOIN Customers c ON c.CustomerID = r.CustomerID
            JOIN Books b     ON b.BookID = r.BookID
            """;

    public int insert(Connection conn, int customerId, int bookId, int rating, String comment, String date)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO Reviews (CustomerID, BookID, Rating, Comment, ReviewDate) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setInt(2, bookId);
            ps.setInt(3, rating);
            ps.setString(4, comment);
            ps.setString(5, date);
            ps.executeUpdate();
            return BookDao.generatedId(ps);
        }
    }

    public boolean update(Connection conn, int reviewId, int rating, String comment, String date)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Reviews SET Rating = ?, Comment = ?, ReviewDate = ? WHERE ReviewID = ?")) {
            ps.setInt(1, rating);
            ps.setString(2, comment);
            ps.setString(3, date);
            ps.setInt(4, reviewId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection conn, int reviewId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Reviews WHERE ReviewID = ?")) {
            ps.setInt(1, reviewId);
            return ps.executeUpdate() == 1;
        }
    }

    public Optional<Review> findById(Connection conn, int reviewId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_REVIEWS + " WHERE r.ReviewID = ?")) {
            ps.setInt(1, reviewId);
            List<Review> list = rows(ps);
            return list.stream().findFirst();
        }
    }

    public boolean exists(Connection conn, int customerId, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM Reviews WHERE CustomerID = ? AND BookID = ?")) {
            ps.setInt(1, customerId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Review> findByBook(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_REVIEWS + " WHERE r.BookID = ? ORDER BY r.ReviewDate DESC, r.ReviewID DESC")) {
            ps.setInt(1, bookId);
            return rows(ps);
        }
    }

    public List<Review> findByCustomer(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_REVIEWS + " WHERE r.CustomerID = ? ORDER BY r.ReviewDate DESC, r.ReviewID DESC")) {
            ps.setInt(1, customerId);
            return rows(ps);
        }
    }

    /** Average rating for a book, or 0 if it has no reviews. */
    public double averageRating(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COALESCE(AVG(Rating), 0) FROM Reviews WHERE BookID = ?")) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        }
    }

    private List<Review> rows(PreparedStatement ps) throws SQLException {
        List<Review> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Review(rs.getInt("ReviewID"), rs.getInt("CustomerID"), rs.getString("CustomerName"),
                        rs.getInt("BookID"), rs.getString("BookTitle"), rs.getInt("Rating"),
                        rs.getString("Comment"), rs.getString("ReviewDate")));
            }
        }
        return list;
    }
}
