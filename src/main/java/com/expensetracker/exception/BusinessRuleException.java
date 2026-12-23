package com.expensetracker.exception;

/**
 * A request that is well-formed but breaks a business rule, for example deleting
 * a category that is still in use. Its message is written for the end user.
 */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String message) {
        this(null, message);
    }

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** The form field this error belongs to, or null if it applies to the whole request. */
    public String getField() {
        return field;
    }
}
