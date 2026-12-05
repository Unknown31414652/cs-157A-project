package com.mycompany.bookstore;

import com.mycompany.bookstore.backend.model.Book;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Presents backend Book records as read-only rows in the catalog. */
final class CatalogTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"ISBN", "Title", "Author", "Genre", "Price", "# In Stock"};
    private List<Book> books = List.of();

    void setBooks(List<Book> books) {
        this.books = List.copyOf(books);
        fireTableDataChanged();
    }

    Book bookAt(int row) {
        return books.get(row);
    }

    @Override
    public int getRowCount() {
        return books.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == 5 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Book book = books.get(row);
        return switch (column) {
            case 0 -> book.isbn();
            case 1 -> book.title();
            case 2 -> book.authorsText();
            case 3 -> book.genre();
            case 4 -> book.priceText();
            case 5 -> book.stockQuantity();
            default -> throw new IndexOutOfBoundsException(column);
        };
    }
}
