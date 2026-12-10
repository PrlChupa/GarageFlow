package com.garageflow.exception;

/** User input is missing or malformed. */
public class ValidationException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
