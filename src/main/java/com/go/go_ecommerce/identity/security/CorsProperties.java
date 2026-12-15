package com.go.go_ecommerce.identity.security;

import jakarta.validation.constraints.AssertTrue;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null
                ? List.of()
                : allowedOrigins.stream()
                        .filter(origin -> origin != null && !origin.isBlank())
                        .map(String::trim)
                        .map(origin -> origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin)
                        .toList();
    }

    @AssertTrue(message = "CORS allowed origins must not contain wildcard '*' when credentials are enabled")
    public boolean isWildcardFree() {
        return allowedOrigins.stream().noneMatch("*"::equals);
    }
}
