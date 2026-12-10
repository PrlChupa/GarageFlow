package com.garageflow.model;

import com.garageflow.model.enums.EmployeeRole;

/** Factory that picks the Employee subclass for a role. */
public final class EmployeeFactory {
    private EmployeeFactory() {
    }

    public static Employee create(EmployeeRole role) {
        return switch (role) {
            case MECHANIC -> new Mechanic();
            case MANAGER -> new Manager();
        };
    }
}
