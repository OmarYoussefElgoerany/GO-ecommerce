package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum WebhookEventStatus {
    RECEIVED("received"),
    PROCESSED("processed"),
    IGNORED("ignored"),
    FAILED("failed");

    @EnumeratedValue
    private final String value;

    WebhookEventStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
