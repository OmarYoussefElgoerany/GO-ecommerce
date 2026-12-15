package com.go.go_ecommerce.identity.user;

import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;
import com.go.go_ecommerce.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin - Users", description = "Administrative user management endpoints (ADMIN role required)")
public class AdminUserController {

    private final UserProfileService userProfileService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all users (paginated)")
    public PageResponse<UserProfileResponse> listUsers(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return userProfileService.listUsers(pageable);
    }
}
