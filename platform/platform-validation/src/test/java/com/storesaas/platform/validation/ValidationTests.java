package com.storesaas.platform.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BeanPropertyBindingResult;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validatesCurrencyPhoneAndNotBlankIfPresent() {
        SamplePayload valid = new SamplePayload("USD", "+85512345678", null);
        assertThat(validator.validate(valid)).isEmpty();

        SamplePayload invalid = new SamplePayload("EUR", "abc", "   ");
        Set<ConstraintViolation<SamplePayload>> violations = validator.validate(invalid);
        assertThat(violations).hasSize(3);

        ProblemDetail problem = ValidationErrorMapper.toProblemDetail(violations);
        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getProperties()).containsKey("errors");
    }

    @Test
    void mapsBindingResultErrors() {
        SamplePayload payload = new SamplePayload("EUR", null, null);
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(payload, "sample");
        bindingResult.rejectValue("currency", "ValidCurrency", "Currency must be USD or KHR");

        ProblemDetail problem = ValidationErrorMapper.toProblemDetail(bindingResult);
        assertThat(problem.getProperties().get("errorCode")).isEqualTo("COMMON_VALIDATION_ERROR");
        assertThat(ValidationErrorMapper.fromBindingResult(bindingResult)).hasSize(1);
    }

    record SamplePayload(
            @ValidCurrency String currency,
            @ValidPhone String phone,
            @NotBlankIfPresent String nickname) {
    }
}
