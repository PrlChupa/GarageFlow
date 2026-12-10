package com.garageflow.report;

import com.garageflow.util.CsvExporter;
import java.io.IOException;
import java.nio.file.Path;

/** Writes a report as CSV that opens correctly in Excel. */
public class CsvReportExporter implements ReportExporter {
    @Override
    public String fileExtension() {
        return "csv";
    }

    @Override
    public String description() {
        return "CSV file (*.csv)";
    }

    @Override
    public void export(Report report, Path target) throws IOException {
        CsvExporter.write(target, report.headers(), report.rows());
    }
}
