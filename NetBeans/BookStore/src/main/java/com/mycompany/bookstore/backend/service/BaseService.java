package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Customer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Shared helpers for all services: opening connections, running transactions,
 * input checks and permission checks.
 */
abstract class BaseService {

    /** A piece of database work that gets a Connection. */
    @FunctionalInterface
    interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    protected final Database db;

    BaseService(Database db) {
        this.db = db;
    }

    /** Runs read-only work on a new connection. */
    protected <T> T read(SqlWork<T> work) {
        try (Connection conn = db.connect()) {
            return work.run(conn);
        } catch (SQLException e) {
            throw new BookstoreException("Database error: " + e.getMessage(), e);
        }
    }

    /**
     * Runs work as ONE transaction: either every statement is saved (COMMIT),
     * or, if anything fails, none of them are (ROLLBACK).
     */
    protected <T> T inTransaction(SqlWork<T> work) {
        try (Connection conn = db.connect()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new BookstoreException("Database error: " + e.getMessage(), e);
        }
    }

    // ---------- checks ----------

    protected static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BookstoreException(field + " is required.");
        }
        return value.trim();
    }

    protected static void requireLoggedIn(Customer user) {
        if (user == null) {
            throw new BookstoreException("Please log in first.");
        }
    }

    protected static void requireAdmin(Customer user) {
        requireLoggedIn(user);
        if (!user.isAdmin()) {
            throw new BookstoreException("Only administrators can do this.");
        }
    }

    protected static String now() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    protected static String today() {
        return LocalDate.now().toString();
    }
}
