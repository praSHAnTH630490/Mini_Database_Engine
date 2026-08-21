package com.minidb.core;

import java.io.Serializable;

/**
 * Represents a single column definition in a table schema.
 * Demonstrates encapsulation (private fields + getters), immutability,
 * and implementing Serializable for disk persistence.
 */
public class Column implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final DataType type;
    private final boolean primaryKey;
    private final boolean nullable;

    public Column(String name, DataType type, boolean primaryKey, boolean nullable) {
        this.name = name;
        this.type = type;
        this.primaryKey = primaryKey;
        // Primary key columns can never be nullable
        this.nullable = primaryKey ? false : nullable;
    }

    public String getName() {
        return name;
    }

    public DataType getType() {
        return type;
    }

    public boolean isPrimaryKey() {
        return primaryKey;
    }

    public boolean isNullable() {
        return nullable;
    }

    @Override
    public String toString() {
        return name + " (" + type + (primaryKey ? ", PRIMARY KEY" : "") +
                (nullable ? ", NULLABLE" : ", NOT NULL") + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Column)) return false;
        Column column = (Column) o;
        return name.equalsIgnoreCase(column.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }
}
