package com.garageflow.repository;

import com.garageflow.model.Appointment;
import java.time.LocalDateTime;
import java.util.List;

/** Appointment storage with time based queries. */
public interface AppointmentRepository extends CrudRepository<Appointment, Long> {
    /** @return appointments starting in [from, to), ordered by start time */
    List<Appointment> findStartingBetween(LocalDateTime from, LocalDateTime to);

    List<Appointment> findByMechanicStartingBetween(long mechanicId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByCustomer(long customerId);

    List<Appointment> findByVehicle(long vehicleId);
}
