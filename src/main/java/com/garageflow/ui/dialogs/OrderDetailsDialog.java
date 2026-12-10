package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Payment;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.model.enums.TaskType;
import com.garageflow.repository.RepairOrderRepository.StatusChange;
import com.garageflow.service.PaymentService;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.components.Ui;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.DateUtils;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;

/** Everything about one repair order: data, lines, payments, status history and actions. */
public class OrderDetailsDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final long orderId;
    private final Window owner;

    public OrderDetailsDialog(Window owner, AppContext ctx, long orderId) {
        super(owner, "Repair order", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.orderId = orderId;
        this.owner = owner;
        build();
        setPreferredSize(new Dimension(900, 640));
        pack();
        setLocationRelativeTo(owner);
    }

    private void build() {
        RepairOrder order = ctx.orders().get(orderId);
        setTitle("Repair order " + order.getOrderNumber());
        PaymentService.Summary money = PaymentService.summarize(order);
        JPanel content = Ui.whitePanel(new BorderLayout(0, 12), 16);
        JPanel top = new JPanel(new BorderLayout(24, 0));
        top.setOpaque(false);
        top.add(Ui.infoGrid(
                "Customer", order.getCustomerName(),
                "Vehicle", order.getVehicleLabel(),
                "Mechanic", order.getMechanicName() == null ? "Not assigned" : order.getMechanicName(),
                "Status", order.getStatus().label(),
                "Created", DateUtils.format(order.getCreatedAt()),
                "Planned completion", DateUtils.format(order.getPlannedDate()),
                "Completed", DateUtils.format(order.getCompletedAt()),
                "Problem", order.getProblem(),
                "Diagnosis", order.getDiagnosis(),
                "Notes", order.getNotes()), BorderLayout.CENTER);
        top.add(Ui.infoGrid(
                "Labour and services", CurrencyUtils.format(order.getLaborCost()),
                "Parts", CurrencyUtils.format(order.getPartsCost()),
                "Total", CurrencyUtils.format(money.total()),
                "Paid", CurrencyUtils.format(money.paid()),
                "Balance", CurrencyUtils.format(money.balance()),
                "Payment status", money.status().label()), BorderLayout.EAST);
        content.add(top, BorderLayout.NORTH);

        EntityTable<RepairTask> lines = new EntityTable<>(List.of(
                Column.<RepairTask>of("Type", TaskType.class, RepairTask::getType),
                Column.<RepairTask>text("Description", RepairTask::getDescription),
                Column.<RepairTask>of("Qty", Integer.class, RepairTask::getQuantity),
                Column.<RepairTask>of("Unit price", BigDecimal.class, RepairTask::getUnitPrice),
                Column.<RepairTask>of("Line total", BigDecimal.class, RepairTask::lineTotal)));
        lines.setRows(ctx.orders().tasksOf(orderId));
        EntityTable<Payment> payments = new EntityTable<>(List.of(
                Column.<Payment>of("Date", LocalDateTime.class, Payment::getPaidAt),
                Column.<Payment>of("Method", PaymentType.class, Payment::getMethod),
                Column.<Payment>of("Amount", BigDecimal.class, Payment::getAmount),
                Column.<Payment>text("Reference", Payment::getReference)));
        payments.setRows(ctx.payments().historyOf(orderId));
        EntityTable<StatusChange> history = new EntityTable<>(List.of(
                Column.<StatusChange>of("When", LocalDateTime.class, StatusChange::changedAt),
                Column.<StatusChange>of("Status", OrderStatus.class, StatusChange::status)));
        history.setRows(ctx.orders().historyOf(orderId));
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);
        tabs.addTab("Lines (" + lines.rowCount() + ")", lines);
        tabs.addTab("Payments (" + payments.rowCount() + ")", payments);
        tabs.addTab("Status history (" + history.rowCount() + ")", history);
        content.add(tabs, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        AppButton status = new AppButton("Change status");
        status.setEnabled(!order.getStatus().nextStatuses().isEmpty());
        status.addActionListener(e -> showStatusMenu(status, order));
        AppButton pay = new AppButton("Record payment", AppButton.Style.PRIMARY);
        pay.setEnabled(order.getStatus() != OrderStatus.CANCELLED && money.balance().signum() > 0);
        pay.addActionListener(e -> {
            if (new PaymentDialog(this, ctx, order).showDialog()) {
                rebuild();
            }
        });
        AppButton edit = new AppButton("Edit order");
        edit.setEnabled(order.getStatus().isActive());
        edit.addActionListener(e -> {
            if (new RepairOrderDialog(this, ctx, order, null).showDialog()) {
                rebuild();
            }
        });
        AppButton close = new AppButton("Close");
        close.addActionListener(e -> dispose());
        buttons.add(status);
        buttons.add(edit);
        buttons.add(pay);
        buttons.add(close);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
    }

    private void showStatusMenu(AppButton anchor, RepairOrder order) {
        JPopupMenu menu = new JPopupMenu();
        for (OrderStatus target : order.getStatus().nextStatuses()) {
            String text = order.getStatus() == OrderStatus.CANCELLED ? "Reopen order" : "Move to " + target.label();
            JMenuItem item = new JMenuItem(text);
            item.addActionListener(e -> changeStatus(target));
            menu.add(item);
        }
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void changeStatus(OrderStatus target) {
        try {
            if (target == OrderStatus.CANCELLED && !ErrorHandler.confirm(this,
                    "Cancel this order? Reserved parts go back to stock.", "Confirm cancel")) {
                return;
            }
            ctx.orders().changeStatus(orderId, target);
            Notifications.success("Order is now " + target.label().toLowerCase() + ".");
            rebuild();
        } catch (RuntimeException ex) {
            ErrorHandler.show(this, ex);
        }
    }

    private void rebuild() {
        build();
        revalidate();
        repaint();
        pack();
        setLocationRelativeTo(owner);
    }
}
