package com.garageflow.server;

import com.garageflow.config.AppConfig;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Web server settings. Sources, strongest first: system properties ({@code garageflow.server.port},
 * {@code .host}, {@code .user}, {@code .password}), environment ({@code GARAGEFLOW_PORT}, {@code GARAGEFLOW_HOST},
 * {@code GARAGEFLOW_USER}, {@code GARAGEFLOW_PASSWORD}), then {@code data/server.properties}.
 * When no staff password is configured a random one is generated once and saved in that file.
 */
public record ServerConfig(String host, int port, String staffUser, String staffPassword) {
    private static final Logger LOG = Logger.getLogger(ServerConfig.class.getName());
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public static ServerConfig load() {
        return load(AppConfig.DATA_DIR.resolve("server.properties"));
    }

    public static ServerConfig load(Path file) {
        Properties saved = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                saved.load(in);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Cannot read " + file, e);
            }
        }
        String host = pick("host", "GARAGEFLOW_HOST", saved, "0.0.0.0");
        int port = parsePort(pick("port", "GARAGEFLOW_PORT", saved, "8080"));
        String user = pick("user", "GARAGEFLOW_USER", saved, "admin");
        String password = pick("password", "GARAGEFLOW_PASSWORD", saved, "");
        if (password.isBlank()) {
            password = randomPassword();
            saved.setProperty("password", password);
            try {
                Files.createDirectories(file.toAbsolutePath().getParent());
                try (OutputStream out = Files.newOutputStream(file)) {
                    saved.store(out, "GarageFlow web server. Change the password here or via -Dgarageflow.server.password");
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Cannot save a generated password to " + file, e);
            }
        }
        return new ServerConfig(host, port, user, password);
    }

    private static String pick(String key, String env, Properties saved, String fallback) {
        String value = System.getProperty("garageflow.server." + key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        if (value == null || value.isBlank()) {
            value = saved.getProperty(key);
        }
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static int parsePort(String text) {
        try {
            int port = Integer.parseInt(text);
            if (port >= 0 && port <= 65535) {
                return port;
            }
        } catch (NumberFormatException e) {
            // fall through
        }
        throw new IllegalArgumentException("Invalid server port: " + text);
    }

    private static String randomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
