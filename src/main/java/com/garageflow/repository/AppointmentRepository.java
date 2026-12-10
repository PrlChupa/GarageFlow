package com.garageflow.repository;
import com.garageflow.model.Appointment;
import java.time.LocalDateTime;
import java.util.List;
    List<Appointment> findStartingBetween(LocalDateTime from, LocalDateTime to);
    List<Appointment> findByMechanicStartingBetween(long mechanicId, LocalDateTime from, LocalDateTime to);
    List<Appointment> findByCustomer(long customerId);
    List<Appointment> findByVehicle(long vehicleId);
}
