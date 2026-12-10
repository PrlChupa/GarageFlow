package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.repository.StatisticsRepository;
import com.garageflow.util.CurrencyUtils;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregate SQL for dashboards and reports. */
public class JdbcStatisticsRepository implements StatisticsRepository {
    /** Maps one result row to an object. */
    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private final DatabaseManager db;

    public JdbcStatisticsRepository(DatabaseManager db) {
        this.db = db;
    }

    private <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                Sql.bind(statement, parameters);
                try (ResultSet rs = statement.executeQuery()) {
                    List<T> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(mapper.map(rs));
                    }
                    return result;
                }
            }
        });
    }

    @Override
    public BigDecimal totalRevenue() {
        return query("SELECT COALESCE(SUM(amount_cents), 0) AS total FROM payments",
                rs -> CurrencyUtils.fromCents(rs.getLong("total"))).get(0);
    }

    @Override
    public Map<LocalDate, BigDecimal> revenueByDay(LocalDate from, LocalDate to) {
        Map<LocalDate, BigDecimal> result = new LinkedHashMap<>();
        query("SELECT substr(paid_at, 1, 10) AS day, SUM(amount_cents) AS total FROM payments "
                + "WHERE paid_at >= ? AND paid_at < ? GROUP BY day ORDER BY day",
                rs -> result.put(LocalDate.parse(rs.getString("day")), CurrencyUtils.fromCents(rs.getLong("total"))),
                from, to.plusDays(1));
        return result;
    }

    @Override
    public Map<OrderStatus, Long> ordersByStatus(LocalDate from, LocalDate to) {
        Map<OrderStatus, Long> result = new EnumMap<>(OrderStatus.class);
        query("SELECT status, COUNT(*) AS n FROM repair_orders WHERE created_at >= ? AND created_at < ? GROUP BY status",
                rs -> result.put(OrderStatus.valueOf(rs.getString("status")), rs.getLong("n")),
                from, to.plusDays(1));
        return result;
    }

    @Override
    public List<ServiceStat> servicesPerformed(LocalDate from, LocalDate to) {
        return query("SELECT t.description AS name, SUM(t.quantity) AS n, SUM(t.quantity * t.unit_price_cents) AS revenue "
                + "FROM repair_tasks t JOIN repair_orders o ON o.id = t.repair_order_id "
                + "WHERE t.task_type = 'SERVICE' AND o.status <> 'CANCELLED' AND o.created_at >= ? AND o.created_at < ? "
                + "GROUP BY t.description ORDER BY n DESC, name",
                rs -> new ServiceStat(rs.getString("name"), rs.getLong("n"), CurrencyUtils.fromCents(rs.getLong("revenue"))),
                from, to.plusDays(1));
    }

    @Override
    public List<MechanicLoad> mechanicWorkload() {
        return query("SELECT e.full_name AS name, "
                + "SUM(CASE WHEN o.status IN ('NEW','DIAGNOSIS','WAITING_FOR_PARTS','IN_PROGRESS') THEN 1 ELSE 0 END) AS active, "
                + "SUM(CASE WHEN o.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed, "
                + "SUM(CASE WHEN o.status = 'COMPLETED' THEN o.total_cents ELSE 0 END) AS revenue "
                + "FROM employees e LEFT JOIN repair_orders o ON o.mechanic_id = e.id "
                + "WHERE e.role = 'MECHANIC' GROUP BY e.id ORDER BY active DESC, name",
                rs -> new MechanicLoad(rs.getString("name"), rs.getLong("active"), rs.getLong("completed"),
                        CurrencyUtils.fromCents(rs.getLong("revenue"))));
    }

    @Override
    public List<CustomerStat> customerStatistics() {
        return query("SELECT c.full_name AS name, "
                + "(SELECT COUNT(*) FROM vehicles v WHERE v.customer_id = c.id) AS vehicles, "
                + "(SELECT COUNT(*) FROM repair_orders o WHERE o.customer_id = c.id AND o.status <> 'CANCELLED') AS orders, "
                + "(SELECT COALESCE(SUM(o.total_cents), 0) FROM repair_orders o "
                + "  WHERE o.customer_id = c.id AND o.status <> 'CANCELLED') AS billed, "
                + "(SELECT COALESCE(SUM(p.amount_cents), 0) FROM payments p JOIN repair_orders o ON o.id = p.repair_order_id "
                + "  WHERE o.customer_id = c.id) AS paid "
                + "FROM customers c ORDER BY billed DESC, name",
                rs -> new CustomerStat(rs.getString("name"), rs.getLong("vehicles"), rs.getLong("orders"),
                        CurrencyUtils.fromCents(rs.getLong("billed")), CurrencyUtils.fromCents(rs.getLong("paid"))));
    }
}
