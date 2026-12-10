package com.garageflow.repository;

import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.enums.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;

/** Repair orders, their lines and their status history. */
public interface RepairOrderRepository extends CrudRepository<RepairOrder, Long> {
    /** One entry of the status history. */
    record StatusChange(OrderStatus status, LocalDateTime changedAt) {
    }

    java.util.Optional<RepairOrder> findByNumber(String orderNumber);

    List<RepairOrder> findByCustomer(long customerId);

    List<RepairOrder> findByVehicle(long vehicleId);

    List<RepairTask> findTasks(long orderId);

    List<RepairTask> findAllTasks();

    void addTask(RepairTask task);

    void deleteTask(long taskId);

    void addStatusChange(long orderId, OrderStatus status, LocalDateTime when);

    List<StatusChange> findStatusHistory(long orderId);

    long nextSequence();
}
