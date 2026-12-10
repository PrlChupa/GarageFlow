package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Part;
import java.sql.ResultSet;
import java.sql.SQLException;

/** JDBC storage of spare parts. */
public class JdbcPartRepository extends AbstractJdbcRepository<Part> {
    public JdbcPartRepository(DatabaseManager db) {
        super(db, "parts", "name", "sku", "description", "category", "supplier", "purchase_cents", "selling_cents", "quantity", "min_stock");
    }

    @Override
    protected Object[] values(Part e) {
        return new Object[] {e.getName(), e.getSku(), e.getDescription(), e.getCategory(),
                e.getSupplier(), e.getPurchasePrice(), e.getSellingPrice(), e.getQuantity(),
                e.getMinimumStock()};
    }

    @Override
    protected Part map(ResultSet rs) throws SQLException {
        Part p = new Part();
        p.setName(rs.getString("name"));
        p.setSku(rs.getString("sku"));
        p.setDescription(rs.getString("description"));
        p.setCategory(rs.getString("category"));
        p.setSupplier(rs.getString("supplier"));
        p.setPurchasePrice(Sql.money(rs, "purchase_cents"));
        p.setSellingPrice(Sql.money(rs, "selling_cents"));
        p.setQuantity(rs.getInt("quantity"));
        p.setMinimumStock(rs.getInt("min_stock"));
        return p;
    }

    @Override
    protected String orderBy() {
        return "t.name COLLATE NOCASE";
    }
}
