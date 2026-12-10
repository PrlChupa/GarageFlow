package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Appointment;
import com.garageflow.model.Part;
import com.garageflow.model.enums.AppointmentStatus;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.repository.StatisticsRepository.ServiceStat;
import com.garageflow.service.ReportService.DashboardData;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.BackgroundTask;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.RoundedPanel;
import com.garageflow.ui.components.StatCard;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.components.Ui;
import com.garageflow.util.CurrencyUtils;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

/** Overview page: key figures, three charts built from database data, alerts and today's agenda. */
public class DashboardPanel extends BasePage {
    private static final long serialVersionUID = 1L;
    private static final Color[] STATUS_COLORS = {
        new Color(0x60A5FA), new Color(0xA78BFA), new Color(0xFBBF24),
        new Color(0x3B82F6), new Color(0x22C55E), new Color(0x7A8696)};
    private final transient AppContext ctx;
    private final StatCard revenue = new StatCard("Total revenue", Theme.SUCCESS);
    private final StatCard orders = new StatCard("Repair orders", Theme.ACCENT);
    private final StatCard active = new StatCard("Active orders", Theme.WARNING);
    private final StatCard completed = new StatCard("Completed repairs", Theme.SUCCESS);
    private final StatCard customers = new StatCard("Customers", Theme.ACCENT);
    private final StatCard vehicles = new StatCard("Vehicles", Theme.ACCENT);
    private final StatCard lowStock = new StatCard("Low-stock parts", Theme.DANGER);
    private final StatCard today = new StatCard("Today's appointments", Theme.WARNING);
    private final JPanel revenueChartHolder = new JPanel(new BorderLayout());
    private final JPanel statusChartHolder = new JPanel(new BorderLayout());
    private final JPanel servicesChartHolder = new JPanel(new BorderLayout());
    private final EntityTable<Part> lowStockTable = new EntityTable<>(List.of(
            Column.<Part>text("Part", Part::getName),
            Column.<Part>of("In stock", Integer.class, Part::getQuantity),
            Column.<Part>of("Min", Integer.class, Part::getMinimumStock)), p -> Theme.DANGER);
    private final EntityTable<Appointment> todayTable = new EntityTable<>(List.of(
            Column.<Appointment>text("Time", a -> a.getStart().toLocalTime().toString()),
            Column.<Appointment>text("Customer", Appointment::getCustomerName),
            Column.<Appointment>text("Mechanic", Appointment::getMechanicName),
            Column.<Appointment>of("Status", AppointmentStatus.class, Appointment::getStatus)));
    private final RoundedPanel revenueCard = new RoundedPanel(new BorderLayout(0, 6));
    private int days = 30;

    public DashboardPanel(AppContext ctx) {
        this.ctx = ctx;
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(2, 4, 12, 12));
        cards.setOpaque(false);
        for (StatCard card : List.of(revenue, orders, active, completed, customers, vehicles, lowStock, today)) {
            cards.add(card);
        }
        add(content, 0, 0, 3, 1, 0, cards);
        add(content, 0, 1, 2, 1, 0.66, chartCard(null, revenueChartHolder, revenueCard));
        add(content, 2, 1, 1, 1, 0.34, chartCard("Repair orders by status", statusChartHolder, new RoundedPanel(new BorderLayout(0, 6))));
        add(content, 0, 2, 1, 1, 0.33, chartCard("Most performed services", servicesChartHolder, new RoundedPanel(new BorderLayout(0, 6))));
        add(content, 1, 2, 1, 1, 0.33, tableCard("Low-stock alerts", lowStockTable));
        add(content, 2, 2, 1, 1, 0.34, tableCard("Today's appointments", todayTable));
        buildRevenueHeader();
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private static void add(JPanel parent, int x, int y, int width, int height, double weight, JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = width;
        c.gridheight = height;
        c.weightx = weight == 0 ? 1 : weight;
        c.weighty = 0;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, x == 0 ? 0 : 6, 12, x + width >= 3 ? 0 : 6);
        parent.add(component, c);
    }

    private RoundedPanel chartCard(String title, JPanel holder, RoundedPanel card) {
        holder.setOpaque(false);
        holder.setPreferredSize(new Dimension(300, 250));
        if (title != null) {
            card.add(Ui.heading(title), BorderLayout.NORTH);
        }
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel tableCard(String title, EntityTable<?> table) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6));
        card.add(Ui.heading(title), BorderLayout.NORTH);
        table.setPreferredSize(new Dimension(300, 250));
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private void buildRevenueHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel titles = new JPanel(new BorderLayout());
        titles.setOpaque(false);
        titles.add(Ui.heading("Revenue per day"), BorderLayout.NORTH);
        JLabel note = new JLabel("Money received from customers (payments) on each day");
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.MUTED);
        titles.add(note, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.WEST);
        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        toggles.setOpaque(false);
        AppButton seven = new AppButton("7 days");
        AppButton thirty = new AppButton("30 days", AppButton.Style.PRIMARY);
        seven.addActionListener(e -> {
            days = 7;
            refresh();
        });
        thirty.addActionListener(e -> {
            days = 30;
            refresh();
        });
        toggles.add(seven);
        toggles.add(thirty);
        header.add(toggles, BorderLayout.EAST);
        revenueCard.add(header, BorderLayout.NORTH);
    }

    @Override
    public String title() {
        return "Dashboard";
    }

    @Override
    public void refresh() {
        int range = days;
        BackgroundTask.run(this, () -> ctx.reports().dashboard(range), this::show);
    }

    private void show(DashboardData data) {
        revenue.set(CurrencyUtils.format(data.totalRevenue()), "All payments received");
        orders.set(String.valueOf(data.totalOrders()), "Since the workshop started");
        active.set(String.valueOf(data.activeOrders()), "New, diagnosis, waiting, in progress");
        completed.set(String.valueOf(data.completedOrders()), "Finished repairs");
        customers.set(String.valueOf(data.customers()), "Registered customers");
        vehicles.set(String.valueOf(data.vehicles()), "Vehicles on file");
        lowStock.set(String.valueOf(data.lowStockParts().size()), data.lowStockParts().isEmpty() ? "Stock is healthy" : "Reorder needed");
        today.set(String.valueOf(data.todaysAppointments().size()), "Excluding cancelled");
        lowStockTable.setRows(data.lowStockParts());
        todayTable.setRows(data.todaysAppointments());
        replace(revenueChartHolder, revenueChart(data.revenueByDay()));
        replace(statusChartHolder, statusChart(data.ordersByStatus()));
        replace(servicesChartHolder, servicesChart(data.topServices()));
    }

    private static void replace(JPanel holder, JComponent chart) {
        holder.removeAll();
        holder.add(chart, BorderLayout.CENTER);
        holder.revalidate();
        holder.repaint();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ChartPanel revenueChart(Map<LocalDate, java.math.BigDecimal> byDay) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        DateTimeFormatter format = DateTimeFormatter.ofPattern(days <= 7 ? "EEE d" : "d MMM", java.util.Locale.ENGLISH);
        byDay.forEach((day, amount) -> dataset.addValue(amount.doubleValue(), "Revenue", day.format(format)));
        JFreeChart chart = ChartFactory.createBarChart(null, null, null, dataset, PlotOrientation.VERTICAL, false, true, false);
        styleCategoryChart(chart, Theme.ACCENT, 100.0);
        chart.getCategoryPlot().getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        return new ChartPanel(chart);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ChartPanel servicesChart(List<ServiceStat> stats) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (ServiceStat stat : stats) {
            dataset.addValue(stat.timesPerformed(), "Times performed", abbreviate(stat.name()));
        }
        JFreeChart chart = ChartFactory.createBarChart(null, null, null, dataset, PlotOrientation.HORIZONTAL, false, true, false);
        styleCategoryChart(chart, new Color(0x8B5CF6), 3.0);
        return new ChartPanel(chart);
    }

    private static String abbreviate(String text) {
        return text.length() > 22 ? text.substring(0, 21) + "..." : text;
    }

    /** @param minRange smallest visible value range, so an empty chart shows a sensible 0..N axis instead of 1E-9 */
    private static void styleCategoryChart(JFreeChart chart, Color color, double minRange) {
        chart.setBackgroundPaint(Theme.CARD);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Theme.CARD);
        plot.setRangeGridlinePaint(Theme.BORDER);
        org.jfree.chart.axis.NumberAxis range = (org.jfree.chart.axis.NumberAxis) plot.getRangeAxis();
        range.setAutoRangeIncludesZero(true);
        range.setAutoRangeMinimumSize(minRange);
        range.setLowerBound(0);
        for (org.jfree.chart.axis.Axis axis : new org.jfree.chart.axis.Axis[] {plot.getDomainAxis(), range}) {
            axis.setTickLabelPaint(Theme.MUTED);
            axis.setAxisLinePaint(Theme.BORDER);
            axis.setTickMarkPaint(Theme.BORDER);
        }
        plot.setOutlineVisible(false);
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, color);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.12);
        plot.getDomainAxis().setTickLabelFont(Theme.SMALL);
        plot.getRangeAxis().setTickLabelFont(Theme.SMALL);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ChartPanel statusChart(Map<OrderStatus, Long> byStatus) {
        DefaultPieDataset dataset = new DefaultPieDataset();
        for (OrderStatus status : OrderStatus.values()) {
            long count = byStatus.getOrDefault(status, 0L);
            if (count > 0) {
                dataset.setValue(status.label(), count);
            }
        }
        JFreeChart chart = ChartFactory.createPieChart(null, dataset, true, true, false);
        chart.setBackgroundPaint(Theme.CARD);
        chart.getLegend().setBackgroundPaint(Theme.CARD);
        chart.getLegend().setItemPaint(Theme.TEXT);
        PiePlot plot = (PiePlot) chart.getPlot();
        plot.setBackgroundPaint(Theme.CARD);
        plot.setNoDataMessagePaint(Theme.MUTED);
        plot.setSectionOutlinesVisible(false);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setNoDataMessage("No repair orders yet");
        plot.setLabelGenerator(null);
        for (OrderStatus status : OrderStatus.values()) {
            plot.setSectionPaint(status.label(), STATUS_COLORS[status.ordinal()]);
        }
        return new ChartPanel(chart);
    }
}
