package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Employee;
import com.garageflow.model.enums.EmployeeRole;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.dialogs.EmployeeDialog;
import com.garageflow.ui.components.Theme;
import java.awt.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;

/** Employees (mechanics and managers) with activation instead of deletion. */
public class EmployeesPanel extends CrudPanel<Employee> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<String> status = Fields.combo(List.of("Active and inactive", "Active only", "Inactive only"));
    private final JComboBox<String> role = Fields.combo(List.of("All roles", "Mechanics", "Managers"));
    private final AppButton toggle;

    public EmployeesPanel(AppContext ctx) {
        super(ctx, "Employees", List.of(
                Column.<Employee>of("ID", Long.class, Employee::getId),
                Column.<Employee>text("Full name", Employee::getFullName),
                Column.<Employee>of("Role", EmployeeRole.class, Employee::getRole),
                Column.<Employee>text("Position", Employee::getPosition),
                Column.<Employee>text("Responsibilities", Employee::responsibilities),
                Column.<Employee>text("Phone", Employee::getPhone),
                Column.<Employee>of("Salary", BigDecimal.class, Employee::getSalary),
                Column.<Employee>of("Hired", LocalDate.class, Employee::getHireDate),
                Column.<Employee>of("Active", Boolean.class, Employee::isActive)),
                e -> e.isActive() ? null : Theme.INACTIVE_TEXT);
        addFilter("Role:", role);
        addFilter("Status:", status);
        role.addActionListener(e -> refresh());
        status.addActionListener(e -> refresh());
        addAction("Edit", AppButton.Style.SECONDARY, e -> {
            if (new EmployeeDialog(window(), ctx, e).showDialog()) {
                refresh();
            }
        });
        toggle = addAction("Deactivate", AppButton.Style.DANGER, e -> {
            ctx.employees().setActive(e.getId(), !e.isActive());
            Notifications.success(e.getFullName() + (e.isActive() ? " deactivated." : " activated."));
            refresh();
        });
        table.onSelectionChanged(e -> toggle.setText(e != null && !e.isActive() ? "Activate" : "Deactivate"));
        addGlobalAction("+ Add employee", AppButton.Style.PRIMARY, () -> {
            if (new EmployeeDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(40, 150, 80, 150, 250, 120, 90, 90, 60);
    }

    @Override
    protected Supplier<List<Employee>> loader(String search) {
        int statusIndex = status.getSelectedIndex();
        int roleIndex = role.getSelectedIndex();
        return () -> ctx.employees().search(search).stream()
                .filter(e -> statusIndex == 0 || (statusIndex == 1) == e.isActive())
                .filter(e -> roleIndex == 0 || (roleIndex == 1) == (e.getRole() == EmployeeRole.MECHANIC))
                .toList();
    }
}
