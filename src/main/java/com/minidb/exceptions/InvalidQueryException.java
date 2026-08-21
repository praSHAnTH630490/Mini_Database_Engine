package com.minidb.exceptions;

public class InvalidQueryException extends DatabaseException {
    public InvalidQueryException(String message) {
        super("Invalid query: " + message);
    }
}
