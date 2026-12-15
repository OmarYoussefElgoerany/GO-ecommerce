package com.go.go_ecommerce.shared.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Centralized REST exception handler producing RFC 9457 {@link ProblemDetail} payloads.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<FieldValidationError> errors = Stream.concat(
                        ex.getBindingResult().getFieldErrors().stream()
                                .map(err -> new FieldValidationError(err.getField(), err.getDefaultMessage())),
                        ex.getBindingResult().getGlobalErrors().stream()
                                .map(err -> new FieldValidationError(err.getObjectName(), err.getDefaultMessage())))
                .toList();

        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Validation failed", "validation-error");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldValidationError> errors = ex.getConstraintViolations().stream()
                .map(violation -> new FieldValidationError(extractPropertyName(violation), violation.getMessage()))
                .toList();

        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Validation failed", "validation-error");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMessageNotReadable(HttpMessageNotReadableException ex) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Malformed JSON request body or invalid field value",
                "malformed-request");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleArgumentTypeMismatch(MethodArgumentTypeMismatchException ex) {
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Validation failed", "validation-error");
        problem.setProperty("errors", List.of(new FieldValidationError(ex.getName(), "Invalid value")));
        return problem;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParameter(MissingServletRequestParameterException ex) {
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Validation failed", "validation-error");
        problem.setProperty(
                "errors", List.of(new FieldValidationError(ex.getParameterName(), "Parameter is required")));
        return problem;
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(BadRequestException ex) {
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Validation failed", "validation-error");
        problem.setProperty("errors", List.of(new FieldValidationError(ex.getField(), ex.getMessage())));
        return problem;
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException ex) {
        return createProblem(HttpStatus.UNAUTHORIZED, ex.getMessage(), "unauthorized");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return createProblem(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action.",
                "access-denied");
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFound(ResourceNotFoundException ex) {
        return createProblem(HttpStatus.NOT_FOUND, ex.getMessage(), "resource-not-found");
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return createProblem(HttpStatus.CONFLICT, ex.getMessage(), "conflict");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLockingFailure(ObjectOptimisticLockingFailureException ex) {
        log.warn("Optimistic locking conflict on {}", ex.getPersistentClassName());
        return createProblem(
                HttpStatus.CONFLICT,
                "The resource was modified concurrently. Please retry.",
                "concurrent-modification");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return createProblem(
                HttpStatus.CONFLICT,
                "Request violates a data integrity constraint.",
                "data-integrity-violation");
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return createProblem(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), "business-rule-violation");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedException(Exception ex) {
        log.error("Unhandled exception", ex);
        return createProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected internal error occurred.",
                "internal-error");
    }

    private ProblemDetail createProblem(HttpStatus status, String detail, String errorCode) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create("urn:go-ecommerce:error:" + errorCode));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    private String extractPropertyName(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "";
        int lastDot = path.lastIndexOf('.');
        return lastDot >= 0 && lastDot + 1 < path.length() ? path.substring(lastDot + 1) : path;
    }
}
