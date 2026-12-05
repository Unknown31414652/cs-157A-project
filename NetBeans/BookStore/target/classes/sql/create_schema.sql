-- Online Bookstore Database System: schema (SQLite)
-- Matches the ER diagram: 7 tables, every column NOT NULL.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS Customers (
    CustomerID      INTEGER PRIMARY KEY AUTOINCREMENT,
    Name            TEXT    NOT NULL,
    Email           TEXT    NOT NULL UNIQUE,
    PasswordHash    TEXT    NOT NULL,
    ShippingAddress TEXT    NOT NULL,
    Role            TEXT    NOT NULL DEFAULT 'CUSTOMER'
                    CHECK (Role IN ('CUSTOMER', 'ADMIN'))
);

CREATE TABLE IF NOT EXISTS Books (
    BookID        INTEGER PRIMARY KEY AUTOINCREMENT,
    ISBN          TEXT    NOT NULL UNIQUE,
    Title         TEXT    NOT NULL,
    Genre         TEXT    NOT NULL,
    PriceCents    INTEGER NOT NULL CHECK (PriceCents >= 0),
    StockQuantity INTEGER NOT NULL CHECK (StockQuantity >= 0)
);

CREATE TABLE IF NOT EXISTS Authors (
    AuthorID   INTEGER PRIMARY KEY AUTOINCREMENT,
    AuthorName TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS BookAuthors (
    BookID   INTEGER NOT NULL REFERENCES Books(BookID)     ON DELETE CASCADE,
    AuthorID INTEGER NOT NULL REFERENCES Authors(AuthorID) ON DELETE CASCADE,
    PRIMARY KEY (BookID, AuthorID)
);

CREATE TABLE IF NOT EXISTS Orders (
    OrderID         INTEGER PRIMARY KEY AUTOINCREMENT,
    CustomerID      INTEGER NOT NULL REFERENCES Customers(CustomerID),
    OrderDate       TEXT    NOT NULL,
    Status          TEXT    NOT NULL DEFAULT 'PLACED'
                    CHECK (Status IN ('PLACED', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    ShippingAddress TEXT    NOT NULL
);

-- No ON DELETE CASCADE from Books: a book that was ever ordered can't be
-- deleted, so order history is never lost.
CREATE TABLE IF NOT EXISTS OrderItems (
    OrderID        INTEGER NOT NULL REFERENCES Orders(OrderID) ON DELETE CASCADE,
    BookID         INTEGER NOT NULL REFERENCES Books(BookID),
    Quantity       INTEGER NOT NULL CHECK (Quantity > 0),
    UnitPriceCents INTEGER NOT NULL CHECK (UnitPriceCents >= 0),
    PRIMARY KEY (OrderID, BookID)
);

CREATE TABLE IF NOT EXISTS Reviews (
    ReviewID   INTEGER PRIMARY KEY AUTOINCREMENT,
    CustomerID INTEGER NOT NULL REFERENCES Customers(CustomerID) ON DELETE CASCADE,
    BookID     INTEGER NOT NULL REFERENCES Books(BookID)         ON DELETE CASCADE,
    Rating     INTEGER NOT NULL CHECK (Rating BETWEEN 1 AND 5),
    Comment    TEXT    NOT NULL,
    ReviewDate TEXT    NOT NULL,
    UNIQUE (CustomerID, BookID)
);

CREATE INDEX IF NOT EXISTS idx_orders_customer ON Orders(CustomerID);
CREATE INDEX IF NOT EXISTS idx_reviews_book    ON Reviews(BookID);
CREATE INDEX IF NOT EXISTS idx_books_title     ON Books(Title);
