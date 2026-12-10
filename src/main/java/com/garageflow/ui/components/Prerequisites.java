package com.garageflow.ui.components;

import com.garageflow.config.AppContext;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Appointments, orders and payments refer to customers, vehicles and mechanics. In an empty database those lists
 * are empty, so instead of an unusable form the user gets a short explanation of what to add first.
 */
public final class Prerequisites {
    private Prerequisites() {
    }

    /** @return true when everything required exists; otherwise explains what is missing and returns false */
    public static boolean ensure(Component parent, AppContext ctx, boolean needVehicle, boolean needMechanic) {
        List<String> missing = new ArrayList<>();
        if (ctx.customers().findAll().isEmpty()) {
            missing.add("a customer  (Customers -> New customer)");
        }
        if (needVehicle && ctx.vehicles().findAll().isEmpty()) {
            missing.add("a vehicle  (Vehicles -> Add vehicle)");
        }
        if (needMechanic && ctx.employees().findAvailableMechanics().isEmpty()) {
            missing.add("a mechanic  (Employees -> New employee, role Mechanic)");
        }
        if (missing.isEmpty()) {
            return true;
        }
        JOptionPane.showMessageDialog(parent, "Please add this first:\n\n  - " + String.join("\n  - ", missing)
                + "\n\nThen come back here.", "Nothing to choose from yet", JOptionPane.INFORMATION_MESSAGE);
        return false;
    }

    /** Payments need an order with an unpaid balance. */
    public static boolean ensureOrderToPay(Component parent, AppContext ctx) {
        boolean any = ctx.orders().findAll().stream().anyMatch(o ->
                o.getStatus() != com.garageflow.model.enums.OrderStatus.CANCELLED && o.getBalance().signum() > 0);
        if (!any) {
            JOptionPane.showMessageDialog(parent, "There is no repair order with an unpaid balance.\n"
                    + "Create a repair order with at least one service or part line first.",
                    "Nothing to pay yet", JOptionPane.INFORMATION_MESSAGE);
        }
        return any;
    }
}
