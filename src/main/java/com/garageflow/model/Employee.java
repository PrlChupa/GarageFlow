package com.garageflow.model;

import com.garageflow.model.enums.EmployeeRole;
import java.math.BigDecimal;
import java.time.LocalDate;

/** A staff member. Concrete subclasses define role specific behaviour. */
public abstract class Employee extends BaseEntity {
    private String fullName;
    private String phone;
    private String email;
    private String position;
    private BigDecimal salary;
    private LocalDate hireDate;
    private boolean active = true;

    public abstract EmployeeRole getRole();

    /** @return whether repair orders and appointments may be assigned to this person */
    public abstract boolean canPerformRepairs();

    /** @return one line describing what this person is responsible for */
    public abstract String responsibilities();

    @Override
    public String displayName() {
        return fullName;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    /** @return the salary, or null when not recorded */
    public BigDecimal getSalary() {
        return salary;
    }

    public void setSalary(BigDecimal salary) {
        this.salary = salary;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
