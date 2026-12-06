package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.BookDao;
import com.mycompany.bookstore.backend.dao.ReviewDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Author;
import com.mycompany.bookstore.backend.model.Book;

import com.mycompany.bookstore.backend.model.Customer;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;

import java.util.List;

/** Browsing and searching books. Anyone can use this, logged in or not. 
 *  Adding, updating, and deleting books requires Administrator privileges
 */
public class CatalogService extends BaseService {

    private final BookDao books = new BookDao();
    private final ReviewDao reviews = new ReviewDao();

    public CatalogService(Database db) {
        super(db);
    }

    public List<Book> listBooks() {
        return read(books::findAll);
    }

    /** Keyword matches title, author, ISBN or genre. Genre filter is exact. Either can be blank. */
    public List<Book> search(String keyword, String genre) {
        return read(conn -> books.search(conn, keyword, genre));
    }

    public Book getBook(int bookId) {
        return read(conn -> books.findById(conn, bookId))
                .orElseThrow(() -> new BookstoreException("Book not found."));
    }

    public List<String> genres() {
        return read(books::findGenres);
    }

    public List<Author> authors() {
        return read(books::findAllAuthors);
    }

    public double averageRating(int bookId) {
        return read(conn -> reviews.averageRating(conn, bookId));
    }
    
    public void addBook(Customer customer, String isbn, String title,
                        List<String> authors, String genre,
                        int priceCents, int stockQuantity) {

        requireAdmin(customer);

        validateBook(isbn, title, authors, genre,
                     priceCents, stockQuantity);

        inTransaction(conn -> {

            // Check for duplicate ISBN
            if (books.isbnExists(conn, isbn, -1)) {
                throw new BookstoreException("ISBN already exists.");
            }

            // Insert book and retrieve its generated ID
            int bookId = books.insert(conn, isbn, title, genre,
                                      priceCents, stockQuantity);

            // Create or retrieve author IDs
            List<Integer> authorIds = resolveAuthors(conn, authors);

            // Establish book-author relationships
            books.setAuthors(conn, bookId, authorIds);

            return null;
        });
    }
    
    public void updateBook(Customer customer, int bookId,
                           String isbn, String title,
                           List<String> authors, String genre,
                           int priceCents, int stockQuantity) {

        requireAdmin(customer);

        validateBook(isbn, title, authors, genre,
                     priceCents, stockQuantity);

        inTransaction(conn -> {

            // Check for duplicate ISBN, excluding the current book
            if (books.isbnExists(conn, isbn, bookId)) {
                throw new BookstoreException("ISBN already exists.");
            }

            // Update book information
            boolean updated = books.update(
                    conn, bookId, isbn, title, genre,
                    priceCents, stockQuantity);

            if (!updated) {
                throw new BookstoreException("Book not found.");
            }

            // Create or retrieve author IDs
            List<Integer> authorIds = resolveAuthors(conn, authors);

            // Replace existing book-author relationships
            books.setAuthors(conn, bookId, authorIds);

            // Remove authors no longer associated with any books
            books.deleteUnusedAuthors(conn);

            return null;
        });
    }
    
    public void deleteBook(Customer customer, int bookId) {

        requireAdmin(customer);

        inTransaction(conn -> {

            // Prevent deletion of books referenced by orders
            if (books.hasBeenOrdered(conn, bookId)) {
                throw new BookstoreException(
                        "Cannot delete a book that has been ordered.");
            }

            // Delete the book
            if (!books.delete(conn, bookId)) {
                throw new BookstoreException("Book not found.");
            }

            // Remove authors no longer associated with any books
            books.deleteUnusedAuthors(conn);

            return null;
        });
    }
    
    private List<Integer> resolveAuthors(Connection conn, List<String> authors) throws SQLException {

        List<Integer> authorIds = new ArrayList<>();

        for (String author : authors) {
            int authorId = books.findOrCreateAuthor(conn, author.strip());

            if (!authorIds.contains(authorId)) {
                authorIds.add(authorId);
            }
        }

        return authorIds;
    }
    
    private void validateBook(String isbn, String title, List<String> authors, String genre,
                              int priceCents, int stockQuantity) {

        if (isbn == null || isbn.isBlank()) {
            throw new BookstoreException("ISBN is required.");
        }

        if (title == null || title.isBlank()) {
            throw new BookstoreException("Title is required.");
        }

        if (genre == null || genre.isBlank()) {
            throw new BookstoreException("Genre is required.");
        }

        if (authors == null || authors.isEmpty()) {
            throw new BookstoreException(
                    "At least one author is required.");
        }

        for (String author : authors) {
            if (author == null || author.isBlank()) {
                throw new BookstoreException(
                        "Author names cannot be empty.");
            }
        }

        if (priceCents < 0) {
            throw new BookstoreException(
                    "Price cannot be negative.");
        }

        if (stockQuantity < 0) {
            throw new BookstoreException(
                    "Stock quantity cannot be negative.");
        }
    }
}
