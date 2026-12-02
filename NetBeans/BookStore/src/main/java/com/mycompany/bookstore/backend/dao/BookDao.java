package com.mycompany.bookstore.backend.dao;

import com.mycompany.bookstore.backend.model.Author;
import com.mycompany.bookstore.backend.model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * SQL for Books, Authors and BookAuthors.
 * Every method takes the Connection, so a service can run several calls in one transaction.
 * All user input goes through PreparedStatement parameters (no SQL injection).
 */
public class BookDao {

    // Books joined to their authors. One row per (book, author) pair; rows() merges them.
    private static final String SELECT_BOOKS = """
            SELECT b.BookID, b.ISBN, b.Title, b.Genre, b.PriceCents, b.StockQuantity, a.AuthorName
            FROM Books b
            LEFT JOIN BookAuthors ba ON ba.BookID = b.BookID
            LEFT JOIN Authors a      ON a.AuthorID = ba.AuthorID
            """;

    public List<Book> findAll(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BOOKS + " ORDER BY b.Title, a.AuthorName")) {
            return rows(ps);
        }
    }

    public Optional<Book> findById(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BOOKS + " WHERE b.BookID = ? ORDER BY a.AuthorName")) {
            ps.setInt(1, bookId);
            return rows(ps).stream().findFirst();
        }
    }

    /**
     * Search by keyword (title, author, ISBN or genre) and/or an exact genre.
     * Either argument can be blank to mean "any".
     */
    public List<Book> search(Connection conn, String keyword, String genre) throws SQLException {
        String sql = SELECT_BOOKS + """
                WHERE b.BookID IN (
                    SELECT b2.BookID
                    FROM Books b2
                    LEFT JOIN BookAuthors ba2 ON ba2.BookID = b2.BookID
                    LEFT JOIN Authors a2      ON a2.AuthorID = ba2.AuthorID
                    WHERE (? = '' OR b2.Title LIKE ? OR a2.AuthorName LIKE ? OR b2.ISBN LIKE ? OR b2.Genre LIKE ?)
                      AND (? = '' OR b2.Genre = ?)
                )
                ORDER BY b.Title, a.AuthorName
                """;
        String k = keyword == null ? "" : keyword.trim();
        String g = genre == null ? "" : genre.trim();
        String like = "%" + k + "%";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, k);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setString(5, like);
            ps.setString(6, g);
            ps.setString(7, g);
            return rows(ps);
        }
    }

    public List<String> findGenres(Connection conn) throws SQLException {
        List<String> genres = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT DISTINCT Genre FROM Books ORDER BY Genre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                genres.add(rs.getString(1));
            }
        }
        return genres;
    }

    public boolean isbnExists(Connection conn, String isbn, int exceptBookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM Books WHERE ISBN = ? AND BookID <> ?")) {
            ps.setString(1, isbn);
            ps.setInt(2, exceptBookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Connection conn, String isbn, String title, String genre,
                      int priceCents, int stock) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO Books (ISBN, Title, Genre, PriceCents, StockQuantity) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, isbn);
            ps.setString(2, title);
            ps.setString(3, genre);
            ps.setInt(4, priceCents);
            ps.setInt(5, stock);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    public boolean update(Connection conn, int bookId, String isbn, String title, String genre,
                          int priceCents, int stock) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Books SET ISBN = ?, Title = ?, Genre = ?, PriceCents = ?, StockQuantity = ? WHERE BookID = ?")) {
            ps.setString(1, isbn);
            ps.setString(2, title);
            ps.setString(3, genre);
            ps.setInt(4, priceCents);
            ps.setInt(5, stock);
            ps.setInt(6, bookId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Books WHERE BookID = ?")) {
            ps.setInt(1, bookId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean hasBeenOrdered(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM OrderItems WHERE BookID = ? LIMIT 1")) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Takes copies out of stock, only if there are enough.
     * The check and the update are one statement, so two orders can't both take the last copy.
     * Returns false when there isn't enough stock.
     */
    public boolean decreaseStock(Connection conn, int bookId, int quantity) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Books SET StockQuantity = StockQuantity - ? WHERE BookID = ? AND StockQuantity >= ?")) {
            ps.setInt(1, quantity);
            ps.setInt(2, bookId);
            ps.setInt(3, quantity);
            return ps.executeUpdate() == 1;
        }
    }

    public void increaseStock(Connection conn, int bookId, int quantity) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE Books SET StockQuantity = StockQuantity + ? WHERE BookID = ?")) {
            ps.setInt(1, quantity);
            ps.setInt(2, bookId);
            ps.executeUpdate();
        }
    }

    // ---------- Authors / BookAuthors ----------

    public List<Author> findAllAuthors(Connection conn) throws SQLException {
        List<Author> authors = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT AuthorID, AuthorName FROM Authors ORDER BY AuthorName");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                authors.add(new Author(rs.getInt(1), rs.getString(2)));
            }
        }
        return authors;
    }

    /** Returns the AuthorID for this name, creating the author if it doesn't exist yet. */
    public int findOrCreateAuthor(Connection conn, String authorName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT AuthorID FROM Authors WHERE AuthorName = ? COLLATE NOCASE")) {
            ps.setString(1, authorName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO Authors (AuthorName) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, authorName);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    public void setAuthors(Connection conn, int bookId, List<Integer> authorIds) throws SQLException {
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM BookAuthors WHERE BookID = ?")) {
            del.setInt(1, bookId);
            del.executeUpdate();
        }
        try (PreparedStatement ins = conn.prepareStatement(
                "INSERT OR IGNORE INTO BookAuthors (BookID, AuthorID) VALUES (?, ?)")) {
            for (int authorId : authorIds) {
                ins.setInt(1, bookId);
                ins.setInt(2, authorId);
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    /** Removes authors that no longer have any books. */
    public void deleteUnusedAuthors(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM Authors WHERE AuthorID NOT IN (SELECT AuthorID FROM BookAuthors)")) {
            ps.executeUpdate();
        }
    }

    // ---------- helpers ----------

    /** Turns (book, author) rows into one Book per BookID with a list of authors. */
    private List<Book> rows(PreparedStatement ps) throws SQLException {
        Map<Integer, Book> books = new LinkedHashMap<>();
        Map<Integer, List<String>> authors = new LinkedHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("BookID");
                if (!books.containsKey(id)) {
                    List<String> names = new ArrayList<>();
                    authors.put(id, names);
                    books.put(id, new Book(id, rs.getString("ISBN"), rs.getString("Title"),
                            rs.getString("Genre"), rs.getInt("PriceCents"),
                            rs.getInt("StockQuantity"), names));
                }
                String author = rs.getString("AuthorName");
                if (author != null) {
                    authors.get(id).add(author);
                }
            }
        }
        List<Book> result = new ArrayList<>();
        for (Book b : books.values()) {
            result.add(new Book(b.bookId(), b.isbn(), b.title(), b.genre(), b.priceCents(),
                    b.stockQuantity(), List.copyOf(authors.get(b.bookId()))));
        }
        return result;
    }

    static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No generated key returned");
            }
            return keys.getInt(1);
        }
    }
}
