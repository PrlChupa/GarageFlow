package com.garageflow.model;

import java.math.BigDecimal;

/** A service offered in the workshop catalog. */
public class ServiceItem extends BaseEntity {
    private String name;
    private String description;
    private BigDecimal price;
    private int durationMinutes;
    private boolean active;

    public ServiceItem() {
        active = true;
    }

    @Override
    public String displayName() {
        return name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
    /** @return the price for the given number of units */
    public BigDecimal totalFor(int units) {
        return price.multiply(BigDecimal.valueOf(units));
    }

    /** @return the standard duration in hours, rounded to two decimals */
    public BigDecimal durationHours() {
        return BigDecimal.valueOf(durationMinutes).divide(BigDecimal.valueOf(60), 2, java.math.RoundingMode.HALF_UP);
    }

}
