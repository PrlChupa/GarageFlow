package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Customer;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import java.awt.Window;
import javax.swing.JTextField;

/** Add or edit a customer. */
public class CustomerDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient Customer existing;
    private final JTextField name = Fields.text(26);
    private final JTextField phone = Fields.text(26);
    private final JTextField email = Fields.text(26);
    private final JTextField address = Fields.text(26);

    public CustomerDialog(Window owner, AppContext ctx, Customer existing) {
        super(owner, existing == null ? "Add customer" : "Edit customer", "Save");
        this.ctx = ctx;
        this.existing = existing;
        if (existing != null) {
            name.setText(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            address.setText(existing.getAddress());
        }
        addRow("Full name *", name);
        addRow("Phone *", phone);
        addRow("Email", email);
        addRow("Address", address);
    }

    @Override
    protected void save() {
        Customer customer = new Customer();
        if (existing != null) {
            customer.setId(existing.getId());
            customer.setCreatedDate(existing.getCreatedDate());
        }
        customer.setFullName(name.getText());
        customer.setPhone(phone.getText());
        customer.setEmail(email.getText());
        customer.setAddress(address.getText());
        ctx.customers().save(customer);
        Notifications.success("Customer " + customer.getFullName() + " saved.");
    }
}
