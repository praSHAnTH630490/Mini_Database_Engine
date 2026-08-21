package com.minidb.engine;

import com.minidb.core.*;
import com.minidb.exceptions.*;
import com.minidb.storage.CsvExporter;
import com.minidb.storage.StorageManager;

import java.io.IOException;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The core query engine: parses simplified SQL-like text commands and
 * executes them against an in-memory Database.
 *
 * Supported commands (case-insensitive):
 *   CREATE TABLE name (col TYPE [PRIMARY KEY] [NOT NULL], ...)
 *   INSERT INTO name VALUES (v1, v2, ...)
 *   SELECT * FROM name [WHERE col OP value [AND col OP value ...]]
 *   UPDATE name SET col=value[, col=value...] [WHERE ...]
 *   DELETE FROM name [WHERE ...]
 *   DROP TABLE name
 *   SHOW TABLES
 *   DESCRIBE name
 *   SAVE / LOAD
 *   EXPORT name TO file.csv
 *
 * Demonstrates: string parsing with regex, functional interfaces (Predicate),
 * switch statements, and separation of "parsing" from "execution" (a very
 * scaled-down interpreter pattern).
 */
public class QueryEngine {

    private Database database;
    private final String dbFilePath;

    private static final Pattern CREATE_TABLE_PATTERN =
            Pattern.compile("(?i)^CREATE\\s+TABLE\\s+(\\w+)\\s*\\((.+)\\)\\s*$");
    private static final Pattern INSERT_PATTERN =
            Pattern.compile("(?i)^INSERT\\s+INTO\\s+(\\w+)\\s+VALUES\\s*\\((.+)\\)\\s*$");
    private static final Pattern SELECT_PATTERN =
            Pattern.compile("(?i)^SELECT\\s+\\*\\s+FROM\\s+(\\w+)(\\s+WHERE\\s+(.+))?\\s*$");
    private static final Pattern UPDATE_PATTERN =
            Pattern.compile("(?i)^UPDATE\\s+(\\w+)\\s+SET\\s+(.+?)(\\s+WHERE\\s+(.+))?\\s*$");
    private static final Pattern DELETE_PATTERN =
            Pattern.compile("(?i)^DELETE\\s+FROM\\s+(\\w+)(\\s+WHERE\\s+(.+))?\\s*$");
    private static final Pattern DROP_PATTERN =
            Pattern.compile("(?i)^DROP\\s+TABLE\\s+(\\w+)\\s*$");
    private static final Pattern DESCRIBE_PATTERN =
            Pattern.compile("(?i)^DESCRIBE\\s+(\\w+)\\s*$");
    private static final Pattern EXPORT_PATTERN =
            Pattern.compile("(?i)^EXPORT\\s+(\\w+)\\s+TO\\s+(.+)\\s*$");

    public QueryEngine(String dbName, String dbFilePath) {
        this.database = new Database(dbName);
        this.dbFilePath = dbFilePath;
    }

    public Database getDatabase() {
        return database;
    }

    /**
     * Parses and executes a single command string. Returns a human-readable
     * result message for display in the CLI.
     */
    public String execute(String rawCommand) throws DatabaseException {
        String command = rawCommand.trim();
        if (command.endsWith(";")) {
            command = command.substring(0, command.length() - 1).trim();
        }
        if (command.isEmpty()) return "";

        Matcher m;

        if ((m = CREATE_TABLE_PATTERN.matcher(command)).matches()) {
            return handleCreateTable(m.group(1), m.group(2));
        }
        if ((m = INSERT_PATTERN.matcher(command)).matches()) {
            return handleInsert(m.group(1), m.group(2));
        }
        if ((m = SELECT_PATTERN.matcher(command)).matches()) {
            return handleSelect(m.group(1), m.group(3));
        }
        if ((m = UPDATE_PATTERN.matcher(command)).matches()) {
            return handleUpdate(m.group(1), m.group(2), m.group(4));
        }
        if ((m = DELETE_PATTERN.matcher(command)).matches()) {
            return handleDelete(m.group(1), m.group(3));
        }
        if ((m = DROP_PATTERN.matcher(command)).matches()) {
            database.dropTable(m.group(1));
            return "Table '" + m.group(1) + "' dropped.";
        }
        if ((m = DESCRIBE_PATTERN.matcher(command)).matches()) {
            return handleDescribe(m.group(1));
        }
        if ((m = EXPORT_PATTERN.matcher(command)).matches()) {
            return handleExport(m.group(1), m.group(2).trim());
        }
        if (command.equalsIgnoreCase("SHOW TABLES")) {
            return handleShowTables();
        }
        if (command.equalsIgnoreCase("SAVE")) {
            return handleSave();
        }
        if (command.equalsIgnoreCase("LOAD")) {
            return handleLoad();
        }

        throw new InvalidQueryException("Unrecognized command: " + rawCommand);
    }

    // ---------- CREATE TABLE ----------

    private String handleCreateTable(String tableName, String columnDefs) throws DatabaseException {
        List<Column> columns = new ArrayList<>();
        for (String def : splitTopLevel(columnDefs, ',')) {
            String[] parts = def.trim().split("\\s+");
            if (parts.length < 2) {
                throw new InvalidQueryException("Malformed column definition: " + def);
            }
            String colName = parts[0];
            DataType type;
            try {
                type = DataType.valueOf(parts[1].toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidQueryException("Unknown data type '" + parts[1] + "' in column '" + colName + "'.");
            }
            String rest = def.trim().toUpperCase();
            boolean primaryKey = rest.contains("PRIMARY KEY");
            boolean notNull = rest.contains("NOT NULL");
            columns.add(new Column(colName, type, primaryKey, !notNull && !primaryKey));
        }
        database.createTable(tableName, columns);
        return "Table '" + tableName + "' created with " + columns.size() + " column(s).";
    }

    // ---------- INSERT ----------

    private String handleInsert(String tableName, String valuesStr) throws DatabaseException {
        Table table = database.getTable(tableName);
        List<String> rawValues = splitTopLevel(valuesStr, ',');
        List<Column> columns = table.getColumns();

        if (rawValues.size() != columns.size()) {
            throw new InvalidQueryException("Expected " + columns.size() +
                    " values but got " + rawValues.size() + ".");
        }

        Row row = new Row();
        for (int i = 0; i < columns.size(); i++) {
            Column col = columns.get(i);
            String raw = rawValues.get(i).trim();
            Object value = coerceLiteral(raw, col);
            row.set(col.getName(), value);
        }
        table.insert(row);
        return "1 row inserted into '" + tableName + "'.";
    }

    private Object coerceLiteral(String raw, Column col) throws ConstraintViolationException {
        if (raw.equalsIgnoreCase("null")) return null;
        // Strip surrounding quotes for string literals: "John" or 'John'
        if ((raw.startsWith("\"") && raw.endsWith("\"")) ||
                (raw.startsWith("'") && raw.endsWith("'"))) {
            raw = raw.substring(1, raw.length() - 1);
        }
        if (!col.getType().isValid(raw)) {
            throw new ConstraintViolationException(
                    "Value '" + raw + "' is not valid for column '" + col.getName() +
                            "' (" + col.getType() + ").");
        }
        return col.getType().parse(raw);
    }

    // ---------- SELECT ----------

    private String handleSelect(String tableName, String whereClause) throws DatabaseException {
        Table table = database.getTable(tableName);
        Predicate<Row> predicate = buildPredicate(table, whereClause);
        List<Row> results = table.select(predicate);
        return formatResults(table, results);
    }

    /**
     * Renders results as a properly aligned text table: each column is
     * padded to the width of its widest value (header included), and the
     * divider line matches the exact rendered width of the header row.
     * Column width is computed from all rows up front so alignment holds
     * regardless of how long individual values are.
     */
    private String formatResults(Table table, List<Row> results) {
        List<Column> cols = table.getColumns();
        int n = cols.size();

        String[] headers = new String[n];
        int[] widths = new int[n];
        for (int i = 0; i < n; i++) {
            headers[i] = cols.get(i).getName();
            widths[i] = headers[i].length();
        }

        List<String[]> cellRows = new ArrayList<>(results.size());
        for (Row row : results) {
            String[] cells = new String[n];
            for (int i = 0; i < n; i++) {
                Object v = row.get(cols.get(i).getName());
                cells[i] = (v == null) ? "NULL" : v.toString();
                widths[i] = Math.max(widths[i], cells[i].length());
            }
            cellRows.add(cells);
        }

        StringBuilder sb = new StringBuilder();
        appendRow(sb, headers, widths);

        int dividerWidth = (n - 1) * 3; // " | " between each column
        for (int w : widths) dividerWidth += w;
        sb.append("-".repeat(Math.max(dividerWidth, 1))).append("\n");

        if (results.isEmpty()) {
            sb.append("(0 rows)");
            return sb.toString();
        }

        for (String[] cells : cellRows) {
            appendRow(sb, cells, widths);
        }
        sb.append("(").append(results.size()).append(" row(s))");
        return sb.toString();
    }

    private void appendRow(StringBuilder sb, String[] cells, int[] widths) {
        for (int i = 0; i < cells.length; i++) {
            sb.append(padRight(cells[i], widths[i]));
            if (i < cells.length - 1) sb.append(" | ");
        }
        sb.append("\n");
    }

    private String padRight(String value, int width) {
        if (value.length() >= width) return value;
        StringBuilder sb = new StringBuilder(value);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    // ---------- UPDATE ----------

    private String handleUpdate(String tableName, String setClause, String whereClause)
            throws DatabaseException {
        Table table = database.getTable(tableName);
        Map<String, Object> changes = new LinkedHashMap<>();

        for (String assignment : splitTopLevel(setClause, ',')) {
            String[] parts = assignment.split("=", 2);
            if (parts.length != 2) {
                throw new InvalidQueryException("Malformed SET clause: " + assignment);
            }
            String colName = parts[0].trim();
            Column col = table.getColumn(colName);
            if (col == null) {
                throw new InvalidQueryException("Unknown column '" + colName + "'.");
            }
            changes.put(col.getName(), coerceLiteral(parts[1].trim(), col));
        }

        Predicate<Row> predicate = buildPredicate(table, whereClause);
        int count = table.update(predicate, changes);
        return count + " row(s) updated in '" + tableName + "'.";
    }

    // ---------- DELETE ----------

    private String handleDelete(String tableName, String whereClause) throws DatabaseException {
        Table table = database.getTable(tableName);
        Predicate<Row> predicate = buildPredicate(table, whereClause);
        int count = table.delete(predicate);
        return count + " row(s) deleted from '" + tableName + "'.";
    }

    // ---------- DESCRIBE / SHOW TABLES ----------

    private String handleDescribe(String tableName) throws DatabaseException {
        Table table = database.getTable(tableName);
        StringBuilder sb = new StringBuilder("Table: " + table.getName() + "\n");
        for (Column c : table.getColumns()) {
            sb.append("  - ").append(c).append("\n");
        }
        return sb.toString().trim();
    }

    private String handleShowTables() {
        if (database.getTables().isEmpty()) return "(no tables)";
        StringBuilder sb = new StringBuilder("Tables:\n");
        for (Table t : database.getTables().values()) {
            sb.append("  - ").append(t.getName())
              .append(" (").append(t.rowCount()).append(" rows)\n");
        }
        return sb.toString().trim();
    }

    // ---------- SAVE / LOAD / EXPORT ----------

    private String handleSave() throws DatabaseException {
        try {
            StorageManager.save(database, dbFilePath);
            return "Database saved to " + dbFilePath;
        } catch (IOException e) {
            throw new InvalidQueryException("Failed to save database: " + e.getMessage());
        }
    }

    private String handleLoad() throws DatabaseException {
        try {
            Database loaded = StorageManager.load(dbFilePath);
            if (loaded == null) {
                return "No saved database file found at " + dbFilePath;
            }
            this.database = loaded;
            return "Database loaded from " + dbFilePath;
        } catch (IOException | ClassNotFoundException e) {
            throw new InvalidQueryException("Failed to load database: " + e.getMessage());
        }
    }

    private String handleExport(String tableName, String filePath) throws DatabaseException {
        Table table = database.getTable(tableName);
        try {
            CsvExporter.export(table, filePath);
            return "Table '" + tableName + "' exported to " + filePath;
        } catch (IOException e) {
            throw new InvalidQueryException("Failed to export CSV: " + e.getMessage());
        }
    }

    // ---------- WHERE clause parsing ----------

    private static final Pattern CONDITION_PATTERN =
            Pattern.compile("(?i)^\\s*(\\w+)\\s*(=|!=|>=|<=|>|<)\\s*(.+?)\\s*$");

    /**
     * Builds a Predicate<Row> from a WHERE clause supporting one or more
     * conditions joined by AND. e.g. "age > 20 AND active = true"
     */
    private Predicate<Row> buildPredicate(Table table, String whereClause) throws InvalidQueryException {
        if (whereClause == null || whereClause.trim().isEmpty()) {
            return row -> true;
        }

        String[] parts = whereClause.split("(?i)\\s+AND\\s+");
        List<Predicate<Row>> predicates = new ArrayList<>();

        for (String part : parts) {
            Matcher m = CONDITION_PATTERN.matcher(part.trim());
            if (!m.matches()) {
                throw new InvalidQueryException("Malformed WHERE condition: " + part);
            }
            String colName = m.group(1);
            String op = m.group(2);
            String rawValue = m.group(3);

            Column col = table.getColumn(colName);
            if (col == null) {
                throw new InvalidQueryException("Unknown column '" + colName + "' in WHERE clause.");
            }

            Object comparisonValue = safeCoerce(rawValue, col);

            predicates.add(row -> compare(row.get(col.getName()), comparisonValue, op));
        }

        return row -> {
            for (Predicate<Row> p : predicates) {
                if (!p.test(row)) return false;
            }
            return true;
        };
    }

    private Object safeCoerce(String raw, Column col) {
        try {
            return coerceLiteral(raw, col);
        } catch (ConstraintViolationException e) {
            // Fall back to raw string comparison if value doesn't match column type
            return raw;
        }
    }

    @SuppressWarnings("unchecked")
    private boolean compare(Object actual, Object expected, String op) {
        if (actual == null || expected == null) {
            return op.equals("=") ? actual == expected : !op.equals("=") && actual != expected;
        }
        int cmp;
        if (actual instanceof Comparable && actual.getClass().equals(expected.getClass())) {
            cmp = ((Comparable<Object>) actual).compareTo(expected);
        } else {
            cmp = actual.toString().compareTo(expected.toString());
        }
        switch (op) {
            case "=": return cmp == 0;
            case "!=": return cmp != 0;
            case ">": return cmp > 0;
            case "<": return cmp < 0;
            case ">=": return cmp >= 0;
            case "<=": return cmp <= 0;
            default: return false;
        }
    }

    /**
     * Splits a comma-separated string but respects quoted substrings and
     * parentheses so that e.g. "name STRING, note STRING" or values with
     * quoted commas don't get split incorrectly.
     */
    private List<String> splitTopLevel(String input, char delimiter) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        char quoteChar = 0;
        int depth = 0;

        for (char c : input.toCharArray()) {
            if (inQuotes) {
                current.append(c);
                if (c == quoteChar) inQuotes = false;
            } else if (c == '"' || c == '\'') {
                inQuotes = true;
                quoteChar = c;
                current.append(c);
            } else if (c == '(') {
                depth++;
                current.append(c);
            } else if (c == ')') {
                depth--;
                current.append(c);
            } else if (c == delimiter && depth == 0) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) result.add(current.toString());
        return result;
    }
}
