package com.go.go_ecommerce.identity.address;

import com.go.go_ecommerce.identity.address.dto.AddressRequest;
import com.go.go_ecommerce.identity.address.dto.AddressResponse;
import com.go.go_ecommerce.identity.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/addresses")
@RequiredArgsConstructor
@Tag(name = "User Addresses", description = "Manage saved shipping addresses for the authenticated user")
public class UserAddressController {

    private final UserAddressService userAddressService;

    @GetMapping
    @Operation(summary = "List saved addresses for the current user")
    public List<AddressResponse> listAddresses(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return userAddressService.listAddresses(currentUser.id());
    }

    @GetMapping("/{addressId}")
    @Operation(summary = "Get a saved address by ID")
    public AddressResponse getAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        return userAddressService.getAddress(currentUser.id(), addressId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new saved address")
    public AddressResponse createAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddressRequest request) {
        return userAddressService.createAddress(currentUser.id(), request);
    }

    @PutMapping("/{addressId}")
    @Operation(summary = "Update an existing saved address")
    public AddressResponse updateAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request) {
        return userAddressService.updateAddress(currentUser.id(), addressId, request);
    }

    @PatchMapping("/{addressId}/default")
    @Operation(summary = "Set an address as the default shipping address")
    public AddressResponse setDefaultAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        return userAddressService.setDefaultAddress(currentUser.id(), addressId);
    }

    @DeleteMapping("/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a saved address")
    public void deleteAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        userAddressService.deleteAddress(currentUser.id(), addressId);
    }
}
