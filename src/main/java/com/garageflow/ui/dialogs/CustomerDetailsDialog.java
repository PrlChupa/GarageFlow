package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.Vehicle;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.components.Ui;
import com.garageflow.util.DateUtils;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JTabbedPane;

/** Customer data with vehicle history, repair history and appointments. */
public class CustomerDetailsDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public CustomerDetailsDialog(Window owner, AppContext ctx, Customer customer) {
        super(owner, "Customer: " + customer.getFullName(), ModalityType.APPLICATION_MODAL);
        long id = customer.getId();
        var content = Ui.whitePanel(new BorderLayout(0, 12), 16);
        content.add(Ui.infoGrid("Name", customer.getFullName(), "Phone", customer.getPhone(),
                "Email", customer.getEmail(), "Address", customer.getAddress(),
                "Customer since", DateUtils.format(customer.getCreatedDate())), BorderLayout.NORTH);

        EntityTable<Vehicle> vehicles = new EntityTable<>(List.of(
                Column.<Vehicle>text("Vehicle", v -> v.getMake() + " " + v.getModel()),
                Column.<Vehicle>of("Year", Integer.class, Vehicle::getYear),
                Column.<Vehicle>text("Plate", Vehicle::getLicensePlate),
                Column.<Vehicle>text("VIN", Vehicle::getVin),
                Column.<Vehicle>of("Mileage", Integer.class, Vehicle::getMileage)));
        vehicles.setRows(ctx.customers().vehiclesOf(id));

        EntityTable<RepairOrder> orders = new EntityTable<>(List.of(
                Column.<RepairOrder>text("Order", RepairOrder::getOrderNumber),
                Column.<RepairOrder>of("Created", java.time.LocalDateTime.class, RepairOrder::getCreatedAt),
                Column.<RepairOrder>text("Vehicle", RepairOrder::getVehicleLabel),
                Column.<RepairOrder>of("Status", com.garageflow.model.enums.OrderStatus.class, RepairOrder::getStatus),
                Column.<RepairOrder>of("Total", java.math.BigDecimal.class, RepairOrder::getTotalCost),
                Column.<RepairOrder>of("Balance", java.math.BigDecimal.class, RepairOrder::getBalance)));
        orders.setRows(ctx.customers().repairHistory(id));

        EntityTable<Appointment> appointments = new EntityTable<>(List.of(
                Column.<Appointment>of("Start", java.time.LocalDateTime.class, Appointment::getStart),
                Column.<Appointment>text("Vehicle", Appointment::getVehicleLabel),
                Column.<Appointment>text("Reason", Appointment::getReason),
                Column.<Appointment>of("Status", com.garageflow.model.enums.AppointmentStatus.class, Appointment::getStatus)));
        appointments.setRows(ctx.customers().appointmentsOf(id));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);
        tabs.addTab("Vehicles (" + vehicles.rowCount() + ")", vehicles);
        tabs.addTab("Repair history (" + orders.rowCount() + ")", orders);
        tabs.addTab("Appointments (" + appointments.rowCount() + ")", appointments);
        content.add(tabs, BorderLayout.CENTER);
        setContentPane(content);
        setPreferredSize(new Dimension(820, 520));
        pack();
        setLocationRelativeTo(owner);
    }
}
