package com.garageflow.payment;

import com.garageflow.model.enums.PaymentType;

/** Factory for payment method objects. */
public final class PaymentMethodFactory {
    private PaymentMethodFactory() {
    }

    public static PaymentMethod of(PaymentType type) {
        return switch (type) {
            case CASH -> new CashPayment();
            case CARD -> new CardPayment();
            case BANK_TRANSFER -> new BankTransferPayment();
        };
    }
}
