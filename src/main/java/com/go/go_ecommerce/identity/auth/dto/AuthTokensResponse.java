package com.go.go_ecommerce.identity.auth.dto;

import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;

public record AuthTokensResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileResponse user) {}
