package com.storesaas.platform.validation;

import com.storesaas.platform.common.constant.PlatformConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Bean Validation validator for {@link ValidCurrency}.
 */
public class CurrencyValidator implements ConstraintValidator<ValidCurrency, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return PlatformConstants.SUPPORTED_CURRENCIES.contains(value.trim().toUpperCase());
    }
}
