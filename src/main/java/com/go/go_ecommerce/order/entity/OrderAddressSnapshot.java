package com.go.go_ecommerce.order.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.go.go_ecommerce.identity.entity.UserAddress;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderAddressSnapshot(
        @JsonProperty("label") String label,
        @JsonProperty("recipient_name") String recipientName,
        @JsonProperty("phone") String phone,
        @JsonProperty("governorate_code") String governorateCode,
        @JsonProperty("city") String city,
        @JsonProperty("district") String district,
        @JsonProperty("street") String street,
        @JsonProperty("building") String building,
        @JsonProperty("floor") String floor,
        @JsonProperty("apartment") String apartment,
        @JsonProperty("landmark") String landmark,
        @JsonProperty("postal_code") String postalCode) {

    public static OrderAddressSnapshot from(UserAddress address) {
        return new OrderAddressSnapshot(
                address.getLabel(),
                address.getRecipientName(),
                address.getPhone(),
                address.getGovernorate() != null ? address.getGovernorate().getCode() : null,
                address.getCity(),
                address.getDistrict(),
                address.getStreet(),
                address.getBuilding(),
                address.getFloor(),
                address.getApartment(),
                address.getLandmark(),
                address.getPostalCode());
    }
}
