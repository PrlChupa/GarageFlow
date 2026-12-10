package com.garageflow.config;
import java.nio.file.Path;
public record DatabaseConfig(Path file) {
    public static DatabaseConfig production() {
        return new DatabaseConfig(AppConfig.DATABASE_FILE);
    }
    public String jdbcUrl() {
        return "jdbc:sqlite:" + file.toAbsolutePath();
    }
}
