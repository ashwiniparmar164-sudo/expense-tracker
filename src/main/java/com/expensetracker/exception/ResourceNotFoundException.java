package com.expensetracker.exception;

/**
 * Thrown when a record does not exist OR belongs to another user.
 * Both cases give the same 404 so the response never reveals that
 * another user's record exists.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resourceName, Long id) {
        super(resourceName + " not found (id=" + id + ")");
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
