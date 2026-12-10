package com.garageflow.payment;

import com.garageflow.model.enums.PaymentType;

/** Bank transfer; the reference is the bank's transfer identifier. */
public class BankTransferPayment extends ReferencedPayment {
    public BankTransferPayment() {
        super("[A-Z0-9 /-]{6,40}", "A transfer reference has 6-40 letters, digits, spaces, / or -.");
    }

    @Override
    public PaymentType type() {
        return PaymentType.BANK_TRANSFER;
    }

    @Override
    public String referenceLabel() {
        return "Transfer reference (optional)";
    }
}
