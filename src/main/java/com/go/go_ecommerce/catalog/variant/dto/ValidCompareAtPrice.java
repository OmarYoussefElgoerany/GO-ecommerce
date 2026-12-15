package com.go.go_ecommerce.catalog.variant.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = CompareAtPriceValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCompareAtPrice {

    String message() default "Compare-at price must be strictly greater than selling price";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
