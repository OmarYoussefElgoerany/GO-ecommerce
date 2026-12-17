package com.go.go_ecommerce.shared.seed;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.dev.seed")
public record DevSeedProperties(
        @DefaultValue("true") boolean enabled,
        @Min(1) @DefaultValue("1000") int activeProductCount,
        @Min(0) @DefaultValue("12") int draftProductCount,
        @Min(0) @DefaultValue("8") int archivedProductCount,
        @Min(1) @DefaultValue("100") int customerCount,
        @NotBlank @Email @DefaultValue("admin@go-ecommerce.local") String adminEmail,
        @NotBlank @Size(min = 8) @DefaultValue("Admin1234!") String adminPassword,
        @NotBlank @Size(min = 8) @DefaultValue("Customer1234!") String customerPassword) {}
