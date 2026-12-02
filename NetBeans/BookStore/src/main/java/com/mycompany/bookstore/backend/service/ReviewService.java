package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.BookDao;
import com.mycompany.bookstore.backend.dao.ReviewDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Customer;
import com.mycompany.bookstore.backend.model.Review;

import java.util.List;

/** Customers add, edit and delete their own reviews. One review per customer per book. */
public class ReviewService extends BaseService {

    private static final int MAX_COMMENT = 1000;

    private final ReviewDao reviews = new ReviewDao();
    private final BookDao books = new BookDao();

    public ReviewService(Database db) {
        super(db);
    }

    public List<Review> reviewsForBook(int bookId) {
        return read(conn -> reviews.findByBook(conn, bookId));
    }

    public List<Review> myReviews(Customer user) {
        requireLoggedIn(user);
        return read(conn -> reviews.findByCustomer(conn, user.customerId()));
    }

    public Review addReview(Customer user, int bookId, int rating, String comment) {
        requireLoggedIn(user);
        checkRating(rating);
        String text = cleanComment(comment);
        return inTransaction(conn -> {
            if (books.findById(conn, bookId).isEmpty()) {
                throw new BookstoreException("Book not found.");
            }
            if (reviews.exists(conn, user.customerId(), bookId)) {
                throw new BookstoreException("You already reviewed this book. Edit your review instead.");
            }
            int id = reviews.insert(conn, user.customerId(), bookId, rating, text, today());
            return reviews.findById(conn, id).orElseThrow();
        });
    }

    /** Only the person who wrote the review can edit it. */
    public Review updateReview(Customer user, int reviewId, int rating, String comment) {
        requireLoggedIn(user);
        checkRating(rating);
        String text = cleanComment(comment);
        return inTransaction(conn -> {
            Review r = reviews.findById(conn, reviewId)
                    .orElseThrow(() -> new BookstoreException("Review not found."));
            if (r.customerId() != user.customerId()) {
                throw new BookstoreException("You can only edit your own reviews.");
            }
            reviews.update(conn, reviewId, rating, text, today());
            return reviews.findById(conn, reviewId).orElseThrow();
        });
    }

    /** The author can delete their review; an admin can delete any review. */
    public void deleteReview(Customer user, int reviewId) {
        requireLoggedIn(user);
        inTransaction(conn -> {
            Review r = reviews.findById(conn, reviewId)
                    .orElseThrow(() -> new BookstoreException("Review not found."));
            if (r.customerId() != user.customerId() && !user.isAdmin()) {
                throw new BookstoreException("You can only delete your own reviews.");
            }
            reviews.delete(conn, reviewId);
            return null;
        });
    }

    private static void checkRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new BookstoreException("Rating must be between 1 and 5.");
        }
    }

    private static String cleanComment(String comment) {
        String text = comment == null ? "" : comment.trim(); // empty string, never NULL
        if (text.length() > MAX_COMMENT) {
            throw new BookstoreException("Comment can be at most " + MAX_COMMENT + " characters.");
        }
        return text;
    }
}
