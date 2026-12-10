package com.garageflow.ui.panels;

import com.garageflow.config.AppConfig;
import com.garageflow.config.AppContext;
import com.garageflow.exception.FileOperationException;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.BackgroundTask;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.RoundedPanel;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.components.Ui;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Database information, demo data reset, backup and application information. */
public class SettingsPanel extends BasePage {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final JPanel infoHolder = new JPanel(new BorderLayout());

    public SettingsPanel(AppContext ctx) {
        this.ctx = ctx;
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(card("Database", infoHolder));
        column.add(javax.swing.Box.createVerticalStrut(12));
        column.add(card("Data", demoControls()));
        column.add(javax.swing.Box.createVerticalStrut(12));
        column.add(card("Backup", backupControls()));
        column.add(javax.swing.Box.createVerticalStrut(12));
        column.add(card("Web server (order tracking)", webControls()));
        column.add(javax.swing.Box.createVerticalStrut(12));
        column.add(card("About", Ui.infoGrid("Application", AppConfig.APP_NAME, "Version", "1.0.0",
                "Java", System.getProperty("java.version"), "Currency", AppConfig.CURRENCY_SYMBOL,
                "Working hours", AppConfig.OPENING_TIME + " - " + AppConfig.CLOSING_TIME)));
        add(column, BorderLayout.NORTH);
        infoHolder.setOpaque(false);
    }

    private static RoundedPanel card(String title, javax.swing.JComponent body) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
        card.add(Ui.heading(title), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel demoControls() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JLabel text = new JLabel("<html>The database starts empty: only real customers, vehicles and orders are stored. "
                + "Use the button below to wipe everything, for example after testing.</html>");
        text.setFont(Theme.BASE);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        AppButton clear = new AppButton("Delete all data", AppButton.Style.DANGER);
        clear.addActionListener(e -> {
            if (ErrorHandler.confirm(this, "This permanently deletes ALL customers, orders, payments and stock.\n"
                    + "Make a backup first if you may need the data. Delete everything?", "Delete all data")) {
                BackgroundTask.run(this, () -> {
                    ctx.demoData().clearAll();
                    return Boolean.TRUE;
                }, done -> Notifications.success("All data deleted. The database is empty."));
            }
        });
        buttons.add(clear);
        panel.add(text, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel webControls() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JLabel text = new JLabel();
        text.setFont(Theme.BASE);
        AppButton toggle = new AppButton("Start web server", AppButton.Style.PRIMARY);
        Runnable update = () -> {
            var server = ctx.webServer();
            var cfg = com.garageflow.server.ServerConfig.load();
            if (server.isRunning()) {
                text.setText("<html>Running. Customers: <b>http://localhost:" + server.port() + "/</b><br>Staff: <b>http://localhost:"
                        + server.port() + "/staff</b> (user <b>" + cfg.staffUser() + "</b>, password in <b>"
                        + AppConfig.DATA_DIR.resolve("server.properties") + "</b>)</html>");
                toggle.setText("Stop web server");
            } else {
                text.setText("<html>Lets customers see the stage of their order in a browser (order number + last digits of the phone) "
                        + "and gives staff a live list of orders on port " + cfg.port() + ".</html>");
                toggle.setText("Start web server");
            }
        };
        toggle.addActionListener(e -> {
            try {
                if (ctx.webServer().isRunning()) {
                    ctx.webServer().stop();
                } else {
                    ctx.webServer().start();
                }
            } catch (IOException | RuntimeException ex) {
                ErrorHandler.show(this, new FileOperationException("The web server could not start: " + ex.getMessage()
                        + " (is the port already in use?)", ex));
            }
            update.run();
        });
        update.run();
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(toggle);
        panel.add(text, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel backupControls() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JLabel text = new JLabel("<html>Saves a consistent copy of the whole database to a file of your choice.</html>");
        text.setFont(Theme.BASE);
        AppButton backup = new AppButton("Back up database...");
        backup.addActionListener(e -> backup());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(backup);
        panel.add(text, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void backup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Back up database");
        chooser.setFileFilter(new FileNameExtensionFilter("SQLite database (*.db)", "db"));
        chooser.setSelectedFile(new java.io.File("garageflow-backup-" + java.time.LocalDate.now() + ".db"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        BackgroundTask.run(this, () -> {
            try {
                ctx.maintenance().backupTo(target);
                return target;
            } catch (IOException e) {
                throw new FileOperationException("The backup could not be written to " + target + ".", e);
            }
        }, saved -> Notifications.success("Backup saved to " + saved));
    }

    @Override
    public String title() {
        return "Settings";
    }

    @Override
    public void refresh() {
        Path db = ctx.database().config().file().toAbsolutePath();
        BackgroundTask.run(this, () -> {
            try {
                return Files.exists(db) ? Files.size(db) / 1024 + " KB" : "not created yet";
            } catch (IOException e) {
                return "unknown";
            }
        }, size -> {
            infoHolder.removeAll();
            infoHolder.add(Ui.infoGrid("Database file", db.toString(), "Size", size,
                    "Log file", AppConfig.LOG_FILE.toAbsolutePath().toString(), "Engine", "SQLite via JDBC"),
                    BorderLayout.CENTER);
            infoHolder.revalidate();
            infoHolder.repaint();
        });
    }
}
