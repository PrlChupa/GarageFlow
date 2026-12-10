package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Payment;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.repository.PaymentRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** JDBC storage of payments. */
public class JdbcPaymentRepository extends AbstractJdbcRepository<Payment> implements PaymentRepository {
    public JdbcPaymentRepository(DatabaseManager db) {
        super(db, "payments", "repair_order_id", "amount_cents", "paid_at", "method", "reference");
    }

    @Override
    protected Object[] values(Payment e) {
        return new Object[] {e.getRepairOrderId(), e.getAmount(), e.getPaidAt(), e.getMethod(),
                e.getReference()};
    }

    @Override
    protected Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setRepairOrderId(rs.getLong("repair_order_id"));
        p.setAmount(Sql.money(rs, "amount_cents"));
        p.setPaidAt(Sql.dateTime(rs, "paid_at"));
        p.setMethod(PaymentType.valueOf(rs.getString("method")));
        p.setReference(rs.getString("reference"));
        p.setOrderNumber(rs.getString("order_number"));
        p.setCustomerName(rs.getString("customer_name"));
        return p;
    }

    @Override
    protected String selectSql() {
        return "SELECT t.*, o.order_number, c.full_name AS customer_name FROM payments t "
                + "JOIN repair_orders o ON o.id = t.repair_order_id JOIN customers c ON c.id = o.customer_id";
    }

    @Override
    protected String orderBy() {
        return "t.paid_at DESC, t.id DESC";
    }

    @Override
    public List<Payment> findByOrder(long orderId) {
        return query("t.repair_order_id = ?", orderId);
    }

    @Override
    public List<Payment> findBetween(LocalDate from, LocalDate to) {
        return query("t.paid_at >= ? AND t.paid_at < ?", from, to.plusDays(1));
    }
}
