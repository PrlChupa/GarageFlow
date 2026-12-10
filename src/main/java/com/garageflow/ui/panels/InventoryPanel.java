package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Part;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.dialogs.PartDialog;
import com.garageflow.ui.dialogs.StockDialog;
import com.garageflow.ui.dialogs.StockHistoryDialog;
import com.garageflow.util.CurrencyUtils;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;

/** Spare parts with stock operations, low-stock highlighting and movement history. */
public class InventoryPanel extends CrudPanel<Part> {
    private static final long serialVersionUID = 1L;
    private static final String ALL = "All categories";
    private final JComboBox<String> category = Fields.combo(List.of(ALL));
    private final JCheckBox lowOnly = new JCheckBox("Low stock only");
    private final JLabel value = new JLabel(" ");
    private boolean updatingCategories;

    public InventoryPanel(AppContext ctx) {
        super(ctx, "Inventory", List.of(
                Column.<Part>of("ID", Long.class, Part::getId),
                Column.<Part>text("SKU", Part::getSku),
                Column.<Part>text("Name", Part::getName),
                Column.<Part>text("Category", Part::getCategory),
                Column.<Part>text("Supplier", Part::getSupplier),
                Column.<Part>of("Purchase", BigDecimal.class, Part::getPurchasePrice),
                Column.<Part>of("Selling", BigDecimal.class, Part::getSellingPrice),
                Column.<Part>of("In stock", Integer.class, Part::getQuantity),
                Column.<Part>of("Minimum", Integer.class, Part::getMinimumStock),
                Column.<Part>text("Level", p -> p.isLowStock() ? "LOW" : "OK"),
                Column.<Part>of("Stock value", BigDecimal.class, Part::stockValue)),
                p -> p.isLowStock() ? Theme.DANGER : null);
        addFilter("Category:", category);
        lowOnly.setOpaque(false);
        lowOnly.setFont(Theme.BASE);
        addFilter(null, lowOnly);
        value.setFont(Theme.BOLD);
        value.setForeground(Theme.MUTED);
        addFilter(null, value);
        category.addActionListener(e -> {
            if (!updatingCategories) {
                refresh();
            }
        });
        lowOnly.addActionListener(e -> refresh());
        addAction("Increase stock", AppButton.Style.SECONDARY, p -> stock(p, true));
        addAction("Decrease stock", AppButton.Style.SECONDARY, p -> stock(p, false));
        addAction("History", AppButton.Style.SECONDARY, p -> new StockHistoryDialog(window(), ctx, p).setVisible(true));
        addAction("Edit", AppButton.Style.SECONDARY, p -> {
            if (new PartDialog(window(), ctx, p).showDialog()) {
                refresh();
            }
        });
        addGlobalAction("All movements", AppButton.Style.SECONDARY,
                () -> new StockHistoryDialog(window(), ctx, null).setVisible(true));
        addGlobalAction("+ Add part", AppButton.Style.PRIMARY, () -> {
            if (new PartDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(40, 120, 180, 100, 130, 80, 80, 70, 70, 60, 90);
    }

    /** Lets other windows open the page already filtered to low stock parts. */
    public void showLowStockOnly() {
        lowOnly.setSelected(true);
        refresh();
    }

    private void stock(Part part, boolean increase) {
        if (new StockDialog(window(), ctx, part, increase).showDialog()) {
            refresh();
        }
    }

    @Override
    protected Supplier<List<Part>> loader(String search) {
        Object chosen = category.getSelectedItem();
        String categoryFilter = chosen == null || ALL.equals(chosen) ? null : chosen.toString();
        boolean low = lowOnly.isSelected();
        return () -> ctx.inventory().search(search, categoryFilter, low);
    }

    @Override
    protected void onLoaded(List<Part> rows) {
        BigDecimal sum = rows.stream().map(Part::stockValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        value.setText("Stock value of listed parts: " + CurrencyUtils.format(sum));
        Object selected = category.getSelectedItem();
        List<String> categories = new ArrayList<>();
        categories.add(ALL);
        categories.addAll(ctx.inventory().categories());
        updatingCategories = true;
        category.removeAllItems();
        categories.forEach(category::addItem);
        category.setSelectedItem(selected == null || !categories.contains(selected.toString()) ? ALL : selected);
        updatingCategories = false;
    }
}
