package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.repository.RefreshTokenRepository;
import com.go.go_ecommerce.identity.security.RefreshTokenCleanupProperties;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenCleanupService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenCleanupProperties properties;
    private final TransactionTemplate transactionTemplate;

    public int purgeExpiredAndOldRevokedTokens() {
        return purgeExpiredAndOldRevokedTokens(Instant.now());
    }

    public int purgeExpiredAndOldRevokedTokens(Instant now) {
        Instant revokedBefore = now.minus(properties.revokedRetention());
        int batchSize = properties.batchSize();
        int totalDeleted = 0;

        int deleted;
        do {
            Integer batchDeleted = transactionTemplate.execute(status ->
                    refreshTokenRepository.deleteExpiredOrOldRevokedBatch(now, revokedBefore, batchSize));
            deleted = batchDeleted != null ? batchDeleted : 0;
            totalDeleted += deleted;
        } while (deleted == batchSize);

        if (totalDeleted > 0) {
            log.info(
                    "Purged {} expired/old-revoked refresh token(s) (revokedBefore={})",
                    totalDeleted,
                    revokedBefore);
        } else {
            log.debug("No expired or old-revoked refresh tokens to purge");
        }

        return totalDeleted;
    }
}
