package com.garageflow.repository;

import com.garageflow.model.Payment;
import java.time.LocalDate;
import java.util.List;

/** Payment storage. */
public interface PaymentRepository extends CrudRepository<Payment, Long> {
    List<Payment> findByOrder(long orderId);

    List<Payment> findBetween(LocalDate from, LocalDate to);
}
