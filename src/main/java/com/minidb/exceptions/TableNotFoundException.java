package com.minidb.exceptions;

public class TableNotFoundException extends DatabaseException {
    public TableNotFoundException(String tableName) {
        super("Table '" + tableName + "' does not exist.");
    }
}
