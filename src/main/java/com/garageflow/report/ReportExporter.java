package com.garageflow.report;

import java.io.IOException;
import java.nio.file.Path;

/** Strategy for writing a report to a file in one format. */
public interface ReportExporter {
    /** @return file extension without the dot */
    String fileExtension();

    /** @return text for the file chooser filter */
    String description();

    void export(Report report, Path target) throws IOException;
}
