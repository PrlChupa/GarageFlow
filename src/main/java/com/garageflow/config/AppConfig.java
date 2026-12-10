package com.garageflow.config;

import java.nio.file.Path;
import java.time.LocalTime;

/** Application wide constants. Change these to adapt the system to another workshop. */
public final class AppConfig {
    public static final String APP_NAME = "GarageFlow Auto Service Management System";
    public static final String CURRENCY_SYMBOL = "$";
    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSING_TIME = LocalTime.of(19, 0);
    /**
     * Folder for the database and log. It does not depend on the directory the app is started from:
     * <ul>
     *   <li>system property {@code garageflow.home} wins if set;</li>
     *   <li>when running from a JAR the folder is {@code data} next to the JAR (or next to the project
     *       folder when the JAR sits in {@code target}, so that {@code mvn clean} never deletes user data);</li>
     *   <li>otherwise (IDE) {@code data} under the current directory.</li>
     * </ul>
     */
    public static final Path DATA_DIR = resolveDataDir();
    public static final Path DATABASE_FILE = DATA_DIR.resolve("garageflow.db");
    public static final Path LOG_FILE = DATA_DIR.resolve("garageflow.log");

    private AppConfig() {
    }

    private static Path resolveDataDir() {
        String override = System.getProperty("garageflow.home");
        if (override != null && !override.isBlank()) {
            return Path.of(override).toAbsolutePath().normalize();
        }
        try {
            java.net.URL location = AppConfig.class.getProtectionDomain().getCodeSource().getLocation();
            Path source = Path.of(location.toURI());
            if (source.toString().endsWith(".jar")) {
                Path folder = source.toAbsolutePath().getParent();
                if (folder != null && "target".equals(String.valueOf(folder.getFileName())) && folder.getParent() != null) {
                    folder = folder.getParent();
                }
                if (folder != null) {
                    return folder.resolve("data");
                }
            }
        } catch (java.net.URISyntaxException | RuntimeException e) {
            // fall through to the current directory
        }
        return Path.of("data").toAbsolutePath().normalize();
    }
}
