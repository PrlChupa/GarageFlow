package com.garageflow.model;

import com.garageflow.model.enums.AppointmentStatus;
import java.time.LocalDateTime;

/** A scheduled visit. */
public class Appointment extends BaseEntity {
    private Long customerId;
    private Long vehicleId;
    private Long mechanicId;
    private LocalDateTime start;
    private int durationMinutes;
    private String reason;
    private AppointmentStatus status;
    private String customerName;
    private String vehicleLabel;
    private String mechanicName;

    public LocalDateTime getEnd() {
        return start.plusMinutes(durationMinutes);
    }

    /** True when the two time slots share at least one minute; touching slots do not overlap. */
    public boolean overlaps(Appointment other) {
        return start.isBefore(other.getEnd()) && other.getStart().isBefore(getEnd());
    }

    @Override
    public String displayName() {
        return reason;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Long getMechanicId() {
        return mechanicId;
    }

    public void setMechanicId(Long mechanicId) {
        this.mechanicId = mechanicId;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getVehicleLabel() {
        return vehicleLabel;
    }

    public void setVehicleLabel(String vehicleLabel) {
        this.vehicleLabel = vehicleLabel;
    }

    public String getMechanicName() {
        return mechanicName;
    }

    public void setMechanicName(String mechanicName) {
        this.mechanicName = mechanicName;
    }
}
