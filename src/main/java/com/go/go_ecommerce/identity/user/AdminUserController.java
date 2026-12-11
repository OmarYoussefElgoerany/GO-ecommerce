package com.go.go_ecommerce.identity.user;

import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;
import com.go.go_ecommerce.shared.dto.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserProfileService userProfileService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UserProfileResponse> listUsers(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return userProfileService.listUsers(pageable);
    }
}
