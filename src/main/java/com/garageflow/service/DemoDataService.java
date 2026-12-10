package com.garageflow.service;

import com.garageflow.database.DatabaseMaintenance;
import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.Employee;
import com.garageflow.model.EmployeeFactory;
import com.garageflow.model.Mechanic;
import com.garageflow.model.Part;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.ServiceItem;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.AppointmentStatus;
import com.garageflow.model.enums.EmployeeRole;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.model.enums.VehicleType;
import com.garageflow.observer.DataChangeNotifier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Creates the demonstration data set. It goes through the normal services, so all business rules
 * (validation, stock movements, payment limits) apply to the demo data as well. Dates are relative
 * to today so that charts and "today's appointments" are always populated.
 */
public class DemoDataService {
    private static final Logger LOG = Logger.getLogger(DemoDataService.class.getName());

    private record PartLine(String sku, int quantity) {
    }

    private record ServiceLine(String name, int quantity) {
    }

    private record OrderSpec(int daysAgo, int vehicle, int mechanic, String problem, String diagnosis, String notes,
            List<ServiceLine> services, List<PartLine> parts, OrderStatus status, String payment, PaymentType method) {
    }

    private final DatabaseManager db;
    private final DataChangeNotifier notifier;
    private final Clock clock;
    private final DatabaseMaintenance maintenance;
    private final CustomerService customers;
    private final VehicleService vehicles;
    private final EmployeeService employees;
    private final ServiceCatalogService catalog;
    private final InventoryService inventory;
    private final RepairOrderService orders;
    private final PaymentService payments;
    private final AppointmentService appointments;

    public DemoDataService(DatabaseManager db, DataChangeNotifier notifier, Clock clock, DatabaseMaintenance maintenance,
            CustomerService customers, VehicleService vehicles, EmployeeService employees,
            ServiceCatalogService catalog, InventoryService inventory, RepairOrderService orders,
            PaymentService payments, AppointmentService appointments) {
        this.db = db;
        this.notifier = notifier;
        this.clock = clock;
        this.maintenance = maintenance;
        this.customers = customers;
        this.vehicles = vehicles;
        this.employees = employees;
        this.catalog = catalog;
        this.inventory = inventory;
        this.orders = orders;
        this.payments = payments;
        this.appointments = appointments;
    }

    /** Inserts the demo data only when there are no customers, parts or employees yet. */
    public boolean seedIfEmpty() {
        boolean empty = customers.findAll().isEmpty() && inventory.findAll().isEmpty() && employees.findAll().isEmpty();
        if (empty) {
            seed();
        }
        return empty;
    }

    /** Deletes everything and inserts the demo data again, in one transaction. */
    public void resetToDemo() {
        notifier.batch(() -> db.inTransaction(() -> {
            maintenance.clearAllData();
            seed();
            return null;
        }));
    }

    /** Deletes all data and leaves an empty workshop. */
    public void clearAll() {
        notifier.batch(() -> {
            maintenance.clearAllData();
            notifier.dataChanged();
            return null;
        });
    }

    private void seed() {
        notifier.batch(() -> db.inTransaction(() -> {
            List<Customer> customerList = seedCustomers();
            List<Vehicle> vehicleList = seedVehicles(customerList);
            List<Employee> staff = seedEmployees();
            seedServices();
            seedParts();
            seedOrders(vehicleList, staff.subList(0, 4));
            seedAppointments(vehicleList, staff.subList(0, 4));
            LOG.info("Demo data created");
            return null;
        }));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private List<Customer> seedCustomers() {
        String[][] data = {
            {"Alexander Reed", "+1 555 010 1001", "alexander.reed@example.com", "14 Maple Street, Springfield", "420"},
            {"Priya Nair", "+1 555 010 1002", "priya.nair@example.com", "88 Lakeview Drive, Springfield", "380"},
            {"Michael O'Connor", "+1 555 010 1003", "michael.oconnor@example.com", "5 Harbor Road, Riverton", "350"},
            {"Elena Petrova", "+1 555 010 1004", "elena.petrova@example.com", "27 Birch Avenue, Springfield", "300"},
            {"James Whitfield", "+1 555 010 1005", "james.whitfield@example.com", "102 Oak Lane, Riverton", "260"},
            {"Sofia Marquez", "+1 555 010 1006", "sofia.marquez@example.com", "9 Sunset Boulevard, Springfield", "210"},
            {"Thomas Becker", "+1 555 010 1007", "thomas.becker@example.com", "61 Pine Court, Fairview", "180"},
            {"Aisha Rahman", "+1 555 010 1008", "aisha.rahman@example.com", "33 Cedar Way, Fairview", "150"},
            {"David Chen", "+1 555 010 1009", "david.chen@example.com", "71 Willow Street, Springfield", "120"},
            {"Olivia Brooks", "+1 555 010 1010", "olivia.brooks@example.com", "18 River Walk, Riverton", "90"},
            {"Lucas Moreau", "+1 555 010 1011", "lucas.moreau@example.com", "4 Station Road, Fairview", "60"},
            {"Hannah Schmidt", "+1 555 010 1012", "hannah.schmidt@example.com", "52 Elm Terrace, Springfield", "30"},
        };
        List<Customer> list = new ArrayList<>();
        for (String[] row : data) {
            Customer customer = new Customer();
            customer.setFullName(row[0]);
            customer.setPhone(row[1]);
            customer.setEmail(row[2]);
            customer.setAddress(row[3]);
            customer.setCreatedDate(today().minusDays(Long.parseLong(row[4])));
            list.add(customers.save(customer));
        }
        return list;
    }

    private List<Vehicle> seedVehicles(List<Customer> owners) {
        Object[][] data = {
            // owner index, make, model, year, plate, wmi, mileage, type, notes
            {0, "Toyota", "Camry", 2018, "GF-2041", "4T1", 96500, VehicleType.CAR, "Regular maintenance customer"},
            {1, "Honda", "Civic", 2020, "GF-3188", "2HG", 48200, VehicleType.CAR, null},
            {2, "Ford", "Focus", 2016, "GF-5520", "1FA", 121000, VehicleType.CAR, "Slight oil seep noted"},
            {2, "Volkswagen", "Transporter", 2019, "GF-7714", "WV1", 87500, VehicleType.VAN, "Company van"},
            {3, "Hyundai", "Tucson", 2021, "GF-9001", "KM8", 33400, VehicleType.SUV, null},
            {4, "BMW", "320d", 2017, "GF-1126", "WBA", 134800, VehicleType.CAR, null},
            {5, "Mazda", "CX-5", 2019, "GF-4470", "JM3", 62100, VehicleType.SUV, null},
            {6, "Audi", "A4", 2015, "GF-8832", "WAU", 158900, VehicleType.CAR, "Timing belt history unknown"},
            {7, "Kia", "Sportage", 2022, "GF-6609", "KND", 21800, VehicleType.SUV, "Under warranty"},
            {8, "Skoda", "Octavia", 2018, "GF-3350", "TMB", 104300, VehicleType.CAR, null},
            {9, "Yamaha", "MT-07", 2020, "GF-M120", "JYA", 12400, VehicleType.MOTORCYCLE, "Winter storage"},
            {10, "Nissan", "Qashqai", 2017, "GF-2975", "SJN", 117600, VehicleType.SUV, null},
            {11, "Renault", "Clio", 2014, "GF-0518", "VF1", 168200, VehicleType.CAR, null},
            {0, "Ford", "Ranger", 2021, "GF-7788", "MNC", 54300, VehicleType.TRUCK, "Family pickup"},
        };
        List<Vehicle> list = new ArrayList<>();
        int serial = 100;
        for (Object[] row : data) {
            Vehicle vehicle = new Vehicle();
            vehicle.setCustomerId(owners.get((Integer) row[0]).getId());
            vehicle.setMake((String) row[1]);
            vehicle.setModel((String) row[2]);
            vehicle.setYear((Integer) row[3]);
            vehicle.setLicensePlate((String) row[4]);
            vehicle.setVin(row[5] + "K2M5X7R9" + String.format("%06d", serial++));
            vehicle.setMileage((Integer) row[6]);
            vehicle.setType((VehicleType) row[7]);
            vehicle.setNotes((String) row[8]);
            list.add(vehicles.save(vehicle));
        }
        return list;
    }

    private List<Employee> seedEmployees() {
        Object[][] data = {
            {EmployeeRole.MECHANIC, "Daniel Hughes", "+1 555 020 2001", "daniel.hughes@garageflow.example", "Senior Mechanic", "3800.00", 2200, "Engines and transmissions"},
            {EmployeeRole.MECHANIC, "Maria Santos", "+1 555 020 2002", "maria.santos@garageflow.example", "Diagnostic Technician", "3500.00", 1500, "Electrical systems and diagnostics"},
            {EmployeeRole.MECHANIC, "Omar Haddad", "+1 555 020 2003", "omar.haddad@garageflow.example", "Mechanic", "3100.00", 900, "Brakes and suspension"},
            {EmployeeRole.MECHANIC, "Lena Fischer", "+1 555 020 2004", "lena.fischer@garageflow.example", "Junior Mechanic", null, 400, "Tires and routine maintenance"},
            {EmployeeRole.MANAGER, "Robert Klein", "+1 555 020 2005", "robert.klein@garageflow.example", "Workshop Manager", "4800.00", 3000, null},
            {EmployeeRole.MANAGER, "Sofia Rossi", "+1 555 020 2006", "sofia.rossi@garageflow.example", "Service Advisor", "3200.00", 700, null},
        };
        List<Employee> list = new ArrayList<>();
        for (Object[] row : data) {
            Employee employee = EmployeeFactory.create((EmployeeRole) row[0]);
            employee.setFullName((String) row[1]);
            employee.setPhone((String) row[2]);
            employee.setEmail((String) row[3]);
            employee.setPosition((String) row[4]);
            employee.setSalary(row[5] == null ? null : new BigDecimal((String) row[5]));
            employee.setHireDate(today().minusDays((Integer) row[6]));
            if (employee instanceof Mechanic mechanic) {
                mechanic.setSpecialty((String) row[7]);
            }
            list.add(employees.save(employee));
        }
        return list;
    }

    private void seedServices() {
        Object[][] data = {
            {"Oil and filter change", "Engine oil and oil filter replacement with level check", "59.90", 45, true},
            {"Brake pad replacement", "Replace pads on one axle, inspect discs and fluid", "120.00", 90, true},
            {"Tire rotation and balancing", "Rotate and balance four wheels", "45.00", 40, true},
            {"Computer diagnostics", "Read fault codes and test the affected systems", "65.00", 60, true},
            {"Timing belt replacement", "Replace timing belt, tensioner and water pump", "380.00", 240, true},
            {"Air conditioning service", "Check pressure, leak test and refill refrigerant", "89.00", 75, true},
            {"Battery replacement", "Test charging system and fit a new battery", "35.00", 30, true},
            {"Suspension inspection", "Inspect shock absorbers, springs and bushings", "50.00", 45, true},
            {"Wheel alignment", "Computerized alignment of front and rear axle", "70.00", 60, true},
            {"Annual inspection", "Full safety inspection before the yearly roadworthiness test", "95.00", 90, true},
            {"Engine flush", "Discontinued service, kept for old records", "49.00", 45, false},
        };
        for (Object[] row : data) {
            ServiceItem item = new ServiceItem();
            item.setName((String) row[0]);
            item.setDescription((String) row[1]);
            item.setPrice(new BigDecimal((String) row[2]));
            item.setDurationMinutes((Integer) row[3]);
            item.setActive((Boolean) row[4]);
            catalog.save(item);
        }
    }

    private void seedParts() {
        Object[][] data = {
            {"Engine oil 5W-30 5L", "OIL-5W30-5L", "Lubricants", "AutoParts Wholesale", "24.00", "39.90", 30, 10},
            {"Oil filter", "FLT-OIL-A12", "Filters", "FilterPro", "3.20", "8.90", 40, 15},
            {"Air filter", "FLT-AIR-C20", "Filters", "FilterPro", "5.50", "14.90", 22, 8},
            {"Cabin filter", "FLT-CAB-K11", "Filters", "FilterPro", "6.00", "16.50", 6, 8},
            {"Front brake pads (set)", "BRK-PAD-F01", "Brakes", "BrakeTech", "28.00", "59.00", 12, 6},
            {"Rear brake pads (set)", "BRK-PAD-R01", "Brakes", "BrakeTech", "24.00", "52.00", 4, 6},
            {"Front brake discs (pair)", "BRK-DSC-F01", "Brakes", "BrakeTech", "55.00", "119.00", 8, 4},
            {"Brake fluid DOT4 1L", "BRK-FLD-1L", "Brakes", "AutoParts Wholesale", "4.00", "11.50", 25, 8},
            {"Spark plug set (4)", "SPK-NGK-4", "Ignition", "SparkLine", "14.00", "32.00", 15, 6},
            {"Battery 60Ah", "BAT-60AH", "Electrical", "PowerCell", "62.00", "119.00", 5, 3},
            {"Timing belt kit", "BLT-TIM-K1", "Engine", "DriveParts", "68.00", "155.00", 7, 3},
            {"Front shock absorber", "SUS-SHK-F2", "Suspension", "RideWell", "48.00", "105.00", 3, 4},
            {"Tire 205/55 R16", "TIR-205-55-16", "Tires", "TireHouse", "52.00", "98.00", 16, 8},
            {"Wiper blade 24 in", "WPR-BLD-24", "Accessories", "AutoParts Wholesale", "4.00", "12.00", 20, 6},
            {"Clutch kit", "CLT-KIT-1", "Transmission", "DriveParts", "130.00", "265.00", 2, 2},
            {"Coolant G12 5L", "COL-G12-5L", "Lubricants", "AutoParts Wholesale", "11.00", "24.00", 14, 5},
            {"Headlight bulb H7", "BLB-H7", "Electrical", "PowerCell", "3.50", "9.90", 30, 10},
            {"A/C refrigerant R134a", "AC-GAS-R134", "Climate", "CoolFlow", "18.00", "45.00", 6, 3},
        };
        for (Object[] row : data) {
            Part part = new Part();
            part.setName((String) row[0]);
            part.setSku((String) row[1]);
            part.setCategory((String) row[2]);
            part.setSupplier((String) row[3]);
            part.setPurchasePrice(new BigDecimal((String) row[4]));
            part.setSellingPrice(new BigDecimal((String) row[5]));
            part.setQuantity((Integer) row[6]);
            part.setMinimumStock((Integer) row[7]);
            inventory.save(part);
        }
        Map<String, Part> bySku = skuIndex();
        inventory.receiveStock(bySku.get("BRK-FLD-1L").getId(), 10, "Delivery from AutoParts Wholesale");
        inventory.adjustStock(bySku.get("BAT-60AH").getId(), -1, "Damaged during storage");
        inventory.receiveStock(bySku.get("TIR-205-55-16").getId(), 8, "Seasonal tire delivery");
    }

    private Map<String, Part> skuIndex() {
        Map<String, Part> index = new java.util.HashMap<>();
        inventory.findAll().forEach(p -> index.put(p.getSku(), p));
        return index;
    }

    private void seedOrders(List<Vehicle> vehicleList, List<Employee> mechanics) {
        Map<String, Part> partIndex = skuIndex();
        Map<String, ServiceItem> serviceIndex = new java.util.HashMap<>();
        catalog.findAll().forEach(s -> serviceIndex.put(s.getName(), s));
        for (OrderSpec spec : orderSpecs()) {
            Vehicle vehicle = vehicleList.get(spec.vehicle());
            RepairOrder order = new RepairOrder();
            order.setCustomerId(vehicle.getCustomerId());
            order.setVehicleId(vehicle.getId());
            order.setMechanicId(spec.mechanic() < 0 ? null : mechanics.get(spec.mechanic()).getId());
            order.setProblem(spec.problem());
            order.setDiagnosis(spec.diagnosis());
            order.setNotes(spec.notes());
            LocalDateTime created = today().minusDays(spec.daysAgo()).atTime(8 + spec.vehicle() % 3, 30);
            order.setCreatedAt(created);
            order.setPlannedDate(created.toLocalDate().plusDays(spec.status() == OrderStatus.COMPLETED ? 1 : 3));
            List<RepairTask> tasks = new ArrayList<>();
            spec.services().forEach(line -> tasks.add(RepairTask.forService(serviceIndex.get(line.name()), line.quantity())));
            spec.parts().forEach(line -> tasks.add(RepairTask.forPart(partIndex.get(line.sku()), line.quantity())));
            if (spec.status() == OrderStatus.WAITING_FOR_PARTS && spec.parts().isEmpty() && spec.services().isEmpty()) {
                tasks.add(RepairTask.labor("Clutch replacement labour", 4, new BigDecimal("60.00")));
            }
            RepairOrder saved = orders.create(order, tasks);
            advance(saved, spec, created);
        }
    }

    private void advance(RepairOrder order, OrderSpec spec, LocalDateTime created) {
        LocalDateTime step = created.plusHours(1);
        for (OrderStatus status : path(spec.status())) {
            orders.changeStatus(order.getId(), status, step);
            step = status == OrderStatus.IN_PROGRESS ? step.plusHours(6 + 24L * (spec.daysAgo() > 1 ? 1 : 0)) : step.plusHours(2);
        }
        RepairOrder current = orders.get(order.getId());
        BigDecimal total = current.getTotalCost();
        BigDecimal amount = switch (spec.payment()) {
            case "FULL" -> total;
            case "HALF" -> total.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            case "DEPOSIT" -> total.multiply(new BigDecimal("0.30")).setScale(2, RoundingMode.HALF_UP);
            default -> BigDecimal.ZERO;
        };
        if (amount.signum() > 0) {
            LocalDateTime paidAt = spec.status() == OrderStatus.COMPLETED && current.getCompletedAt() != null
                    ? current.getCompletedAt().plusHours(1) : created.plusHours(3);
            LocalDateTime limit = LocalDateTime.now(clock).minusMinutes(5);
            payments.recordPayment(order.getId(), amount, spec.method(), reference(spec.method(), order),
                    paidAt.isAfter(limit) ? limit : paidAt);
        }
    }

    private static String reference(PaymentType method, RepairOrder order) {
        return switch (method) {
            case CASH -> null;
            case CARD -> "AP-" + (48000 + order.getId());
            case BANK_TRANSFER -> "TRF-2026-" + (1000 + order.getId());
        };
    }

    private static List<OrderStatus> path(OrderStatus target) {
        return switch (target) {
            case NEW -> List.of();
            case DIAGNOSIS -> List.of(OrderStatus.DIAGNOSIS);
            case WAITING_FOR_PARTS -> List.of(OrderStatus.DIAGNOSIS, OrderStatus.WAITING_FOR_PARTS);
            case IN_PROGRESS -> List.of(OrderStatus.DIAGNOSIS, OrderStatus.IN_PROGRESS);
            case COMPLETED -> List.of(OrderStatus.DIAGNOSIS, OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED);
            case CANCELLED -> List.of(OrderStatus.CANCELLED);
        };
    }

    private static List<OrderSpec> orderSpecs() {
        OrderStatus done = OrderStatus.COMPLETED;
        return List.of(
            spec(29, 0, 0, "Scheduled maintenance at 96,000 km", "Normal wear, no faults found", null,
                svc("Oil and filter change", 1), parts("OIL-5W30-5L", 1, "FLT-OIL-A12", 1), done, "FULL", PaymentType.CASH),
            spec(26, 1, 2, "Squealing noise when braking", "Front pads worn to 2 mm", null,
                svc("Brake pad replacement", 1), parts("BRK-PAD-F01", 1, "BRK-FLD-1L", 1), done, "FULL", PaymentType.CARD),
            spec(22, 4, 1, "Check engine light is on", "Worn spark plugs causing misfires", null,
                svc("Computer diagnostics", 1), parts("SPK-NGK-4", 1), done, "FULL", PaymentType.BANK_TRANSFER),
            spec(18, 7, 0, "Timing belt is due", "Belt cracked at the edge, replaced with pump", "Customer will pay the rest on pickup",
                svc("Timing belt replacement", 1), parts("BLT-TIM-K1", 1, "COL-G12-5L", 1), done, "HALF", PaymentType.CARD),
            spec(14, 9, 3, "Vibration at highway speed", "Tires worn unevenly, alignment off", null,
                svc("Tire rotation and balancing", 1, "Wheel alignment", 1), parts("TIR-205-55-16", 4), done, "FULL", PaymentType.CARD),
            spec(9, 2, 1, "Air conditioning not cooling", "Low refrigerant, dirty cabin filter", null,
                svc("Air conditioning service", 1), parts("AC-GAS-R134", 1, "FLT-CAB-K11", 1), done, "FULL", PaymentType.CASH),
            spec(6, 10, 2, "Rear brake noise", "Rear pads worn", "Balance due",
                svc("Brake pad replacement", 1), parts("BRK-PAD-R01", 1), done, "HALF", PaymentType.CARD),
            spec(3, 5, 0, "Annual inspection before roadworthiness test", "Passed, minor wear on wipers and bulbs", null,
                svc("Annual inspection", 1), parts("WPR-BLD-24", 2, "BLB-H7", 2), done, "FULL", PaymentType.CARD),
            spec(5, 3, 2, "Knocking noise from front suspension", "Worn shock absorbers", "Waiting for the supplier to deliver",
                svc("Suspension inspection", 1), parts(), OrderStatus.WAITING_FOR_PARTS, "NONE", PaymentType.CASH),
            spec(4, 6, 3, "Clutch is slipping", "Clutch plate worn out", "Waiting for the clutch kit from the supplier",
                svc(), parts(), OrderStatus.WAITING_FOR_PARTS, "DEPOSIT", PaymentType.BANK_TRANSFER),
            spec(2, 8, 1, "Battery drains overnight", "Battery at end of life", null,
                svc("Battery replacement", 1), parts("BAT-60AH", 1), OrderStatus.IN_PROGRESS, "DEPOSIT", PaymentType.CARD),
            spec(2, 11, 3, "Oil change and tire rotation", "Routine service", null,
                svc("Oil and filter change", 1, "Tire rotation and balancing", 1), parts("OIL-5W30-5L", 1, "FLT-OIL-A12", 1),
                OrderStatus.IN_PROGRESS, "NONE", PaymentType.CASH),
            spec(1, 12, 0, "Strange noise when turning", null, null,
                svc("Suspension inspection", 1), parts(), OrderStatus.DIAGNOSIS, "NONE", PaymentType.CASH),
            spec(1, 13, 2, "Brake pedal feels soft", null, null,
                svc("Computer diagnostics", 1), parts(), OrderStatus.DIAGNOSIS, "NONE", PaymentType.CASH),
            spec(0, 1, -1, "Oil leak under the car", null, "Mechanic not assigned yet",
                svc("Computer diagnostics", 1), parts(), OrderStatus.NEW, "NONE", PaymentType.CASH),
            spec(0, 4, -1, "Left headlight is out", null, null,
                svc(), parts("BLB-H7", 1), OrderStatus.NEW, "NONE", PaymentType.CASH),
            spec(12, 7, 0, "Wheel alignment requested", null, "Customer postponed the repair",
                svc("Wheel alignment", 1), parts(), OrderStatus.CANCELLED, "NONE", PaymentType.CASH));
    }

    private static OrderSpec spec(int daysAgo, int vehicle, int mechanic, String problem, String diagnosis, String notes,
            List<ServiceLine> services, List<PartLine> parts, OrderStatus status, String payment, PaymentType method) {
        return new OrderSpec(daysAgo, vehicle, mechanic, problem, diagnosis, notes, services, parts, status, payment, method);
    }

    private static List<ServiceLine> svc(Object... pairs) {
        List<ServiceLine> lines = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            lines.add(new ServiceLine((String) pairs[i], (Integer) pairs[i + 1]));
        }
        return lines;
    }

    private static List<PartLine> parts(Object... pairs) {
        List<PartLine> lines = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            lines.add(new PartLine((String) pairs[i], (Integer) pairs[i + 1]));
        }
        return lines;
    }

    private void seedAppointments(List<Vehicle> vehicleList, List<Employee> mechanics) {
        LocalDate today = today();
        Object[][] data = {
            {0, 9, 0, 60, 5, 0, "Brake inspection", AppointmentStatus.CONFIRMED},
            {0, 11, 0, 90, 8, 1, "Battery replacement", AppointmentStatus.CONFIRMED},
            {0, 14, 30, 60, 12, 2, "Pre-purchase inspection", AppointmentStatus.SCHEDULED},
            {1, 10, 0, 45, 6, 3, "Tire change", AppointmentStatus.SCHEDULED},
            {1, 13, 0, 120, 0, 0, "Timing belt service", AppointmentStatus.CONFIRMED},
            {1, 15, 30, 60, 9, 3, "Wheel alignment", AppointmentStatus.SCHEDULED},
            {3, 9, 30, 60, 2, 1, "Computer diagnostics", AppointmentStatus.SCHEDULED},
            {6, 15, 0, 90, 10, 2, "Suspension check before the season", AppointmentStatus.SCHEDULED},
            {-2, 10, 0, 60, 9, 3, "Tire rotation", AppointmentStatus.COMPLETED},
            {-1, 16, 0, 60, 4, 1, "Oil change", AppointmentStatus.CANCELLED},
        };
        LocalDateTime now = LocalDateTime.now(clock);
        for (Object[] row : data) {
            Vehicle vehicle = vehicleList.get((Integer) row[4]);
            Appointment appointment = new Appointment();
            appointment.setCustomerId(vehicle.getCustomerId());
            appointment.setVehicleId(vehicle.getId());
            appointment.setMechanicId(mechanics.get((Integer) row[5]).getId());
            LocalDateTime start = today.plusDays((Integer) row[0]).atTime(LocalTime.of((Integer) row[1], (Integer) row[2]));
            appointment.setStart(start);
            appointment.setDurationMinutes((Integer) row[3]);
            appointment.setReason((String) row[6]);
            AppointmentStatus status = (AppointmentStatus) row[7];
            boolean open = status == AppointmentStatus.SCHEDULED || status == AppointmentStatus.CONFIRMED;
            appointment.setStatus(open && start.isBefore(now) ? AppointmentStatus.COMPLETED : status);
            appointments.save(appointment);
        }
    }
}
