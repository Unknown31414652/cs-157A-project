package com.mycompany.bookstore.backend;

import com.mycompany.bookstore.backend.model.Book;
import com.mycompany.bookstore.backend.model.Cart;
import com.mycompany.bookstore.backend.model.Customer;
import com.mycompany.bookstore.backend.model.Money;
import com.mycompany.bookstore.backend.model.Order;
import com.mycompany.bookstore.backend.model.Review;
import com.mycompany.bookstore.backend.service.BookstoreException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Tests every backend feature against a fresh temporary database with the sample data.
 * Run: in NetBeans right-click this file > Run File (prints PASS/FAIL for each test)
 */
public class BackendTest {

    private static int passed = 0;
    private static int failed = 0;
    private static BookstoreBackend app;

    public static void main(String[] args) throws Exception {
        Path dbFile = Files.createTempFile("bookstore-test", ".db");
        Files.delete(dbFile); // BookstoreBackend.open creates it and loads the sample data
        app = BookstoreBackend.open(dbFile.toString());

        Customer alice = app.auth.login("alice@example.com", "password123");
        Customer brian = app.auth.login("brian@example.com", "password123");
        Customer admin = app.auth.login("admin@bookstore.com", "password123");

        // ---------- accounts ----------
        test("login with the right password works", () ->
                check(alice.name().equals("Alice Nguyen") && !alice.isAdmin()));
        test("login with a wrong password is refused", () ->
                expectError("Incorrect email or password", () -> app.auth.login("alice@example.com", "nope12345")));
        test("login with an unknown email gives the same message", () ->
                expectError("Incorrect email or password", () -> app.auth.login("ghost@example.com", "password123")));
        test("register creates a CUSTOMER and the new user can log in", () -> {
            Customer c = app.auth.register("Test User", "Test@Example.com", "longpassword", "1 Main St");
            check(c.role().equals(Customer.CUSTOMER));
            check(app.auth.login("test@example.com", "longpassword").customerId() == c.customerId());
        });
        test("register refuses a duplicate email", () ->
                expectError("already exists", () -> app.auth.register("X", "alice@example.com", "longpassword", "A")));
        test("register refuses a short password", () ->
                expectError("at least 8", () -> app.auth.register("X", "x@example.com", "short", "A")));
        test("passwords are stored salted (same password, different hashes)", () -> {
            try (var conn = app.db.connect(); var st = conn.createStatement();
                 var rs = st.executeQuery("SELECT COUNT(DISTINCT PasswordHash) FROM Customers")) {
                check(rs.getInt(1) >= 15);
            }
        });

        // ---------- catalog ----------
        test("list shows all 15 sample books", () -> check(app.catalog.listBooks().size() >= 15));
        test("search by author name finds the book", () -> {
            List<Book> r = app.catalog.search("tolkien", "");
            check(r.size() == 1 && r.get(0).title().equals("The Hobbit"));
        });
        test("search by genre filter", () ->
                check(app.catalog.search("", "Computer Science").stream()
                        .allMatch(b -> b.genre().equals("Computer Science"))));
        test("a book with several authors lists all of them", () ->
                check(app.catalog.search("Design Patterns", "").get(0).authors().size() == 4));
        test("search text is a parameter, not SQL (injection does nothing)", () -> {
            check(app.catalog.search("' OR 1=1 --", "").isEmpty());
            check(app.catalog.listBooks().size() >= 15);
        });

        // ---------- orders ----------
        test("placing an order saves it, takes stock and keeps the price", () -> {
            Book hobbit = app.catalog.search("The Hobbit", "").get(0);
            Cart cart = new Cart();
            cart.add(hobbit.bookId(), 2);
            Order o = app.orders.placeOrder(alice, cart, "");
            check(o.status().equals(Order.PLACED));
            check(o.items().get(0).unitPriceCents() == hobbit.priceCents());
            check(o.totalCents() == 2L * hobbit.priceCents());
            check(o.shippingAddress().equals(alice.shippingAddress()));
            check(app.catalog.getBook(hobbit.bookId()).stockQuantity() == hobbit.stockQuantity() - 2);
            check(cart.isEmpty());
        });
        test("not enough stock: whole order rolled back, nothing changes", () -> {
            Book gatsby = app.catalog.search("Gatsby", "").get(0);
            Book dbBook = app.catalog.search("Database System Concepts", "").get(0);
            int ordersBefore = app.orders.myOrders(alice).size();
            Cart cart = new Cart();
            cart.add(gatsby.bookId(), 1);                          // enough
            cart.add(dbBook.bookId(), dbBook.stockQuantity() + 1); // too many
            expectError("Not enough stock", () -> app.orders.placeOrder(alice, cart, ""));
            check(app.orders.myOrders(alice).size() == ordersBefore);
            check(app.catalog.getBook(gatsby.bookId()).stockQuantity() == gatsby.stockQuantity());
            check(app.catalog.getBook(dbBook.bookId()).stockQuantity() == dbBook.stockQuantity());
            check(!cart.isEmpty());
        });
        test("empty cart can't be ordered", () ->
                expectError("cart is empty", () -> app.orders.placeOrder(alice, new Cart(), "")));
        test("price change later doesn't change old orders", () -> {
            Order o = app.orders.myOrders(alice).get(0);
            Book b = app.catalog.getBook(o.items().get(0).bookId());
            int oldPrice = o.items().get(0).unitPriceCents();
            app.admin.updateBook(admin, b.bookId(), b.isbn(), b.title(), b.genre(), b.priceCents() + 500,
                    b.stockQuantity(), b.authors());
            check(app.orders.getOrder(alice, o.orderId()).items().get(0).unitPriceCents() == oldPrice);
        });
        test("customers can't see other customers' orders", () -> {
            int aliceOrder = app.orders.myOrders(alice).get(0).orderId();
            expectError("Order not found", () -> app.orders.getOrder(brian, aliceOrder));
        });
        test("cancelling an order puts the books back in stock", () -> {
            Book dune = app.catalog.search("Dune", "").get(0);
            Cart cart = new Cart();
            cart.add(dune.bookId(), 3);
            Order o = app.orders.placeOrder(brian, cart, "");
            check(app.catalog.getBook(dune.bookId()).stockQuantity() == dune.stockQuantity() - 3);
            app.orders.cancelOrder(brian, o.orderId());
            check(app.catalog.getBook(dune.bookId()).stockQuantity() == dune.stockQuantity());
            check(app.orders.getOrder(brian, o.orderId()).status().equals(Order.CANCELLED));
        });
        test("admin moves an order PLACED -> SHIPPED -> DELIVERED", () -> {
            int id = app.orders.myOrders(alice).get(0).orderId();
            app.orders.updateStatus(admin, id, "shipped");
            check(app.orders.updateStatus(admin, id, Order.DELIVERED).status().equals(Order.DELIVERED));
        });
        test("invalid status change is refused (DELIVERED -> PLACED)", () -> {
            int id = app.orders.myOrders(alice).get(0).orderId();
            expectError("Can't change", () -> app.orders.updateStatus(admin, id, Order.PLACED));
        });
        test("a customer can't use admin order functions", () -> {
            expectError("Only administrators", () -> app.orders.allOrders(alice));
            expectError("Only administrators", () -> app.orders.updateStatus(alice, 1, Order.SHIPPED));
        });

        // ---------- reviews ----------
        test("add a review and it shows on the book", () -> {
            Book gatsby = app.catalog.search("Gatsby", "").get(0);
            Review r = app.reviews.addReview(alice, gatsby.bookId(), 4, "  Great book  ");
            check(r.comment().equals("Great book"));
            check(app.reviews.reviewsForBook(gatsby.bookId()).stream().anyMatch(x -> x.reviewId() == r.reviewId()));
        });
        test("only one review per customer per book", () -> {
            int gatsby = app.catalog.search("Gatsby", "").get(0).bookId();
            expectError("already reviewed", () -> app.reviews.addReview(alice, gatsby, 5, "again"));
        });
        test("rating must be 1 to 5", () ->
                expectError("between 1 and 5", () -> app.reviews.addReview(brian, 1, 6, "")));
        test("you can edit your own review but not someone else's", () -> {
            Review mine = app.reviews.myReviews(alice).get(0);
            check(app.reviews.updateReview(alice, mine.reviewId(), 2, "Changed my mind").rating() == 2);
            expectError("your own", () -> app.reviews.updateReview(brian, mine.reviewId(), 1, "hacked"));
            expectError("your own", () -> app.reviews.deleteReview(brian, mine.reviewId()));
        });
        test("admin can delete any review", () -> {
            Review mine = app.reviews.myReviews(alice).get(0);
            app.reviews.deleteReview(admin, mine.reviewId());
            check(app.reviews.myReviews(alice).stream().noneMatch(r -> r.reviewId() == mine.reviewId()));
        });
        test("average rating is calculated", () -> {
            double avg = app.catalog.averageRating(app.catalog.search("Dune", "").get(0).bookId());
            check(avg >= 1 && avg <= 5);
        });

        // ---------- admin: books ----------
        test("admin adds a book with a new author", () -> {
            Book b = app.admin.addBook(admin, "978-0-13-468599-1", "Effective Java", "Computer Science",
                    Money.parseCents("45.99"), 4, List.of("Joshua Bloch"));
            check(b.isbn().equals("9780134685991") && b.priceCents() == 4599);
            check(app.catalog.search("Bloch", "").size() == 1);
        });
        test("a book needs at least one author", () ->
                expectError("at least one author", () -> app.admin.addBook(admin, "9780000000002", "No Author",
                        "Misc", 100, 1, List.of(" "))));
        test("duplicate ISBN is refused", () ->
                expectError("already exists", () -> app.admin.addBook(admin, "9780547928227", "Copy", "Fantasy",
                        100, 1, List.of("Someone"))));
        test("a customer can't add books", () ->
                expectError("Only administrators", () -> app.admin.addBook(alice, "9780000000003", "X", "X",
                        100, 1, List.of("A"))));
        test("a book that was ordered can't be deleted", () -> {
            int hobbit = app.catalog.search("The Hobbit", "").get(0).bookId();
            expectError("past orders", () -> app.admin.deleteBook(admin, hobbit));
        });
        test("a book that was never ordered can be deleted, and its unused author too", () -> {
            int ej = app.catalog.search("Effective Java", "").get(0).bookId();
            app.admin.deleteBook(admin, ej);
            check(app.catalog.search("Effective Java", "").isEmpty());
            check(app.catalog.authors().stream().noneMatch(a -> a.authorName().equals("Joshua Bloch")));
        });
        test("restock adds copies", () -> {
            Book f = app.catalog.search("Fahrenheit", "").get(0);
            check(app.admin.restock(admin, f.bookId(), 10).stockQuantity() == f.stockQuantity() + 10);
        });
        test("price parsing", () -> {
            check(Money.parseCents("$19.99") == 1999 && Money.parseCents("5") == 500);
            check(Money.format(1999).equals("$19.99"));
        });

        Files.deleteIfExists(dbFile);
        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    // ---------- tiny test helpers ----------

    interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + t);
        }
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("check failed");
        }
    }

    private static void expectError(String messagePart, Body body) throws Exception {
        try {
            body.run();
        } catch (BookstoreException e) {
            if (!e.getMessage().contains(messagePart)) {
                throw new AssertionError("wrong message: " + e.getMessage());
            }
            return;
        }
        throw new AssertionError("expected an error containing \"" + messagePart + "\"");
    }
}
