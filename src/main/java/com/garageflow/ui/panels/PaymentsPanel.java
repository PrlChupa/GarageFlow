package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Payment;
import com.garageflow.model.enums.PaymentType;
import com.garageflow.ui.components.Prerequisites;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.dialogs.OrderDetailsDialog;
import com.garageflow.ui.dialogs.PaymentDialog;
import com.garageflow.util.CurrencyUtils;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;
import javax.swing.JLabel;

/** Payment history across all orders. */
public class PaymentsPanel extends CrudPanel<Payment> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<Object> method;
    private final JLabel total = new JLabel(" ");

    public PaymentsPanel(AppContext ctx) {
        super(ctx, "Payments", List.of(
                Column.<Payment>of("ID", Long.class, Payment::getId),
                Column.<Payment>of("Date", LocalDateTime.class, Payment::getPaidAt),
                Column.<Payment>text("Order", Payment::getOrderNumber),
                Column.<Payment>text("Customer", Payment::getCustomerName),
                Column.<Payment>of("Method", PaymentType.class, Payment::getMethod),
                Column.<Payment>of("Amount", BigDecimal.class, Payment::getAmount),
                Column.<Payment>text("Reference", Payment::getReference)), null);
        List<Object> options = new ArrayList<>();
        options.add("All methods");
        options.addAll(List.of(PaymentType.values()));
        method = Fields.combo(options);
        method.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value instanceof PaymentType t ? t.label() : value,
                        index, selected, focus);
            }
        });
        addFilter("Method:", method);
        total.setFont(Theme.BOLD);
        total.setForeground(Theme.MUTED);
        addFilter(null, total);
        method.addActionListener(e -> refresh());
        addAction("Open order", AppButton.Style.SECONDARY, this::onOpen);
        addGlobalAction("+ Record payment", AppButton.Style.PRIMARY, () -> {
            if (Prerequisites.ensureOrderToPay(this, ctx) && new PaymentDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(40, 130, 100, 170, 110, 100, 150);
    }

    @Override
    protected void onOpen(Payment payment) {
        new OrderDetailsDialog(window(), ctx, payment.getRepairOrderId()).setVisible(true);
        refresh();
    }

    @Override
    protected void onLoaded(List<Payment> rows) {
        BigDecimal sum = rows.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        total.setText("Total of listed payments: " + CurrencyUtils.format(sum));
    }

    @Override
    protected Supplier<List<Payment>> loader(String search) {
        Object chosen = method.getSelectedItem();
        PaymentType type = chosen instanceof PaymentType t ? t : null;
        return () -> ctx.payments().search(search, type);
    }
}
