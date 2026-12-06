/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookstore;

import com.mycompany.bookstore.backend.BookstoreBackend;
import com.mycompany.bookstore.backend.model.Book;
import com.mycompany.bookstore.backend.model.Cart;
import com.mycompany.bookstore.backend.model.Customer;
import com.mycompany.bookstore.backend.model.Money;
import com.mycompany.bookstore.backend.model.Order;
import com.mycompany.bookstore.backend.model.Review;
import com.mycompany.bookstore.backend.service.BookstoreException;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Wayfleh
 */



public class BookStoreUI extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(BookStoreUI.class.getName());
    private BookstoreBackend backend;
    private Customer customer;
    private final Cart cart = new Cart();
    private final CatalogTableModel catalog = new CatalogTableModel();
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> genreFilter = new JComboBox<>();
    private final JLabel catalogStatus = new JLabel("Opening database…");
    private final JLabel sessionStatus = new JLabel("Browsing as guest");
    private final JLabel cartTotal = new JLabel();
    private final JLabel checkoutTotal = new JLabel();
    private final JPasswordField loginPassword = new JPasswordField(20);
    private final JPasswordField signupPassword = new JPasswordField(20);
    private final JPasswordField confirmPassword = new JPasswordField(20);
    private final JTextField signupName = new JTextField(20);
    private final JTextField signupAddress = new JTextField(20);
    private List<Integer> cartRows = List.of();
    private List<Order> orderRows = List.of();
    private JButton logout;
    private JButton cancelOrder;
    private JButton changeOrderStatus;
    private JButton addBook;
    private JButton editBook;
    private JButton deleteBook;
    private boolean refreshingGenres = false;

    /**
     * Creates new form BookStoreUI
     */
    public BookStoreUI() {
        initComponents();
        connectScreens();
        openDatabase();
    }

    private void openDatabase() {
        SwingWorker<BookstoreBackend, Void> worker = new SwingWorker<>() {
            @Override
            protected BookstoreBackend doInBackground() throws Exception {
                return BookstoreBackend.open(System.getProperty("bookstore.db", "bookstore.db"));
            }

            @Override
            protected void done() {
                try {
                    backend = get();
                    perform(() -> {
                        refreshCatalogGenres();
                        refreshCatalog();
                    });
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    logger.log(java.util.logging.Level.SEVERE, "Could not open bookstore database", ex.getCause());
                    catalogStatus.setText("Database unavailable");
                    error("Could not open the bookstore database. " + ex.getCause().getMessage());
                }
            }
        };
        worker.execute();
    }

    private void connectScreens() {
        setTitle("Online Bookstore");
        genreFilter.addItem("All genres");
        jTable2.setModel(catalog);
        jTable2.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        jTable2.setFillsViewportHeight(true);
        searchField.addActionListener(event -> perform(this::refreshCatalog));
        genreFilter.addActionListener(event -> {
            if (backend != null && !refreshingGenres) perform(this::refreshCatalog);
        });
        JButton reset = action("Clear", () -> {
            searchField.setText("");
            if (genreFilter.getSelectedIndex() == 0) refreshCatalog();
            else genreFilter.setSelectedIndex(0);
        });
        logout = action("Log out", () -> {
            customer = null;
            cart.clear();
            cartRows = List.of();
            orderRows = List.of();
            model(jTable4).setRowCount(0);
            addressTextField.setText("");
            saveAddressCheck.setSelected(false);
            updateSession();
        });
        bookCatToAccountReviews.setText("My reviews");
        bookCatToAccountReviews.addActionListener(event -> perform(() -> showReviews(null)));bookCatToAccountReviews.setText("My reviews");
        bookCatToAccountReviews.addActionListener(
                event -> perform(() -> showReviews(null)));

        // ADDED: Initialize catalog management buttons
        addBook = action("Add Book", this::addCatalogBook);
        editBook = action("Edit Selected", this::editCatalogBook);
        deleteBook = action("Delete Selected", this::deleteCatalogBook);

        // ADDED: Disable edit/delete until a row is selected
        editBook.setEnabled(false);
        deleteBook.setEnabled(false);

        // ADDED: Listen for changes in row selection
        jTable2.getSelectionModel().addListSelectionListener(event -> {
            updateCatalogButtons();
        });

        // MODIFIED: Include catalog management buttons
        screen(bookCatalog, stack(
                bar(sessionStatus, bookCatToLogIn, bookCatToSignUp,
                        logout, bookCatToAccountOrders,
                        bookCatToAccountReviews, bookCatToShopCartButton),

                bar(new JLabel("Search"), searchField, genreFilter,
                        action("Search", this::refreshCatalog), reset)),

                jScrollPane2,

                stack(
                        bar(catalogStatus,
                                action("Add to cart", this::addBookToCart),
                                action("Book reviews",
                                        () -> showReviews(selectedBook()))),

                        // ADDED: Catalog management button row
                        bar(addBook, editBook, deleteBook)
        ));

        table(jTable3, "Title", "Quantity", "Unit price", "Subtotal");
        table(jTable5, "Title", "Quantity", "Unit price", "Subtotal");
        submitOrder.setText("Continue to checkout");
        screen(shoppingCart, bar(shopCartToBookCatButton), jScrollPane3,
                bar(cartTotal, action("Change quantity", this::changeQuantity),
                        action("Remove selected", this::removeCartItem), submitOrder));
        addressTextField.setColumns(27);
        addressLabel.setText("Shipping address");
        addressLabel.setLabelFor(addressTextField);
        purchaseBooksButton.setText("Place order");
        purchaseBooksButton.addActionListener(event -> perform(this::placeOrder));
        removeBooksButton.addActionListener(event -> perform(() -> {
            cart.clear();
            refreshCart();
            showCard("shoppingCart");
        }));
        screen(order, stack(bar(orderToBookCat), bar(addressLabel, addressTextField, saveAddressCheck)),
                jScrollPane5, bar(checkoutTotal, removeBooksButton, purchaseBooksButton));

        usernameTextField.setColumns(20);
        usernameTextField1.setColumns(20);
        loginPassword.addActionListener(this::logInButtonActionPerformed);
        confirmPassword.addActionListener(this::signUpButtonActionPerformed);
        signUpButton.setText("Create account");
        screen(login, bar(loginToBookCat), bar(form(logInButton,
                "Email", usernameTextField, "Password", loginPassword)), null);
        screen(signUp, bar(signUpToBookCat1), bar(form(signUpButton,
                "Name", signupName, "Email", usernameTextField1, "Shipping address", signupAddress,
                "Password", signupPassword, "Confirm password", confirmPassword)), null);

        table(jTable4, "Order #", "Customer", "Date", "Status", "Total");
        cancelOrder = action("Cancel order", this::cancelSelectedOrder);
        changeOrderStatus = action("Update status", this::updateSelectedOrder);
        screen(accountOrders, bar(accOrdersToBookCat), jScrollPane4,
                bar(action("View order details", this::showOrderDetails), cancelOrder, changeOrderStatus));
        updateSession();

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(mainPanel, BorderLayout.CENTER);
        mainPanel.setPreferredSize(new Dimension(940, 580));
        pack();
        Dimension display = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(getWidth(), display.width), Math.min(getHeight(), display.height - 55));
        setLocationRelativeTo(null);
    }

    private void refreshCatalog() {
        String genre = genreFilter.getSelectedIndex() <= 0 ? "" : (String) genreFilter.getSelectedItem();
        catalog.setBooks(backend.catalog.search(searchField.getText(), genre));
        catalogStatus.setText(catalog.getRowCount() == 0 ? "No matching books"
                : catalog.getRowCount() + (catalog.getRowCount() == 1 ? " book" : " books"));
        jTable2.clearSelection();
      updateCatalogButtons();
    }

    private void updateSession() {
        boolean signedIn = customer != null;
        boolean admin = signedIn && customer.isAdmin();

        sessionStatus.setText(signedIn
                ? customer.name() + (admin ? " (Admin)" : "")
                : "Browsing as guest");

        logout.setVisible(signedIn);
        bookCatToLogIn.setVisible(!signedIn);
        bookCatToSignUp.setVisible(!signedIn);
        changeOrderStatus.setVisible(admin);
        cancelOrder.setVisible(signedIn && !admin);

        // ADDED: Catalog management permissions
        updateCatalogButtons();
    }
    
    private void updateCatalogButtons() {
        boolean admin = customer != null && customer.isAdmin();
        boolean selected = jTable2.getSelectedRow() >= 0;

        addBook.setVisible(admin);
        editBook.setVisible(admin);
        deleteBook.setVisible(admin);

        addBook.setEnabled(admin);
        editBook.setEnabled(admin && selected);
        deleteBook.setEnabled(admin && selected);
    }

    private boolean requireLogin() {
        if (customer != null) return true;
        info("Log in to continue.");
        showCard("login");
        return false;
    }
    
    private void requireAdmin() {
        if (customer == null || !customer.isAdmin()) {
            throw new BookstoreException(
                    "Administrator privileges are required.");
        }
    }

    private Book selectedBook() {
        return catalog.bookAt(selectedRow(jTable2, "Select a book from the catalog."));
    }
    
    private void addCatalogBook() {
        requireAdmin();
        openBookForm(null);
    }
    
    private void editCatalogBook() {
        requireAdmin();
        openBookForm(selectedBook());
    }
    
    private void deleteCatalogBook() {
        requireAdmin();

        Book book = selectedBook();

        if (confirm(
                "Are you sure you want to delete \"" 
                        + book.title() + "\" from the catalog?",
                "Delete book")) {

            backend.catalog.deleteBook(customer, book.bookId());

            refreshCatalogGenres();
            refreshCatalog();
            refreshCart();

            info("Book successfully deleted.");
        }
    }
    
    // ADDED: Shared dialog for adding and editing books
    private void openBookForm(Book book) {
        requireAdmin();

        boolean editing = book != null;

        JTextField isbn = new JTextField(
                editing ? String.valueOf(book.isbn()) : "", 20);

        JTextField title = new JTextField(
                editing ? book.title() : "", 20);

        JTextField authors = new JTextField(
            editing ? book.authorsText() : "", 20);

        JTextField genre = new JTextField(
                editing ? book.genre() : "", 20);

        JTextField price = new JTextField(
                editing
                        ? java.math.BigDecimal.valueOf(
                                book.priceCents(), 2).toPlainString()
                        : "0.00", 20);

        JSpinner stock = new JSpinner(new SpinnerNumberModel(
                editing ? book.stockQuantity() : 0,
                0,
                Integer.MAX_VALUE,
                1));

        // Construct the dialog's input fields
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));

        fields.add(new JLabel("ISBN"));
        fields.add(isbn);

        fields.add(new JLabel("Title"));
        fields.add(title);

        fields.add(new JLabel("Authors (comma-separated: i.e. 'name1, name2')"));
        fields.add(authors);

        fields.add(new JLabel("Genre"));
        fields.add(genre);

        fields.add(new JLabel("Price ($)"));
        fields.add(price);

        fields.add(new JLabel("Quantity in stock"));
        fields.add(stock);

        // Continue prompting if invalid information is entered
        while (confirm(fields, editing ? "Edit book" : "Add book")) {
            try {
                String bookISBN = isbn.getText().strip();
                String bookTitle = title.getText().strip();
                List<String> bookAuthors =
                    Book.parseAuthors(authors.getText());
                String bookGenre = genre.getText().strip();

                // Validate required fields
                if (bookISBN.isEmpty()
                        || bookTitle.isEmpty()
                        || bookAuthors.isEmpty()
                        || bookGenre.isEmpty()) {

                    throw new BookstoreException(
                            "All book fields must be filled in.");
                }

                // Convert the price from dollars to cents
                int priceCents = new java.math.BigDecimal(
                        price.getText().strip())
                        .movePointRight(2)
                        .intValueExact();

                if (priceCents < 0) {
                    throw new BookstoreException(
                            "Price cannot be negative.");
                }

                int quantity = spinnerValue(stock);

                if (editing) {
                    // Update an existing book
                    backend.catalog.updateBook(
                            customer,
                            book.bookId(),
                            bookISBN,
                            bookTitle,
                            bookAuthors,
                            bookGenre,
                            priceCents,
                            quantity);

                } else {
                    // Insert a new book
                    backend.catalog.addBook(
                            customer,
                            bookISBN,
                            bookTitle,
                            bookAuthors,
                            bookGenre,
                            priceCents,
                            quantity);
                }

                // Refresh affected screens
                refreshCatalogGenres();
                refreshCatalog();
                refreshCart();

                info(editing
                        ? "Book successfully updated."
                        : "Book successfully added.");

                return;

            } catch (NumberFormatException | ArithmeticException ex) {
                error("Enter a valid price with at most two decimal places.");

            } catch (BookstoreException ex) {
                error(ex.getMessage());
            }
        }
    }
    
    private void refreshCatalogGenres() {
        Object previousGenre = genreFilter.getSelectedItem();

        refreshingGenres = true;

        try {
            genreFilter.removeAllItems();
            genreFilter.addItem("All genres");

            backend.catalog.genres().forEach(genreFilter::addItem);

            genreFilter.setSelectedIndex(0);

            for (int i = 0; i < genreFilter.getItemCount(); i++) {
                if (genreFilter.getItemAt(i).equals(previousGenre)) {
                    genreFilter.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            refreshingGenres = false;
        }
    }

    private void addBookToCart() {
        Book book = backend.catalog.getBook(selectedBook().bookId());
        if (cart.quantityOf(book.bookId()) >= book.stockQuantity()) {
            throw new BookstoreException("There are no more available copies of " + book.title() + ".");
        }
        cart.add(book.bookId(), 1);
        catalogStatus.setText("Added " + book.title() + " to your cart");
    }

    private void refreshCart() {
        var available = backend.catalog.listBooks().stream()
                .collect(java.util.stream.Collectors.toMap(Book::bookId, book -> book));
        List<Integer> ids = new ArrayList<>();
        var cartModel = model(jTable3);
        var checkoutModel = model(jTable5);
        cartModel.setRowCount(0);
        checkoutModel.setRowCount(0);
        long cents = 0;
        boolean canCheckout = !cart.isEmpty();
        for (var item : cart.items().entrySet()) {
            int id = item.getKey();
            int quantity = item.getValue();
            ids.add(id);
            Book book = available.get(id);
            long subtotal = book == null ? 0 : (long) quantity * book.priceCents();
            if (book == null || quantity > book.stockQuantity()) canCheckout = false;
            Object[] row = book == null
                    ? new Object[]{"Unavailable book #" + id, quantity, "—", "—"}
                    : new Object[]{book.title(), quantity, book.priceText(), Money.format(subtotal)};
            cartModel.addRow(row);
            checkoutModel.addRow(row);
            cents += subtotal;
        }
        cartRows = List.copyOf(ids);
        cartTotal.setText("Total: " + Money.format(cents));
        if (!canCheckout && !cart.isEmpty()) cartTotal.setText("Check quantity or remove unavailable books");
        checkoutTotal.setText("Total: " + Money.format(cents));
        submitOrder.setEnabled(canCheckout);
        purchaseBooksButton.setEnabled(canCheckout);
    }

    private void changeQuantity() {
        int bookId = cartRows.get(selectedRow(jTable3, "Select a cart item."));
        Book book = backend.catalog.getBook(bookId);
        if (book.stockQuantity() == 0) {
            throw new BookstoreException("This book is out of stock. Remove it from the cart.");
        }
        var quantity = new JSpinner(new SpinnerNumberModel(
                Math.min(cart.quantityOf(bookId), book.stockQuantity()), 1, book.stockQuantity(), 1));
        if (confirm(bar(new JLabel("Quantity"), quantity), "Change quantity")) {
            cart.setQuantity(bookId, spinnerValue(quantity));
            refreshCart();
        }
    }

    private void removeCartItem() {
        cart.remove(cartRows.get(selectedRow(jTable3, "Select a cart item.")));
        refreshCart();
    }

    private void placeOrder() {
        if (!requireLogin()) return;
        String address = addressTextField.getText().strip();
        if (address.isEmpty()) throw new BookstoreException("Enter a shipping address.");
        Order placed = backend.orders.placeOrder(customer, cart, address);
        showCard("bookCatalog");
        info("Order #" + placed.orderId() + " placed. Total: " + placed.totalText());
        if (saveAddressCheck.isSelected() && !address.equals(customer.shippingAddress())) {
            try {
                customer = backend.auth.updateProfile(customer, customer.name(), address);
            } catch (BookstoreException ex) {
                error("The order was placed, but the address could not be saved to your profile. " + ex.getMessage());
            }
        }
        refreshCatalog();
    }

    private void refreshOrders() {
        orderRows = customer.isAdmin() ? backend.orders.allOrders(customer) : backend.orders.myOrders(customer);
        var rows = model(jTable4);
        rows.setRowCount(0);
        for (Order entry : orderRows) {
            rows.addRow(new Object[]{entry.orderId(), entry.customerName(), entry.orderDate(),
                    entry.status(), entry.totalText()});
        }
    }

    private Order selectedOrder() {
        return orderRows.get(selectedRow(jTable4, "Select an order."));
    }

    private void showOrderDetails() {
        Order entry = backend.orders.getOrder(customer, selectedOrder().orderId());
        var details = new JTextArea(10, 42);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.append("Shipping address: " + entry.shippingAddress() + "\n\n");
        for (var item : entry.items()) {
            details.append(item.quantity() + " × " + item.title() + " — "
                    + Money.format(item.lineTotalCents()) + "\n");
        }
        details.append("\nTotal: " + entry.totalText());
        details.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(details),
                "Order #" + entry.orderId() + " — " + entry.status(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void cancelSelectedOrder() {
        Order entry = selectedOrder();
        if (!Order.PLACED.equals(entry.status())) {
            throw new BookstoreException("Only orders that have not shipped can be cancelled.");
        }
        if (confirm("Cancel order #" + entry.orderId() + "?", "Cancel order")) {
            backend.orders.cancelOrder(customer, entry.orderId());
            refreshOrders();
            refreshCatalog();
        }
    }

    private void updateSelectedOrder() {
        Order entry = selectedOrder();
        String[] choices = switch (entry.status()) {
            case Order.PLACED -> new String[]{Order.SHIPPED, Order.CANCELLED};
            case Order.SHIPPED -> new String[]{Order.DELIVERED};
            default -> throw new BookstoreException("This order is already " + entry.status().toLowerCase() + ".");
        };
        String status = (String) JOptionPane.showInputDialog(this, "Choose the new status",
                "Update order #" + entry.orderId(), JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
        if (status != null) {
            backend.orders.updateStatus(customer, entry.orderId(), status);
            refreshOrders();
            refreshCatalog();
        }
    }

    private void showReviews(Book book) {
        if (book == null && !requireLogin()) return;
        JTable reviews = new JTable();
        table(reviews, book == null ? "Book" : "Reviewer", "Rating", "Comment", "Date");
        reviews.getColumnModel().getColumn(2).setPreferredWidth(320);
        JScrollPane scroll = new JScrollPane(reviews);
        scroll.setPreferredSize(new Dimension(660, 245));
        JLabel summary = new JLabel();
        JButton write = new JButton("Write review");
        JButton edit = new JButton("Edit review");
        JButton delete = new JButton("Delete review");
        List<Review> shown = new ArrayList<>();
        Runnable reload = () -> {
            List<Review> fresh = reviewRows(book);
            reviews.clearSelection();
            shown.clear();
            shown.addAll(fresh);
            populateReviews(book, reviews, summary, shown);
            write.setVisible(book != null && customer != null
                    && shown.stream().noneMatch(review -> review.customerId() == customer.customerId()));
            edit.setEnabled(false);
            delete.setEnabled(false);
        };
        write.addActionListener(event -> perform(() -> {
            openReviewForm(book, null);
            reload.run();
        }));
        edit.addActionListener(event -> perform(() -> {
            openReviewForm(book, shown.get(selectedRow(reviews, "Select a review.")));
            reload.run();
        }));
        delete.addActionListener(event -> perform(() -> {
            Review selected = shown.get(selectedRow(reviews, "Select a review."));
            if (confirm("Delete this review?", "Delete review")) {
                backend.reviews.deleteReview(customer, selected.reviewId());
                reload.run();
            }
        }));
        JPanel actions = bar(write, edit, delete);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.add(summary, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        edit.setVisible(customer != null);
        delete.setVisible(customer != null);
        reviews.getSelectionModel().addListSelectionListener(event -> {
            int viewRow = reviews.getSelectedRow();
            boolean selected = customer != null && viewRow >= 0;
            boolean owner = selected && shown.get(reviews.convertRowIndexToModel(viewRow)).customerId()
                    == customer.customerId();
            edit.setEnabled(owner);
            delete.setEnabled(owner || (selected && customer.isAdmin()));
        });
        reload.run();
        JOptionPane.showMessageDialog(this, content,
                book == null ? "My reviews" : "Reviews for " + book.title(), JOptionPane.PLAIN_MESSAGE);
    }

    private List<Review> reviewRows(Book book) {
        return book == null ? backend.reviews.myReviews(customer) : backend.reviews.reviewsForBook(book.bookId());
    }

    private void populateReviews(Book book, JTable table, JLabel summary, List<Review> rows) {
        var data = model(table);
        data.setRowCount(0);
        for (Review review : rows) {
            data.addRow(new Object[]{book == null ? review.bookTitle() : review.customerName(),
                    review.rating() + "/5", review.comment(), review.reviewDate()});
        }
        summary.setText(rows.isEmpty() ? "No reviews yet"
                : book == null ? rows.size() + " review(s)"
                : String.format("Average rating %.1f/5  ·  %d review(s)",
                        rows.stream().mapToInt(Review::rating).average().orElse(0), rows.size()));
    }

    private void openReviewForm(Book book, Review review) {
        var rating = new JSpinner(new SpinnerNumberModel(review == null ? 5 : review.rating(), 1, 5, 1));
        var comment = new JTextArea(review == null ? "" : review.comment(), 4, 28);
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        JPanel fields = stack(bar(new JLabel("Rating (1–5)"), rating), new JScrollPane(comment));
        while (confirm(fields, "Save review")) {
            try {
                int stars = spinnerValue(rating);
                if (review == null) backend.reviews.addReview(customer, book.bookId(), stars, comment.getText());
                else backend.reviews.updateReview(customer, review.reviewId(), stars, comment.getText());
                return;
            } catch (BookstoreException ex) {
                error(ex.getMessage());
            }
        }
    }

    private void perform(Runnable task) {
        if (backend == null) {
            error("The bookstore database is not ready. Wait for the catalog to load.");
            return;
        }
        try {
            task.run();
        } catch (BookstoreException ex) {
            error(ex.getMessage());
        }
    }

    private JButton action(String name, Runnable task) {
        JButton button = new JButton(name);
        button.addActionListener(event -> perform(task));
        return button;
    }

    private void showCard(String name) {
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, name);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, "Bookstore", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Bookstore", JOptionPane.ERROR_MESSAGE);
    }

    private boolean confirm(Object message, String title) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private static int spinnerValue(JSpinner spinner) {
        try {
            spinner.commitEdit();
            return (Integer) spinner.getValue();
        } catch (java.text.ParseException ex) {
            throw new BookstoreException("Enter a whole number within the allowed range.");
        }
    }

    private static int selectedRow(JTable table, String message) {
        int row = table.getSelectedRow();
        if (row < 0) throw new BookstoreException(message);
        return table.convertRowIndexToModel(row);
    }

    private static DefaultTableModel model(JTable table) {
        return (DefaultTableModel) table.getModel();
    }

    private static void table(JTable table, String... headers) {
        table.setModel(new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
    }

    private static JPanel bar(Component... controls) {
        JPanel panel = new JPanel();
        for (Component control : controls) panel.add(control);
        return panel;
    }

    private static JPanel stack(Component... parts) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (Component part : parts) panel.add(part);
        return panel;
    }

    private static JPanel form(JButton submit, Object... fieldPairs) {
        JPanel grid = new JPanel(new GridLayout(0, 2, 8, 8));
        for (int i = 0; i < fieldPairs.length; i += 2) {
            JLabel label = new JLabel((String) fieldPairs[i]);
            Component input = (Component) fieldPairs[i + 1];
            label.setLabelFor(input);
            grid.add(label);
            grid.add(input);
        }
        return stack(grid, bar(submit));
    }

    private static void screen(JPanel panel, Component top, Component center, Component bottom) {
        panel.removeAll();
        panel.setLayout(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(top, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        if (bottom != null) panel.add(bottom, BorderLayout.SOUTH);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        mainPanel = new javax.swing.JPanel();
        bookCatalog = new javax.swing.JPanel();
        bookCatToShopCartButton = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable2 = new javax.swing.JTable();
        bookCatToLogIn = new javax.swing.JButton();
        bookCatToSignUp = new javax.swing.JButton();
        bookCatToAccountOrders = new javax.swing.JButton();
        bookCatToAccountReviews = new javax.swing.JButton();
        shoppingCart = new javax.swing.JPanel();
        shopCartToBookCatButton = new javax.swing.JButton();
        jScrollPane3 = new javax.swing.JScrollPane();
        jTable3 = new javax.swing.JTable();
        jTextArea1 = new javax.swing.JTextArea();
        jTextArea2 = new javax.swing.JTextArea();
        submitOrder = new javax.swing.JButton();
        order = new javax.swing.JPanel();
        addressTextField = new javax.swing.JTextField();
        addressLabel = new javax.swing.JLabel();
        saveAddressCheck = new javax.swing.JCheckBox();
        cityTextField = new javax.swing.JTextField();
        cityLabel = new javax.swing.JLabel();
        stateTextField = new javax.swing.JTextField();
        stateLabel = new javax.swing.JLabel();
        zipcodeTextField = new javax.swing.JTextField();
        zipcodeLabel = new javax.swing.JLabel();
        purchaseBooksButton = new javax.swing.JButton();
        jTextArea4 = new javax.swing.JTextArea();
        jScrollPane5 = new javax.swing.JScrollPane();
        jTable5 = new javax.swing.JTable();
        removeBooksButton = new javax.swing.JButton();
        orderToBookCat = new javax.swing.JButton();
        signUp = new javax.swing.JPanel();
        usernameTextField1 = new javax.swing.JTextField();
        usernameLabel1 = new javax.swing.JLabel();
        passwordTextField1 = new javax.swing.JTextField();
        passwordLabel1 = new javax.swing.JLabel();
        signUpButton = new javax.swing.JButton();
        passwordTextField2 = new javax.swing.JTextField();
        passwordLabel2 = new javax.swing.JLabel();
        securityPrivilegeREMOVELATER = new javax.swing.JComboBox<>();
        signUpToBookCat1 = new javax.swing.JButton();
        login = new javax.swing.JPanel();
        usernameTextField = new javax.swing.JTextField();
        usernameLabel = new javax.swing.JLabel();
        passwordTextField = new javax.swing.JTextField();
        passwordLabel = new javax.swing.JLabel();
        logInButton = new javax.swing.JButton();
        loginToBookCat = new javax.swing.JButton();
        accountOrders = new javax.swing.JPanel();
        jScrollPane4 = new javax.swing.JScrollPane();
        jTable4 = new javax.swing.JTable();
        accOrdersToBookCat = new javax.swing.JButton();

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jTable1.setPreferredSize(new java.awt.Dimension(800, 300));
        jScrollPane1.setViewportView(jTable1);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        mainPanel.setLayout(new java.awt.CardLayout());

        bookCatToShopCartButton.setText("Shopping Cart");
        bookCatToShopCartButton.addActionListener(this::bookCatToShopCartButtonActionPerformed);

        jTable2.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "ISBN", "Title", "Author", "Genre", "Price", "# In Stock"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Double.class, java.lang.Integer.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane2.setViewportView(jTable2);

        bookCatToLogIn.setText("Log In");
        bookCatToLogIn.addActionListener(this::bookCatToLogInActionPerformed);

        bookCatToSignUp.setText("Sign Up");
        bookCatToSignUp.addActionListener(this::bookCatToSignUpActionPerformed);

        bookCatToAccountOrders.setText("Orders");
        bookCatToAccountOrders.addActionListener(this::bookCatToAccountOrdersActionPerformed);

        bookCatToAccountReviews.setText("Reviews");

        javax.swing.GroupLayout bookCatalogLayout = new javax.swing.GroupLayout(bookCatalog);
        bookCatalog.setLayout(bookCatalogLayout);
        bookCatalogLayout.setHorizontalGroup(
            bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, bookCatalogLayout.createSequentialGroup()
                .addContainerGap(199, Short.MAX_VALUE)
                .addGroup(bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addGroup(bookCatalogLayout.createSequentialGroup()
                        .addComponent(bookCatToAccountOrders)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bookCatToAccountReviews)
                        .addGap(589, 589, 589)
                        .addComponent(bookCatToLogIn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bookCatToSignUp))
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 889, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 51, Short.MAX_VALUE)
                .addComponent(bookCatToShopCartButton)
                .addGap(35, 35, 35))
        );
        bookCatalogLayout.setVerticalGroup(
            bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(bookCatalogLayout.createSequentialGroup()
                .addGap(43, 43, 43)
                .addGroup(bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(bookCatToShopCartButton)
                    .addComponent(bookCatToLogIn)
                    .addComponent(bookCatToSignUp)
                    .addComponent(bookCatToAccountOrders)
                    .addComponent(bookCatToAccountReviews))
                .addGap(65, 65, 65)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(162, Short.MAX_VALUE))
        );

        mainPanel.add(bookCatalog, "bookCatalog");

        shopCartToBookCatButton.setText("Return to Catalog");
        shopCartToBookCatButton.addActionListener(this::shopCartToBookCatButtonActionPerformed);

        jTable3.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Title", "Author", "Genre", "Quantity", "Unit Price"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Object.class, java.lang.Object.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane3.setViewportView(jTable3);

        jTextArea1.setColumns(20);
        jTextArea1.setRows(5);
        jTextArea1.setText("\nTotal Price:");

        jTextArea2.setColumns(20);
        jTextArea2.setRows(5);
        jTextArea2.setText("\nTotal Quantity:");

        submitOrder.setText("Continue to payment");
        submitOrder.addActionListener(this::submitOrderActionPerformed);

        javax.swing.GroupLayout shoppingCartLayout = new javax.swing.GroupLayout(shoppingCart);
        shoppingCart.setLayout(shoppingCartLayout);
        shoppingCartLayout.setHorizontalGroup(
            shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(shoppingCartLayout.createSequentialGroup()
                .addGap(66, 66, 66)
                .addComponent(shopCartToBookCatButton)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, shoppingCartLayout.createSequentialGroup()
                .addContainerGap(191, Short.MAX_VALUE)
                .addGroup(shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 908, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(shoppingCartLayout.createSequentialGroup()
                        .addComponent(jTextArea2, javax.swing.GroupLayout.PREFERRED_SIZE, 174, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextArea1, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(submitOrder))
                .addGap(181, 181, 181))
        );
        shoppingCartLayout.setVerticalGroup(
            shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, shoppingCartLayout.createSequentialGroup()
                .addGap(48, 48, 48)
                .addComponent(shopCartToBookCatButton)
                .addGap(51, 51, 51)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 370, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextArea1, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextArea2, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(42, 42, 42)
                .addComponent(submitOrder)
                .addContainerGap(94, Short.MAX_VALUE))
        );

        mainPanel.add(shoppingCart, "shoppingCart");

        addressTextField.addActionListener(this::addressTextFieldActionPerformed);

        addressLabel.setText("Address");

        saveAddressCheck.setText("Save my address for future orders");
        saveAddressCheck.addActionListener(this::saveAddressCheckActionPerformed);

        cityLabel.setText("City");

        stateLabel.setText("State");

        zipcodeLabel.setText("ZIP Code");

        purchaseBooksButton.setText("Purchase Books");

        jTextArea4.setColumns(20);
        jTextArea4.setRows(5);
        jTextArea4.setText("\nTotal Price:");

        jTable5.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Title", "Author", "Genre", "Quantity", "Unit Price"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Object.class, java.lang.Object.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane5.setViewportView(jTable5);

        removeBooksButton.setText("Remove All Books");

        orderToBookCat.setText("Back to Catalog");
        orderToBookCat.addActionListener(this::orderToBookCatActionPerformed);

        javax.swing.GroupLayout orderLayout = new javax.swing.GroupLayout(order);
        order.setLayout(orderLayout);
        orderLayout.setHorizontalGroup(
            orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, orderLayout.createSequentialGroup()
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(removeBooksButton))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, orderLayout.createSequentialGroup()
                        .addGap(64, 64, 64)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(orderLayout.createSequentialGroup()
                                .addComponent(orderToBookCat)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 702, Short.MAX_VALUE))))
                .addGap(18, 18, 18)
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(addressLabel)
                            .addComponent(cityLabel)
                            .addComponent(stateLabel)
                            .addComponent(zipcodeLabel))
                        .addGap(18, 18, 18)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(addressTextField, javax.swing.GroupLayout.DEFAULT_SIZE, 319, Short.MAX_VALUE)
                            .addComponent(saveAddressCheck)
                            .addComponent(cityTextField)
                            .addComponent(stateTextField)
                            .addComponent(zipcodeTextField)))
                    .addComponent(jTextArea4, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(purchaseBooksButton))
                .addGap(111, 111, 111))
        );
        orderLayout.setVerticalGroup(
            orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderLayout.createSequentialGroup()
                .addGap(62, 62, 62)
                .addComponent(orderToBookCat)
                .addGap(36, 36, 36)
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(addressTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(addressLabel))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(cityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cityLabel))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(stateLabel)
                            .addComponent(stateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(zipcodeTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(zipcodeLabel))
                        .addGap(18, 18, 18)
                        .addComponent(saveAddressCheck)
                        .addGap(60, 60, 60)
                        .addComponent(jTextArea4, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(58, 58, 58)
                        .addComponent(purchaseBooksButton))
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 476, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(removeBooksButton)
                .addContainerGap(88, Short.MAX_VALUE))
        );

        mainPanel.add(order, "order");

        usernameTextField1.addActionListener(this::usernameTextField1ActionPerformed);

        usernameLabel1.setText("Username");

        passwordLabel1.setText("Password");

        signUpButton.setText("Sign In");
        signUpButton.addActionListener(this::signUpButtonActionPerformed);

        passwordTextField2.addActionListener(this::passwordTextField2ActionPerformed);

        passwordLabel2.setText("Confirm Password");

        securityPrivilegeREMOVELATER.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "User", "Admin" }));

        signUpToBookCat1.setText("Back to Catalog");
        signUpToBookCat1.addActionListener(this::signUpToBookCat1ActionPerformed);

        javax.swing.GroupLayout signUpLayout = new javax.swing.GroupLayout(signUp);
        signUp.setLayout(signUpLayout);
        signUpLayout.setHorizontalGroup(
            signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signUpLayout.createSequentialGroup()
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(signUpLayout.createSequentialGroup()
                        .addGap(468, 468, 468)
                        .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(passwordLabel2)
                            .addComponent(usernameLabel1)
                            .addComponent(passwordLabel1))
                        .addGap(18, 18, 18)
                        .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(securityPrivilegeREMOVELATER, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(passwordTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(usernameTextField1)
                                .addComponent(passwordTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(signUpLayout.createSequentialGroup()
                                .addGap(36, 36, 36)
                                .addComponent(signUpButton))))
                    .addGroup(signUpLayout.createSequentialGroup()
                        .addGap(109, 109, 109)
                        .addComponent(signUpToBookCat1)))
                .addContainerGap(431, Short.MAX_VALUE))
        );
        signUpLayout.setVerticalGroup(
            signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signUpLayout.createSequentialGroup()
                .addGap(89, 89, 89)
                .addComponent(signUpToBookCat1)
                .addGap(105, 105, 105)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(usernameTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(usernameLabel1))
                .addGap(27, 27, 27)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(passwordLabel1))
                .addGap(10, 10, 10)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordLabel2)
                    .addComponent(passwordTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(securityPrivilegeREMOVELATER, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(25, 25, 25)
                .addComponent(signUpButton)
                .addContainerGap(312, Short.MAX_VALUE))
        );

        mainPanel.add(signUp, "signUp");

        usernameLabel.setText("Username");

        passwordLabel.setText("Password");

        logInButton.setText("Log In");
        logInButton.addActionListener(this::logInButtonActionPerformed);

        loginToBookCat.setText("Back to Catalog");
        loginToBookCat.addActionListener(this::loginToBookCatActionPerformed);

        javax.swing.GroupLayout loginLayout = new javax.swing.GroupLayout(login);
        login.setLayout(loginLayout);
        loginLayout.setHorizontalGroup(
            loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(loginLayout.createSequentialGroup()
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(loginLayout.createSequentialGroup()
                        .addGap(387, 387, 387)
                        .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(usernameLabel)
                            .addComponent(passwordLabel))
                        .addGap(18, 18, 18)
                        .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(logInButton)
                            .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(usernameTextField, javax.swing.GroupLayout.DEFAULT_SIZE, 266, Short.MAX_VALUE)
                                .addComponent(passwordTextField))))
                    .addGroup(loginLayout.createSequentialGroup()
                        .addGap(117, 117, 117)
                        .addComponent(loginToBookCat)))
                .addContainerGap(556, Short.MAX_VALUE))
        );
        loginLayout.setVerticalGroup(
            loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, loginLayout.createSequentialGroup()
                .addGap(63, 63, 63)
                .addComponent(loginToBookCat)
                .addGap(93, 93, 93)
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(usernameTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(usernameLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(passwordLabel))
                .addGap(58, 58, 58)
                .addComponent(logInButton)
                .addContainerGap(404, Short.MAX_VALUE))
        );

        mainPanel.add(login, "login");

        jTable4.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "# of Books", "Price", "Order Date", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.Double.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane4.setViewportView(jTable4);

        accOrdersToBookCat.setText("Back to Catalog");
        accOrdersToBookCat.addActionListener(this::accOrdersToBookCatActionPerformed);

        javax.swing.GroupLayout accountOrdersLayout = new javax.swing.GroupLayout(accountOrders);
        accountOrders.setLayout(accountOrdersLayout);
        accountOrdersLayout.setHorizontalGroup(
            accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(accountOrdersLayout.createSequentialGroup()
                .addGap(188, 188, 188)
                .addGroup(accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(accOrdersToBookCat)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 914, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(178, Short.MAX_VALUE))
        );
        accountOrdersLayout.setVerticalGroup(
            accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(accountOrdersLayout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(accOrdersToBookCat)
                .addGap(40, 40, 40)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(154, Short.MAX_VALUE))
        );

        mainPanel.add(accountOrders, "accountOrders");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(mainPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(mainPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void shopCartToBookCatButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_shopCartToBookCatButtonActionPerformed
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "bookCatalog");
    }//GEN-LAST:event_shopCartToBookCatButtonActionPerformed

    private void bookCatToShopCartButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToShopCartButtonActionPerformed
        perform(() -> {
            refreshCart();
            showCard("shoppingCart");
        });
    }//GEN-LAST:event_bookCatToShopCartButtonActionPerformed

    private void logInButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logInButtonActionPerformed
        perform(() -> {
            char[] password = loginPassword.getPassword();
            try {
                customer = backend.auth.login(usernameTextField.getText(), new String(password));
                usernameTextField.setText("");
                updateSession();
                showCard("bookCatalog");
            } finally {
                Arrays.fill(password, '\0');
                loginPassword.setText("");
            }
        });
    }//GEN-LAST:event_logInButtonActionPerformed

    private void submitOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_submitOrderActionPerformed
        perform(() -> {
            if (!requireLogin()) return;
            refreshCart();
            if (!submitOrder.isEnabled()) {
                throw new BookstoreException("Check your cart and available stock before checkout.");
            }
            addressTextField.setText(customer.shippingAddress());
            saveAddressCheck.setSelected(false);
            showCard("order");
        });
    }//GEN-LAST:event_submitOrderActionPerformed

    private void saveAddressCheckActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_saveAddressCheckActionPerformed
        // Checkout reads the checkbox after the order is placed.
    }//GEN-LAST:event_saveAddressCheckActionPerformed

    private void addressTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addressTextFieldActionPerformed
        purchaseBooksButton.requestFocusInWindow();
    }//GEN-LAST:event_addressTextFieldActionPerformed

    private void bookCatToLogInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToLogInActionPerformed
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "login");   
    }//GEN-LAST:event_bookCatToLogInActionPerformed

    private void signUpButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_signUpButtonActionPerformed
        perform(() -> {
            char[] password = signupPassword.getPassword();
            char[] confirmation = confirmPassword.getPassword();
            try {
                if (!Arrays.equals(password, confirmation)) {
                    throw new BookstoreException("Passwords must match.");
                }
                customer = backend.auth.register(signupName.getText(), usernameTextField1.getText(),
                        new String(password), signupAddress.getText());
                signupName.setText("");
                usernameTextField1.setText("");
                signupAddress.setText("");
                updateSession();
                showCard("bookCatalog");
            } finally {
                Arrays.fill(password, '\0');
                Arrays.fill(confirmation, '\0');
                signupPassword.setText("");
                confirmPassword.setText("");
            }
        });
    }//GEN-LAST:event_signUpButtonActionPerformed

    private void passwordTextField2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_passwordTextField2ActionPerformed
        signUpButtonActionPerformed(evt);
    }//GEN-LAST:event_passwordTextField2ActionPerformed

    private void usernameTextField1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_usernameTextField1ActionPerformed
        signupAddress.requestFocusInWindow();
    }//GEN-LAST:event_usernameTextField1ActionPerformed

    private void accOrdersToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_accOrdersToBookCatActionPerformed
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_accOrdersToBookCatActionPerformed

    private void loginToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_loginToBookCatActionPerformed
        loginPassword.setText("");
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_loginToBookCatActionPerformed

    private void signUpToBookCat1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_signUpToBookCat1ActionPerformed
        signupPassword.setText("");
        confirmPassword.setText("");
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_signUpToBookCat1ActionPerformed

    private void orderToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_orderToBookCatActionPerformed
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_orderToBookCatActionPerformed

    private void bookCatToAccountOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToAccountOrdersActionPerformed
        perform(() -> {
            if (!requireLogin()) return;
            refreshOrders();
            showCard("accountOrders");
        });
    }//GEN-LAST:event_bookCatToAccountOrdersActionPerformed

    private void bookCatToSignUpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToSignUpActionPerformed
        java.awt.CardLayout card = (java.awt.CardLayout) mainPanel.getLayout();
        card.show(mainPanel, "signUp");   
    }//GEN-LAST:event_bookCatToSignUpActionPerformed
                                                        

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new BookStoreUI().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton accOrdersToBookCat;
    private javax.swing.JPanel accountOrders;
    private javax.swing.JLabel addressLabel;
    private javax.swing.JTextField addressTextField;
    private javax.swing.JButton bookCatToAccountOrders;
    private javax.swing.JButton bookCatToAccountReviews;
    private javax.swing.JButton bookCatToLogIn;
    private javax.swing.JButton bookCatToShopCartButton;
    private javax.swing.JButton bookCatToSignUp;
    private javax.swing.JPanel bookCatalog;
    private javax.swing.JLabel cityLabel;
    private javax.swing.JTextField cityTextField;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JTable jTable1;
    private javax.swing.JTable jTable2;
    private javax.swing.JTable jTable3;
    private javax.swing.JTable jTable4;
    private javax.swing.JTable jTable5;
    private javax.swing.JTextArea jTextArea1;
    private javax.swing.JTextArea jTextArea2;
    private javax.swing.JTextArea jTextArea4;
    private javax.swing.JButton logInButton;
    private javax.swing.JPanel login;
    private javax.swing.JButton loginToBookCat;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JPanel order;
    private javax.swing.JButton orderToBookCat;
    private javax.swing.JLabel passwordLabel;
    private javax.swing.JLabel passwordLabel1;
    private javax.swing.JLabel passwordLabel2;
    private javax.swing.JTextField passwordTextField;
    private javax.swing.JTextField passwordTextField1;
    private javax.swing.JTextField passwordTextField2;
    private javax.swing.JButton purchaseBooksButton;
    private javax.swing.JButton removeBooksButton;
    private javax.swing.JCheckBox saveAddressCheck;
    private javax.swing.JComboBox<String> securityPrivilegeREMOVELATER;
    private javax.swing.JButton shopCartToBookCatButton;
    private javax.swing.JPanel shoppingCart;
    private javax.swing.JPanel signUp;
    private javax.swing.JButton signUpButton;
    private javax.swing.JButton signUpToBookCat1;
    private javax.swing.JLabel stateLabel;
    private javax.swing.JTextField stateTextField;
    private javax.swing.JButton submitOrder;
    private javax.swing.JLabel usernameLabel;
    private javax.swing.JLabel usernameLabel1;
    private javax.swing.JTextField usernameTextField;
    private javax.swing.JTextField usernameTextField1;
    private javax.swing.JLabel zipcodeLabel;
    private javax.swing.JTextField zipcodeTextField;
    // End of variables declaration//GEN-END:variables
}
