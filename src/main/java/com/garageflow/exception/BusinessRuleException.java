package com.garageflow.exception;

/** An operation is not allowed in the current state. */
public class BusinessRuleException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
