package com.minidb.core;

/**
 * Supported column data types for the Mini Database Engine.
 * Demonstrates use of Java enums with behavior (methods inside an enum).
 */
public enum DataType {
    INT {
        @Override
        public boolean isValid(String value) {
            try {
                Integer.parseInt(value);
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    },
    STRING {
        @Override
        public boolean isValid(String value) {
            // Any text is a valid string (null is handled separately)
            return value != null;
        }
    },
    BOOLEAN {
        @Override
        public boolean isValid(String value) {
            return "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
        }
    },
    DOUBLE {
        @Override
        public boolean isValid(String value) {
            try {
                Double.parseDouble(value);
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    };

    /**
     * Validates whether a raw string value conforms to this data type.
     */
    public abstract boolean isValid(String value);

    /**
     * Parses a raw string into type-checked storage. We keep everything
     * internally as String for simplicity (like CSV/disk storage) but this
     * method shows how conversion/validation would be centralized.
     */
    public Object parse(String value) {
        switch (this) {
            case INT:
                return Integer.parseInt(value);
            case DOUBLE:
                return Double.parseDouble(value);
            case BOOLEAN:
                return Boolean.parseBoolean(value);
            case STRING:
            default:
                return value;
        }
    }
}
