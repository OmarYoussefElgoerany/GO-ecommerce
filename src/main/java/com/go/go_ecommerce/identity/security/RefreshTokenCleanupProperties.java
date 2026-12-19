package com.go.go_ecommerce.identity.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security.jwt.refresh-token-cleanup")
public record RefreshTokenCleanupProperties(
        boolean enabled,
        @NotBlank String cron,
        @NotNull Duration revokedRetention,
        @Positive int batchSize) {}
