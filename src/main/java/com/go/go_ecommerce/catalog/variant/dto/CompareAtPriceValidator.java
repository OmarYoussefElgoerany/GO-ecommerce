package com.go.go_ecommerce.catalog.variant.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CompareAtPriceValidator implements ConstraintValidator<ValidCompareAtPrice, VariantRequest> {

    @Override
    public boolean isValid(VariantRequest value, ConstraintValidatorContext context) {
        if (value == null || value.compareAtAmount() == null || value.priceAmount() == null) {
            return true;
        }
        return value.compareAtAmount() > value.priceAmount();
    }
}
