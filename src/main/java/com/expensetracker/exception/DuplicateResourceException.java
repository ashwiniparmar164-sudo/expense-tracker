package com.expensetracker.exception;

/**
 * A unique value (an email address or a category name) is already taken.
 *
 * @see #getField() the form field to attach the error to
 */
public class DuplicateResourceException extends RuntimeException {

    private final String field;

    public DuplicateResourceException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
