package com.go.go_ecommerce.shared.exception;

/**
 * Thrown when authentication fails or credentials/tokens are invalid, expired, or revoked.
 * Mapped to HTTP 401 by {@link GlobalExceptionHandler}.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
