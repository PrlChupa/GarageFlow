package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.Employee;
import com.garageflow.model.Vehicle;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.util.DateUtils;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;

/** Schedule or reschedule an appointment. Overlaps are rejected by the service. */
public class AppointmentDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Appointment existing;
    private final JComboBox<Customer> customer;
    private final JComboBox<Vehicle> vehicle = new JComboBox<>();
    private final JComboBox<Employee> mechanic;
    private final JTextField start = Fields.text(22);
    private final JSpinner duration = Fields.integer(60, 15, 480);
    private final JTextField reason = Fields.text(22);

    public AppointmentDialog(Window owner, AppContext ctx, Appointment existing) {
        super(owner, existing == null ? "New appointment" : "Edit appointment", "Save");
        this.ctx = ctx;
        this.existing = existing;
        customer = Fields.combo(ctx.customers().findAll());
        mechanic = Fields.combo(ctx.employees().findAvailableMechanics());
        Fields.dark(vehicle);
        customer.addActionListener(e -> reloadVehicles());
        start.setText(DateUtils.format(LocalDate.now().plusDays(1).atTime(9, 0)));
        if (existing != null) {
            Fields.select(customer, ctx.customers().get(existing.getCustomerId()));
            reloadVehicles();
            Fields.select(vehicle, ctx.vehicles().get(existing.getVehicleId()));
            Fields.select(mechanic, ctx.employees().get(existing.getMechanicId()));
            start.setText(DateUtils.format(existing.getStart()));
            duration.setValue(existing.getDurationMinutes());
            reason.setText(existing.getReason());
        } else {
            reloadVehicles();
        }
        addRow("Customer *", customer);
        addRow("Vehicle *", vehicle);
        addRow("Mechanic *", mechanic);
        addRow("Date and time * (YYYY-MM-DD HH:MM)", start);
        addRow("Duration (minutes) *", duration);
        addRow("Reason *", reason);
    }

    private void reloadVehicles() {
        vehicle.removeAllItems();
        Customer selected = Fields.selected(customer);
        if (selected != null) {
            ctx.vehicles().findByCustomer(selected.getId()).forEach(vehicle::addItem);
        }
    }

    @Override
    protected void save() {
        Appointment appointment = new Appointment();
        if (existing != null) {
            appointment.setId(existing.getId());
            appointment.setStatus(existing.getStatus());
        }
        Customer selectedCustomer = Fields.selected(customer);
        Vehicle selectedVehicle = Fields.selected(vehicle);
        Employee selectedMechanic = Fields.selected(mechanic);
        appointment.setCustomerId(selectedCustomer == null ? null : selectedCustomer.getId());
        appointment.setVehicleId(selectedVehicle == null ? null : selectedVehicle.getId());
        appointment.setMechanicId(selectedMechanic == null ? null : selectedMechanic.getId());
        LocalDateTime when = DateUtils.parseDateTime(start.getText(), "Date and time");
        appointment.setStart(when);
        appointment.setDurationMinutes(Fields.intValue(duration, "Duration"));
        appointment.setReason(reason.getText());
        ctx.appointments().save(appointment);
        Notifications.success("Appointment on " + DateUtils.format(when) + " saved.");
    }
}
