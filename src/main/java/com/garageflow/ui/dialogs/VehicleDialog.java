package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Customer;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.VehicleType;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.RandomButton;
import com.garageflow.ui.components.SearchCombo;
import com.garageflow.util.Presets;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Add or edit a vehicle. Make and model are searchable lists; "Random" buttons fill fields quickly. */
public class VehicleDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Vehicle existing;
    private final JComboBox<Customer> owner;
    private final SearchCombo make = new SearchCombo(Presets.makes());
    private final SearchCombo model = new SearchCombo(Presets.modelNames(null));
    private final JSpinner year = Fields.integer(LocalDate.now().getYear(), 1900, LocalDate.now().getYear() + 1);
    private final JTextField plate = Fields.text(24);
    private final JTextField vin = Fields.text(24);
    private final JSpinner mileage = Fields.integer(0, 0, 3_000_000);
    private final JComboBox<VehicleType> type = Fields.combo(java.util.List.of(VehicleType.values()));
    private final JTextArea notes = Fields.area(3, 24);

    /** @param existing the vehicle to edit, or null to add one; @param presetOwner owner to preselect, may be null */
    public VehicleDialog(Window owner, AppContext ctx, Vehicle existing, Customer presetOwner) {
        super(owner, existing == null ? "Add vehicle" : "Edit vehicle", "Save");
        this.ctx = ctx;
        this.existing = existing;
        this.owner = Fields.combo(ctx.customers().findAll());
        if (existing != null) {
            Fields.select(this.owner, ctx.customers().get(existing.getCustomerId()));
            make.setValue(existing.getMake());
            model.setItems(Presets.modelNames(existing.getMake()));
            model.setValue(existing.getModel());
            year.setValue(existing.getYear());
            plate.setText(existing.getLicensePlate());
            vin.setText(existing.getVin());
            mileage.setValue(existing.getMileage());
            type.setSelectedItem(existing.getType());
            notes.setText(existing.getNotes());
        } else if (presetOwner != null) {
            Fields.select(this.owner, presetOwner);
        }
        // The model list follows the chosen make; a known model also sets the vehicle type.
        make.addActionListener(e -> model.setItems(Presets.modelNames(make.value())));
        model.addActionListener(e -> {
            VehicleType known = Presets.typeOf(make.value(), model.value());
            if (known != null) {
                type.setSelectedItem(known);
            }
        });

        AppButton random = new AppButton("Random car");
        random.addActionListener(e -> fillRandom());
        AppButton plateAndVin = new AppButton("New plate + VIN");
        plateAndVin.addActionListener(e -> {
            plate.setText(Presets.randomPlate());
            vin.setText(Presets.randomVin());
        });
        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quick.setOpaque(false);
        quick.add(random);
        quick.add(plateAndVin);

        addRow("Quick fill", quick);
        addRow("Owner *", this.owner);
        addRow("Make * (type to search)", make);
        addRow("Model * (type to search)", model);
        addRow("Year *", year);
        addRow("License plate *", RandomButton.beside(plate, "Random", () -> plate.setText(Presets.randomPlate())));
        addRow("VIN * (17 characters)", RandomButton.beside(vin, "Random", () -> vin.setText(Presets.randomVin())));
        addRow("Mileage (km) *", mileage);
        addRow("Vehicle type *", type);
        addRow("Notes", Fields.scroll(notes));
    }

    private void fillRandom() {
        String randomMake = Presets.randomMake();
        Presets.CarModel randomModel = Presets.randomModel(randomMake);
        make.setValue(randomMake);
        model.setItems(Presets.modelNames(randomMake));
        model.setValue(randomModel.name());
        type.setSelectedItem(randomModel.type());
        year.setValue(Presets.randomYear(LocalDate.now().getYear()));
        mileage.setValue(Presets.randomMileage());
        if (plate.getText().isBlank()) {
            plate.setText(Presets.randomPlate());
        }
        if (vin.getText().isBlank()) {
            vin.setText(Presets.randomVin());
        }
    }

    @Override
    protected void save() {
        Vehicle vehicle = new Vehicle();
        if (existing != null) {
            vehicle.setId(existing.getId());
        }
        Customer selectedOwner = Fields.selected(owner);
        vehicle.setCustomerId(selectedOwner == null ? null : selectedOwner.getId());
        vehicle.setMake(make.value());
        vehicle.setModel(model.value());
        vehicle.setYear(Fields.intValue(year, "Year"));
        vehicle.setLicensePlate(plate.getText());
        vehicle.setVin(vin.getText());
        vehicle.setMileage(Fields.intValue(mileage, "Mileage"));
        vehicle.setType(Fields.selected(type));
        vehicle.setNotes(notes.getText());
        ctx.vehicles().save(vehicle);
        Notifications.success("Vehicle " + vehicle.displayName() + " saved.");
    }
}
