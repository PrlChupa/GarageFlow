package com.garageflow.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

/** Administrative operations on the whole database: wiping and backup. */
public class DatabaseMaintenance {
    /** Tables in an order that respects foreign keys: children first. */
    private static final List<String> TABLES_CHILDREN_FIRST = List.of(
            "payments", "inventory_transactions", "order_status_history", "repair_tasks", "repair_orders",
            "appointments", "vehicles", "parts", "service_items", "employees", "customers");
    private final DatabaseManager db;

    public DatabaseMaintenance(DatabaseManager db) {
        this.db = db;
    }

    /** Deletes all business data in one transaction and restarts id numbering. */
    public void clearAllData() {
        db.inTransaction(() -> {
            for (String table : TABLES_CHILDREN_FIRST) {
                db.execute(connection -> {
                    try (Statement statement = connection.createStatement()) {
                        return statement.executeUpdate("DELETE FROM " + table);
                    }
                });
            }
            db.execute(connection -> {
                try (Statement statement = connection.createStatement()) {
                    return statement.executeUpdate("DELETE FROM sqlite_sequence");
                }
            });
            return null;
        });
    }

    /** Writes a consistent copy of the database to the target file, replacing it if it exists. */
    public void backupTo(Path target) throws IOException {
        Files.deleteIfExists(target);
        db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("VACUUM INTO ?")) {
                statement.setString(1, target.toAbsolutePath().toString());
                return statement.execute();
            }
        });
    }
}
