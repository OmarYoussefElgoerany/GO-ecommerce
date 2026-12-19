package com.go.go_ecommerce.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.identity.auth.RefreshTokenCleanupService;
import com.go.go_ecommerce.identity.entity.RefreshToken;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserRole;
import com.go.go_ecommerce.identity.entity.UserStatus;
import com.go.go_ecommerce.identity.repository.RefreshTokenRepository;
import com.go.go_ecommerce.identity.repository.UserAddressRepository;
import com.go.go_ecommerce.identity.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RefreshTokenCleanupIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RefreshTokenCleanupService cleanupService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserAddressRepository userAddressRepository;

    @Autowired
    private UserRepository userRepository;

    private User user;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAllInBatch();
        userAddressRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();

        user = userRepository.saveAndFlush(User.builder()
                .email("cleanup@example.eg")
                .passwordHash("$2a$10$dummyhashvalueforcleanuptestonly000000000000000000000")
                .firstName("Cleanup")
                .lastName("User")
                .role(UserRole.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .build());
    }

    @Test
    void purgesExpiredAndOldRevokedTokensAcrossBatchesWhileKeepingActiveAndRecentlyRevoked() {
        Instant now = Instant.now();
        UUID familyId = UUID.randomUUID();

        // Eligible for deletion (5 rows -> forces 3 batches with batch-size=2 in application-test.yml)
        RefreshToken expiredActive = refreshTokenRepository.saveAndFlush(
                new RefreshToken(user, familyId, "hash-expired-active", now.minus(Duration.ofMinutes(1))));

        RefreshToken expiredRevoked = new RefreshToken(
                user, familyId, "hash-expired-revoked", now.minus(Duration.ofHours(2)));
        expiredRevoked.revoke(now.minus(Duration.ofHours(3)));
        expiredRevoked = refreshTokenRepository.saveAndFlush(expiredRevoked);

        // Chained rotated pair (replaced_by_id FK): oldRevoked2 -> recentRevoked -> active
        RefreshToken oldRevoked1 = new RefreshToken(
                user, familyId, "hash-old-revoked-1", now.plus(Duration.ofDays(5)));
        RefreshToken oldRevoked2 = new RefreshToken(
                user, familyId, "hash-old-revoked-2", now.plus(Duration.ofDays(5)));
        RefreshToken oldRevoked3 = new RefreshToken(
                user, familyId, "hash-old-revoked-3", now.plus(Duration.ofDays(5)));

        // Retained rows
        RefreshToken recentlyRevoked = new RefreshToken(
                user, familyId, "hash-recently-revoked", now.plus(Duration.ofDays(6)));
        RefreshToken activeToken = new RefreshToken(
                user, familyId, "hash-active", now.plus(Duration.ofDays(7)));

        activeToken = refreshTokenRepository.saveAndFlush(activeToken);

        recentlyRevoked.rotateTo(activeToken, now.minus(Duration.ofDays(2)));
        recentlyRevoked = refreshTokenRepository.saveAndFlush(recentlyRevoked);

        oldRevoked3.rotateTo(recentlyRevoked, now.minus(Duration.ofDays(8)));
        oldRevoked3 = refreshTokenRepository.saveAndFlush(oldRevoked3);

        oldRevoked2.rotateTo(oldRevoked3, now.minus(Duration.ofDays(9)));
        oldRevoked2 = refreshTokenRepository.saveAndFlush(oldRevoked2);

        oldRevoked1.rotateTo(oldRevoked2, now.minus(Duration.ofDays(10)));
        oldRevoked1 = refreshTokenRepository.saveAndFlush(oldRevoked1);

        // Sanity check total before cleanup
        assertThat(refreshTokenRepository.count()).isEqualTo(7);

        int purged = cleanupService.purgeExpiredAndOldRevokedTokens(now);

        assertThat(purged).isEqualTo(5);

        List<String> remainingHashes = refreshTokenRepository.findAll().stream()
                .map(RefreshToken::getTokenHash)
                .toList();
        assertThat(remainingHashes)
                .containsExactlyInAnyOrder("hash-recently-revoked", "hash-active");
        assertThat(expiredActive.getId()).isNotNull();
        assertThat(expiredRevoked.getId()).isNotNull();
        assertThat(oldRevoked1.getId()).isNotNull();

        // Second run is a clean no-op
        assertThat(cleanupService.purgeExpiredAndOldRevokedTokens(now)).isZero();
    }
}
