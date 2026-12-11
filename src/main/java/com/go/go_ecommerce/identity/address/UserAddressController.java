package com.go.go_ecommerce.identity.address;

import com.go.go_ecommerce.identity.address.dto.AddressRequest;
import com.go.go_ecommerce.identity.address.dto.AddressResponse;
import com.go.go_ecommerce.identity.security.AuthenticatedUser;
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
public class UserAddressController {

    private final UserAddressService userAddressService;

    @GetMapping
    public List<AddressResponse> listAddresses(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return userAddressService.listAddresses(currentUser.id());
    }

    @GetMapping("/{addressId}")
    public AddressResponse getAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        return userAddressService.getAddress(currentUser.id(), addressId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse createAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddressRequest request) {
        return userAddressService.createAddress(currentUser.id(), request);
    }

    @PutMapping("/{addressId}")
    public AddressResponse updateAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request) {
        return userAddressService.updateAddress(currentUser.id(), addressId, request);
    }

    @PatchMapping("/{addressId}/default")
    public AddressResponse setDefaultAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        return userAddressService.setDefaultAddress(currentUser.id(), addressId);
    }

    @DeleteMapping("/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long addressId) {
        userAddressService.deleteAddress(currentUser.id(), addressId);
    }
}
