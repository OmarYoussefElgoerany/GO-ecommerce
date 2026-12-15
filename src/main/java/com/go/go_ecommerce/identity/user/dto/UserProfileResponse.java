package com.go.go_ecommerce.identity.user.dto;

import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserRole;
import com.go.go_ecommerce.identity.entity.UserStatus;
import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID publicId,
        String email,
        String phone,
        String firstName,
        String lastName,
        UserRole role,
        UserStatus status,
        boolean emailVerified,
        boolean phoneVerified,
        Instant lastLoginAt,
        Instant createdAt) {

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getPublicId(),
                user.getEmail(),
                user.getPhone(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole(),
                user.getStatus(),
                user.getEmailVerifiedAt() != null,
                user.getPhoneVerifiedAt() != null,
                user.getLastLoginAt(),
                user.getCreatedAt());
    }
}
