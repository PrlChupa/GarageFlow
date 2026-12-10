package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.VehicleType;
import com.garageflow.repository.VehicleRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC storage of vehicles. */
public class JdbcVehicleRepository extends AbstractJdbcRepository<Vehicle> implements VehicleRepository {
    public JdbcVehicleRepository(DatabaseManager db) {
        super(db, "vehicles", "customer_id", "make", "model", "model_year", "license_plate", "vin", "mileage", "vehicle_type", "notes");
    }

    @Override
    protected Object[] values(Vehicle e) {
        return new Object[] {e.getCustomerId(), e.getMake(), e.getModel(), e.getYear(),
                e.getLicensePlate(), e.getVin(), e.getMileage(), e.getType(),
                e.getNotes()};
    }

    @Override
    protected Vehicle map(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setCustomerId(rs.getLong("customer_id"));
        v.setMake(rs.getString("make"));
        v.setModel(rs.getString("model"));
        v.setYear(rs.getInt("model_year"));
        v.setLicensePlate(rs.getString("license_plate"));
        v.setVin(rs.getString("vin"));
        v.setMileage(rs.getInt("mileage"));
        v.setType(VehicleType.valueOf(rs.getString("vehicle_type")));
        v.setNotes(rs.getString("notes"));
        v.setOwnerName(rs.getString("owner_name"));
        return v;
    }

    @Override
    protected String selectSql() {
        return "SELECT t.*, c.full_name AS owner_name FROM vehicles t JOIN customers c ON c.id = t.customer_id";
    }

    @Override
    protected String orderBy() {
        return "t.make, t.model";
    }

    @Override
    public List<Vehicle> findByCustomer(long customerId) {
        return query("t.customer_id = ?", customerId);
    }
}
