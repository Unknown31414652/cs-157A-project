package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.BookDao;
import com.mycompany.bookstore.backend.dao.CustomerDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Book;
import com.mycompany.bookstore.backend.model.Customer;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Administrator book management: add, update, delete, restock. Every method checks the ADMIN role. */
public class AdminService extends BaseService {

    private final BookDao books = new BookDao();
    private final CustomerDao customers = new CustomerDao();

    public AdminService(Database db) {
        super(db);
    }

    /**
     * Adds a book with its authors. Authors that don't exist yet are created.
     * Every book must have at least one author (the ER diagram says the application enforces this).
     */
    public Book addBook(Customer admin, String isbn, String title, String genre,
                        int priceCents, int stock, List<String> authorNames) {
        requireAdmin(admin);
        BookInput in = validate(isbn, title, genre, priceCents, stock, authorNames);
        return inTransaction(conn -> {
            if (books.isbnExists(conn, in.isbn, -1)) {
                throw new BookstoreException("A book with ISBN " + in.isbn + " already exists.");
            }
            int bookId = books.insert(conn, in.isbn, in.title, in.genre, priceCents, stock);
            books.setAuthors(conn, bookId, authorIds(conn, in.authors));
            return books.findById(conn, bookId).orElseThrow();
        });
    }

    public Book updateBook(Customer admin, int bookId, String isbn, String title, String genre,
                           int priceCents, int stock, List<String> authorNames) {
        requireAdmin(admin);
        BookInput in = validate(isbn, title, genre, priceCents, stock, authorNames);
        return inTransaction(conn -> {
            if (books.findById(conn, bookId).isEmpty()) {
                throw new BookstoreException("Book not found.");
            }
            if (books.isbnExists(conn, in.isbn, bookId)) {
                throw new BookstoreException("Another book already has ISBN " + in.isbn + ".");
            }
            books.update(conn, bookId, in.isbn, in.title, in.genre, priceCents, stock);
            books.setAuthors(conn, bookId, authorIds(conn, in.authors));
            books.deleteUnusedAuthors(conn);
            return books.findById(conn, bookId).orElseThrow();
        });
    }

    /** Adds copies to stock (e.g. a new shipment arrived). */
    public Book restock(Customer admin, int bookId, int addQuantity) {
        requireAdmin(admin);
        if (addQuantity <= 0) {
            throw new BookstoreException("Quantity to add must be at least 1.");
        }
        return inTransaction(conn -> {
            if (books.findById(conn, bookId).isEmpty()) {
                throw new BookstoreException("Book not found.");
            }
            books.increaseStock(conn, bookId, addQuantity);
            return books.findById(conn, bookId).orElseThrow();
        });
    }

    /**
     * Deletes a book. A book that has ever been ordered can't be deleted, because that
     * would break order history; set its stock to 0 instead.
     */
    public void deleteBook(Customer admin, int bookId) {
        requireAdmin(admin);
        inTransaction(conn -> {
            if (books.findById(conn, bookId).isEmpty()) {
                throw new BookstoreException("Book not found.");
            }
            if (books.hasBeenOrdered(conn, bookId)) {
                throw new BookstoreException(
                        "This book is in past orders, so it can't be deleted. Set its stock to 0 instead.");
            }
            books.delete(conn, bookId); // BookAuthors and Reviews rows are removed by ON DELETE CASCADE
            books.deleteUnusedAuthors(conn);
            return null;
        });
    }

    public List<Customer> listCustomers(Customer admin) {
        requireAdmin(admin);
        return read(customers::findAll);
    }

    // ---------- helpers ----------

    private record BookInput(String isbn, String title, String genre, List<String> authors) {}

    private static BookInput validate(String isbn, String title, String genre,
                                      int priceCents, int stock, List<String> authorNames) {
        String i = required(isbn, "ISBN").replace("-", "");
        if (!i.matches("\\d{9}[\\dXx]|\\d{13}")) {
            throw new BookstoreException("ISBN must be 10 or 13 digits.");
        }
        String t = required(title, "Title");
        String g = required(genre, "Genre");
        if (priceCents < 0) {
            throw new BookstoreException("Price can't be negative.");
        }
        if (stock < 0) {
            throw new BookstoreException("Stock can't be negative.");
        }
        List<String> authors = new ArrayList<>();
        if (authorNames != null) {
            for (String a : authorNames) {
                if (a != null && !a.isBlank() && authors.stream().noneMatch(x -> x.equalsIgnoreCase(a.trim()))) {
                    authors.add(a.trim());
                }
            }
        }
        if (authors.isEmpty()) {
            throw new BookstoreException("A book needs at least one author.");
        }
        return new BookInput(i.toUpperCase(), t, g, authors);
    }

    private List<Integer> authorIds(Connection conn, List<String> names) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        for (String name : names) {
            ids.add(books.findOrCreateAuthor(conn, name));
        }
        return ids;
    }
}
