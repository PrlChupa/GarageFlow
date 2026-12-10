package com.garageflow.model;

import com.garageflow.model.enums.EmployeeRole;

/** An employee who runs the workshop and is not assigned repair work. */
public class Manager extends Employee {
    @Override
    public EmployeeRole getRole() {
        return EmployeeRole.MANAGER;
    }

    @Override
    public boolean canPerformRepairs() {
        return false;
    }

    @Override
    public String responsibilities() {
        return "Manages staff, customers and finances";
    }
}
