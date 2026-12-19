-- =============================================================================
-- V10: Partial index on refresh_tokens.revoked_at for batched cleanup job
-- =============================================================================

CREATE INDEX ix_refresh_tokens_revoked_at
    ON refresh_tokens (revoked_at)
    WHERE revoked_at IS NOT NULL;
