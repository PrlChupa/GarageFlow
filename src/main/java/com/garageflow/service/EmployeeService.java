package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Employee;
import com.garageflow.model.Mechanic;
import com.garageflow.model.RepairOrder;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.CrudRepository;
import com.garageflow.repository.RepairOrderRepository;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.util.List;

/** Employee rules. Employees are deactivated, never deleted, so history stays intact. */
public class EmployeeService extends AbstractService {
    private final CrudRepository<Employee, Long> employees;
    private final RepairOrderRepository orders;

    public EmployeeService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            CrudRepository<Employee, Long> employees, RepairOrderRepository orders) {
        super(db, notifier, clock);
        this.employees = employees;
        this.orders = orders;
    }

    public void validate(Employee employee) {
        employee.setFullName(ValidationUtils.required(employee.getFullName(), "Full name", 100));
        employee.setPhone(ValidationUtils.phone(employee.getPhone()));
        employee.setEmail(ValidationUtils.email(employee.getEmail()));
        employee.setPosition(ValidationUtils.required(employee.getPosition(), "Position", 60));
        if (employee.getSalary() != null) {
            employee.setSalary(ValidationUtils.money(employee.getSalary(), "Salary"));
        }
        if (employee.getHireDate() == null) {
            throw new ValidationException("Hire date is required.");
        }
        if (employee.getHireDate().isAfter(today())) {
            throw new ValidationException("Hire date cannot be in the future.");
        }
        if (employee instanceof Mechanic mechanic) {
            mechanic.setSpecialty(ValidationUtils.required(mechanic.getSpecialty(), "Specialty", 100));
        }
    }

    public Employee save(Employee employee) {
        validate(employee);
        if (!employee.isActive() && !employee.isNew()) {
            ensureNoOpenOrders(employee);
        }
        employees.save(employee);
        notifier.dataChanged();
        return employee;
    }

    public Employee get(Long id) {
        return require(employees, id, "employee");
    }

    public void setActive(long id, boolean active) {
        Employee employee = get(id);
        if (!active) {
            ensureNoOpenOrders(employee);
        }
        employee.setActive(active);
        employees.save(employee);
        notifier.dataChanged();
    }

    private void ensureNoOpenOrders(Employee employee) {
        long open = orders.findAll().stream()
                .filter(o -> employee.getId().equals(o.getMechanicId()) && o.getStatus().isActive())
                .count();
        if (open > 0) {
            throw new BusinessRuleException(employee.getFullName() + " is assigned to " + open
                    + " open repair order(s). Reassign them before deactivating.");
        }
    }

    public List<Employee> findAll() {
        return employees.findAll();
    }

    /** @return active employees who can be assigned repair work */
    public List<Employee> findAvailableMechanics() {
        return employees.findAll().stream().filter(Employee::canPerformRepairs).toList();
    }

    public List<Employee> search(String text) {
        String query = normalizeQuery(text);
        return employees.findAll().stream()
                .filter(e -> query.isEmpty() || contains(e.getFullName(), query) || contains(e.getPosition(), query)
                        || contains(e.getPhone(), query) || contains(e.getEmail(), query)
                        || contains(e.getRole().label(), query)
                        || (e instanceof Mechanic m && contains(m.getSpecialty(), query)))
                .toList();
    }

    public List<RepairOrder> assignedOrders(long employeeId) {
        return orders.findAll().stream().filter(o -> Long.valueOf(employeeId).equals(o.getMechanicId())).toList();
    }
}
