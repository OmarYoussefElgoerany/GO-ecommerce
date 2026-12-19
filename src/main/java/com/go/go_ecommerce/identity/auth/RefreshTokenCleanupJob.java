package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.security.RefreshTokenCleanupProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob {

    private final RefreshTokenCleanupService cleanupService;
    private final RefreshTokenCleanupProperties properties;

    @Scheduled(cron = "${app.security.jwt.refresh-token-cleanup.cron:0 0 3 * * *}", zone = "UTC")
    public void runCleanup() {
        if (!properties.enabled()) {
            return;
        }
        cleanupService.purgeExpiredAndOldRevokedTokens();
    }
}
