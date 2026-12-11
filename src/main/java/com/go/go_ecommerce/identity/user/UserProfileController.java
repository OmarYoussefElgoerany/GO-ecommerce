package com.go.go_ecommerce.identity.user;

import com.go.go_ecommerce.identity.security.AuthenticatedUser;
import com.go.go_ecommerce.identity.user.dto.UpdateProfileRequest;
import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping
    public UserProfileResponse getProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return userProfileService.getProfile(currentUser.id());
    }

    @PatchMapping
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateProfileRequest request) {
        return userProfileService.updateProfile(currentUser.id(), request);
    }
}
