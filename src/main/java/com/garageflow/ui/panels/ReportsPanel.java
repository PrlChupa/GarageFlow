package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.exception.FileOperationException;
import com.garageflow.report.CsvReportExporter;
import com.garageflow.report.Report;
import com.garageflow.report.ReportExporter;
import com.garageflow.report.ReportType;
import com.garageflow.report.TextReportExporter;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.BackgroundTask;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.Fields;
import com.garageflow.ui.components.Notifications;
import com.garageflow.ui.components.RoundedPanel;
import com.garageflow.ui.components.Theme;
import com.garageflow.ui.components.Ui;
import com.garageflow.util.DateUtils;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Reports with date filtering, a preview table and export to CSV or text through a file chooser. */
public class ReportsPanel extends BasePage {
    private static final long serialVersionUID = 1L;
    private final transient AppContext ctx;
    private final JComboBox<ReportType> type = Fields.combo(List.of(ReportType.values()));
    private final JTextField from = Fields.text(DateUtils.format(LocalDate.now().minusDays(29)), 9);
    private final JTextField to = Fields.text(DateUtils.format(LocalDate.now()), 9);
    private final JLabel summary = new JLabel("Choose a report and press Generate.");
    private final RoundedPanel resultCard = new RoundedPanel(new BorderLayout(0, 8));
    private final transient List<ReportExporter> exporters = List.of(new CsvReportExporter(), new TextReportExporter());
    private transient Report current;
    private final AppButton exportCsv = new AppButton("Export CSV...");
    private final AppButton exportText = new AppButton("Export text...");

    public ReportsPanel(AppContext ctx) {
        this.ctx = ctx;
        // Two rows (what to report / what to do with it) so nothing is clipped on narrow windows.
        JPanel controls = new RoundedPanel(new java.awt.GridLayout(0, 1, 0, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        bottom.setOpaque(false);
        controls.add(top);
        controls.add(bottom);
        top.add(Ui.muted("Report"));
        top.add(type);
        top.add(Ui.muted("From"));
        top.add(from);
        top.add(Ui.muted("To"));
        top.add(to);
        AppButton week = new AppButton("Last 7 days");
        AppButton month = new AppButton("Last 30 days");
        AppButton year = new AppButton("This year");
        week.addActionListener(e -> setRange(LocalDate.now().minusDays(6), LocalDate.now()));
        month.addActionListener(e -> setRange(LocalDate.now().minusDays(29), LocalDate.now()));
        year.addActionListener(e -> setRange(LocalDate.now().withDayOfYear(1), LocalDate.now()));
        AppButton generate = new AppButton("Generate", AppButton.Style.PRIMARY);
        generate.addActionListener(e -> generate());
        top.add(week);
        top.add(month);
        top.add(year);
        bottom.add(generate);
        bottom.add(exportCsv);
        bottom.add(exportText);
        exportCsv.addActionListener(e -> export(exporters.get(0)));
        exportText.addActionListener(e -> export(exporters.get(1)));
        exportCsv.setEnabled(false);
        exportText.setEnabled(false);
        Runnable syncDateControls = () -> {
            boolean dated = Fields.selected(type).isDateFiltered();
            from.setEnabled(dated);
            to.setEnabled(dated);
            week.setEnabled(dated);
            month.setEnabled(dated);
            year.setEnabled(dated);
        };
        type.addActionListener(e -> syncDateControls.run());
        syncDateControls.run(); // the listener only fires on change, so set the initial state once
        summary.setFont(Theme.BOLD);
        summary.setForeground(Theme.MUTED);
        resultCard.add(summary, BorderLayout.NORTH);
        add(controls, BorderLayout.NORTH);
        add(resultCard, BorderLayout.CENTER);
    }

    private void setRange(LocalDate start, LocalDate end) {
        from.setText(DateUtils.format(start));
        to.setText(DateUtils.format(end));
        generate();
    }

    @Override
    public String title() {
        return "Reports";
    }

    @Override
    public void refresh() {
        if (current != null) {
            generate();
        }
    }

    private void generate() {
        ReportType selected = Fields.selected(type);
        LocalDate start;
        LocalDate end;
        try {
            start = selected.isDateFiltered() ? DateUtils.parseDate(from.getText(), "From date") : LocalDate.now();
            end = selected.isDateFiltered() ? DateUtils.parseDate(to.getText(), "To date") : LocalDate.now();
            DateUtils.requireOrder(start, end);
        } catch (RuntimeException e) {
            ErrorHandler.show(this, e);
            return;
        }
        BackgroundTask.run(this, () -> ctx.reports().generate(selected, start, end), this::show);
    }

    private void show(Report report) {
        current = report;
        List<Column<List<String>>> columns = new ArrayList<>();
        for (int i = 0; i < report.headers().size(); i++) {
            int index = i;
            columns.add(Column.<List<String>>text(report.headers().get(i), row -> row.get(index)));
        }
        EntityTable<List<String>> table = new EntityTable<>(columns);
        table.setRows(report.rows());
        resultCard.removeAll();
        summary.setText(report.title() + "  -  " + report.rows().size() + " rows");
        resultCard.add(summary, BorderLayout.NORTH);
        resultCard.add(table, BorderLayout.CENTER);
        resultCard.revalidate();
        resultCard.repaint();
        exportCsv.setEnabled(true);
        exportText.setEnabled(true);
    }

    private void export(ReportExporter exporter) {
        if (current == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export report");
        chooser.setFileFilter(new FileNameExtensionFilter(exporter.description(), exporter.fileExtension()));
        chooser.setSelectedFile(new java.io.File(current.title().replaceAll("[^A-Za-z0-9]+", "_") + "."
                + exporter.fileExtension()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith("." + exporter.fileExtension())) {
            target = target.resolveSibling(target.getFileName() + "." + exporter.fileExtension());
        }
        if (Files.exists(target) && JOptionPane.showConfirmDialog(this, target.getFileName() + " already exists. Replace it?",
                "Confirm overwrite", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Report report = current;
        Path file = target;
        BackgroundTask.run(this, () -> {
            try {
                exporter.export(report, file);
                return file;
            } catch (IOException e) {
                throw new FileOperationException("The report could not be saved to " + file
                        + ". Check that the folder exists and is writable.", e);
            }
        }, saved -> Notifications.success("Report exported to " + saved));
    }
}
