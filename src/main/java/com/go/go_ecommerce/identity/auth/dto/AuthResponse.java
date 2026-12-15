package com.go.go_ecommerce.identity.auth.dto;

import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileResponse user) {}
