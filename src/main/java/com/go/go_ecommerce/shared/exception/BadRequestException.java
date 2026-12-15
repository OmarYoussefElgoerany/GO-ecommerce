package com.go.go_ecommerce.shared.exception;

/**
 * Thrown when request parameters are syntactically valid but semantically unacceptable to the API contract
 * (for example, an unsupported sort property). Mapped to {@code 400 Bad Request}.
 */
public class BadRequestException extends RuntimeException {

    private final String field;

    public BadRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
