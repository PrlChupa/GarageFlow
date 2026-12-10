package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Payment;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentStatus;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.payment.PaymentMethod;
import com.garageflow.payment.PaymentMethodFactory;
import com.garageflow.repository.PaymentRepository;
import com.garageflow.repository.RepairOrderRepository;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.ValidationUtils;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Records payments and keeps them consistent with the order total. Overpayment is not supported. */
public class PaymentService extends AbstractService {
    /** Money situation of one order. */
    public record Summary(BigDecimal total, BigDecimal paid, BigDecimal balance, PaymentStatus status) {
    }

    private final PaymentRepository payments;
    private final RepairOrderRepository orders;

    public PaymentService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            PaymentRepository payments, RepairOrderRepository orders) {
        super(db, notifier, clock);
        this.payments = payments;
        this.orders = orders;
    }

    public static Summary summarize(RepairOrder order) {
        return new Summary(order.getTotalCost(), order.getAmountPaid(), order.getBalance(), order.getPaymentStatus());
    }

    public Payment recordPayment(long orderId, BigDecimal amount, PaymentType type, String reference) {
        return recordPayment(orderId, amount, type, reference, now());
    }

    /** @param paidAt when the money was received; may be in the past, never in the future */
    public Payment recordPayment(long orderId, BigDecimal amount, PaymentType type, String reference,
            LocalDateTime paidAt) {
        Payment saved = db.inTransaction(() -> {
            RepairOrder order = require(orders, orderId, "repair order");
            if (order.getStatus() == OrderStatus.CANCELLED) {
                throw new BusinessRuleException("Payments cannot be recorded for a cancelled order.");
            }
            BigDecimal value = ValidationUtils.money(amount, "Payment amount");
            if (value.signum() <= 0) {
                throw new ValidationException("Payment amount must be greater than zero.");
            }
            ValidationUtils.selected(type, "a payment method");
            PaymentMethod method = PaymentMethodFactory.of(type);
            if (paidAt.isAfter(now().plusMinutes(1))) {
                throw new ValidationException("The payment date cannot be in the future.");
            }
            if (value.compareTo(order.getBalance()) > 0) {
                throw new BusinessRuleException("Overpayment is not allowed. The remaining balance is "
                        + CurrencyUtils.format(order.getBalance()) + ".");
            }
            Payment payment = new Payment();
            payment.setRepairOrderId(orderId);
            payment.setAmount(value);
            payment.setPaidAt(paidAt);
            payment.setMethod(method.type());
            payment.setReference(method.normalizeReference(reference));
            return payments.save(payment);
        });
        notifier.dataChanged();
        return saved;
    }

    public List<Payment> historyOf(long orderId) {
        return payments.findByOrder(orderId);
    }

    public List<Payment> findAll() {
        return payments.findAll();
    }

    /** @param type optional filter on the payment method */
    public List<Payment> search(String text, PaymentType type) {
        String query = normalizeQuery(text);
        return payments.findAll().stream()
                .filter(p -> query.isEmpty() || contains(p.getOrderNumber(), query) || contains(p.getCustomerName(), query)
                        || contains(p.getReference(), query))
                .filter(p -> type == null || p.getMethod() == type)
                .toList();
    }

    public List<Payment> findBetween(LocalDate from, LocalDate to) {
        return payments.findBetween(from, to);
    }
}
