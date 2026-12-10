package com.garageflow.model;

import com.garageflow.model.enums.TaskType;
import java.math.BigDecimal;

/** One line of a repair order: a catalog service, custom labour or a spare part. */
public class RepairTask extends BaseEntity {
    private final TaskType type;
    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;
    private Long repairOrderId;
    private Long serviceItemId;
    private Long partId;

    public RepairTask(TaskType type, String description, int quantity, BigDecimal unitPrice) {
        this.type = type;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public String displayName() {
        return description;
    }

    public TaskType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Long getRepairOrderId() {
        return repairOrderId;
    }

    public void setRepairOrderId(Long repairOrderId) {
        this.repairOrderId = repairOrderId;
    }

    public Long getServiceItemId() {
        return serviceItemId;
    }

    public void setServiceItemId(Long serviceItemId) {
        this.serviceItemId = serviceItemId;
    }

    public Long getPartId() {
        return partId;
    }

    public void setPartId(Long partId) {
        this.partId = partId;
    }
    /** Line for a catalog service at its standard price. */
    public static RepairTask forService(ServiceItem service, int quantity) {
        RepairTask task = new RepairTask(TaskType.SERVICE, service.getName(), quantity, service.getPrice());
        task.setServiceItemId(service.getId());
        return task;
    }

    /** Line for a spare part at its selling price; stock is consumed when the order is saved. */
    public static RepairTask forPart(Part part, int quantity) {
        RepairTask task = new RepairTask(TaskType.PART, part.getName(), quantity, part.getSellingPrice());
        task.setPartId(part.getId());
        return task;
    }

    /** Free-form labour line, for example extra diagnostic time. */
    public static RepairTask labor(String description, int quantity, BigDecimal unitPrice) {
        return new RepairTask(TaskType.LABOR, description, quantity, unitPrice);
    }

}
