package com.mycompany.bookstore.backend.service;

/**
 * A problem the user can fix (wrong password, not enough stock, ...).
 * The GUI shows getMessage() in a dialog.
 */
public class BookstoreException extends RuntimeException {
    public BookstoreException(String message) {
        super(message);
    }

    public BookstoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
