package com.garageflow.ui.dialogs;

import com.garageflow.config.AppContext;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.Employee;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.TaskType;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.FormDialog;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.RandomButton;
import com.garageflow.ui.components.Theme;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.DateUtils;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Create or edit a repair order together with its lines. Totals are recalculated whenever a line
 * changes. Parts are taken from stock when the order is saved.
 */
public class RepairOrderDialog extends FormDialog {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final transient RepairOrder existing;
    private final JComboBox<Customer> customer;
    private final JComboBox<Vehicle> vehicle = new JComboBox<>();
    private final JComboBox<Employee> mechanic;
    private final JTextField planned = Fields.text(DateUtils.format(LocalDate.now().plusDays(2)), 20);
    private final JTextArea problem = Fields.area(2, 30);
    private final JTextArea diagnosis = Fields.area(2, 30);
    private final JTextArea notes = Fields.area(2, 30);
    private final transient List<RepairTask> lines = new ArrayList<>();
    private final EntityTable<RepairTask> lineTable = new EntityTable<>(List.of(
            Column.<RepairTask>of("Type", TaskType.class, RepairTask::getType),
            Column.<RepairTask>text("Description", RepairTask::getDescription),
            Column.<RepairTask>of("Qty", Integer.class, RepairTask::getQuantity),
            Column.<RepairTask>of("Unit price", BigDecimal.class, RepairTask::getUnitPrice),
            Column.<RepairTask>of("Line total", BigDecimal.class, RepairTask::lineTotal)));
    private final JLabel totals = new JLabel(" ");

    /**
     * @param existing the open order to edit, or null for a new one
     * @param fromAppointment optional appointment whose data pre-fills a new order
     */
    public RepairOrderDialog(Window owner, AppContext ctx, RepairOrder existing, Appointment fromAppointment) {
        super(owner, existing == null ? "New repair order" : "Edit repair order " + existing.getOrderNumber(), "Save order");
        this.ctx = ctx;
        this.existing = existing;
        Fields.dark(vehicle);
        customer = Fields.combo(ctx.customers().findAll());
        mechanic = Fields.comboWithNone(ctx.employees().findAvailableMechanics(), "- Not assigned -");
        customer.addActionListener(e -> reloadVehicles());
        if (existing != null) {
            Fields.select(customer, ctx.customers().get(existing.getCustomerId()));
            reloadVehicles();
            Fields.select(vehicle, ctx.vehicles().get(existing.getVehicleId()));
            if (existing.getMechanicId() != null) {
                Fields.select(mechanic, ctx.employees().get(existing.getMechanicId()));
            }
            planned.setText(DateUtils.format(existing.getPlannedDate()));
            problem.setText(existing.getProblem());
            diagnosis.setText(existing.getDiagnosis());
            notes.setText(existing.getNotes());
            lines.addAll(ctx.orders().tasksOf(existing.getId()));
        } else if (fromAppointment != null) {
            Fields.select(customer, ctx.customers().get(fromAppointment.getCustomerId()));
            reloadVehicles();
            Fields.select(vehicle, ctx.vehicles().get(fromAppointment.getVehicleId()));
            Fields.select(mechanic, ctx.employees().get(fromAppointment.getMechanicId()));
            problem.setText(fromAppointment.getReason());
        } else {
            reloadVehicles();
        }
        addRow("Customer *", customer);
        addRow("Vehicle *", vehicle);
        addRow("Mechanic", RandomButton.beside(mechanic, "Random", this::randomMechanic));
        addRow("Planned completion (YYYY-MM-DD)", planned);
        addRow("Problem description *", Fields.scroll(problem));
        addRow("Diagnosis", Fields.scroll(diagnosis));
        addRow("Notes", Fields.scroll(notes));
        addWide(buildLinesPanel());
        refreshLines();
    }

    /** Picks a random available mechanic. */
    private void randomMechanic() {
        int count = mechanic.getItemCount() - 1; // item 0 is "not assigned"
        if (count > 0) {
            mechanic.setSelectedIndex(1 + new java.util.Random().nextInt(count));
        }
    }

    private JPanel buildLinesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel heading = new JLabel("Services, labour and parts");
        heading.setFont(Theme.HEADING);
        AppButton service = new AppButton("+ Service");
        AppButton part = new AppButton("+ Part");
        AppButton labor = new AppButton("+ Labour");
        AppButton remove = new AppButton("Remove line", AppButton.Style.DANGER);
        service.addActionListener(e -> addLine(LineDialog.Kind.SERVICE));
        part.addActionListener(e -> addLine(LineDialog.Kind.PART));
        labor.addActionListener(e -> addLine(LineDialog.Kind.LABOR));
        remove.addActionListener(e -> {
            RepairTask selected = lineTable.getSelected();
            if (selected != null) {
                lines.remove(selected);
                refreshLines();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(heading);
        buttons.add(service);
        buttons.add(part);
        buttons.add(labor);
        buttons.add(remove);
        totals.setFont(Theme.BOLD);
        lineTable.setPreferredSize(new Dimension(640, 150));
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(lineTable, BorderLayout.CENTER);
        panel.add(totals, BorderLayout.SOUTH);
        return panel;
    }

    private void addLine(LineDialog.Kind kind) {
        LineDialog dialog = new LineDialog(this, ctx, kind);
        if (dialog.showDialog()) {
            lines.add(dialog.result());
            refreshLines();
        }
    }

    private void refreshLines() {
        lineTable.setRows(lines);
        RepairOrder preview = new RepairOrder();
        preview.setTasks(lines);
        totals.setText("Labour and services: " + CurrencyUtils.format(preview.getLaborCost()) + "     Parts: "
                + CurrencyUtils.format(preview.getPartsCost()) + "     TOTAL: " + CurrencyUtils.format(preview.getTotalCost()));
    }

    private void reloadVehicles() {
        vehicle.removeAllItems();
        Customer selected = Fields.selected(customer);
        if (selected != null) {
            ctx.vehicles().findByCustomer(selected.getId()).forEach(vehicle::addItem);
        }
    }

    @Override
    protected void save() {
        RepairOrder order = new RepairOrder();
        if (existing != null) {
            order.setId(existing.getId());
        }
        Customer selectedCustomer = Fields.selected(customer);
        Vehicle selectedVehicle = Fields.selected(vehicle);
        Employee selectedMechanic = Fields.selected(mechanic);
        order.setCustomerId(selectedCustomer == null ? null : selectedCustomer.getId());
        order.setVehicleId(selectedVehicle == null ? null : selectedVehicle.getId());
        order.setMechanicId(selectedMechanic == null ? null : selectedMechanic.getId());
        order.setPlannedDate(DateUtils.parseOptionalDate(planned.getText(), "Planned completion date"));
        order.setProblem(problem.getText());
        order.setDiagnosis(diagnosis.getText());
        order.setNotes(notes.getText());
        RepairOrder saved = existing == null ? ctx.orders().create(order, lines) : ctx.orders().update(order, lines);
        Notifications.success("Repair order " + saved.getOrderNumber() + " saved. Total "
                + CurrencyUtils.format(saved.getTotalCost()) + ".");
    }
}
