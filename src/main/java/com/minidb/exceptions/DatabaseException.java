package com.minidb.exceptions;

/**
 * Base checked exception for all Mini DB errors.
 * Demonstrates custom exception hierarchy design.
 */
public class DatabaseException extends Exception {
    public DatabaseException(String message) {
        super(message);
    }
}
