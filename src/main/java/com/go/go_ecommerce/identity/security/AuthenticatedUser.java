package com.go.go_ecommerce.identity.security;

import com.go.go_ecommerce.identity.entity.UserRole;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Authenticated principal stored in the Spring {@code SecurityContext} after JWT validation.
 */
public record AuthenticatedUser(Long id, UUID publicId, String email, UserRole role) {

    public GrantedAuthority toAuthority() {
        return new SimpleGrantedAuthority("ROLE_" + role.name());
    }
}
