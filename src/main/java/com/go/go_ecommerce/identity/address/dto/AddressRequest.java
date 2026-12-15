package com.go.go_ecommerce.identity.address.dto;

import com.go.go_ecommerce.shared.util.EgyptianPhoneNormalizer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @Size(max = 50, message = "Label must not exceed 50 characters")
        String label,

        @NotBlank(message = "Recipient name is required")
        @Size(max = 200, message = "Recipient name must not exceed 200 characters")
        String recipientName,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = EgyptianPhoneNormalizer.INPUT_REGEX,
                message = "Phone must be a valid Egyptian mobile number (e.g. +201012345678 or 01012345678)")
        String phone,

        @NotBlank(message = "Governorate code is required")
        @Pattern(
                regexp = "^[a-z_]+$",
                message = "Governorate code must contain only lowercase letters and underscores")
        String governorateCode,

        @NotBlank(message = "City is required")
        @Size(max = 120, message = "City must not exceed 120 characters")
        String city,

        @Size(max = 120, message = "District must not exceed 120 characters")
        String district,

        @NotBlank(message = "Street is required")
        @Size(max = 250, message = "Street must not exceed 250 characters")
        String street,

        @NotBlank(message = "Building is required")
        @Size(max = 100, message = "Building must not exceed 100 characters")
        String building,

        @Size(max = 50, message = "Floor must not exceed 50 characters")
        String floor,

        @Size(max = 50, message = "Apartment must not exceed 50 characters")
        String apartment,

        @Size(max = 250, message = "Landmark must not exceed 250 characters")
        String landmark,

        @Pattern(regexp = "^[0-9]{5}$", message = "Postal code must be a 5-digit Egyptian postal code")
        String postalCode,

        Boolean defaultAddress) {

    public boolean isDefaultAddress() {
        return Boolean.TRUE.equals(defaultAddress);
    }
}
