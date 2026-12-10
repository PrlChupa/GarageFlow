package com.garageflow.exception;

/** A stock movement would make the quantity negative. */
public class InsufficientStockException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }
}
