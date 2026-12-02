package com.mycompany.bookstore.backend.model;

import java.util.List;

public record Order(int orderId, int customerId, String customerName, String orderDate,
                    String status, String shippingAddress, List<OrderItem> items) {

    public static final String PLACED = "PLACED";
    public static final String SHIPPED = "SHIPPED";
    public static final String DELIVERED = "DELIVERED";
    public static final String CANCELLED = "CANCELLED";
    public static final List<String> STATUSES = List.of(PLACED, SHIPPED, DELIVERED, CANCELLED);

    public long totalCents() {
        return items.stream().mapToLong(OrderItem::lineTotalCents).sum();
    }

    public String totalText() {
        return Money.format(totalCents());
    }
}
