package com.minidb.exceptions;

/**
 * Thrown when a NOT NULL, PRIMARY KEY (duplicate/missing), or type
 * validation constraint is violated during INSERT/UPDATE.
 */
public class ConstraintViolationException extends DatabaseException {
    public ConstraintViolationException(String message) {
        super(message);
    }
}
