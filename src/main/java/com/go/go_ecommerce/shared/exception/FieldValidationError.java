package com.go.go_ecommerce.shared.exception;

/**
 * Represents a single field or object validation error inside an RFC 9457 {@code ProblemDetail}.
 */
public record FieldValidationError(String field, String message) {
}
