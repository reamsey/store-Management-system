package com.storesaas.platform.validation;

import com.storesaas.platform.exception.CommonErrorCode;
import com.storesaas.platform.exception.ProblemDetailFactory;
import jakarta.validation.ConstraintViolation;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Maps Bean Validation errors and Spring {@link BindingResult} errors to structured field lists and RFC 9457 {@link ProblemDetail}.
 */
public final class ValidationErrorMapper {

    private ValidationErrorMapper() {
    }

    public static List<ValidationFieldError> fromBindingResult(BindingResult bindingResult) {
        if (bindingResult == null) {
            return List.of();
        }
        return bindingResult.getFieldErrors().stream()
                .map(ValidationErrorMapper::toFieldError)
                .toList();
    }

    public static List<ValidationFieldError> fromConstraintViolations(Set<? extends ConstraintViolation<?>> violations) {
        if (violations == null) {
            return List.of();
        }
        return violations.stream()
                .map(ValidationErrorMapper::toFieldError)
                .toList();
    }

    public static ProblemDetail toProblemDetail(BindingResult bindingResult) {
        return toProblemDetail("Request validation failed", fromBindingResult(bindingResult));
    }

    public static ProblemDetail toProblemDetail(Set<? extends ConstraintViolation<?>> violations) {
        return toProblemDetail("Constraint validation failed", fromConstraintViolations(violations));
    }

    private static ProblemDetail toProblemDetail(String detail, List<ValidationFieldError> errors) {
        return ProblemDetailFactory.create(
                CommonErrorCode.VALIDATION_ERROR,
                detail,
                Map.of("errors", errors));
    }

    private static ValidationFieldError toFieldError(FieldError error) {
        return new ValidationFieldError(
                error.getField(),
                error.getCode(),
                error.getDefaultMessage());
    }

    private static ValidationFieldError toFieldError(ConstraintViolation<?> violation) {
        String field = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "";
        String code = violation.getConstraintDescriptor() != null
                && violation.getConstraintDescriptor().getAnnotation() != null
                ? violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()
                : "ConstraintViolation";
        return new ValidationFieldError(field, code, violation.getMessage());
    }

    public record ValidationFieldError(String field, String code, String message) {
    }
}
