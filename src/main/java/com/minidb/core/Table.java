package com.minidb.core;

import com.minidb.exceptions.ConstraintViolationException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Represents a single table: its schema (columns) and its data (rows).
 *
 * Demonstrates:
 *  - Collections: ArrayList (row storage), HashMap (primary key index)
 *  - Generics: Predicate<Row>, Map<Object, Row>
 *  - Functional interfaces / lambdas: filtering rows via Predicate
 *  - Custom checked exceptions for constraint validation
 */
public class Table implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final List<Column> columns;
    private final List<Row> rows;

    // Primary key index: value -> Row, gives O(1) lookup instead of O(n) scan
    private final Map<Object, Row> primaryKeyIndex;
    private Column primaryKeyColumn;

    public Table(String name, List<Column> columns) {
        this.name = name;
        this.columns = new ArrayList<>(columns);
        this.rows = new ArrayList<>();
        this.primaryKeyIndex = new HashMap<>();
        for (Column c : columns) {
            if (c.isPrimaryKey()) {
                this.primaryKeyColumn = c;
            }
        }
    }

    public String getName() {
        return name;
    }

    public List<Column> getColumns() {
        return columns;
    }

    public List<Row> getRows() {
        return rows;
    }

    public Column getColumn(String columnName) {
        for (Column c : columns) {
            if (c.getName().equalsIgnoreCase(columnName)) return c;
        }
        return null;
    }

    /**
     * Inserts a row after validating types, NOT NULL constraints, and
     * primary key uniqueness. Updates the primary key index (O(1)).
     */
    public void insert(Row row) throws ConstraintViolationException {
        for (Column col : columns) {
            Object value = row.get(col.getName());

            if (value == null) {
                if (!col.isNullable()) {
                    throw new ConstraintViolationException(
                            "Column '" + col.getName() + "' cannot be NULL.");
                }
                continue;
            }

            if (!col.getType().isValid(value.toString())) {
                throw new ConstraintViolationException(
                        "Value '" + value + "' is not a valid " + col.getType() +
                                " for column '" + col.getName() + "'.");
            }
        }

        if (primaryKeyColumn != null) {
            Object pkValue = row.get(primaryKeyColumn.getName());
            if (primaryKeyIndex.containsKey(pkValue)) {
                throw new ConstraintViolationException(
                        "Duplicate primary key value '" + pkValue + "' for column '" +
                                primaryKeyColumn.getName() + "'.");
            }
            primaryKeyIndex.put(pkValue, row);
        }

        rows.add(row);
    }

    /** O(1) lookup by primary key, falls back to null if no PK defined or not found. */
    public Row findByPrimaryKey(Object pkValue) {
        return primaryKeyIndex.get(pkValue);
    }

    /** Returns all rows matching the given predicate (used for WHERE clauses). */
    public List<Row> select(Predicate<Row> filter) {
        List<Row> result = new ArrayList<>();
        for (Row row : rows) {
            if (filter == null || filter.test(row)) {
                result.add(row);
            }
        }
        return result;
    }

    /** Updates matching rows with the given column->value changes. Returns count updated. */
    public int update(Predicate<Row> filter, Map<String, Object> changes)
            throws ConstraintViolationException {
        int count = 0;
        for (Row row : rows) {
            if (filter == null || filter.test(row)) {
                // If PK is being changed, refresh the index
                if (primaryKeyColumn != null && changes.containsKey(primaryKeyColumn.getName())) {
                    Object oldPk = row.get(primaryKeyColumn.getName());
                    Object newPk = changes.get(primaryKeyColumn.getName());
                    if (!oldPk.equals(newPk) && primaryKeyIndex.containsKey(newPk)) {
                        throw new ConstraintViolationException(
                                "Duplicate primary key value '" + newPk + "'.");
                    }
                    primaryKeyIndex.remove(oldPk);
                    primaryKeyIndex.put(newPk, row);
                }
                for (Map.Entry<String, Object> entry : changes.entrySet()) {
                    row.set(entry.getKey(), entry.getValue());
                }
                count++;
            }
        }
        return count;
    }

    /** Deletes matching rows. Returns count deleted. */
    public int delete(Predicate<Row> filter) {
        List<Row> toDelete = select(filter);
        for (Row row : toDelete) {
            if (primaryKeyColumn != null) {
                primaryKeyIndex.remove(row.get(primaryKeyColumn.getName()));
            }
        }
        rows.removeAll(toDelete);
        return toDelete.size();
    }

    public int rowCount() {
        return rows.size();
    }
}
