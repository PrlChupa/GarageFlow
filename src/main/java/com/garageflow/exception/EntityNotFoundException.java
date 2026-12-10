package com.garageflow.exception;

/** A requested record does not exist. */
public class EntityNotFoundException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String message) {
        super(message);
    }
}
