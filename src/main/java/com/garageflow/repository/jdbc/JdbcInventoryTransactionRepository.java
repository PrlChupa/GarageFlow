package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.InventoryTransaction;
import com.garageflow.model.enums.MovementType;
import com.garageflow.repository.InventoryTransactionRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC storage of stock movements. */
public class JdbcInventoryTransactionRepository extends AbstractJdbcRepository<InventoryTransaction> implements InventoryTransactionRepository {
    public JdbcInventoryTransactionRepository(DatabaseManager db) {
        super(db, "inventory_transactions", "part_id", "repair_order_id", "movement_type", "quantity_change", "quantity_after", "occurred_at", "note");
    }

    @Override
    protected Object[] values(InventoryTransaction e) {
        return new Object[] {e.getPartId(), e.getRepairOrderId(), e.getType(), e.getQuantityChange(),
                e.getQuantityAfter(), e.getOccurredAt(), e.getNote()};
    }

    @Override
    protected InventoryTransaction map(ResultSet rs) throws SQLException {
        InventoryTransaction x = new InventoryTransaction();
        x.setPartId(rs.getLong("part_id"));
        x.setRepairOrderId(Sql.nullableLong(rs, "repair_order_id"));
        x.setType(MovementType.valueOf(rs.getString("movement_type")));
        x.setQuantityChange(rs.getInt("quantity_change"));
        x.setQuantityAfter(rs.getInt("quantity_after"));
        x.setOccurredAt(Sql.dateTime(rs, "occurred_at"));
        x.setNote(rs.getString("note"));
        x.setPartName(rs.getString("part_name"));
        x.setOrderNumber(rs.getString("order_number"));
        return x;
    }

    @Override
    protected String selectSql() {
        return "SELECT t.*, p.name AS part_name, o.order_number FROM inventory_transactions t "
                + "JOIN parts p ON p.id = t.part_id LEFT JOIN repair_orders o ON o.id = t.repair_order_id";
    }

    @Override
    protected String orderBy() {
        return "t.occurred_at DESC, t.id DESC";
    }

    @Override
    public List<InventoryTransaction> findByPart(long partId) {
        return query("t.part_id = ?", partId);
    }
}
