package com.garageflow.payment;

import com.garageflow.exception.ValidationException;
import com.garageflow.model.enums.PaymentType;

/** Cash has no transaction reference. */
public class CashPayment implements PaymentMethod {
    @Override
    public PaymentType type() {
        return PaymentType.CASH;
    }

    @Override
    public String referenceLabel() {
        return "Reference (not used for cash)";
    }

    @Override
    public String normalizeReference(String reference) {
        if (reference != null && !reference.isBlank()) {
            throw new ValidationException("Cash payments do not take a transaction reference.");
        }
        return null;
    }
}
