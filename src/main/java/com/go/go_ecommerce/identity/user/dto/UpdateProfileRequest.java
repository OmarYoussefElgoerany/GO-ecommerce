package com.go.go_ecommerce.identity.user.dto;

import com.go.go_ecommerce.shared.util.EgyptianPhoneNormalizer;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 100, message = "First name must not exceed 100 characters")
        @Pattern(regexp = ".*\\S.*", message = "First name must not be blank")
        String firstName,

        @Size(max = 100, message = "Last name must not exceed 100 characters")
        @Pattern(regexp = ".*\\S.*", message = "Last name must not be blank")
        String lastName,

        @Pattern(
                regexp = EgyptianPhoneNormalizer.INPUT_REGEX,
                message = "Phone must be a valid Egyptian mobile number (e.g. +201012345678 or 01012345678)")
        String phone) {}
