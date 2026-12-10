package com.garageflow.exception;

/** Base class of all application errors; messages are safe to show to the user. */
public class GarageFlowException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public GarageFlowException(String message) {
        super(message);
    }

    public GarageFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
