# CS 157A Bookstore

This Java Swing desktop application lets customers browse and search for books,
place orders, and leave reviews. Administrators can manage the book catalog and
update order statuses. The application stores its data in a local SQLite database.

## Requirements

- JDK 25
- Apache NetBeans with Maven support
- Maven dependencies declared in `NetBeans/BookStore/pom.xml`:
  SQLite JDBC 3.46.1.3 and SLF4J NOP 2.0.16. Maven resolves them on the first build.

## Setup and database configuration

1. Extract the project to a folder where you have write permission.
2. In NetBeans, open `NetBeans/BookStore` as a Maven project and select **Run Project**.
3. On first launch, the application creates and seeds `bookstore.db` in its
   working directory. The app uses SQLite locally, so setup requires no separate
   database server or database credentials.

To use a different database file, set the JVM option
`-Dbookstore.db=/path/to/demo-bookstore.db`. Use an absolute path to a file in
an existing writable folder.

## Demo accounts and workflows

| Demo account | Email | Password |
| --- | --- | --- |
| Customer | alice@example.com | password123 |
| Admin | admin@bookstore.com | password123 |

- **Search:** Enter a title, author, ISBN, or genre, or combine a keyword with
  the genre filter. **Clear** returns to the full catalog.
- **Orders:** Select a book and click **Add to cart**. In **Shopping Cart**,
  adjust quantities and continue to checkout. Log in to place an order,
  then open **Orders** to view its details or cancel before shipment. Admins
  can view all orders and update their status.
- **Reviews:** Select a book and click **Book reviews**. Sign in to write a
  review, or use **My reviews** to edit or delete one.
