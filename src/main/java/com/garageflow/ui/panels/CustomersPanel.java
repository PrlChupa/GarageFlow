package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Customer;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.dialogs.CustomerDetailsDialog;
import com.garageflow.ui.dialogs.CustomerDialog;
import com.garageflow.ui.dialogs.VehicleDialog;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;

/** Customer list with search, filter, edit, details and safe delete. */
public class CustomersPanel extends CrudPanel<Customer> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<String> registered = Fields.combo(List.of("All customers", "Added in last 30 days", "Added in last year"));

    public CustomersPanel(AppContext ctx) {
        super(ctx, "Customers", List.of(
                Column.<Customer>of("ID", Long.class, Customer::getId),
                Column.<Customer>text("Full name", Customer::getFullName),
                Column.<Customer>text("Phone", Customer::getPhone),
                Column.<Customer>text("Email", Customer::getEmail),
                Column.<Customer>text("Address", Customer::getAddress),
                Column.<Customer>of("Created", LocalDate.class, Customer::getCreatedDate)), null);
        addFilter("Show:", registered);
        registered.addActionListener(e -> refresh());
        addAction("Details", AppButton.Style.SECONDARY, this::onOpen);
        addAction("Add vehicle", AppButton.Style.SECONDARY, c -> {
            if (new VehicleDialog(window(), ctx, null, c).showDialog()) {
                refresh();
            }
        });
        addAction("Edit", AppButton.Style.SECONDARY, c -> {
            if (new CustomerDialog(window(), ctx, c).showDialog()) {
                refresh();
            }
        });
        addAction("Delete", AppButton.Style.DANGER, this::delete);
        addGlobalAction("+ Add customer", AppButton.Style.PRIMARY, () -> {
            if (new CustomerDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(50, 180, 130, 200, 250, 90);
    }

    @Override
    protected void onOpen(Customer customer) {
        new CustomerDetailsDialog(window(), ctx, customer).setVisible(true);
    }

    private void delete(Customer customer) {
        if (ErrorHandler.confirm(this, "Delete customer " + customer.getFullName() + "?\nThis cannot be undone.",
                "Confirm delete")) {
            ctx.customers().delete(customer.getId());
            Notifications.success("Customer " + customer.getFullName() + " deleted.");
            refresh();
        }
    }

    @Override
    protected Supplier<List<Customer>> loader(String search) {
        int choice = registered.getSelectedIndex();
        LocalDate limit = choice == 1 ? LocalDate.now().minusDays(30) : choice == 2 ? LocalDate.now().minusYears(1) : null;
        return () -> ctx.customers().search(search).stream()
                .filter(c -> limit == null || !c.getCreatedDate().isBefore(limit)).toList();
    }
}
