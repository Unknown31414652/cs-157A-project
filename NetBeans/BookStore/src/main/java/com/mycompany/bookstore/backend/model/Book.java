package com.mycompany.bookstore.backend.model;

import java.util.List;

/** A row of Books, plus its author names from BookAuthors/Authors. */
public record Book(int bookId, String isbn, String title, String genre,
                   int priceCents, int stockQuantity, List<String> authors) {

    public String priceText() {
        return Money.format(priceCents);
    }

    public String authorsText() {
        return String.join(", ", authors);
    }
}
