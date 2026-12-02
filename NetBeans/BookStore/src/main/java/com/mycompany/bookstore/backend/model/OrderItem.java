package com.mycompany.bookstore.backend.model;

/** One book in an order. unitPriceCents is the price at the time of purchase. */
public record OrderItem(int bookId, String title, int quantity, int unitPriceCents) {

    public long lineTotalCents() {
        return (long) quantity * unitPriceCents;
    }
}
