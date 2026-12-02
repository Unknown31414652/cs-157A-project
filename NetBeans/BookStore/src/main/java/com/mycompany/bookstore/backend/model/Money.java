package com.mycompany.bookstore.backend.model;

import java.math.BigDecimal;

/** Prices are stored as whole cents so there are no rounding errors. */
public final class Money {
    private Money() {}

    /** 1999 -> "$19.99" */
    public static String format(long cents) {
        return String.format("$%d.%02d", cents / 100, cents % 100);
    }

    /** "19.99" or "$19.99" -> 1999. Throws IllegalArgumentException for bad input. */
    public static int parseCents(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Price is required.");
        }
        try {
            BigDecimal dollars = new BigDecimal(text.trim().replace("$", ""));
            if (dollars.scale() > 2) {
                throw new IllegalArgumentException("Price can have at most 2 decimal places.");
            }
            return dollars.movePointRight(2).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Price must be a number like 19.99.");
        }
    }
}
