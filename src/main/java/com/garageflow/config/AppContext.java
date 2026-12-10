package com.garageflow.config;

import com.garageflow.database.DatabaseInitializer;
import com.garageflow.database.DatabaseMaintenance;
import com.garageflow.database.DatabaseManager;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.jdbc.JdbcAppointmentRepository;
import com.garageflow.repository.jdbc.JdbcCustomerRepository;
import com.garageflow.repository.jdbc.JdbcEmployeeRepository;
import com.garageflow.repository.jdbc.JdbcInventoryTransactionRepository;
import com.garageflow.repository.jdbc.JdbcPartRepository;
import com.garageflow.repository.jdbc.JdbcPaymentRepository;
import com.garageflow.repository.jdbc.JdbcRepairOrderRepository;
import com.garageflow.repository.jdbc.JdbcServiceItemRepository;
import com.garageflow.repository.jdbc.JdbcStatisticsRepository;
import com.garageflow.repository.jdbc.JdbcVehicleRepository;
import com.garageflow.service.AppointmentService;
import com.garageflow.service.CustomerService;
import com.garageflow.service.DemoDataService;
import com.garageflow.service.EmployeeService;
import com.garageflow.service.InventoryService;
import com.garageflow.service.PaymentService;
import com.garageflow.service.RepairOrderService;
import com.garageflow.service.ReportService;
import com.garageflow.service.ServiceCatalogService;
import com.garageflow.service.VehicleService;
import com.garageflow.server.ServerConfig;
import com.garageflow.server.WebServer;
import java.time.Clock;

/** Composition root: creates the repositories and services and wires them together. */
public final class AppContext {
    private final DatabaseManager database;
    private final DatabaseInitializer initializer;
    private final DatabaseMaintenance maintenance;
    private final DataChangeNotifier notifier = new DataChangeNotifier();
    private final CustomerService customers;
    private final VehicleService vehicles;
    private final EmployeeService employees;
    private final ServiceCatalogService catalog;
    private final InventoryService inventory;
    private final RepairOrderService orders;
    private final PaymentService payments;
    private final AppointmentService appointments;
    private final ReportService reports;
    private final DemoDataService demoData;
    private WebServer webServer;

    public AppContext(DatabaseConfig config, Clock clock) {
        database = new DatabaseManager(config);
        initializer = new DatabaseInitializer(database);
        maintenance = new DatabaseMaintenance(database);
        var customerRepo = new JdbcCustomerRepository(database);
        var vehicleRepo = new JdbcVehicleRepository(database);
        var employeeRepo = new JdbcEmployeeRepository(database);
        var serviceRepo = new JdbcServiceItemRepository(database);
        var partRepo = new JdbcPartRepository(database);
        var orderRepo = new JdbcRepairOrderRepository(database);
        var appointmentRepo = new JdbcAppointmentRepository(database);
        var movementRepo = new JdbcInventoryTransactionRepository(database);
        var paymentRepo = new JdbcPaymentRepository(database);
        var statisticsRepo = new JdbcStatisticsRepository(database);

        customers = new CustomerService(database, notifier, clock, customerRepo, vehicleRepo, orderRepo, appointmentRepo);
        vehicles = new VehicleService(database, notifier, clock, vehicleRepo, customers, orderRepo, appointmentRepo);
        employees = new EmployeeService(database, notifier, clock, employeeRepo, orderRepo);
        catalog = new ServiceCatalogService(database, notifier, clock, serviceRepo);
        inventory = new InventoryService(database, notifier, clock, partRepo, movementRepo);
        orders = new RepairOrderService(database, notifier, clock, orderRepo, customerRepo, vehicleRepo, employeeRepo, inventory);
        payments = new PaymentService(database, notifier, clock, paymentRepo, orderRepo);
        appointments = new AppointmentService(database, notifier, clock, appointmentRepo, customerRepo, vehicleRepo, employeeRepo);
        reports = new ReportService(statisticsRepo, customerRepo, vehicleRepo, inventory, appointments, clock);
        demoData = new DemoDataService(database, notifier, clock, maintenance, customers, vehicles, employees,
                catalog, inventory, orders, payments, appointments);
    }

    /**
     * Creates the schema if needed. Demo data is inserted only when the database file was just
     * created, so it never reappears after the user deleted it.
     */
    public void initialize(boolean seedDemoData) {
        boolean fresh = initializer.initialize();
        if (fresh && seedDemoData) {
            demoData.seedIfEmpty();
        }
    }

    public DatabaseManager database() {
        return database;
    }

    public DatabaseMaintenance maintenance() {
        return maintenance;
    }

    public DataChangeNotifier notifier() {
        return notifier;
    }

    public CustomerService customers() {
        return customers;
    }

    public VehicleService vehicles() {
        return vehicles;
    }

    public EmployeeService employees() {
        return employees;
    }

    public ServiceCatalogService catalog() {
        return catalog;
    }

    public InventoryService inventory() {
        return inventory;
    }

    public RepairOrderService orders() {
        return orders;
    }

    public PaymentService payments() {
        return payments;
    }

    public AppointmentService appointments() {
        return appointments;
    }

    public ReportService reports() {
        return reports;
    }

    /** The embedded web server (customer order tracking and staff dashboard); created on first use, not started. */
    public synchronized WebServer webServer() {
        if (webServer == null) {
            webServer = new WebServer(this, ServerConfig.load());
        }
        return webServer;
    }

    public DemoDataService demoData() {
        return demoData;
    }
}
