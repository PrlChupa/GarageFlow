package com.garageflow.report;

import java.util.List;

/** A tabular report: a title, column headers and rows of already formatted text. */
public record Report(String title, List<String> headers, List<List<String>> rows) {
    public Report {
        headers = List.copyOf(headers);
        rows = rows.stream().map(List::copyOf).toList();
    }
}
