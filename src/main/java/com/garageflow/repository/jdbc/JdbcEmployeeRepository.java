package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Employee;
import com.garageflow.model.EmployeeFactory;
import com.garageflow.model.Mechanic;
import com.garageflow.model.enums.EmployeeRole;
import java.sql.ResultSet;
import java.sql.SQLException;

/** JDBC storage of employees (single table for the whole hierarchy). */
public class JdbcEmployeeRepository extends AbstractJdbcRepository<Employee> {
    public JdbcEmployeeRepository(DatabaseManager db) {
        super(db, "employees", "full_name", "phone", "email", "role", "position", "salary_cents", "hire_date", "active", "specialty");
    }

    @Override
    protected Object[] values(Employee e) {
        return new Object[] {e.getFullName(), e.getPhone(), e.getEmail(), e.getRole(),
                e.getPosition(), e.getSalary(), e.getHireDate(), e.isActive(),
                e instanceof Mechanic m ? m.getSpecialty() : null};
    }

    @Override
    protected Employee map(ResultSet rs) throws SQLException {
        Employee e = EmployeeFactory.create(EmployeeRole.valueOf(rs.getString("role")));
        e.setFullName(rs.getString("full_name"));
        e.setPhone(rs.getString("phone"));
        e.setEmail(rs.getString("email"));
        e.setPosition(rs.getString("position"));
        e.setSalary(Sql.money(rs, "salary_cents"));
        e.setHireDate(Sql.date(rs, "hire_date"));
        e.setActive(rs.getInt("active") == 1);
        if (e instanceof Mechanic mechanic) {
            mechanic.setSpecialty(rs.getString("specialty"));
        }
        return e;
    }

    @Override
    protected String orderBy() {
        return "t.full_name COLLATE NOCASE";
    }
}
