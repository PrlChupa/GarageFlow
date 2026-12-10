package com.garageflow.database;

import com.garageflow.config.DatabaseConfig;
import com.garageflow.exception.DataAccessException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Supplier;

/**
 * Opens connections and runs transactions. While a transaction is active on a thread, every
 * repository call on that thread shares its connection.
 */
public class DatabaseManager {
    /** A piece of JDBC work. */
    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final DatabaseConfig config;
    private final ThreadLocal<Connection> transaction = new ThreadLocal<>();

    public DatabaseManager(DatabaseConfig config) {
        this.config = config;
    }

    public DatabaseConfig config() {
        return config;
    }

    private Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(config.jdbcUrl());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }

    public <T> T execute(SqlWork<T> work) {
        try {
            Connection active = transaction.get();
            if (active != null) {
                return work.run(active);
            }
            try (Connection connection = open()) {
                return work.run(connection);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Runs the work atomically: all changes are committed together or rolled back together.
     * Nested calls join the outer transaction. Synchronized so check-then-write rules cannot race.
     */
    public synchronized <T> T inTransaction(Supplier<T> work) {
        if (transaction.get() != null) {
            return work.get();
        }
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            transaction.set(connection);
            boolean committed = false;
            try {
                T result = work.get();
                connection.commit();
                committed = true;
                return result;
            } finally {
                transaction.remove();
                if (!committed) {
                    connection.rollback();
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private static DataAccessException translate(SQLException e) {
        String detail = String.valueOf(e.getMessage());
        String message;
        if (detail.contains("UNIQUE constraint")) {
            message = "A record with the same unique value already exists.";
        } else if (detail.contains("FOREIGN KEY constraint")) {
            message = "This record is linked to other records and cannot be changed or deleted.";
        } else {
            message = "The database operation failed. Details were written to the log file.";
        }
        return new DataAccessException(message, e);
    }
}
