package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Employee;
import com.garageflow.model.EmployeeFactory;
import com.garageflow.model.Mechanic;
import com.garageflow.model.enums.EmployeeRole;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.RandomButton;
import com.garageflow.ui.components.SearchCombo;
import com.garageflow.util.DateUtils;
import com.garageflow.util.Presets;
import com.garageflow.util.ValidationUtils;
import java.awt.Window;
import java.time.LocalDate;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/**
 * Add or edit an employee. Name, position and specialty are searchable lists with ready values;
 * "Fill randomly" completes the whole form. The role cannot change after the employee was created.
 */
public class EmployeeDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Employee existing;
    private final JComboBox<EmployeeRole> role = Fields.combo(java.util.List.of(EmployeeRole.values()));
    private final SearchCombo name = new SearchCombo(Presets.sampleNames());
    private final JTextField phone = Fields.text(26);
    private final JTextField email = Fields.text(26);
    private final SearchCombo position = new SearchCombo(Presets.mechanicPositions());
    private final SearchCombo specialty = new SearchCombo(Presets.specialties());
    private final JTextField salary = Fields.text(26);
    private final JTextField hireDate = Fields.text(DateUtils.format(LocalDate.now()), 26);
    private final JCheckBox active = new JCheckBox("Active", true);

    public EmployeeDialog(Window owner, AppContext ctx, Employee existing) {
        super(owner, existing == null ? "Add employee" : "Edit employee", "Save");
        this.ctx = ctx;
        this.existing = existing;
        if (existing != null) {
            role.setSelectedItem(existing.getRole());
            role.setEnabled(false);
            name.setValue(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            if (existing instanceof Mechanic mechanic) {
                specialty.setValue(mechanic.getSpecialty());
            }
            salary.setText(existing.getSalary() == null ? "" : existing.getSalary().toPlainString());
            hireDate.setText(DateUtils.format(existing.getHireDate()));
            active.setSelected(existing.isActive());
        }
        updateForRole();
        if (existing != null) {
            position.setValue(existing.getPosition());
        }
        role.addActionListener(e -> updateForRole());
        // The e-mail is suggested from the name while it is empty or still the suggested one.
        name.addActionListener(e -> suggestEmail());

        if (existing == null) {
            AppButton random = new AppButton("Fill randomly", AppButton.Style.PRIMARY);
            random.addActionListener(e -> fillRandom());
            addRow("Quick fill", random);
        }
        addRow("Role *", role);
        addRow("Full name * (type to search)", RandomButton.beside(name, "Random", () -> {
            name.setValue(Presets.randomName());
            suggestEmail();
        }));
        addRow("Phone *", RandomButton.beside(phone, "Random", () -> phone.setText(Presets.randomPhone())));
        addRow("Email", email);
        addRow("Position * (type to search)", position);
        addRow("Specialty (mechanics) *", specialty);
        addRow("Salary (optional)", salary);
        addRow("Hire date * (YYYY-MM-DD)", hireDate);
        addRow("Status", active);
    }

    private boolean isMechanic() {
        return role.getSelectedItem() == EmployeeRole.MECHANIC;
    }

    private void updateForRole() {
        position.setItems(isMechanic() ? Presets.mechanicPositions() : Presets.managerPositions());
        specialty.setEnabled(isMechanic());
    }

    private void suggestEmail() {
        String text = email.getText().trim();
        if (text.isEmpty() || text.endsWith("@garageflow.example")) {
            email.setText(name.value().isEmpty() ? "" : Presets.emailFor(name.value()));
        }
    }

    private void fillRandom() {
        name.setValue(Presets.randomName());
        phone.setText(Presets.randomPhone());
        email.setText(Presets.emailFor(name.value()));
        position.setValue(Presets.pick(isMechanic() ? Presets.mechanicPositions() : Presets.managerPositions()));
        specialty.setValue(isMechanic() ? Presets.pick(Presets.specialties()) : "");
    }

    @Override
    protected void save() {
        EmployeeRole selectedRole = Fields.selected(role);
        Employee employee = EmployeeFactory.create(selectedRole);
        if (existing != null) {
            employee.setId(existing.getId());
        }
        employee.setFullName(name.value());
        employee.setPhone(phone.getText());
        employee.setEmail(email.getText());
        employee.setPosition(position.value());
        if (employee instanceof Mechanic mechanic) {
            mechanic.setSpecialty(specialty.value());
        }
        employee.setSalary(salary.getText().isBlank() ? null : ValidationUtils.parseMoney(salary.getText(), "Salary"));
        employee.setHireDate(DateUtils.parseDate(hireDate.getText(), "Hire date"));
        employee.setActive(active.isSelected());
        ctx.employees().save(employee);
        Notifications.success("Employee " + employee.getFullName() + " saved.");
    }
}
