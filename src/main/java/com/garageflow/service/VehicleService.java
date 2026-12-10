package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.Vehicle;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.AppointmentRepository;
import com.garageflow.repository.RepairOrderRepository;
import com.garageflow.repository.VehicleRepository;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.util.List;

/** Vehicle rules: validation, uniqueness of VIN and plate, history. */
public class VehicleService extends AbstractService {
    public static final int MAX_MILEAGE = 3_000_000;
    private final VehicleRepository vehicles;
    private final CustomerService customers;
    private final RepairOrderRepository orders;
    private final AppointmentRepository appointments;

    public VehicleService(DatabaseManager db, DataChangeNotifier notifier, Clock clock, VehicleRepository vehicles,
            CustomerService customers, RepairOrderRepository orders, AppointmentRepository appointments) {
        super(db, notifier, clock);
        this.vehicles = vehicles;
        this.customers = customers;
        this.orders = orders;
        this.appointments = appointments;
    }

    /** Validates and cleans the fields in place; the year may be at most next year. */
    public void validate(Vehicle vehicle) {
        ValidationUtils.selected(vehicle.getCustomerId(), "the vehicle owner");
        vehicle.setMake(ValidationUtils.required(vehicle.getMake(), "Make", 50));
        vehicle.setModel(ValidationUtils.required(vehicle.getModel(), "Model", 50));
        ValidationUtils.range(vehicle.getYear(), 1900, today().getYear() + 1, "Year");
        vehicle.setLicensePlate(ValidationUtils.licensePlate(vehicle.getLicensePlate()));
        vehicle.setVin(ValidationUtils.vin(vehicle.getVin()));
        ValidationUtils.range(vehicle.getMileage(), 0, MAX_MILEAGE, "Mileage");
        ValidationUtils.selected(vehicle.getType(), "the vehicle type");
        vehicle.setNotes(ValidationUtils.optional(vehicle.getNotes(), "Notes", 500));
    }

    public Vehicle save(Vehicle vehicle) {
        validate(vehicle);
        customers.get(vehicle.getCustomerId());
        for (Vehicle other : vehicles.findAll()) {
            if (vehicle.getId() != null && vehicle.getId().equals(other.getId())) {
                continue;
            }
            if (other.getVin().equalsIgnoreCase(vehicle.getVin())) {
                throw new ValidationException("Another vehicle already has this VIN.");
            }
            if (other.getLicensePlate().equalsIgnoreCase(vehicle.getLicensePlate())) {
                throw new ValidationException("Another vehicle already has this license plate.");
            }
        }
        vehicles.save(vehicle);
        notifier.dataChanged();
        return vehicle;
    }

    public Vehicle get(Long id) {
        return require(vehicles, id, "vehicle");
    }

    public List<Vehicle> findAll() {
        return vehicles.findAll();
    }

    public List<Vehicle> findByCustomer(long customerId) {
        return vehicles.findByCustomer(customerId);
    }

    /** @return vehicles matching the text in make, model, plate, VIN or owner name */
    public List<Vehicle> search(String text) {
        String query = normalizeQuery(text);
        return vehicles.findAll().stream()
                .filter(v -> query.isEmpty() || contains(v.getMake(), query) || contains(v.getModel(), query)
                        || contains(v.getLicensePlate(), query) || contains(v.getVin(), query)
                        || contains(v.getOwnerName(), query))
                .toList();
    }

    public List<RepairOrder> serviceHistory(long vehicleId) {
        return orders.findByVehicle(vehicleId);
    }

    /** Deletes a vehicle that has no repair orders or appointments. */
    public void delete(long id) {
        Vehicle vehicle = get(id);
        if (!orders.findByVehicle(id).isEmpty() || !appointments.findByVehicle(id).isEmpty()) {
            throw new BusinessRuleException(vehicle.displayName()
                    + " has service history or appointments and cannot be deleted.");
        }
        vehicles.deleteById(id);
        notifier.dataChanged();
    }
}
