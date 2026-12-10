package com.garageflow.model;

import com.garageflow.exception.BusinessRuleException;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentStatus;
import com.garageflow.model.enums.TaskType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The central business object. Totals and status are protected from arbitrary changes. */
public class RepairOrder extends BaseEntity {
    private String orderNumber;
    private Long customerId;
    private Long vehicleId;
    private Long mechanicId;
    private LocalDateTime createdAt;
    private LocalDate plannedDate;
    private LocalDateTime completedAt;
    private String problem;
    private String diagnosis;
    private String notes;
    private OrderStatus status = OrderStatus.NEW;
    private BigDecimal laborCost = new BigDecimal("0.00");
    private BigDecimal partsCost = new BigDecimal("0.00");
    private BigDecimal amountPaid = new BigDecimal("0.00");
    private String customerName;
    private String vehicleLabel;
    private String mechanicName;
    private final List<RepairTask> tasks = new ArrayList<>();

    /** Applies a status transition, recording the completion time when the order is completed. */
    public void changeStatus(OrderStatus target, LocalDateTime when) {
        if (!status.canChangeTo(target)) {
            throw new BusinessRuleException(
                    "An order cannot move from " + status.label() + " to " + target.label() + ".");
        }
        status = target;
        completedAt = target == OrderStatus.COMPLETED ? when : null;
    }

    /** Replaces the lines and recalculates labour and parts costs from them. */
    public void setTasks(List<RepairTask> newTasks) {
        tasks.clear();
        tasks.addAll(newTasks);
        laborCost = sum(false);
        partsCost = sum(true);
    }

    private BigDecimal sum(boolean parts) {
        return tasks.stream()
                .filter(task -> (task.getType() == TaskType.PART) == parts)
                .map(RepairTask::lineTotal)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    /** @return an unmodifiable copy of the lines */
    public List<RepairTask> getTasks() {
        return List.copyOf(tasks);
    }

    public BigDecimal getTotalCost() {
        return laborCost.add(partsCost);
    }

    public BigDecimal getBalance() {
        return getTotalCost().subtract(amountPaid);
    }

    public PaymentStatus getPaymentStatus() {
        if (amountPaid.signum() == 0) {
            return PaymentStatus.UNPAID;
        }
        return getBalance().signum() > 0 ? PaymentStatus.PARTIALLY_PAID : PaymentStatus.PAID;
    }

    /** Used when loading an order without its lines. */
    public void restoreState(OrderStatus savedStatus, LocalDateTime savedCompletedAt,
            BigDecimal savedLabor, BigDecimal savedParts, BigDecimal savedPaid) {
        status = savedStatus;
        completedAt = savedCompletedAt;
        laborCost = savedLabor;
        partsCost = savedParts;
        amountPaid = savedPaid;
    }

    @Override
    public String displayName() {
        return orderNumber;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public BigDecimal getLaborCost() {
        return laborCost;
    }

    public BigDecimal getPartsCost() {
        return partsCost;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDate getPlannedDate() {
        return plannedDate;
    }

    public void setPlannedDate(LocalDate plannedDate) {
        this.plannedDate = plannedDate;
    }

    public String getProblem() {
        return problem;
    }

    public void setProblem(String problem) {
        this.problem = problem;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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
