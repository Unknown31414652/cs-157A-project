package com.mycompany.bookstore.backend.model;

public record Review(int reviewId, int customerId, String customerName, int bookId,
                     String bookTitle, int rating, String comment, String reviewDate) {}
