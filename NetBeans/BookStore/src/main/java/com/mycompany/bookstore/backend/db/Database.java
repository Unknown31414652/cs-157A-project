package com.mycompany.bookstore.backend.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens JDBC connections to the SQLite database file.
 * Every connection turns on foreign keys, because SQLite leaves them off by default.
 */
public final class Database {

    private final String url;

    public Database(String dbFile) {
        this.url = "jdbc:sqlite:" + dbFile;
    }

    public Connection connect() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000"); // wait up to 5 s if another connection is writing
        }
        return conn;
    }

    /**
     * Runs a .sql file packaged in src/main/resources (e.g. "/sql/create_schema.sql").
     * Statements are separated by semicolons; -- comments are allowed.
     */
    public void runScript(String resourcePath) throws SQLException, IOException {
        String text;
        try (InputStream in = Database.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("SQL file not found on the classpath: " + resourcePath);
            }
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        StringBuilder sql = new StringBuilder();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                sql.append(line).append('\n');
            }
        }
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            conn.setAutoCommit(false);
            for (String statement : sql.toString().split(";")) {
                if (!statement.isBlank()) {
                    st.execute(statement);
                }
            }
            conn.commit();
        }
    }
}
