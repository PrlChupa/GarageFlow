package com.garageflow.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes a report as an aligned plain text table, handy for printing or e-mail. */
public class TextReportExporter implements ReportExporter {
    @Override
    public String fileExtension() {
        return "txt";
    }

    @Override
    public String description() {
        return "Plain text table (*.txt)";
    }

    @Override
    public void export(Report report, Path target) throws IOException {
        int[] widths = new int[report.headers().size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = report.headers().get(i).length();
        }
        for (List<String> row : report.rows()) {
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }
        List<String> lines = new ArrayList<>();
        lines.add(report.title());
        lines.add("=".repeat(report.title().length()));
        lines.add(formatRow(report.headers(), widths));
        lines.add("-".repeat(lines.get(2).length()));
        report.rows().forEach(row -> lines.add(formatRow(row, widths)));
        Files.write(target, lines, StandardCharsets.UTF_8);
    }

    private static String formatRow(List<String> cells, int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            line.append(String.format("%-" + widths[i] + "s", cells.get(i)));
            if (i < widths.length - 1) {
                line.append("  ");
            }
        }
        return line.toString().stripTrailing();
    }
}
