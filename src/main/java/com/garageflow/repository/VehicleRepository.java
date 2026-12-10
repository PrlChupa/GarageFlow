package com.garageflow.repository;

import com.garageflow.model.Vehicle;
import java.util.List;

/** Vehicle storage. */
public interface VehicleRepository extends CrudRepository<Vehicle, Long> {
    List<Vehicle> findByCustomer(long customerId);
}
