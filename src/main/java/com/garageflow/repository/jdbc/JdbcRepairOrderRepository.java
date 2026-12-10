package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.TaskType;
import com.garageflow.repository.RepairOrderRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** JDBC storage of repair orders. */
public class JdbcRepairOrderRepository extends AbstractJdbcRepository<RepairOrder> implements RepairOrderRepository {
    public JdbcRepairOrderRepository(DatabaseManager db) {
        super(db, "repair_orders", "order_number", "customer_id", "vehicle_id", "mechanic_id", "created_at", "planned_date", "completed_at", "problem", "diagnosis", "status", "labor_cents", "parts_cents", "total_cents", "notes");
    }

    @Override
    protected Object[] values(RepairOrder e) {
        return new Object[] {e.getOrderNumber(), e.getCustomerId(), e.getVehicleId(), e.getMechanicId(),
                e.getCreatedAt(), e.getPlannedDate(), e.getCompletedAt(), e.getProblem(),
                e.getDiagnosis(), e.getStatus(), e.getLaborCost(), e.getPartsCost(),
                e.getTotalCost(), e.getNotes()};
    }

    @Override
    protected RepairOrder map(ResultSet rs) throws SQLException {
        RepairOrder o = new RepairOrder();
        o.setOrderNumber(rs.getString("order_number"));
        o.setCustomerId(rs.getLong("customer_id"));
        o.setVehicleId(rs.getLong("vehicle_id"));
        o.setMechanicId(Sql.nullableLong(rs, "mechanic_id"));
        o.setCreatedAt(Sql.dateTime(rs, "created_at"));
        o.setPlannedDate(Sql.date(rs, "planned_date"));
        o.setProblem(rs.getString("problem"));
        o.setDiagnosis(rs.getString("diagnosis"));
        o.setNotes(rs.getString("notes"));
        o.restoreState(OrderStatus.valueOf(rs.getString("status")), Sql.dateTime(rs, "completed_at"),
                Sql.money(rs, "labor_cents"), Sql.money(rs, "parts_cents"), Sql.money(rs, "paid_cents"));
        o.setCustomerName(rs.getString("customer_name"));
        o.setVehicleLabel(rs.getString("vehicle_label"));
        o.setMechanicName(rs.getString("mechanic_name"));
        return o;
    }

    @Override
    protected String selectSql() {
        return "SELECT t.*, c.full_name AS customer_name, "
                + "v.make || ' ' || v.model || ' (' || v.license_plate || ')' AS vehicle_label, "
                + "m.full_name AS mechanic_name, "
                + "(SELECT COALESCE(SUM(p.amount_cents), 0) FROM payments p WHERE p.repair_order_id = t.id) AS paid_cents FROM repair_orders t "
                + "JOIN customers c ON c.id = t.customer_id JOIN vehicles v ON v.id = t.vehicle_id "
                + "LEFT JOIN employees m ON m.id = t.mechanic_id";
    }

    @Override
    protected String orderBy() {
        return "t.created_at DESC, t.id DESC";
    }

    @Override
    public java.util.Optional<RepairOrder> findByNumber(String orderNumber) {
        return query("t.order_number = ? COLLATE NOCASE", orderNumber).stream().findFirst();
    }

    @Override
    public List<RepairOrder> findByCustomer(long customerId) {
        return query("t.customer_id = ?", customerId);
    }

    @Override
    public List<RepairOrder> findByVehicle(long vehicleId) {
        return query("t.vehicle_id = ?", vehicleId);
    }

    @Override
    public List<RepairTask> findTasks(long orderId) {
        return queryTasks("SELECT * FROM repair_tasks WHERE repair_order_id = ? ORDER BY id", orderId);
    }

    @Override
    public List<RepairTask> findAllTasks() {
        return queryTasks("SELECT * FROM repair_tasks ORDER BY id");
    }

    private List<RepairTask> queryTasks(String sql, Object... parameters) {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                Sql.bind(statement, parameters);
                try (ResultSet rs = statement.executeQuery()) {
                    List<RepairTask> result = new ArrayList<>();
                    while (rs.next()) {
                        RepairTask task = new RepairTask(TaskType.valueOf(rs.getString("task_type")),
                                rs.getString("description"), rs.getInt("quantity"), Sql.money(rs, "unit_price_cents"));
                        task.setId(rs.getLong("id"));
                        task.setRepairOrderId(rs.getLong("repair_order_id"));
                        task.setServiceItemId(Sql.nullableLong(rs, "service_item_id"));
                        task.setPartId(Sql.nullableLong(rs, "part_id"));
                        result.add(task);
                    }
                    return result;
                }
            }
        });
    }

    @Override
    public void addTask(RepairTask task) {
        executeUpdate("INSERT INTO repair_tasks (repair_order_id, task_type, service_item_id, part_id, "
                + "description, quantity, unit_price_cents) VALUES (?, ?, ?, ?, ?, ?, ?)",
                task.getRepairOrderId(), task.getType(), task.getServiceItemId(), task.getPartId(),
                task.getDescription(), task.getQuantity(), task.getUnitPrice());
    }

    @Override
    public void deleteTask(long taskId) {
        executeUpdate("DELETE FROM repair_tasks WHERE id = ?", taskId);
    }

    @Override
    public void addStatusChange(long orderId, OrderStatus status, LocalDateTime when) {
        executeUpdate("INSERT INTO order_status_history (repair_order_id, status, changed_at) VALUES (?, ?, ?)",
                orderId, status, when);
    }

    @Override
    public List<StatusChange> findStatusHistory(long orderId) {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT status, changed_at FROM order_status_history WHERE repair_order_id = ? ORDER BY id")) {
                Sql.bind(statement, orderId);
                try (ResultSet rs = statement.executeQuery()) {
                    List<StatusChange> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(new StatusChange(OrderStatus.valueOf(rs.getString("status")),
                                Sql.dateTime(rs, "changed_at")));
                    }
                    return result;
                }
            }
        });
    }

    @Override
    public long nextSequence() {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COALESCE(MAX(id), 0) + 1 FROM repair_orders");
                    ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }
}
