package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Customer;
import java.sql.ResultSet;
import java.sql.SQLException;

/** JDBC storage of customers. */
public class JdbcCustomerRepository extends AbstractJdbcRepository<Customer> {
    public JdbcCustomerRepository(DatabaseManager db) {
        super(db, "customers", "full_name", "phone", "email", "address", "created_date");
    }

    @Override
    protected Object[] values(Customer e) {
        return new Object[] {e.getFullName(), e.getPhone(), e.getEmail(), e.getAddress(),
                e.getCreatedDate()};
    }

    @Override
    protected Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setFullName(rs.getString("full_name"));
        c.setPhone(rs.getString("phone"));
        c.setEmail(rs.getString("email"));
        c.setAddress(rs.getString("address"));
        c.setCreatedDate(Sql.date(rs, "created_date"));
        return c;
    }

    @Override
    protected String orderBy() {
        return "t.full_name COLLATE NOCASE";
    }
}
