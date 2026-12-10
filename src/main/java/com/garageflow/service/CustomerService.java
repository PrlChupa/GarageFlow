package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.Vehicle;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.AppointmentRepository;
import com.garageflow.repository.CrudRepository;
import com.garageflow.repository.RepairOrderRepository;
import com.garageflow.repository.VehicleRepository;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.util.List;

/** Customer rules: validation, safe deletion and history lookups. */
public class CustomerService extends AbstractService {
    private final CrudRepository<Customer, Long> customers;
    private final VehicleRepository vehicles;
    private final RepairOrderRepository orders;
    private final AppointmentRepository appointments;

    public CustomerService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            CrudRepository<Customer, Long> customers, VehicleRepository vehicles,
            RepairOrderRepository orders, AppointmentRepository appointments) {
        super(db, notifier, clock);
        this.customers = customers;
        this.vehicles = vehicles;
        this.orders = orders;
        this.appointments = appointments;
    }

    /** Validates and cleans the fields in place. */
    public static void validate(Customer customer) {
        customer.setFullName(ValidationUtils.required(customer.getFullName(), "Full name", 100));
        customer.setPhone(ValidationUtils.phone(customer.getPhone()));
        customer.setEmail(ValidationUtils.email(customer.getEmail()));
        customer.setAddress(ValidationUtils.optional(customer.getAddress(), "Address", 200));
    }

    public Customer save(Customer customer) {
        validate(customer);
        if (customer.isNew() && customer.getCreatedDate() == null) {
            customer.setCreatedDate(today());
        }
        customers.save(customer);
        notifier.dataChanged();
        return customer;
    }

    public Customer get(Long id) {
        return require(customers, id, "customer");
    }

    public List<Customer> findAll() {
        return customers.findAll();
    }

    /** @return customers whose name, phone, email or address contains the text */
    public List<Customer> search(String text) {
        String query = normalizeQuery(text);
        return customers.findAll().stream()
                .filter(c -> query.isEmpty() || contains(c.getFullName(), query) || contains(c.getPhone(), query)
                        || contains(c.getEmail(), query) || contains(c.getAddress(), query))
                .toList();
    }

    /** Deletes a customer only if no vehicle, repair order or appointment refers to them. */
    public void delete(long id) {
        Customer customer = get(id);
        if (!vehicles.findByCustomer(id).isEmpty()) {
            throw new BusinessRuleException(customer.getFullName()
                    + " still owns vehicles. Repair and payment history is kept, so the customer cannot be deleted.");
        }
        if (!orders.findByCustomer(id).isEmpty() || !appointments.findByCustomer(id).isEmpty()) {
            throw new BusinessRuleException(customer.getFullName()
                    + " has repair orders or appointments and cannot be deleted.");
        }
        customers.deleteById(id);
        notifier.dataChanged();
    }

    public List<Vehicle> vehiclesOf(long customerId) {
        return vehicles.findByCustomer(customerId);
    }

    public List<RepairOrder> repairHistory(long customerId) {
        return orders.findByCustomer(customerId);
    }

    public List<Appointment> appointmentsOf(long customerId) {
        return appointments.findByCustomer(customerId);
    }
}
