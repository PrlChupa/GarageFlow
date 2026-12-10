package com.garageflow.payment;

import com.garageflow.model.enums.PaymentType;

/** Behaviour that differs between ways of paying. */
public interface PaymentMethod {
    PaymentType type();

    /** @return the label of the reference input shown to the user */
    String referenceLabel();

    /**
     * Checks and cleans the optional transaction reference.
     *
     * @return the value to store, or null when there is none
     * @throws com.garageflow.exception.ValidationException if the reference is malformed
     */
    String normalizeReference(String reference);
}
