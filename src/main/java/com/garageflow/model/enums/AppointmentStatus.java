package com.garageflow.model.enums;

import java.util.EnumSet;
import java.util.Set;

/** Life cycle of an appointment. */
public enum AppointmentStatus implements Labeled {
    SCHEDULED, CONFIRMED, COMPLETED, CANCELLED;

    public Set<AppointmentStatus> nextStatuses() {
        return switch (this) {
            case SCHEDULED -> EnumSet.of(CONFIRMED, COMPLETED, CANCELLED);
            case CONFIRMED -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED -> EnumSet.noneOf(AppointmentStatus.class);
            case CANCELLED -> EnumSet.of(SCHEDULED);
        };
    }
}
