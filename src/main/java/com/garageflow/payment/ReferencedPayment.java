package com.garageflow.payment;

import com.garageflow.exception.ValidationException;

/** Shared rule for methods that may carry a reference of a method specific shape. */
public abstract class ReferencedPayment implements PaymentMethod {
    private final String pattern;
    private final String rule;

    protected ReferencedPayment(String pattern, String rule) {
        this.pattern = pattern;
        this.rule = rule;
    }

    @Override
    public String normalizeReference(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        String value = reference.trim().toUpperCase(java.util.Locale.ROOT);
        if (!value.matches(pattern)) {
            throw new ValidationException(rule);
        }
        return value;
    }
}
