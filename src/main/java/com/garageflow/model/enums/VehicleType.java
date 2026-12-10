package com.garageflow.model.enums;

/** Kind of vehicle. */
public enum VehicleType implements Labeled {
    CAR, SUV, VAN, TRUCK, MOTORCYCLE;

    @Override
    public String label() {
        return this == SUV ? "SUV" : Labeled.super.label();
    }
}
