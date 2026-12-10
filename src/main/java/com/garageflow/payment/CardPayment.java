package com.garageflow.payment;

import com.garageflow.model.enums.PaymentType;

/** Card payment; the reference is the terminal approval code. */
public class CardPayment extends ReferencedPayment {
    public CardPayment() {
        super("[A-Z0-9-]{4,20}", "A card approval code has 4-20 letters, digits or dashes. Never enter the card number.");
    }

    @Override
    public PaymentType type() {
        return PaymentType.CARD;
    }

    @Override
    public String referenceLabel() {
        return "Approval code (optional)";
    }

    @Override
    public String normalizeReference(String reference) {
        String value = super.normalizeReference(reference);
        if (value != null && value.replace("-", "").matches("\\d{13,19}")) {
            throw new com.garageflow.exception.ValidationException("Do not store card numbers.");
        }
        return value;
    }
}
