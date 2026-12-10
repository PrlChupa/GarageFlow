package com.garageflow.repository;
import com.garageflow.model.InventoryTransaction;
import java.util.List;
public interface InventoryTransactionRepository extends CrudRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findByPart(long partId);
}
