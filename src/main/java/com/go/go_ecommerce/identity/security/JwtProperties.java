package com.go.go_ecommerce.identity.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(
        @NotBlank String issuer,
        @NotBlank @Size(min = 32, message = "JWT secret must be at least 32 characters for HS256")
                String secret,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        @Valid @NotNull RefreshCookie refreshCookie) {

    public record RefreshCookie(
            @NotBlank String name,
            boolean secure,
            @NotBlank @Pattern(regexp = "Strict|Lax|None", message = "sameSite must be Strict, Lax, or None")
                    String sameSite,
            @NotBlank String path) {}
}
