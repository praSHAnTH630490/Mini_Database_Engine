package com.minidb.exceptions;

public class TableAlreadyExistsException extends DatabaseException {
    public TableAlreadyExistsException(String tableName) {
        super("Table '" + tableName + "' already exists.");
    }
}
