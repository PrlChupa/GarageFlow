package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Part;
import com.garageflow.model.RepairTask;
import com.garageflow.model.ServiceItem;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.ValidationUtils;
import java.awt.Window;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

/** Picks one line (service, part or labour) to add to a repair order. */
public class LineDialog extends FormDialog {
    private static final long serialVersionUID = 1L;

    /** Which kind of line is being added. */
    public enum Kind { SERVICE, PART, LABOR }

    private final Kind kind;
    private final JComboBox<ServiceItem> services;
    private final JComboBox<Part> parts;
    private final JTextField description = Fields.text(24);
    private final JTextField price = Fields.text(24);
    private final JSpinner quantity = Fields.integer(1, 1, 1000);
    private final JLabel info = new JLabel(" ");
    private transient RepairTask result;

    public LineDialog(Window owner, AppContext ctx, Kind kind) {
        super(owner, switch (kind) {
            case SERVICE -> "Add service";
            case PART -> "Add spare part";
            case LABOR -> "Add labour";
        }, "Add line");
        this.kind = kind;
        services = kind == Kind.SERVICE ? Fields.combo(ctx.catalog().findActive()) : null;
        parts = kind == Kind.PART ? Fields.combo(ctx.inventory().findAll()) : null;
        switch (kind) {
            case SERVICE -> {
                addRow("Service *", services);
                services.addActionListener(e -> showServiceInfo());
                showServiceInfo();
            }
            case PART -> {
                addRow("Part *", parts);
                parts.addActionListener(e -> showPartInfo());
                showPartInfo();
            }
            case LABOR -> {
                addRow("Description *", description);
                addRow("Price per unit *", price);
            }
        }
        addRow(kind == Kind.LABOR ? "Hours / units *" : "Quantity *", quantity);
        addRow("Info", info);
    }

    private void showServiceInfo() {
        ServiceItem item = Fields.selected(services);
        info.setText(item == null ? "No active services" : CurrencyUtils.format(item.getPrice()) + " each, about "
                + item.durationHours() + " h");
    }

    private void showPartInfo() {
        Part part = Fields.selected(parts);
        info.setText(part == null ? "No parts in inventory" : CurrencyUtils.format(part.getSellingPrice())
                + " each, " + part.getQuantity() + " in stock");
    }

    @Override
    protected void save() {
        int count = Fields.intValue(quantity, "Quantity");
        result = switch (kind) {
            case SERVICE -> RepairTask.forService(ValidationUtils.selected(Fields.selected(services), "a service"), count);
            case PART -> {
                Part part = ValidationUtils.selected(Fields.selected(parts), "a part");
                if (count > part.getQuantity()) {
                    throw new ValidationException("Only " + part.getQuantity() + " of " + part.getName() + " in stock.");
                }
                yield RepairTask.forPart(part, count);
            }
            case LABOR -> RepairTask.labor(ValidationUtils.required(description.getText(), "Description", 200), count,
                    ValidationUtils.parseMoney(price.getText(), "Price"));
        };
    }

    public RepairTask result() {
        return result;
    }
}
