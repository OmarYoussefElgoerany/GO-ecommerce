package com.go.go_ecommerce.catalog;

import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserRole;
import com.go.go_ecommerce.identity.entity.UserStatus;
import com.go.go_ecommerce.identity.repository.UserRepository;
import com.go.go_ecommerce.identity.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class CatalogTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    void cleanCatalogAndUsers() {
        jdbcTemplate.execute(
                """
                TRUNCATE TABLE
                    product_media,
                    variant_attribute_values,
                    product_variants,
                    product_attributes,
                    product_categories,
                    products,
                    attribute_values,
                    attributes,
                    categories,
                    refresh_tokens,
                    user_addresses,
                    users
                RESTART IDENTITY CASCADE
                """);
    }

    String createToken(String email, UserRole role) {
        User user = userRepository.saveAndFlush(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode("StrongPassword123!"))
                .firstName("Test")
                .lastName(role.name())
                .role(role)
                .status(UserStatus.ACTIVE)
                .build());
        return jwtService.generateAccessToken(user);
    }

    Long standardTaxCategoryId() {
        return jdbcTemplate.queryForObject("SELECT id FROM tax_categories WHERE code = 'standard'", Long.class);
    }
}
