# Backend (JDBC + SQLite)

Package `com.mycompany.bookstore.backend` inside the NetBeans project. The Swing UI calls the
services below; the services run the SQL through JDBC.

```
src/main/java/com/mycompany/bookstore/backend/
  BookstoreBackend.java  start here: opens the DB and gives you all services
  db/Database.java       JDBC connections (foreign keys on)
  model/                 Book, Author, Customer, Order, OrderItem, Review, Cart, Money
  dao/                   all SQL, with PreparedStatement
  service/               application logic, transactions, validation, role checks
  Demo.java              console walkthrough (right-click > Run File)
src/main/resources/sql/
  schema.sql             the 7 tables from the ER diagram (all NOT NULL)
  sample_data.sql        15+ rows per table
src/test/java/com/mycompany/bookstore/backend/BackendTest.java   35 checks (right-click > Run File)
```

The SQLite driver is a Maven dependency in `pom.xml`, so NetBeans downloads it automatically.
The database file `bookstore.db` is created in the working folder the first time `open` is called.

## Sample logins

| Email | Password | Role |
|---|---|---|
| admin@bookstore.com | password123 | ADMIN |
| alice@example.com | password123 | CUSTOMER |
| brian@example.com | password123 | CUSTOMER |

## Backend API (for the Swing screens)

```java
BookstoreBackend app = BookstoreBackend.open("bookstore.db");   // creates + fills the DB the first time
```

Every method throws `BookstoreException` with a message ready to show in a `JOptionPane`.

| Screen | Call |
|---|---|
| Login | `Customer me = app.auth.login(email, password)` |
| Register | `app.auth.register(name, email, password, address)` |
| Profile | `app.auth.updateProfile(me, name, address)`, `app.auth.changePassword(me, oldPw, newPw)` |
| Catalog | `app.catalog.listBooks()`, `app.catalog.search(keyword, genre)`, `app.catalog.genres()`, `app.catalog.getBook(id)`, `app.catalog.averageRating(id)` |
| Cart | `Cart cart = new Cart(); cart.add(bookId, qty); cart.setQuantity(...); cart.remove(...)`; total: `app.orders.cartTotalCents(cart)` |
| Checkout | `Order o = app.orders.placeOrder(me, cart, address)` (blank address = profile address; cart is emptied on success) |
| My orders | `app.orders.myOrders(me)`, `app.orders.getOrder(me, id)`, `app.orders.cancelOrder(me, id)` |
| Reviews | `app.reviews.reviewsForBook(bookId)`, `app.reviews.myReviews(me)`, `addReview(me, bookId, rating, comment)`, `updateReview(me, reviewId, rating, comment)`, `deleteReview(me, reviewId)` |
| Admin: books | `app.admin.addBook(me, isbn, title, genre, priceCents, stock, List.of("Author"))`, `updateBook(me, bookId, ...)`, `deleteBook(me, bookId)`, `restock(me, bookId, qty)` |
| Admin: orders | `app.orders.allOrders(me)`, `app.orders.updateStatus(me, orderId, Order.SHIPPED)` |
| Admin: users | `app.admin.listCustomers(me)` |

Prices are whole cents (`int`). Use `Money.format(cents)` to show and `Money.parseCents("19.99")` to read a text field.
`me.isAdmin()` tells the GUI whether to show the admin screens (the backend checks it again anyway).

## Design decisions

- **Checkout is one transaction.** Insert the order, then for each book take stock with
  `UPDATE Books SET StockQuantity = StockQuantity - ? WHERE BookID = ? AND StockQuantity >= ?`
  and insert the item. If any book is short, `ROLLBACK` undoes everything, so no partial orders and no overselling.
- **Prices and addresses are copied into the order** (`OrderItems.UnitPriceCents`, `Orders.ShippingAddress`),
  so later price or address changes don't rewrite history.
- **Books that were ordered can't be deleted** (no cascade from OrderItems); set stock to 0 instead.
- **Passwords**: PBKDF2-SHA256 with a random 16-byte salt per user. Login gives the same error for an unknown email and a wrong password.
- **SQL injection**: all input goes through `PreparedStatement` parameters.
- **Permissions**: admin-only methods check `Role = 'ADMIN'`; customers can only see/cancel their own orders and edit their own reviews.
- **One review per customer per book**: `UNIQUE (CustomerID, BookID)` plus a friendly check in `ReviewService`.
- **Every book has an author** (ER diagram note): enforced in `AdminService`.
