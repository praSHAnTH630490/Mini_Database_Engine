package com.minidb.core;

import com.minidb.exceptions.TableAlreadyExistsException;
import com.minidb.exceptions.TableNotFoundException;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the whole database: a named collection of tables.
 * Demonstrates encapsulation and aggregation (Database "has-a" Tables).
 */
public class Database implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final Map<String, Table> tables;

    public Database(String name) {
        this.name = name;
        this.tables = new LinkedHashMap<>();
    }

    public String getName() {
        return name;
    }

    public Table createTable(String tableName, List<Column> columns)
            throws TableAlreadyExistsException {
        String key = tableName.toLowerCase();
        if (tables.containsKey(key)) {
            throw new TableAlreadyExistsException(tableName);
        }
        Table table = new Table(tableName, columns);
        tables.put(key, table);
        return table;
    }

    public Table getTable(String tableName) throws TableNotFoundException {
        Table table = tables.get(tableName.toLowerCase());
        if (table == null) {
            throw new TableNotFoundException(tableName);
        }
        return table;
    }

    public void dropTable(String tableName) throws TableNotFoundException {
        if (!tables.containsKey(tableName.toLowerCase())) {
            throw new TableNotFoundException(tableName);
        }
        tables.remove(tableName.toLowerCase());
    }

    public Map<String, Table> getTables() {
        return tables;
    }
}
