package com.garageflow.ui;

import com.garageflow.config.AppConfig;
import com.garageflow.config.AppContext;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.BackgroundTask;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.SidebarButton;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.panels.AppointmentsPanel;
import com.garageflow.ui.panels.BasePage;
import com.garageflow.ui.panels.CustomersPanel;
import com.garageflow.ui.panels.DashboardPanel;
import com.garageflow.ui.panels.EmployeesPanel;
import com.garageflow.ui.panels.InventoryPanel;
import com.garageflow.ui.panels.PaymentsPanel;
import com.garageflow.ui.panels.RepairOrdersPanel;
import com.garageflow.ui.panels.ReportsPanel;
import com.garageflow.ui.panels.ServicesPanel;
import com.garageflow.ui.panels.SettingsPanel;
import com.garageflow.ui.panels.VehiclesPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** The application window: sidebar navigation, top bar with search and alerts, and the page area. */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final Map<String, BasePage> pages = new LinkedHashMap<>();
    private final Map<String, SidebarButton> navigation = new LinkedHashMap<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel pageArea = new JPanel(cards);
    private final JLabel pageTitle = new JLabel();
    private final JTextField search = new JTextField(22);
    private final AppButton alerts = new AppButton("Low stock: 0");
    private final JLabel status = new JLabel(" ");
    private final Timer statusTimer = new Timer(6000, e -> status.setText(" "));
    private final Timer searchTimer = new Timer(250, e -> applySearch());
    /** Reloads the orders and the dashboard every 5 s, so changes made through the web server show up here too. */
    private final Timer autoRefresh = new Timer(5000, e -> autoRefresh());
    private BasePage current;
    private InventoryPanel inventoryPanel;

    public MainFrame(AppContext ctx) {
        super(AppConfig.APP_NAME);
        this.ctx = ctx;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1366, screen.width - 20), Math.min(800, screen.height - 40));
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BACKGROUND);
        buildPages();
        add(buildSidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.BACKGROUND);
        right.add(buildTopBar(), BorderLayout.NORTH);
        right.add(pageArea, BorderLayout.CENTER);
        right.add(buildStatusBar(), BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);
        Notifications.setSink(this::showStatus);
        searchTimer.setRepeats(false);
        ctx.notifier().addListener(() -> SwingUtilities.invokeLater(this::onDataChanged));
        navigate("Dashboard");
        refreshAlerts();
        autoRefresh.start();
    }

    private void autoRefresh() {
        boolean dialogOpen = java.util.Arrays.stream(getOwnedWindows()).anyMatch(java.awt.Window::isShowing);
        if (current == null || dialogOpen || !isShowing()) {
            return;
        }
        if (current == pages.get("Repair Orders") || current == pages.get("Dashboard")) {
            current.refresh();
            if (current.supportsSearch() && !search.getText().isBlank()) {
                current.search(search.getText());
            }
        }
    }

    private void buildPages() {
        inventoryPanel = new InventoryPanel(ctx);
        pages.put("Dashboard", new DashboardPanel(ctx));
        pages.put("Repair Orders", new RepairOrdersPanel(ctx));
        pages.put("Appointments", new AppointmentsPanel(ctx));
        pages.put("Customers", new CustomersPanel(ctx));
        pages.put("Vehicles", new VehiclesPanel(ctx));
        pages.put("Employees", new EmployeesPanel(ctx));
        pages.put("Services", new ServicesPanel(ctx));
        pages.put("Inventory", inventoryPanel);
        pages.put("Payments", new PaymentsPanel(ctx));
        pages.put("Reports", new ReportsPanel(ctx));
        pages.put("Settings", new SettingsPanel(ctx));
        pages.forEach((name, page) -> pageArea.add(page, name));
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(220, 0));
        JLabel logo = new JLabel("GarageFlow");
        logo.setFont(Theme.BASE.deriveFont(java.awt.Font.BOLD, 22f));
        logo.setForeground(Color.WHITE);
        logo.setBorder(BorderFactory.createEmptyBorder(22, 24, 2, 8));
        JLabel tagline = new JLabel("Auto service management");
        tagline.setFont(Theme.SMALL);
        tagline.setForeground(Theme.SIDEBAR_TEXT);
        tagline.setBorder(BorderFactory.createEmptyBorder(0, 24, 22, 8));
        sidebar.add(left(logo));
        sidebar.add(left(tagline));
        for (String name : pages.keySet()) {
            SidebarButton button = new SidebarButton(name);
            button.addActionListener(e -> navigate(name));
            navigation.put(name, button);
            sidebar.add(button);
        }
        return sidebar;
    }

    private static JLabel left(JLabel label) {
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        pageTitle.setFont(Theme.TITLE);
        pageTitle.setForeground(Theme.TEXT);
        search.setFont(Theme.BASE);
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                searchTimer.restart();
            }
        });
        alerts.addActionListener(e -> {
            navigate("Inventory");
            inventoryPanel.showLowStockOnly();
        });
        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)));
        date.setFont(Theme.BASE);
        date.setForeground(Theme.MUTED);
        AppButton settings = new AppButton("Settings");
        settings.addActionListener(e -> navigate("Settings"));
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        tools.setOpaque(false);
        tools.add(search);
        tools.add(alerts);
        tools.add(date);
        tools.add(settings);
        bar.add(pageTitle, BorderLayout.WEST);
        bar.add(tools, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), BorderFactory.createEmptyBorder(6, 20, 6, 20)));
        status.setFont(Theme.BASE);
        bar.add(status, BorderLayout.CENTER);
        statusTimer.setRepeats(false);
        return bar;
    }

    private void showStatus(String message, boolean error) {
        status.setForeground(error ? Theme.DANGER : Theme.SUCCESS);
        status.setText((error ? "Error: " : "Done: ") + message);
        statusTimer.restart();
    }

    private void navigate(String name) {
        current = pages.get(name);
        cards.show(pageArea, name);
        navigation.forEach((key, button) -> button.setSelectedPage(key.equals(name)));
        pageTitle.setText(current.title());
        search.setText("");
        search.setEnabled(current.supportsSearch());
        search.setToolTipText(current.supportsSearch() ? "Type to filter this page" : "This page has no searchable list");
        current.refresh();
    }

    private void applySearch() {
        if (current != null && current.supportsSearch()) {
            current.search(search.getText());
        }
    }

    private void onDataChanged() {
        if (current != null) {
            current.refresh();
        }
        refreshAlerts();
    }

    private void refreshAlerts() {
        BackgroundTask.run(this, () -> ctx.inventory().findLowStock().size(), count -> {
            alerts.setText("Low stock: " + count);
            alerts.setForeground(count > 0 ? Theme.DANGER : Theme.TEXT);
            alerts.setToolTipText(count > 0 ? "Click to list parts that need reordering" : "All parts are above their minimum");
        });
    }
}
