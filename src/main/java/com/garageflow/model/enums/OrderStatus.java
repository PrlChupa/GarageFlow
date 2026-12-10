package com.garageflow.model.enums;

import java.util.EnumSet;
import java.util.Set;

/** Life cycle of a repair order, including the legal transitions. */
public enum OrderStatus implements Labeled {
    NEW, DIAGNOSIS, WAITING_FOR_PARTS, IN_PROGRESS, COMPLETED, CANCELLED;

    /** @return the statuses that may directly follow this one */
    public Set<OrderStatus> nextStatuses() {
        return switch (this) {
            case NEW -> EnumSet.of(DIAGNOSIS, CANCELLED);
            case DIAGNOSIS -> EnumSet.of(WAITING_FOR_PARTS, IN_PROGRESS, CANCELLED);
            case WAITING_FOR_PARTS -> EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> EnumSet.of(WAITING_FOR_PARTS, COMPLETED, CANCELLED);
            case COMPLETED -> EnumSet.noneOf(OrderStatus.class);
            case CANCELLED -> EnumSet.of(NEW);
        };
    }

    public boolean canChangeTo(OrderStatus target) {
        return nextStatuses().contains(target);
    }

    public boolean isActive() {
        return this != COMPLETED && this != CANCELLED;
    }
}
