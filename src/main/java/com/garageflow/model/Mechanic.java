package com.garageflow.model;

import com.garageflow.model.enums.EmployeeRole;

/** An employee who repairs vehicles. */
public class Mechanic extends Employee {
    private String specialty;

    @Override
    public EmployeeRole getRole() {
        return EmployeeRole.MECHANIC;
    }

    @Override
    public boolean canPerformRepairs() {
        return isActive();
    }

    @Override
    public String responsibilities() {
        return "Repairs vehicles" + (specialty == null ? "" : ": " + specialty);
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }
}
