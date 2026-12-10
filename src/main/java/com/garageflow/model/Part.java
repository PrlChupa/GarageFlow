package com.garageflow.model;

import com.garageflow.exception.InsufficientStockException;
import com.garageflow.exception.ValidationException;
import java.math.BigDecimal;

/** A spare part. The quantity can only change through methods that keep it non-negative. */
public class Part extends BaseEntity {
    private String name;
    private String sku;
    private String description;
    private String category;
    private String supplier;
    private BigDecimal purchasePrice;
    private BigDecimal sellingPrice;
    private int quantity;
    private int minimumStock;

    public void increaseStock(int amount) {
        requirePositive(amount);
        quantity = Math.addExact(quantity, amount);
    }

    public void decreaseStock(int amount) {
        requirePositive(amount);
        if (amount > quantity) {
            throw new InsufficientStockException(
                    "Not enough stock of " + name + ": requested " + amount + ", available " + quantity + ".");
        }
        quantity -= amount;
    }

    private static void requirePositive(int amount) {
        if (amount <= 0) {
            throw new ValidationException("Quantity must be greater than zero.");
        }
    }

    public boolean isLowStock() {
        return quantity <= minimumStock;
    }

    /** @return stock on hand valued at purchase price */
    public BigDecimal stockValue() {
        return purchasePrice.multiply(BigDecimal.valueOf(quantity));
    }

    /** Sets the initial or persisted quantity. */
    public void setQuantity(int quantity) {
        if (quantity < 0) {
            throw new ValidationException("Stock quantity cannot be negative.");
        }
        this.quantity = quantity;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public String displayName() {
        return name + " [" + sku + "]";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(String supplier) {
        this.supplier = supplier;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(BigDecimal sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public int getMinimumStock() {
        return minimumStock;
    }

    public void setMinimumStock(int minimumStock) {
        this.minimumStock = minimumStock;
    }
}
