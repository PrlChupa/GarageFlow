package com.garageflow.service;

import com.garageflow.model.Appointment;
import com.garageflow.model.Part;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.report.Report;
import com.garageflow.report.ReportType;
import com.garageflow.repository.CrudRepository;
import com.garageflow.repository.StatisticsRepository;
import com.garageflow.repository.StatisticsRepository.ServiceStat;
import com.garageflow.model.Customer;
import com.garageflow.model.Vehicle;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.DateUtils;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the dashboard figures and all reports from aggregate queries. */
public class ReportService {
    private static final LocalDate BEGINNING = LocalDate.of(1900, 1, 1);

    /** Everything the dashboard shows. */
    public record DashboardData(BigDecimal totalRevenue, long totalOrders, long activeOrders, long completedOrders,
            long customers, long vehicles, List<Part> lowStockParts, List<Appointment> todaysAppointments,
            Map<LocalDate, BigDecimal> revenueByDay, Map<OrderStatus, Long> ordersByStatus,
            List<ServiceStat> topServices) {
    }

    private final StatisticsRepository statistics;
    private final CrudRepository<Customer, Long> customers;
    private final CrudRepository<Vehicle, Long> vehicles;
    private final InventoryService inventory;
    private final AppointmentService appointments;
    private final Clock clock;

    public ReportService(StatisticsRepository statistics,
            CrudRepository<Customer, Long> customers, CrudRepository<Vehicle, Long> vehicles,
            InventoryService inventory, AppointmentService appointments, Clock clock) {
        this.statistics = statistics;
        this.customers = customers;
        this.vehicles = vehicles;
        this.inventory = inventory;
        this.appointments = appointments;
        this.clock = clock;
    }

    /** @param days length of the revenue chart, counting back from today */
    public DashboardData dashboard(int days) {
        LocalDate today = LocalDate.now(clock);
        Map<OrderStatus, Long> byStatus = statistics.ordersByStatus(BEGINNING, today.plusDays(1));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long active = byStatus.entrySet().stream().filter(e -> e.getKey().isActive()).mapToLong(Map.Entry::getValue).sum();
        Map<LocalDate, BigDecimal> revenue = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> actual = statistics.revenueByDay(today.minusDays(days - 1L), today);
        for (int i = days - 1; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            revenue.put(day, actual.getOrDefault(day, BigDecimal.ZERO));
        }
        List<ServiceStat> top = statistics.servicesPerformed(BEGINNING, today).stream().limit(6).toList();
        return new DashboardData(statistics.totalRevenue(), total, active,
                byStatus.getOrDefault(OrderStatus.COMPLETED, 0L), customers.count(), vehicles.count(),
                inventory.findLowStock(), appointments.todays(), revenue, byStatus, top);
    }

    public Report generate(ReportType type, LocalDate from, LocalDate to) {
        if (type.isDateFiltered()) {
            DateUtils.requireOrder(from, to);
        }
        return switch (type) {
            case REVENUE -> revenue(from, to);
            case ORDERS_BY_STATUS -> ordersByStatus(from, to);
            case SERVICES_PERFORMED -> servicesPerformed(from, to);
            case PARTS_INVENTORY -> partsInventory();
            case LOW_STOCK -> lowStock();
            case MECHANIC_WORKLOAD -> mechanicWorkload();
            case CUSTOMER_STATISTICS -> customerStatistics();
        };
    }

    private Report revenue(LocalDate from, LocalDate to) {
        Map<LocalDate, BigDecimal> byDay = statistics.revenueByDay(from, to);
        List<List<String>> rows = new ArrayList<>();
        byDay.forEach((day, amount) -> rows.add(List.of(DateUtils.format(day), CurrencyUtils.format(amount))));
        BigDecimal sum = byDay.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        rows.add(List.of("TOTAL", CurrencyUtils.format(sum)));
        return new Report("Revenue " + DateUtils.format(from) + " to " + DateUtils.format(to),
                List.of("Date", "Payments received"), rows);
    }

    private Report ordersByStatus(LocalDate from, LocalDate to) {
        Map<OrderStatus, Long> byStatus = statistics.ordersByStatus(from, to);
        List<List<String>> rows = new ArrayList<>();
        for (OrderStatus status : OrderStatus.values()) {
            rows.add(List.of(status.label(), String.valueOf(byStatus.getOrDefault(status, 0L))));
        }
        long sum = byStatus.values().stream().mapToLong(Long::longValue).sum();
        rows.add(List.of("TOTAL", String.valueOf(sum)));
        return new Report("Repair orders by status, created " + DateUtils.format(from) + " to " + DateUtils.format(to),
                List.of("Status", "Orders"), rows);
    }

    private Report servicesPerformed(LocalDate from, LocalDate to) {
        List<List<String>> rows = statistics.servicesPerformed(from, to).stream()
                .map(s -> List.of(s.name(), String.valueOf(s.timesPerformed()), CurrencyUtils.format(s.revenue())))
                .toList();
        return new Report("Services performed, orders created " + DateUtils.format(from) + " to " + DateUtils.format(to),
                List.of("Service", "Times performed", "Revenue"), rows);
    }

    private Report partsInventory() {
        List<List<String>> rows = new ArrayList<>(inventory.findAll().stream()
                .map(p -> List.of(p.getSku(), p.getName(), p.getCategory(), String.valueOf(p.getQuantity()),
                        String.valueOf(p.getMinimumStock()), CurrencyUtils.format(p.getPurchasePrice()),
                        CurrencyUtils.format(p.stockValue())))
                .toList());
        rows.add(List.of("", "TOTAL VALUE", "", "", "", "", CurrencyUtils.format(inventory.inventoryValue())));
        return new Report("Parts inventory",
                List.of("SKU", "Name", "Category", "In stock", "Minimum", "Purchase price", "Stock value"), rows);
    }

    private Report lowStock() {
        List<List<String>> rows = inventory.findLowStock().stream()
                .map(p -> List.of(p.getSku(), p.getName(), p.getSupplier() == null ? "" : p.getSupplier(),
                        String.valueOf(p.getQuantity()), String.valueOf(p.getMinimumStock()),
                        String.valueOf(Math.max(0, p.getMinimumStock() * 2 - p.getQuantity()))))
                .toList();
        return new Report("Low-stock report", List.of("SKU", "Name", "Supplier", "In stock", "Minimum", "Suggested order"), rows);
    }

    private Report mechanicWorkload() {
        List<List<String>> rows = statistics.mechanicWorkload().stream()
                .map(m -> List.of(m.name(), String.valueOf(m.activeOrders()), String.valueOf(m.completedOrders()),
                        CurrencyUtils.format(m.completedRevenue())))
                .toList();
        return new Report("Mechanic workload", List.of("Mechanic", "Open orders", "Completed orders", "Completed revenue"), rows);
    }

    private Report customerStatistics() {
        List<List<String>> rows = statistics.customerStatistics().stream()
                .map(c -> List.of(c.name(), String.valueOf(c.vehicles()), String.valueOf(c.orders()),
                        CurrencyUtils.format(c.billed()), CurrencyUtils.format(c.paid())))
                .toList();
        return new Report("Customer statistics", List.of("Customer", "Vehicles", "Orders", "Billed", "Paid"), rows);
    }
}
