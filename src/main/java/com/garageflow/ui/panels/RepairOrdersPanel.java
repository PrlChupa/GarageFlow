package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentStatus;
import com.garageflow.ui.components.Prerequisites;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.dialogs.OrderDetailsDialog;
import com.garageflow.ui.dialogs.PaymentDialog;
import com.garageflow.ui.dialogs.RepairOrderDialog;
import com.garageflow.util.DateUtils;
import java.awt.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;

/** Repair orders: the main work list with filters, sorting by any column and status actions. */
public class RepairOrdersPanel extends CrudPanel<RepairOrder> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<Object> status;
    private final JTextField from = Fields.text(8);
    private final JTextField to = Fields.text(8);
    private AppButton statusButton;

    public RepairOrdersPanel(AppContext ctx) {
        super(ctx, "Repair Orders", List.of(
                Column.<RepairOrder>text("Order", RepairOrder::getOrderNumber),
                Column.<RepairOrder>of("Created", LocalDate.class, o -> o.getCreatedAt().toLocalDate()),
                Column.<RepairOrder>text("Customer", RepairOrder::getCustomerName),
                Column.<RepairOrder>text("Vehicle", RepairOrder::getVehicleLabel),
                Column.<RepairOrder>text("Mechanic", RepairOrder::getMechanicName),
                Column.<RepairOrder>of("Status", OrderStatus.class, RepairOrder::getStatus),
                Column.<RepairOrder>of("Planned", LocalDate.class, RepairOrder::getPlannedDate),
                Column.<RepairOrder>of("Total", BigDecimal.class, RepairOrder::getTotalCost),
                Column.<RepairOrder>of("Payment", PaymentStatus.class, RepairOrder::getPaymentStatus)),
                o -> switch (o.getStatus()) {
                    case CANCELLED -> Theme.INACTIVE_TEXT;
                    case COMPLETED -> Theme.SUCCESS;
                    case WAITING_FOR_PARTS -> Theme.WARNING;
                    default -> null;
                });
        List<Object> options = new ArrayList<>();
        options.add("Any status");
        options.addAll(List.of(OrderStatus.values()));
        status = Fields.combo(options);
        status.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value instanceof OrderStatus s ? s.label() : value,
                        index, selected, focus);
            }
        });
        from.setToolTipText("Created from (YYYY-MM-DD)");
        to.setToolTipText("Created until (YYYY-MM-DD)");
        addFilter("Status:", status);
        addFilter("Created from:", from);
        addFilter("to:", to);
        status.addActionListener(e -> refresh());
        from.addActionListener(e -> refresh());
        to.addActionListener(e -> refresh());
        addFilter(null, clearButton());
        addAction("Details", AppButton.Style.SECONDARY, this::onOpen);
        addAction("Edit", AppButton.Style.SECONDARY, this::edit);
        statusButton = addAction("Change status", AppButton.Style.SECONDARY, this::showStatusMenu);
        addAction("Record payment", AppButton.Style.SECONDARY, o -> {
            if (new PaymentDialog(window(), ctx, o).showDialog()) {
                refresh();
            }
        });
        addGlobalAction("+ New repair order", AppButton.Style.PRIMARY, () -> {
            if (Prerequisites.ensure(this, ctx, true, false) && new RepairOrderDialog(window(), ctx, null, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(110, 90, 130, 170, 110, 110, 95, 85, 110);
    }

    private AppButton clearButton() {
        AppButton clear = new AppButton("Clear filters");
        clear.addActionListener(e -> {
            status.setSelectedIndex(0);
            from.setText("");
            to.setText("");
            refresh();
        });
        return clear;
    }

    @Override
    protected void onOpen(RepairOrder order) {
        new OrderDetailsDialog(window(), ctx, order.getId()).setVisible(true);
        refresh();
    }

    private void edit(RepairOrder order) {
        if (!order.getStatus().isActive()) {
            ErrorHandler.show(this, new com.garageflow.exception.BusinessRuleException(
                    "Orders that are " + order.getStatus().label().toLowerCase() + " cannot be edited."));
            return;
        }
        if (new RepairOrderDialog(window(), ctx, order, null).showDialog()) {
            refresh();
        }
    }

    private void showStatusMenu(RepairOrder order) {
        JPopupMenu menu = new JPopupMenu();
        for (OrderStatus target : order.getStatus().nextStatuses()) {
            JMenuItem item = new JMenuItem(order.getStatus() == OrderStatus.CANCELLED ? "Reopen order"
                    : "Move to " + target.label());
            item.addActionListener(e -> {
                try {
                    if (target == OrderStatus.CANCELLED && !ErrorHandler.confirm(this,
                            "Cancel order " + order.getOrderNumber() + "? Reserved parts go back to stock.", "Confirm cancel")) {
                        return;
                    }
                    ctx.orders().changeStatus(order.getId(), target);
                    Notifications.success("Order " + order.getOrderNumber() + " is now " + target.label().toLowerCase() + ".");
                    refresh();
                } catch (RuntimeException ex) {
                    ErrorHandler.show(this, ex);
                }
            });
            menu.add(item);
        }
        if (menu.getComponentCount() == 0) {
            menu.add(new JMenuItem("No further status changes")).setEnabled(false);
        }
        menu.show(statusButton, 0, statusButton.getHeight());
    }

    @Override
    protected Supplier<List<RepairOrder>> loader(String search) {
        Object chosen = status.getSelectedItem();
        OrderStatus statusFilter = chosen instanceof OrderStatus s ? s : null;
        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = DateUtils.parseOptionalDate(from.getText(), "Created from");
            toDate = DateUtils.parseOptionalDate(to.getText(), "Created to");
        } catch (ValidationException e) {
            Notifications.error(e.getMessage());
            fromDate = null;
            toDate = null;
        }
        LocalDate fromFinal = fromDate;
        LocalDate toFinal = toDate;
        return () -> ctx.orders().search(search, statusFilter, fromFinal, toFinal);
    }
}
