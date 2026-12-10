package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.ServiceItem;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.util.ValidationUtils;
import java.awt.Window;
import javax.swing.JCheckBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;

/** Add or edit a catalog service. */
public class ServiceDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient ServiceItem existing;
    private final JTextField name = Fields.text(26);
    private final JTextField description = Fields.text(26);
    private final JTextField price = Fields.text(26);
    private final JSpinner duration = Fields.integer(60, 5, 1440);
    private final JCheckBox active = new JCheckBox("Active (can be added to orders)", true);

    public ServiceDialog(Window owner, AppContext ctx, ServiceItem existing) {
        super(owner, existing == null ? "Add service" : "Edit service", "Save");
        this.ctx = ctx;
        this.existing = existing;
        if (existing != null) {
            name.setText(existing.getName());
            description.setText(existing.getDescription());
            price.setText(existing.getPrice().toPlainString());
            duration.setValue(existing.getDurationMinutes());
            active.setSelected(existing.isActive());
        }
        addRow("Service name *", name);
        addRow("Description", description);
        addRow("Standard price *", price);
        addRow("Estimated duration (min) *", duration);
        addRow("Status", active);
    }

    @Override
    protected void save() {
        ServiceItem item = new ServiceItem();
        if (existing != null) {
            item.setId(existing.getId());
        }
        item.setName(name.getText());
        item.setDescription(description.getText());
        item.setPrice(ValidationUtils.parseMoney(price.getText(), "Standard price"));
        item.setDurationMinutes(Fields.intValue(duration, "Duration"));
        item.setActive(active.isSelected());
        ctx.catalog().save(item);
        Notifications.success("Service " + item.getName() + " saved.");
    }
}
