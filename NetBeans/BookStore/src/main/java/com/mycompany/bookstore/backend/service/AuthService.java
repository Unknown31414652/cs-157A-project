package com.mycompany.bookstore.backend.service;

import com.mycompany.bookstore.backend.dao.CustomerDao;
import com.mycompany.bookstore.backend.db.Database;
import com.mycompany.bookstore.backend.model.Customer;

import java.util.regex.Pattern;

/** Registering, logging in and editing your account. */
public class AuthService extends BaseService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD = 8;

    private final CustomerDao customers = new CustomerDao();

    public AuthService(Database db) {
        super(db);
    }

    /** Creates a new CUSTOMER account and returns it (already logged in). */
    public Customer register(String name, String email, String password, String shippingAddress) {
        return createAccount(name, email, password, shippingAddress, Customer.CUSTOMER);
    }

    /** Lets an existing admin create another admin account. */
    public Customer registerAdmin(Customer admin, String name, String email, String password, String address) {
        requireAdmin(admin);
        return createAccount(name, email, password, address, Customer.ADMIN);
    }

    /** Returns the customer if the email and password are right. */
    public Customer login(String email, String password) {
        String e = required(email, "Email");
        required(password, "Password");
        return read(conn -> {
            // Same message for "no such email" and "wrong password", so it doesn't reveal which emails exist.
            String hash = customers.findPasswordHash(conn, e)
                    .orElseThrow(() -> new BookstoreException("Incorrect email or password."));
            if (!PasswordHasher.matches(password, hash)) {
                throw new BookstoreException("Incorrect email or password.");
            }
            return customers.findByEmail(conn, e).orElseThrow();
        });
    }

    public Customer updateProfile(Customer user, String name, String shippingAddress) {
        requireLoggedIn(user);
        String n = required(name, "Name");
        String a = required(shippingAddress, "Shipping address");
        return inTransaction(conn -> {
            customers.updateProfile(conn, user.customerId(), n, a);
            return customers.findById(conn, user.customerId()).orElseThrow();
        });
    }

    public void changePassword(Customer user, String oldPassword, String newPassword) {
        requireLoggedIn(user);
        login(user.email(), oldPassword); // throws if the old password is wrong
        checkPassword(newPassword);
        inTransaction(conn -> {
            customers.updatePasswordHash(conn, user.customerId(), PasswordHasher.hash(newPassword));
            return null;
        });
    }

    private Customer createAccount(String name, String email, String password, String address, String role) {
        String n = required(name, "Name");
        String e = required(email, "Email").toLowerCase();
        String a = required(address, "Shipping address");
        if (!EMAIL.matcher(e).matches()) {
            throw new BookstoreException("Please enter a valid email address.");
        }
        checkPassword(password);
        String hash = PasswordHasher.hash(password);
        return inTransaction(conn -> {
            if (customers.findByEmail(conn, e).isPresent()) {
                throw new BookstoreException("An account with this email already exists.");
            }
            int id = customers.insert(conn, n, e, hash, a, role);
            return customers.findById(conn, id).orElseThrow();
        });
    }

    private static void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new BookstoreException("Password must be at least " + MIN_PASSWORD + " characters.");
        }
    }
}
