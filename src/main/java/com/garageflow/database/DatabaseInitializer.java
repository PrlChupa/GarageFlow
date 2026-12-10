package com.garageflow.database;

import com.garageflow.exception.DataAccessException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.stream.Collectors;

/** Creates the schema and records its version. Safe to run on every start. */
public class DatabaseInitializer {
    private static final int SCHEMA_VERSION = 1;
    private final DatabaseManager db;

    public DatabaseInitializer(DatabaseManager db) {
        this.db = db;
    }

    /**
     * @return true if the database was newly created by this call
     * @throws DataAccessException if the file cannot be created, is corrupt or is from a newer version
     */
    public boolean initialize() {
        createParentDirectory(db.config().file());
        checkIntegrity();
        enableWriteAheadLog();
        return db.inTransaction(() -> {
            boolean fresh = !tableExists("app_meta");
            for (String sql : statements()) {
                db.execute(connection -> {
                    try (Statement statement = connection.createStatement()) {
                        return statement.execute(sql);
                    }
                });
            }
            checkVersion(fresh);
            return fresh;
        });
    }

    private static void createParentDirectory(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new DataAccessException("The data folder could not be created.", e);
        }
    }

    private void checkIntegrity() {
        String result = db.execute(connection -> {
            try (Statement statement = connection.createStatement();
                    ResultSet rs = statement.executeQuery("PRAGMA quick_check")) {
                return rs.next() ? rs.getString(1) : "no result";
            }
        });
        if (!"ok".equalsIgnoreCase(result)) {
            throw new DataAccessException("The database file is damaged.", new SQLException(result));
        }
    }

    /** WAL lets background readers work while a transaction writes. The setting is stored in the file. */
    private void enableWriteAheadLog() {
        db.execute(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.execute("PRAGMA journal_mode = WAL");
            }
        });
    }

    private boolean tableExists(String name) {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
                statement.setString(1, name);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    /** Future schema changes add migration steps here, keyed on the stored version. */
    private void checkVersion(boolean fresh) {
        db.execute(connection -> {
            if (fresh) {
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO app_meta (meta_key, meta_value) VALUES ('schema_version', ?)")) {
                    insert.setString(1, String.valueOf(SCHEMA_VERSION));
                    return insert.executeUpdate();
                }
            }
            try (Statement statement = connection.createStatement();
                    ResultSet rs = statement.executeQuery(
                            "SELECT meta_value FROM app_meta WHERE meta_key = 'schema_version'")) {
                if (!rs.next() || Integer.parseInt(rs.getString(1)) != SCHEMA_VERSION) {
                    throw new SQLException("Unsupported database schema version");
                }
                return 0;
            }
        });
    }

    private static String[] statements() {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql is missing from the application");
            }
            String script = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.stripLeading().startsWith("--"))
                    .collect(Collectors.joining("\n"));
            return Arrays.stream(script.split(";")).filter(s -> !s.isBlank()).toArray(String[]::new);
        } catch (IOException e) {
            throw new DataAccessException("The database schema could not be read.", e);
        }
    }
}
