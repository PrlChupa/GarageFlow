package com.garageflow.model.enums;

/** Reason for a stock movement. */
public enum MovementType implements Labeled {
    PURCHASE, ADJUSTMENT_IN, ADJUSTMENT_OUT, USED_IN_ORDER, RETURNED_FROM_ORDER
}
