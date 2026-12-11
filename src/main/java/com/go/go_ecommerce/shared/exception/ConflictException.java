package com.go.go_ecommerce.shared.exception;

/**
 * Thrown when an operation conflicts with existing resource state, uniqueness constraints,
 * or concurrent modifications.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
