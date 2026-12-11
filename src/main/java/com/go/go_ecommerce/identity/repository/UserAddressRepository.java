package com.go.go_ecommerce.identity.repository;

import com.go.go_ecommerce.identity.entity.UserAddress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {

    @EntityGraph(attributePaths = "governorate")
    List<UserAddress> findAllByUserIdOrderByDefaultAddressDescIdAsc(Long userId);

    @EntityGraph(attributePaths = "governorate")
    Optional<UserAddress> findByIdAndUserId(Long id, Long userId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE UserAddress a SET a.defaultAddress = false "
            + "WHERE a.user.id = :userId AND a.defaultAddress = true")
    int clearDefaultForUser(@Param("userId") Long userId);
}
