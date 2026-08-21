package com.minidb.core;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single row (record) of a table.
 * Internally backed by a LinkedHashMap<columnName, value> to preserve
 * column insertion order while allowing O(1) field access.
 */
public class Row implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Object> values;

    public Row() {
        this.values = new LinkedHashMap<>();
    }

    public void set(String column, Object value) {
        values.put(column.toLowerCase(), value);
    }

    public Object get(String column) {
        return values.get(column.toLowerCase());
    }

    public Map<String, Object> getValues() {
        return values;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue());
            if (i++ < values.size() - 1) sb.append(", ");
        }
        sb.append("}");
        return sb.toString();
    }
}
