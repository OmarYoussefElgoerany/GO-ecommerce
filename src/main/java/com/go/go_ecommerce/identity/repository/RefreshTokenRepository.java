package com.go.go_ecommerce.identity.repository;

import com.go.go_ecommerce.identity.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rt FROM RefreshToken rt JOIN FETCH rt.user WHERE rt.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE RefreshToken rt SET rt.revokedAt = :revokedAt "
            + "WHERE rt.familyId = :familyId AND rt.revokedAt IS NULL")
    int revokeFamily(@Param("familyId") UUID familyId, @Param("revokedAt") Instant revokedAt);

    @Modifying
    @Query(
            value = """
                    DELETE FROM refresh_tokens
                    WHERE id IN (
                        SELECT id
                        FROM refresh_tokens
                        WHERE expires_at < :now
                           OR (revoked_at IS NOT NULL AND revoked_at < :revokedBefore)
                        LIMIT :batchSize
                    )
                    """,
            nativeQuery = true)
    int deleteExpiredOrOldRevokedBatch(
            @Param("now") Instant now,
            @Param("revokedBefore") Instant revokedBefore,
            @Param("batchSize") int batchSize);
}
