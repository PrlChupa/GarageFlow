package com.garageflow.repository;

import com.garageflow.model.InventoryTransaction;
import java.util.List;

/** Stock movement log. */
public interface InventoryTransactionRepository extends CrudRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findByPart(long partId);
}
