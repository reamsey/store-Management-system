package com.storesaas.platform.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;

/**
 * Global exception handler translating application and framework exceptions into RFC 9457 {@link ProblemDetail}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(BusinessException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        if (errorCode.status().is5xxServerError()) {
            log.error("Business exception [{}]: {}", errorCode.code(), ex.getMessage(), ex);
        } else {
            log.warn("Business exception [{}]: {}", errorCode.code(), ex.getMessage());
        }
        Map<String, Object> properties = ex.getDetails().isEmpty()
                ? Map.of()
                : Map.of("details", ex.getDetails());
        ProblemDetail problem = ProblemDetailFactory.create(errorCode, ex.getMessage(), properties);
        return ResponseEntity.status(errorCode.status()).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toFieldViolation)
                .toList();
        ProblemDetail problem = ProblemDetailFactory.create(
                CommonErrorCode.VALIDATION_ERROR,
                "Request validation failed",
                Map.of("errors", violations));
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldViolation> violations = ex.getConstraintViolations().stream()
                .map(GlobalExceptionHandler::toFieldViolation)
                .toList();
        ProblemDetail problem = ProblemDetailFactory.create(
                CommonErrorCode.VALIDATION_ERROR,
                "Constraint validation failed",
                Map.of("errors", violations));
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex) {
        log.warn("Malformed request: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetailFactory.create(
                CommonErrorCode.BAD_REQUEST,
                "Malformed request payload or missing parameter");
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        ProblemDetail problem = ProblemDetailFactory.create(
                CommonErrorCode.INTERNAL_ERROR,
                CommonErrorCode.INTERNAL_ERROR.defaultMessage());
        return ResponseEntity.internalServerError().body(problem);
    }

    private static FieldViolation toFieldViolation(FieldError error) {
        return new FieldViolation(error.getField(), error.getDefaultMessage());
    }

    private static FieldViolation toFieldViolation(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "";
        return new FieldViolation(path, violation.getMessage());
    }

    public record FieldViolation(String field, String message) {
    }
}
