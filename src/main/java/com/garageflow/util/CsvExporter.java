package com.garageflow.util;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Minimal RFC 4180 CSV writer built on java.nio. */
public final class CsvExporter {
    private static final char BOM = '﻿';

    private CsvExporter() {
    }

    /** Escapes a cell: quotes are doubled, cells with separators or line breaks are quoted. */
    public static String escape(String cell) {
        String value = cell == null ? "" : cell;
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 && !value.matches("-?[0-9.,$ ]+")) {
            value = "'" + value; // stops spreadsheet programs from running text as a formula
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static String toLine(List<String> cells) {
        return cells.stream().map(CsvExporter::escape).reduce((a, b) -> a + "," + b).orElse("");
    }

    /** Writes UTF-8 with a byte order mark so that Excel shows non-ASCII text correctly. */
    public static void write(Path target, List<String> headers, List<List<String>> rows) throws IOException {
        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write(BOM);
            writer.write(toLine(headers));
            writer.write("\r\n");
            for (List<String> row : rows) {
                writer.write(toLine(row));
                writer.write("\r\n");
            }
        }
    }
}
