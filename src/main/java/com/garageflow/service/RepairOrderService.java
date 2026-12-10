package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Customer;
import com.garageflow.model.Employee;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.TaskType;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.CrudRepository;
import com.garageflow.repository.RepairOrderRepository;
import com.garageflow.util.DateUtils;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repair order life cycle. Invariant kept by this class: the parts of an order are taken from stock
 * while the order is open or completed, and are back in stock while it is cancelled.
 */
public class RepairOrderService extends AbstractService {
    private static final int MAX_LINE_QUANTITY = 1000;
    private final RepairOrderRepository orders;
    private final CrudRepository<Customer, Long> customers;
    private final CrudRepository<Vehicle, Long> vehicles;
    private final CrudRepository<Employee, Long> employees;
    private final InventoryService inventory;

    public RepairOrderService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            RepairOrderRepository orders, CrudRepository<Customer, Long> customers,
            CrudRepository<Vehicle, Long> vehicles, CrudRepository<Employee, Long> employees,
            InventoryService inventory) {
        super(db, notifier, clock);
        this.orders = orders;
        this.customers = customers;
        this.vehicles = vehicles;
        this.employees = employees;
        this.inventory = inventory;
    }

    /** Creates an order in status NEW with the given lines and takes the parts from stock. */
    public RepairOrder create(RepairOrder order, List<RepairTask> tasks) {
        RepairOrder saved = db.inTransaction(() -> {
            validate(order, tasks);
            if (order.getCreatedAt() == null) {
                order.setCreatedAt(now());
            }
            order.setOrderNumber(String.format("RO-%d-%04d", order.getCreatedAt().getYear(), orders.nextSequence()));
            order.setTasks(tasks);
            orders.save(order);
            orders.addStatusChange(order.getId(), OrderStatus.NEW, order.getCreatedAt());
            persistTasks(order, tasks);
            return order;
        });
        notifier.dataChanged();
        return saved;
    }

    /** Updates the editable fields and replaces the lines of an open order. */
    public RepairOrder update(RepairOrder edited, List<RepairTask> tasks) {
        RepairOrder saved = db.inTransaction(() -> {
            RepairOrder stored = get(edited.getId());
            if (!stored.getStatus().isActive()) {
                throw new BusinessRuleException("Orders that are " + stored.getStatus().label().toLowerCase()
                        + " cannot be edited.");
            }
            validate(edited, tasks);
            stored.setCustomerId(edited.getCustomerId());
            stored.setVehicleId(edited.getVehicleId());
            stored.setMechanicId(edited.getMechanicId());
            stored.setPlannedDate(edited.getPlannedDate());
            stored.setProblem(edited.getProblem());
            stored.setDiagnosis(edited.getDiagnosis());
            stored.setNotes(edited.getNotes());
            if (stored.getStatus() == OrderStatus.IN_PROGRESS && stored.getMechanicId() == null) {
                throw new BusinessRuleException("An order in progress needs an assigned mechanic.");
            }
            stored.setTasks(tasks);
            if (stored.getTotalCost().compareTo(stored.getAmountPaid()) < 0) {
                throw new BusinessRuleException("The new total (" + CurrencyUtils.format(stored.getTotalCost())
                        + ") is lower than the amount already paid (" + CurrencyUtils.format(stored.getAmountPaid())
                        + "). Keep the total at or above the payments.");
            }
            releaseParts(stored);
            orders.findTasks(stored.getId()).forEach(t -> orders.deleteTask(t.getId()));
            orders.save(stored);
            persistTasks(stored, tasks);
            return stored;
        });
        notifier.dataChanged();
        return saved;
    }

    public RepairOrder changeStatus(long orderId, OrderStatus target) {
        return changeStatus(orderId, target, now());
    }

    /** Moves an order along its life cycle, applying stock and payment rules. */
    public RepairOrder changeStatus(long orderId, OrderStatus target, LocalDateTime when) {
        RepairOrder saved = db.inTransaction(() -> {
            RepairOrder order = get(orderId);
            OrderStatus from = order.getStatus();
            order.changeStatus(target, when);
            if (target == OrderStatus.CANCELLED) {
                if (order.getAmountPaid().signum() > 0) {
                    throw new BusinessRuleException("This order already has payments and cannot be cancelled.");
                }
                releaseParts(order);
            }
            if ((target == OrderStatus.IN_PROGRESS || target == OrderStatus.COMPLETED) && order.getMechanicId() == null) {
                throw new BusinessRuleException("Assign a mechanic before starting or completing the order.");
            }
            if (target == OrderStatus.COMPLETED && orders.findTasks(orderId).isEmpty()) {
                throw new BusinessRuleException("Add at least one service, labour or part line before completing.");
            }
            if (from == OrderStatus.CANCELLED) {
                reserveParts(order);
            }
            orders.save(order);
            orders.addStatusChange(orderId, target, when);
            return order;
        });
        notifier.dataChanged();
        return saved;
    }

    private void validate(RepairOrder order, List<RepairTask> tasks) {
        ValidationUtils.selected(order.getCustomerId(), "a customer");
        ValidationUtils.selected(order.getVehicleId(), "a vehicle");
        customers.findById(order.getCustomerId()).orElseThrow(() -> new ValidationException("The customer does not exist."));
        Vehicle vehicle = vehicles.findById(order.getVehicleId())
                .orElseThrow(() -> new ValidationException("The vehicle does not exist."));
        if (!vehicle.getCustomerId().equals(order.getCustomerId())) {
            throw new ValidationException("The selected vehicle does not belong to the selected customer.");
        }
        if (order.getMechanicId() != null) {
            Employee mechanic = employees.findById(order.getMechanicId())
                    .orElseThrow(() -> new ValidationException("The mechanic does not exist."));
            if (!mechanic.canPerformRepairs()) {
                throw new ValidationException(mechanic.getFullName() + " cannot be assigned repair work.");
            }
            if (!mechanic.isActive()) {
                throw new ValidationException(mechanic.getFullName() + " is deactivated and cannot be assigned to orders.");
            }
        }
        order.setProblem(ValidationUtils.required(order.getProblem(), "Problem description", 1000));
        order.setDiagnosis(ValidationUtils.optional(order.getDiagnosis(), "Diagnosis", 1000));
        order.setNotes(ValidationUtils.optional(order.getNotes(), "Notes", 1000));
        LocalDate created = order.getCreatedAt() == null ? today() : order.getCreatedAt().toLocalDate();
        if (order.getPlannedDate() != null && order.getPlannedDate().isBefore(created)) {
            throw new ValidationException("The planned completion date cannot be before the creation date.");
        }
        for (RepairTask task : tasks) {
            ValidationUtils.required(task.getDescription(), "Line description", 200);
            ValidationUtils.range(task.getQuantity(), 1, MAX_LINE_QUANTITY, "Line quantity");
            ValidationUtils.money(task.getUnitPrice(), "Line price");
        }
    }

    private void persistTasks(RepairOrder order, List<RepairTask> tasks) {
        for (RepairTask task : tasks) {
            task.setRepairOrderId(order.getId());
            orders.addTask(task);
            if (task.getType() == TaskType.PART) {
                inventory.consumeForOrder(task.getPartId(), task.getQuantity(), order.getId(), order.getOrderNumber());
            }
        }
    }

    private void releaseParts(RepairOrder order) {
        for (RepairTask task : orders.findTasks(order.getId())) {
            if (task.getType() == TaskType.PART) {
                inventory.returnFromOrder(task.getPartId(), task.getQuantity(), order.getId(), order.getOrderNumber());
            }
        }
    }

    private void reserveParts(RepairOrder order) {
        for (RepairTask task : orders.findTasks(order.getId())) {
            if (task.getType() == TaskType.PART) {
                inventory.consumeForOrder(task.getPartId(), task.getQuantity(), order.getId(), order.getOrderNumber());
            }
        }
    }

    public RepairOrder get(Long id) {
        return require(orders, id, "repair order");
    }

    /** @return the order with this number (case-insensitive), if any */
    public java.util.Optional<RepairOrder> findByNumber(String orderNumber) {
        return orders.findByNumber(orderNumber == null ? "" : orderNumber.trim());
    }

    public List<RepairTask> tasksOf(long orderId) {
        return orders.findTasks(orderId);
    }

    public List<RepairOrderRepository.StatusChange> historyOf(long orderId) {
        return orders.findStatusHistory(orderId);
    }

    public List<RepairOrder> findAll() {
        return orders.findAll();
    }

    /** Filters by text, status and creation date range; null arguments mean no restriction. */
    public List<RepairOrder> search(String text, OrderStatus status, LocalDate from, LocalDate to) {
        if (from != null && to != null) {
            DateUtils.requireOrder(from, to);
        }
        String query = normalizeQuery(text);
        return orders.findAll().stream()
                .filter(o -> query.isEmpty() || contains(o.getOrderNumber(), query) || contains(o.getCustomerName(), query)
                        || contains(o.getVehicleLabel(), query) || contains(o.getMechanicName(), query)
                        || contains(o.getProblem(), query))
                .filter(o -> status == null || o.getStatus() == status)
                .filter(o -> from == null || !o.getCreatedAt().toLocalDate().isBefore(from))
                .filter(o -> to == null || !o.getCreatedAt().toLocalDate().isAfter(to))
                .toList();
    }
}
