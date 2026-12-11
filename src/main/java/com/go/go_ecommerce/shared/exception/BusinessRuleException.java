package com.go.go_ecommerce.shared.exception;

/**
 * Thrown when an operation violates a domain business rule, invariant, or lifecycle transition.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }

    public BusinessRuleException(String message, Throwable cause) {
        super(message, cause);
    }
}
