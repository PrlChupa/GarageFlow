package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.model.Appointment;
import com.garageflow.model.enums.AppointmentStatus;
import com.garageflow.repository.AppointmentRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/** JDBC storage of appointments. */
public class JdbcAppointmentRepository extends AbstractJdbcRepository<Appointment> implements AppointmentRepository {
    public JdbcAppointmentRepository(DatabaseManager db) {
        super(db, "appointments", "customer_id", "vehicle_id", "mechanic_id", "start_at", "duration_minutes", "reason", "status");
    }

    @Override
    protected Object[] values(Appointment e) {
        return new Object[] {e.getCustomerId(), e.getVehicleId(), e.getMechanicId(), e.getStart(),
                e.getDurationMinutes(), e.getReason(), e.getStatus()};
    }

    @Override
    protected Appointment map(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setCustomerId(rs.getLong("customer_id"));
        a.setVehicleId(rs.getLong("vehicle_id"));
        a.setMechanicId(Sql.nullableLong(rs, "mechanic_id"));
        a.setStart(Sql.dateTime(rs, "start_at"));
        a.setDurationMinutes(rs.getInt("duration_minutes"));
        a.setReason(rs.getString("reason"));
        a.setStatus(AppointmentStatus.valueOf(rs.getString("status")));
        a.setCustomerName(rs.getString("customer_name"));
        a.setVehicleLabel(rs.getString("vehicle_label"));
        a.setMechanicName(rs.getString("mechanic_name"));
        return a;
    }

    @Override
    protected String selectSql() {
        return "SELECT t.*, c.full_name AS customer_name, "
                + "v.make || ' ' || v.model || ' (' || v.license_plate || ')' AS vehicle_label, "
                + "m.full_name AS mechanic_name FROM appointments t "
                + "JOIN customers c ON c.id = t.customer_id JOIN vehicles v ON v.id = t.vehicle_id "
                + "LEFT JOIN employees m ON m.id = t.mechanic_id";
    }

    @Override
    protected String orderBy() {
        return "t.start_at";
    }

    @Override
    public List<Appointment> findStartingBetween(LocalDateTime from, LocalDateTime to) {
        return query("t.start_at >= ? AND t.start_at < ?", from, to);
    }

    @Override
    public List<Appointment> findByMechanicStartingBetween(long mechanicId, LocalDateTime from, LocalDateTime to) {
        return query("t.mechanic_id = ? AND t.start_at >= ? AND t.start_at < ?", mechanicId, from, to);
    }

    @Override
    public List<Appointment> findByCustomer(long customerId) {
        return query("t.customer_id = ?", customerId);
    }

    @Override
    public List<Appointment> findByVehicle(long vehicleId) {
        return query("t.vehicle_id = ?", vehicleId);
    }
}
