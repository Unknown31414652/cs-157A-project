# CS 157A Bookstore

Open `NetBeans/BookStore` in NetBeans using JDK 25, then run the project.
The application creates and seeds `bookstore.db` in its working directory on
first launch. To try the demo without changing an existing database, run
the app from a fresh project copy or set the JVM property
`-Dbookstore.db=/path/to/demo-bookstore.db`.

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
