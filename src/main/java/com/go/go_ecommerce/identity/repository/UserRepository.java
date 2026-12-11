package com.go.go_ecommerce.identity.repository;

import com.go.go_ecommerce.identity.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    // users.email is PostgreSQL CITEXT, so equality is case-insensitive and uses the UNIQUE index.
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    Optional<User> findByPublicId(UUID publicId);
}
