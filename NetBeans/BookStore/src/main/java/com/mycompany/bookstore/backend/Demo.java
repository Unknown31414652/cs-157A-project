package com.mycompany.bookstore.backend;

import com.mycompany.bookstore.backend.model.Book;
import com.mycompany.bookstore.backend.model.Cart;
import com.mycompany.bookstore.backend.model.Customer;
import com.mycompany.bookstore.backend.model.Order;
import com.mycompany.bookstore.backend.model.Review;
import com.mycompany.bookstore.backend.service.BookstoreException;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Console walkthrough of the backend (no GUI needed).
 * Run: in NetBeans right-click this file > Run File. It uses a fresh demo.db each time.
 */
public class Demo {

    public static void main(String[] args) throws Exception {
        Files.deleteIfExists(Path.of("demo.db"));
        BookstoreBackend app = BookstoreBackend.open("demo.db");

        section("1. Customer logs in");
        Customer alice = app.auth.login("alice@example.com", "password123");
        System.out.println("Logged in as " + alice.name() + " (" + alice.role() + ")");

        section("2. Search the catalog for \"science\"");
        for (Book b : app.catalog.search("science", "")) {
            System.out.printf("  #%-3d %-28s %-22s %8s  stock %d%n",
                    b.bookId(), b.title(), b.authorsText(), b.priceText(), b.stockQuantity());
        }

        section("3. Add to cart and check out (one transaction)");
        Book dune = app.catalog.search("Dune", "").get(0);
        Book sapiens = app.catalog.search("Sapiens", "").get(0);
        Cart cart = new Cart();
        cart.add(dune.bookId(), 2);
        cart.add(sapiens.bookId(), 1);
        Order order = app.orders.placeOrder(alice, cart, "");
        System.out.println("Order #" + order.orderId() + "  status " + order.status() + "  total " + order.totalText());
        order.items().forEach(i -> System.out.println("  " + i.quantity() + " x " + i.title()));
        System.out.println("Dune stock: " + dune.stockQuantity() + " -> "
                + app.catalog.getBook(dune.bookId()).stockQuantity());

        section("4. Try to buy more copies than exist (rolled back)");
        Cart tooMany = new Cart();
        tooMany.add(dune.bookId(), 999);
        try {
            app.orders.placeOrder(alice, tooMany, "");
        } catch (BookstoreException e) {
            System.out.println("Refused: " + e.getMessage());
        }

        section("5. Write a review");
        Review r = app.reviews.addReview(alice, dune.bookId(), 5, "Loved it!");
        System.out.println(r.customerName() + " gave \"" + r.bookTitle() + "\" " + r.rating() + "/5");
        System.out.printf("Average rating for Dune: %.1f%n", app.catalog.averageRating(dune.bookId()));

        section("6. Admin ships the order");
        Customer admin = app.auth.login("admin@bookstore.com", "password123");
        System.out.println("Status: " + app.orders.updateStatus(admin, order.orderId(), Order.SHIPPED).status());

        section("7. A customer tries an admin action");
        try {
            app.orders.allOrders(alice);
        } catch (BookstoreException e) {
            System.out.println("Refused: " + e.getMessage());
        }
    }

    private static void section(String title) {
        System.out.println("\n== " + title + " ==");
    }
}
