package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Part;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import java.awt.Window;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

/** Increase stock (delivery) or decrease stock (manual removal) of one part. */
public class StockDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Part part;
    private final boolean increase;
    private final JSpinner quantity = Fields.integer(1, 1, com.garageflow.service.InventoryService.MAX_QUANTITY);
    private final JTextField note = Fields.text(26);

    public StockDialog(Window owner, AppContext ctx, Part part, boolean increase) {
        super(owner, (increase ? "Increase stock: " : "Decrease stock: ") + part.getName(), increase ? "Add to stock" : "Remove from stock");
        this.ctx = ctx;
        this.part = part;
        this.increase = increase;
        addRow("Current stock", new JLabel(part.getQuantity() + " pcs (minimum " + part.getMinimumStock() + ")"));
        addRow(increase ? "Quantity received *" : "Quantity to remove *", quantity);
        addRow(increase ? "Delivery note" : "Reason", note);
    }

    @Override
    protected void save() {
        int amount = Fields.intValue(quantity, "Quantity");
        Part updated = increase
                ? ctx.inventory().receiveStock(part.getId(), amount, note.getText())
                : ctx.inventory().adjustStock(part.getId(), -amount, note.getText().isBlank() ? "Manual removal" : note.getText());
        Notifications.success(part.getName() + ": stock is now " + updated.getQuantity() + ".");
    }
}
