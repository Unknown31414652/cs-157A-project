package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.BookDao;
import com.mycompany.bookstore.backend.dao.ReviewDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Author;
import com.mycompany.bookstore.backend.model.Book;

import java.util.List;

/** Browsing and searching books. Anyone can use this, logged in or not. */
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
}
