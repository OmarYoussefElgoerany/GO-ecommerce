package com.go.go_ecommerce.identity.address.dto;

import com.go.go_ecommerce.identity.entity.UserAddress;
import java.time.Instant;

public record AddressResponse(
        Long id,
        String label,
        String recipientName,
        String phone,
        String governorateCode,
        String governorateNameEn,
        String governorateNameAr,
        String city,
        String district,
        String street,
        String building,
        String floor,
        String apartment,
        String landmark,
        String postalCode,
        boolean defaultAddress,
        Instant createdAt,
        Instant updatedAt) {

    public static AddressResponse from(UserAddress address) {
        return new AddressResponse(
                address.getId(),
                address.getLabel(),
                address.getRecipientName(),
                address.getPhone(),
                address.getGovernorate().getCode(),
                address.getGovernorate().getNameEn(),
                address.getGovernorate().getNameAr(),
                address.getCity(),
                address.getDistrict(),
                address.getStreet(),
                address.getBuilding(),
                address.getFloor(),
                address.getApartment(),
                address.getLandmark(),
                address.getPostalCode(),
                address.isDefaultAddress(),
                address.getCreatedAt(),
                address.getUpdatedAt());
    }
}
