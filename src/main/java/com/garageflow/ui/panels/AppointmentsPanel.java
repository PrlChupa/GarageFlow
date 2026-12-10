package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.model.Appointment;
import com.garageflow.model.enums.AppointmentStatus;
import com.garageflow.ui.components.Prerequisites;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.dialogs.AppointmentDialog;
import com.garageflow.ui.dialogs.RepairOrderDialog;
import com.garageflow.ui.components.Theme;
import java.awt.Color;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComboBox;

/** Appointments with today and upcoming views and status actions. */
public class AppointmentsPanel extends CrudPanel<Appointment> {
    private static final long serialVersionUID = 1L;
    private final JComboBox<String> view = Fields.combo(List.of("All appointments", "Today", "Upcoming (open)"));
    private final JComboBox<Object> status;

    public AppointmentsPanel(AppContext ctx) {
        super(ctx, "Appointments", List.of(
                Column.<Appointment>of("Start", LocalDateTime.class, Appointment::getStart),
                Column.<Appointment>of("End", LocalDateTime.class, Appointment::getEnd),
                Column.<Appointment>of("Min", Integer.class, Appointment::getDurationMinutes),
                Column.<Appointment>text("Customer", Appointment::getCustomerName),
                Column.<Appointment>text("Vehicle", Appointment::getVehicleLabel),
                Column.<Appointment>text("Mechanic", Appointment::getMechanicName),
                Column.<Appointment>text("Reason", Appointment::getReason),
                Column.<Appointment>of("Status", AppointmentStatus.class, Appointment::getStatus)),
                a -> a.getStatus() == AppointmentStatus.CANCELLED ? Theme.INACTIVE_TEXT : null);
        List<Object> options = new java.util.ArrayList<>();
        options.add("Any status");
        options.addAll(List.of(AppointmentStatus.values()));
        status = Fields.combo(options);
        status.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof AppointmentStatus s ? s.label() : value, index, selected, focus);
            }
        });
        addFilter("View:", view);
        addFilter("Status:", status);
        view.addActionListener(e -> refresh());
        status.addActionListener(e -> refresh());
        addAction("Confirm", AppButton.Style.SECONDARY, a -> change(a, AppointmentStatus.CONFIRMED));
        addAction("Complete", AppButton.Style.SECONDARY, a -> change(a, AppointmentStatus.COMPLETED));
        addAction("Cancel", AppButton.Style.DANGER, a -> {
            if (ErrorHandler.confirm(this, "Cancel this appointment?", "Confirm cancel")) {
                change(a, AppointmentStatus.CANCELLED);
            }
        });
        addAction("Create repair order", AppButton.Style.SECONDARY, a -> {
            if (new RepairOrderDialog(window(), ctx, null, a).showDialog()) {
                refresh();
            }
        });
        addAction("Edit", AppButton.Style.SECONDARY, a -> {
            if (new AppointmentDialog(window(), ctx, a).showDialog()) {
                refresh();
            }
        });
        addGlobalAction("+ New appointment", AppButton.Style.PRIMARY, () -> {
            if (Prerequisites.ensure(this, ctx, true, true) && new AppointmentDialog(window(), ctx, null).showDialog()) {
                refresh();
            }
        });
        table.setColumnWidths(135, 135, 45, 140, 170, 120, 200, 90);
    }

    private void change(Appointment appointment, AppointmentStatus target) {
        ctx.appointments().changeStatus(appointment.getId(), target);
        Notifications.success("Appointment is now " + target.label().toLowerCase() + ".");
        refresh();
    }

    @Override
    protected Supplier<List<Appointment>> loader(String search) {
        int viewIndex = view.getSelectedIndex();
        Object chosen = status.getSelectedItem();
        AppointmentStatus statusFilter = chosen instanceof AppointmentStatus s ? s : null;
        return () -> {
            List<Appointment> base = switch (viewIndex) {
                case 1 -> ctx.appointments().todays();
                case 2 -> ctx.appointments().upcoming();
                default -> ctx.appointments().findAll();
            };
            String query = search.toLowerCase(java.util.Locale.ROOT);
            return base.stream()
                    .filter(a -> statusFilter == null || a.getStatus() == statusFilter)
                    .filter(a -> query.isEmpty() || (a.getCustomerName() + " " + a.getVehicleLabel() + " "
                            + a.getMechanicName() + " " + a.getReason()).toLowerCase(java.util.Locale.ROOT).contains(query))
                    .toList();
        };
    }
}
