package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.InventoryTransaction;
import com.garageflow.model.Part;
import com.garageflow.model.enums.MovementType;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JDialog;

/** Stock movements of one part, or of all parts when no part is given. */
public class StockHistoryDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public StockHistoryDialog(Window owner, AppContext ctx, Part part) {
        super(owner, part == null ? "Inventory history: all parts" : "Inventory history: " + part.getName(),
                ModalityType.APPLICATION_MODAL);
        EntityTable<InventoryTransaction> table = new EntityTable<>(List.of(
                Column.<InventoryTransaction>of("Date", LocalDateTime.class, InventoryTransaction::getOccurredAt),
                Column.<InventoryTransaction>text("Part", InventoryTransaction::getPartName),
                Column.<InventoryTransaction>of("Movement", MovementType.class, InventoryTransaction::getType),
                Column.<InventoryTransaction>of("Change", Integer.class, InventoryTransaction::getQuantityChange),
                Column.<InventoryTransaction>of("Stock after", Integer.class, InventoryTransaction::getQuantityAfter),
                Column.<InventoryTransaction>text("Order", InventoryTransaction::getOrderNumber),
                Column.<InventoryTransaction>text("Note", InventoryTransaction::getNote)));
        List<InventoryTransaction> rows = part == null ? ctx.inventory().fullHistory() : ctx.inventory().historyOf(part.getId());
        table.setRows(rows);
        var content = Ui.whitePanel(new BorderLayout(0, 8), 14);
        content.add(Ui.heading(rows.size() + " movements"), BorderLayout.NORTH);
        content.add(table, BorderLayout.CENTER);
        content.setPreferredSize(new Dimension(860, 460));
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }
}
