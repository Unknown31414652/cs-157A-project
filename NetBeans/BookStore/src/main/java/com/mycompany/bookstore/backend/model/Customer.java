package com.mycompany.bookstore.backend.model;

/** A logged-in user. The password hash is never put in this object. */
public record Customer(int customerId, String name, String email,
                       String shippingAddress, String role) {

    public static final String CUSTOMER = "CUSTOMER";
    public static final String ADMIN = "ADMIN";

    public boolean isAdmin() {
        return ADMIN.equals(role);
    }
}
