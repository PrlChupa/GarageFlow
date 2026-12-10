package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Part;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.util.ValidationUtils;
import java.awt.Window;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;

/** Add or edit a spare part. Stock of an existing part changes only through stock operations. */
public class PartDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Part existing;
    private final JTextField name = Fields.text(26);
    private final JTextField sku = Fields.text(26);
    private final JComboBox<String> category;
    private final JTextField supplier = Fields.text(26);
    private final JTextField description = Fields.text(26);
    private final JTextField purchase = Fields.text(26);
    private final JTextField selling = Fields.text(26);
    private final JSpinner quantity = Fields.integer(0, 0, InventoryLimit.MAX);
    private final JSpinner minimum = Fields.integer(5, 0, InventoryLimit.MAX);

    /** Holder for the largest allowed quantity, so the dialog does not repeat the number. */
    private static final class InventoryLimit {
        static final int MAX = com.garageflow.service.InventoryService.MAX_QUANTITY;
    }

    public PartDialog(Window owner, AppContext ctx, Part existing) {
        super(owner, existing == null ? "Add part" : "Edit part", "Save");
        this.ctx = ctx;
        this.existing = existing;
        category = Fields.combo(ctx.inventory().categories());
        category.setEditable(true);
        category.setSelectedItem("");
        if (existing != null) {
            name.setText(existing.getName());
            sku.setText(existing.getSku());
            category.setSelectedItem(existing.getCategory());
            supplier.setText(existing.getSupplier());
            description.setText(existing.getDescription());
            purchase.setText(existing.getPurchasePrice().toPlainString());
            selling.setText(existing.getSellingPrice().toPlainString());
            quantity.setValue(existing.getQuantity());
            quantity.setEnabled(false);
            minimum.setValue(existing.getMinimumStock());
        }
        addRow("Part name *", name);
        addRow("SKU *", sku);
        addRow("Category *", category);
        addRow("Supplier", supplier);
        addRow("Description", description);
        addRow("Purchase price *", purchase);
        addRow("Selling price *", selling);
        addRow(existing == null ? "Opening quantity" : "Quantity (use stock buttons)", quantity);
        addRow("Minimum stock level *", minimum);
    }

    @Override
    protected void save() {
        Part part = new Part();
        if (existing != null) {
            part.setId(existing.getId());
        }
        part.setName(name.getText());
        part.setSku(sku.getText());
        Object chosen = category.getEditor().getItem();
        part.setCategory(chosen == null ? "" : chosen.toString());
        part.setSupplier(supplier.getText());
        part.setDescription(description.getText());
        part.setPurchasePrice(ValidationUtils.parseMoney(purchase.getText(), "Purchase price"));
        part.setSellingPrice(ValidationUtils.parseMoney(selling.getText(), "Selling price"));
        part.setQuantity(Fields.intValue(quantity, "Quantity"));
        part.setMinimumStock(Fields.intValue(minimum, "Minimum stock level"));
        ctx.inventory().save(part);
        Notifications.success("Part " + part.getName() + " saved.");
    }
}
