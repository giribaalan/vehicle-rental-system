package com.vrs.dao;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Central JDBC connection helper.
 * Attempts to connect to local MySQL. If that fails (e.g. MySQL is not running),
 * it falls back to a file-backed H2 database using MySQL compatibility mode,
 * automatically executing database/schema.sql to set up the DB layout and seeds.
 */
public class DBConnection {

    private static final String DB_URL = System.getenv("VRS_DB_URL");
    private static final String DB_USER = System.getenv("VRS_DB_USER");
    private static final String DB_PASS = System.getenv("VRS_DB_PASS");

    // File-backed storage preserves registered users, bookings, and payments
    // when the application is restarted.
    private static final String H2_URL = "jdbc:h2:file:./database/vehicle_rental_db;MODE=MySQL;AUTO_SERVER=TRUE";
    private static boolean h2Initialized;

    public static Connection getConnection() throws SQLException {
        // A MySQL connection is opt-in. This avoids emitting a connection error
        // on every request when the project is being run with its bundled H2 mode.
        if (DB_URL == null || DB_URL.isBlank()) {
            return getH2Connection();
        }
        try {
            // Use MySQL only when its connection URL has been configured.
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        } catch (SQLException e) {
            System.err.println("[DBConnection] Local MySQL connection failed: " + e.getMessage());
            System.err.println("[DBConnection] Falling back to local H2 Database...");
            return getH2Connection();
        }
    }

    private static synchronized Connection getH2Connection() throws SQLException {
        Connection connection = DriverManager.getConnection(H2_URL);
        if (!h2Initialized) {
            if (!schemaExists(connection)) {
                initializeH2Schema(connection);
            }
            h2Initialized = true;
        }
        return connection;
    }

    private static boolean schemaExists(Connection connection) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(null, null, "ADMINS", new String[]{"TABLE"})) {
            return tables.next();
        }
    }

    private static void initializeH2Schema(Connection conn) {
        try {
            File schemaFile = new File("database/schema.sql");
            if (!schemaFile.exists()) {
                System.err.println("[DBConnection] Warning: database/schema.sql not found!");
                return;
            }
            String content = new String(Files.readAllBytes(schemaFile.toPath()));
            
            try (Statement stmt = conn.createStatement()) {
                String[] queries = content.split(";");
                for (String query : queries) {
                    String cleanQuery = query.trim();
                    if (cleanQuery.isEmpty()) {
                        continue;
                    }
                    
                    // Skip database selection/creation statements that H2 doesn't support or need
                    if (cleanQuery.startsWith("DROP DATABASE") || 
                        cleanQuery.startsWith("CREATE DATABASE") || 
                        cleanQuery.toUpperCase().startsWith("USE ")) {
                        continue;
                    }
                    
                    try {
                        stmt.execute(cleanQuery);
                    } catch (SQLException ex) {
                        // Ignore drops that fail
                        if (!cleanQuery.toUpperCase().contains("DROP")) {
                            System.err.println("[DBConnection] H2 DDL/Seed execution warning: " + ex.getMessage() + " | Query: " + cleanQuery);
                        }
                    }
                }
                System.out.println("[DBConnection] Local H2 Database initialized and seeded successfully.");
            }
        } catch (IOException | SQLException e) {
            System.err.println("[DBConnection] H2 Initialization failed: " + e.getMessage());
        }
    }
}
