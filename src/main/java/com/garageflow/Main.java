package com.garageflow;

import com.garageflow.config.AppConfig;
import com.garageflow.config.AppContext;
import com.garageflow.config.DatabaseConfig;
import com.garageflow.server.ServerConfig;
import com.garageflow.ui.MainFrame;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Theme;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Application entry point. */
public final class Main {
    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
    }

    /**
     * Usage: {@code java -jar garageflow.jar} starts the desktop app;
     * {@code --web} also starts the web server; {@code --server} runs only the web server (no window).
     */
    public static void main(String[] args) {
        Locale.setDefault(Locale.ENGLISH);
        List<String> flags = Arrays.asList(args);
        if (flags.contains("--server")) {
            runHeadless();
            return;
        }
        setUpLogging();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            LOG.log(Level.SEVERE, "Uncaught error in " + thread.getName(), error);
            SwingUtilities.invokeLater(() -> ErrorHandler.show(null, error));
        });
        AppContext context;
        try {
            context = new AppContext(DatabaseConfig.production(), Clock.systemDefaultZone());
            context.initialize(false);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Startup failed", e);
            JOptionPane.showMessageDialog(null, "GarageFlow could not open its database.\n" + ErrorHandler.userMessage(e)
                    + "\n\nIf the file data/garageflow.db is damaged, move it away and start again\n"
                    + "(a new database with demo data will be created).", "Cannot start", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        AppContext ready = context;
        if (flags.contains("--web")) {
            try {
                ready.webServer().start();
                printWebInfo(ready);
            } catch (IOException | RuntimeException e) {
                LOG.log(Level.SEVERE, "Web server could not start", e);
            }
        }
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame(ready).setVisible(true);
        });
    }

    /** Server-only mode for a workshop PC or a small server: no window, runs until stopped. */
    private static void runHeadless() {
        System.setProperty("java.awt.headless", "true");
        setUpLogging();
        try {
            AppContext context = new AppContext(DatabaseConfig.production(), Clock.systemDefaultZone());
            context.initialize(false);
            context.webServer().start();
            printWebInfo(context);
            Runtime.getRuntime().addShutdownHook(new Thread(context.webServer()::stop));
            Thread.currentThread().join();
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, "Server failed to start", e);
            System.err.println("GarageFlow server failed to start: " + ErrorHandler.userMessage(e));
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void printWebInfo(AppContext context) {
        ServerConfig cfg = ServerConfig.load();
        int port = context.webServer().port();
        System.out.println("GarageFlow web server is running.");
        System.out.println("  Customers:  http://localhost:" + port + "/");
        System.out.println("  Staff:      http://localhost:" + port + "/staff   (user: " + cfg.staffUser()
                + ", password: " + cfg.staffPassword() + ")");
    }

    private static void setUpLogging() {
        try {
            Files.createDirectories(AppConfig.DATA_DIR);
            FileHandler handler = new FileHandler(AppConfig.LOG_FILE.toString(), 1_000_000, 3, true);
            handler.setFormatter(new SimpleFormatter());
            Logger.getLogger("").addHandler(handler);
        } catch (IOException | SecurityException e) {
            LOG.log(Level.WARNING, "File logging is not available, using the console only", e);
        }
    }
}
