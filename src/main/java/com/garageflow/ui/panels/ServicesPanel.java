package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.ServiceItem;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.dialogs.ServiceDialog;
import com.garageflow.ui.components.Theme;
import java.awt.Color;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;

/** The service catalog. Services are deactivated rather than deleted. */
public class ServicesPanel extends CrudPanel<ServiceItem> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<String> status = Fields.combo(List.of("All services", "Active only", "Inactive only"));
    private final AppButton toggle;

    public ServicesPanel(AppContext ctx) {
        super(ctx, "Services", List.of(
                Column.<ServiceItem>of("ID", Long.class, ServiceItem::getId),
                Column.<ServiceItem>text("Service", ServiceItem::getName),
                Column.<ServiceItem>text("Description", ServiceItem::getDescription),
                Column.<ServiceItem>of("Standard price", BigDecimal.class, ServiceItem::getPrice),
                Column.<ServiceItem>of("Duration (min)", Integer.class, ServiceItem::getDurationMinutes),
                Column.<ServiceItem>of("Active", Boolean.class, ServiceItem::isActive)),
                s -> s.isActive() ? null : Theme.INACTIVE_TEXT);
        addFilter("Status:", status);
        status.addActionListener(e -> refresh());
        addAction("Edit", AppButton.Style.SECONDARY, s -> {
            if (new ServiceDialog(window(), ctx, s).showDialog()) {
                refresh();
            }
        });
        toggle = addAction("Deactivate", AppButton.Style.DANGER, s -> {
            ctx.catalog().setActive(s.getId(), !s.isActive());
            Notifications.success("Service " + s.getName() + (s.isActive() ? " deactivated." : " activated."));
            refresh();
        });
        table.onSelectionChanged(s -> toggle.setText(s != null && !s.isActive() ? "Activate" : "Deactivate"));
        addGlobalAction("+ Add service", AppButton.Style.PRIMARY, () -> {
            if (new ServiceDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(40, 200, 360, 110, 100, 60);
    }

    @Override
    protected Supplier<List<ServiceItem>> loader(String search) {
        int index = status.getSelectedIndex();
        return () -> ctx.catalog().search(search).stream()
                .filter(s -> index == 0 || (index == 1) == s.isActive()).toList();
    }
}
