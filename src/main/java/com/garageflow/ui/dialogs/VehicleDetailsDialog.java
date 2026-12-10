package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JDialog;

/** Vehicle data and its service history. */
public class VehicleDetailsDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public VehicleDetailsDialog(Window owner, AppContext ctx, Vehicle vehicle) {
        super(owner, "Vehicle: " + vehicle.displayName(), ModalityType.APPLICATION_MODAL);
        var content = Ui.whitePanel(new BorderLayout(0, 12), 16);
        content.add(Ui.infoGrid("Owner", vehicle.getOwnerName(), "Vehicle", vehicle.getMake() + " " + vehicle.getModel()
                + " (" + vehicle.getYear() + ")", "License plate", vehicle.getLicensePlate(), "VIN", vehicle.getVin(),
                "Mileage", vehicle.getMileage() + " km", "Type", vehicle.getType().label(),
                "Notes", vehicle.getNotes()), BorderLayout.NORTH);
        EntityTable<RepairOrder> history = new EntityTable<>(List.of(
                Column.<RepairOrder>text("Order", RepairOrder::getOrderNumber),
                Column.<RepairOrder>of("Created", LocalDateTime.class, RepairOrder::getCreatedAt),
                Column.<RepairOrder>text("Problem", RepairOrder::getProblem),
                Column.<RepairOrder>of("Status", OrderStatus.class, RepairOrder::getStatus),
                Column.<RepairOrder>of("Total", BigDecimal.class, RepairOrder::getTotalCost)));
        history.setRows(ctx.vehicles().serviceHistory(vehicle.getId()));
        content.add(Ui.heading("Service history (" + history.rowCount() + ")"), BorderLayout.CENTER);
        var south = Ui.whitePanel(new BorderLayout(), 0);
        south.add(history, BorderLayout.CENTER);
        south.setPreferredSize(new Dimension(760, 240));
        content.add(south, BorderLayout.SOUTH);
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }
}
