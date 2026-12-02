package com.mycompany.bookstore.backend.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The shopping cart, kept in memory while the customer shops: BookID -> quantity.
 * Nothing is written to the database until OrderService.placeOrder().
 */
public class Cart {

    private final Map<Integer, Integer> items = new LinkedHashMap<>();

    public void add(int bookId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        items.merge(bookId, quantity, Integer::sum);
    }

    public void setQuantity(int bookId, int quantity) {
        if (quantity <= 0) {
            items.remove(bookId);
        } else {
            items.put(bookId, quantity);
        }
    }

    public void remove(int bookId) {
        items.remove(bookId);
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int quantityOf(int bookId) {
        return items.getOrDefault(bookId, 0);
    }

    public Map<Integer, Integer> items() {
        return Collections.unmodifiableMap(items);
    }
}
