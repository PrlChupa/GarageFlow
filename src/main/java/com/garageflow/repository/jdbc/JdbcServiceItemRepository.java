package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.ServiceItem;
import java.sql.ResultSet;
import java.sql.SQLException;

/** JDBC storage of catalog services. */
public class JdbcServiceItemRepository extends AbstractJdbcRepository<ServiceItem> {
    public JdbcServiceItemRepository(DatabaseManager db) {
        super(db, "service_items", "name", "description", "price_cents", "duration_minutes", "active");
    }

    @Override
    protected Object[] values(ServiceItem e) {
        return new Object[] {e.getName(), e.getDescription(), e.getPrice(), e.getDurationMinutes(),
                e.isActive()};
    }

    @Override
    protected ServiceItem map(ResultSet rs) throws SQLException {
        ServiceItem s = new ServiceItem();
        s.setName(rs.getString("name"));
        s.setDescription(rs.getString("description"));
        s.setPrice(Sql.money(rs, "price_cents"));
        s.setDurationMinutes(rs.getInt("duration_minutes"));
        s.setActive(rs.getInt("active") == 1);
        return s;
    }

    @Override
    protected String orderBy() {
        return "t.name COLLATE NOCASE";
    }
}
