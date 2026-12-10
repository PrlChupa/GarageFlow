package com.garageflow.model;

import com.garageflow.model.enums.PaymentType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Money received for a repair order. */
public class Payment extends BaseEntity {
    private Long repairOrderId;
    private BigDecimal amount;
    private LocalDateTime paidAt;
    private PaymentType method;
    private String reference;
    private String orderNumber;
    private String customerName;

    @Override
    public String displayName() {
        return method.label() + " " + amount;
    }

    public Long getRepairOrderId() {
        return repairOrderId;
    }

    public void setRepairOrderId(Long repairOrderId) {
        this.repairOrderId = repairOrderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public PaymentType getMethod() {
        return method;
    }

    public void setMethod(PaymentType method) {
        this.method = method;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }
}
