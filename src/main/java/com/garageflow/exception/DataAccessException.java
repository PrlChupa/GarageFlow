package com.garageflow.exception;

/** Wraps a technical database failure. The cause is logged, the message is user friendly. */
public class DataAccessException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
