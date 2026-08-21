package com.minidb.storage;

import com.minidb.core.Column;
import com.minidb.core.Row;
import com.minidb.core.Table;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Exports a Table's contents to a human-readable CSV file.
 * Demonstrates text file I/O (BufferedWriter) separate from binary
 * serialization used by StorageManager.
 */
public class CsvExporter {

    public static void export(Table table, String filePath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            List<Column> columns = table.getColumns();

            StringBuilder header = new StringBuilder();
            for (int i = 0; i < columns.size(); i++) {
                header.append(escapeCsvField(columns.get(i).getName()));
                if (i < columns.size() - 1) header.append(",");
            }
            writer.write(header.toString());
            writer.newLine();

            for (Row row : table.getRows()) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < columns.size(); i++) {
                    Object value = row.get(columns.get(i).getName());
                    line.append(escapeCsvField(value == null ? "" : value.toString()));
                    if (i < columns.size() - 1) line.append(",");
                }
                writer.write(line.toString());
                writer.newLine();
            }
        }
    }

    /**
     * Escapes a single CSV field per RFC 4180: any field containing a comma,
     * double quote, or line break is wrapped in double quotes, with internal
     * double quotes doubled. Without this, a STRING value such as
     * {@code "Smith, John"} or one containing a literal quote would silently
     * split into extra columns and corrupt every row after it.
     */
    private static String escapeCsvField(String field) {
        boolean needsQuoting = field.indexOf(',') >= 0
                || field.indexOf('"') >= 0
                || field.indexOf('\n') >= 0
                || field.indexOf('\r') >= 0;
        if (!needsQuoting) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }
}
