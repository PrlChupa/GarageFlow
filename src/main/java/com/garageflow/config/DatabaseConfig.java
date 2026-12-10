package com.garageflow.config;

import java.nio.file.Path;

/** Location of one SQLite database, so tests can use a temporary file. */
public record DatabaseConfig(Path file) {
    public static DatabaseConfig production() {
        return new DatabaseConfig(AppConfig.DATABASE_FILE);
    }

    public String jdbcUrl() {
        return "jdbc:sqlite:" + file.toAbsolutePath();
    }
}
