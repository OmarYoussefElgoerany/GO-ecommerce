package com.go.go_ecommerce.pricing.entity;

import jakarta.persistence.EnumeratedValue;

public enum PromotionType {
    PERCENTAGE("percentage"),
    FIXED_AMOUNT("fixed_amount"),
    FREE_SHIPPING("free_shipping");

    @EnumeratedValue
    private final String value;

    PromotionType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
