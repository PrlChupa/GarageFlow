package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.VehicleType;
import com.garageflow.ui.components.Prerequisites;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.dialogs.VehicleDetailsDialog;
import com.garageflow.ui.dialogs.VehicleDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;

/** Vehicle list with search, type filter, edit, details and delete. */
public class VehiclesPanel extends CrudPanel<Vehicle> {
    private static final long serialVersionUID = 1L;
    private static final String ALL = "All types";
    private final JComboBox<Object> type;

    public VehiclesPanel(AppContext ctx) {
        super(ctx, "Vehicles", List.of(
                Column.<Vehicle>of("ID", Long.class, Vehicle::getId),
                Column.<Vehicle>text("Make", Vehicle::getMake),
                Column.<Vehicle>text("Model", Vehicle::getModel),
                Column.<Vehicle>of("Year", Integer.class, Vehicle::getYear),
                Column.<Vehicle>text("License plate", Vehicle::getLicensePlate),
                Column.<Vehicle>text("VIN", Vehicle::getVin),
                Column.<Vehicle>of("Mileage (km)", Integer.class, Vehicle::getMileage),
                Column.<Vehicle>of("Type", VehicleType.class, Vehicle::getType),
                Column.<Vehicle>text("Owner", Vehicle::getOwnerName)), null);
        List<Object> options = new ArrayList<>();
        options.add(ALL);
        options.addAll(List.of(VehicleType.values()));
        type = Fields.combo(options);
        type.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                Object shown = value instanceof VehicleType t ? t.label() : value;
                return super.getListCellRendererComponent(list, shown, index, selected, focus);
            }
        });
        addFilter("Type:", type);
        type.addActionListener(e -> refresh());
        addAction("Service history", AppButton.Style.SECONDARY, this::onOpen);
        addAction("Edit", AppButton.Style.SECONDARY, v -> {
            if (new VehicleDialog(window(), ctx, v, null).showDialog()) {
                refresh();
            }
        });
        addAction("Delete", AppButton.Style.DANGER, this::delete);
        addGlobalAction("+ Add vehicle", AppButton.Style.PRIMARY, () -> {
            if (Prerequisites.ensure(this, ctx, false, false) && new VehicleDialog(window(), ctx, null, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(50, 100, 110, 60, 110, 190, 100, 100, 170);
    }

    @Override
    protected void onOpen(Vehicle vehicle) {
        new VehicleDetailsDialog(window(), ctx, vehicle).setVisible(true);
    }

    private void delete(Vehicle vehicle) {
        if (ErrorHandler.confirm(this, "Delete vehicle " + vehicle.displayName() + "?", "Confirm delete")) {
            ctx.vehicles().delete(vehicle.getId());
            Notifications.success("Vehicle deleted.");
            refresh();
        }
    }

    @Override
    protected Supplier<List<Vehicle>> loader(String search) {
        Object selected = type.getSelectedItem();
        return () -> ctx.vehicles().search(search).stream()
                .filter(v -> !(selected instanceof VehicleType t) || v.getType() == t).toList();
    }
}
