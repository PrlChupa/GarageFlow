package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.payment.PaymentMethodFactory;
import com.garageflow.service.PaymentService;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.DateUtils;
import com.garageflow.util.ValidationUtils;
import java.awt.Window;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/** Record a payment against a repair order. The service rejects overpayment. */
public class PaymentDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final JComboBox<RepairOrder> order;
    private final JLabel summary = new JLabel(" ");
    private final JTextField amount = Fields.text(20);
    private final JComboBox<PaymentType> method = Fields.combo(List.of(PaymentType.values()));
    private final JLabel referenceLabel = new JLabel();
    private final JTextField reference = Fields.text(20);
    private final JTextField paidAt = Fields.text(DateUtils.format(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)), 20);

    /** @param preset order to preselect, or null to choose from orders that still have a balance */
    public PaymentDialog(Window owner, AppContext ctx, RepairOrder preset) {
        super(owner, "Record payment", "Record payment");
        this.ctx = ctx;
        List<RepairOrder> payable = ctx.orders().findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getBalance().signum() > 0).toList();
        order = Fields.combo(payable);
        if (preset != null) {
            Fields.select(order, preset);
        }
        order.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                String text = value instanceof RepairOrder o
                        ? o.getOrderNumber() + " - " + o.getCustomerName() + " (balance " + CurrencyUtils.format(o.getBalance()) + ")"
                        : String.valueOf(value);
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        order.addActionListener(e -> onOrderChanged());
        method.addActionListener(e -> referenceLabel.setText(PaymentMethodFactory.of(Fields.selected(method)).referenceLabel()));
        referenceLabel.setText(PaymentMethodFactory.of(PaymentType.CASH).referenceLabel());
        addRow("Repair order *", order);
        addRow("Order status", summary);
        addRow("Amount *", amount);
        addRow("Method *", method);
        addRow("Reference", reference);
        addRow("Date and time *", paidAt);
        onOrderChanged();
        method.setSelectedItem(PaymentType.CASH);
    }

    private void onOrderChanged() {
        RepairOrder selected = Fields.selected(order);
        if (selected == null) {
            summary.setText("No order has an open balance.");
            return;
        }
        PaymentService.Summary s = PaymentService.summarize(selected);
        summary.setText("Total " + CurrencyUtils.format(s.total()) + " | paid " + CurrencyUtils.format(s.paid())
                + " | balance " + CurrencyUtils.format(s.balance()) + " | " + s.status().label());
        amount.setText(s.balance().toPlainString());
    }

    @Override
    protected void save() {
        RepairOrder selected = ValidationUtils.selected(Fields.selected(order), "a repair order");
        ctx.payments().recordPayment(selected.getId(), ValidationUtils.parseMoney(amount.getText(), "Amount"),
                Fields.selected(method), reference.getText(), DateUtils.parseDateTime(paidAt.getText(), "Date and time"));
        Notifications.success("Payment recorded for " + selected.getOrderNumber() + ".");
    }
}
