package com.mycompany.bookstore.backend;

import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.service.AdminService;
import com.mycompany.bookstore.backend.service.AuthService;
import com.mycompany.bookstore.backend.service.CatalogService;
import com.mycompany.bookstore.backend.service.OrderService;
import com.mycompany.bookstore.backend.service.ReviewService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * One object the Swing GUI creates at startup to reach the whole backend:
 *
 *   Bookstore app = BookstoreBackend.open("bookstore.db");
 *   Customer me = app.auth.login("alice@example.com", "password123");
 *   List<Book> books = app.catalog.search("tolkien", "");
 *
 * If the database file doesn't exist yet, it is created from
 * src/main/resources/sql/create_schema.sql and filled with sql/initialize_data.sql.
 */
public final class BookstoreBackend {

    public final Database db;
    public final AuthService auth;
    public final CatalogService catalog;
    public final OrderService orders;
    public final ReviewService reviews;
    public final AdminService admin;

    private BookstoreBackend(Database db) {
        this.db = db;
        this.auth = new AuthService(db);
        this.catalog = new CatalogService(db);
        this.orders = new OrderService(db);
        this.reviews = new ReviewService(db);
        this.admin = new AdminService(db);
    }

    public static BookstoreBackend open(String dbFile) throws SQLException, IOException {
        boolean isNew = !Files.exists(Path.of(dbFile));
        Database db = new Database(dbFile);
        db.runScript("/sql/create_schema.sql"); // CREATE TABLE IF NOT EXISTS: safe every time
        if (isNew) {
            db.runScript("/sql/initialize_data.sql");
        }
        return new BookstoreBackend(db);
    }
}
