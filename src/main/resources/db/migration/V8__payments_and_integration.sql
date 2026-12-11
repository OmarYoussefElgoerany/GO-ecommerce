-- =============================================================================
-- V8: Payments, refunds, append-only transaction ledger, webhooks,
--     API idempotency keys, and transactional outbox
--
-- Supports:
--   * Multiple payments per order (split tenders: store_credit + card; retries)
--   * Cash on Delivery (cod) alongside Paymob (card/wallet) and Fawry
--   * Partial refunds allocated across split payments via payment_transactions
--   * Three-layer idempotency (idempotency_keys, payment/tx keys, webhook dedupe)
-- =============================================================================

CREATE TABLE payments (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    order_id             BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    method               TEXT        NOT NULL CHECK (method IN ('card', 'wallet', 'fawry', 'cod', 'store_credit')),
    provider             TEXT        NOT NULL CHECK (provider IN ('paymob', 'fawry', 'cod', 'manual')),
    provider_payment_id  TEXT,
    status               TEXT        NOT NULL DEFAULT 'pending'
                         CHECK (status IN ('pending', 'authorized', 'captured',
                                           'partially_refunded', 'refunded', 'voided', 'failed')),
    currency             TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    amount_requested     BIGINT      NOT NULL CHECK (amount_requested > 0),
    amount_authorized    BIGINT      NOT NULL DEFAULT 0 CHECK (amount_authorized >= 0),
    amount_captured      BIGINT      NOT NULL DEFAULT 0 CHECK (amount_captured >= 0),
    amount_refunded      BIGINT      NOT NULL DEFAULT 0 CHECK (amount_refunded >= 0),
    idempotency_key      TEXT        NOT NULL UNIQUE CHECK (length(idempotency_key) BETWEEN 8 AND 200),
    metadata             JSONB       NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, id),                         -- target of composite FK from payment_transactions
    UNIQUE (provider, provider_payment_id),        -- NULLs remain distinct in PostgreSQL
    CONSTRAINT ck_payments_amounts CHECK (
        amount_refunded   <= amount_captured
        AND amount_captured   <= amount_authorized
        AND amount_authorized <= amount_requested
    ),
    CONSTRAINT ck_payments_method_provider CHECK (
        (method = 'cod'          AND provider = 'cod')
        OR (method IN ('card', 'wallet') AND provider IN ('paymob', 'manual'))
        OR (method = 'fawry'     AND provider IN ('fawry', 'paymob'))
        OR (method = 'store_credit' AND provider = 'manual')
    )
);
CREATE INDEX ix_payments_order ON payments (order_id, created_at);
CREATE TRIGGER trg_payments_updated_at BEFORE UPDATE ON payments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- Order-level refund business records (optionally linked to a return/RMA).
-- Allocated to 1..N payments via payment_transactions.refund_id.
CREATE TABLE refunds (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id        UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    order_id         BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    return_id        BIGINT,
    status           TEXT        NOT NULL DEFAULT 'pending'
                     CHECK (status IN ('pending', 'processing', 'succeeded', 'failed')),
    currency         TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    amount           BIGINT      NOT NULL CHECK (amount > 0),
    reason           TEXT        NOT NULL,
    idempotency_key  TEXT        NOT NULL UNIQUE CHECK (length(idempotency_key) BETWEEN 8 AND 200),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, id),
    -- Return must belong to the same order
    FOREIGN KEY (order_id, return_id) REFERENCES returns (order_id, id) ON DELETE RESTRICT
);
CREATE INDEX ix_refunds_order ON refunds (order_id, created_at);
CREATE INDEX ix_refunds_return ON refunds (order_id, return_id) WHERE return_id IS NOT NULL;
CREATE TRIGGER trg_refunds_updated_at BEFORE UPDATE ON refunds
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- Append-only ledger of gateway / COD operations.
CREATE TABLE payment_transactions (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id                 BIGINT      NOT NULL,
    payment_id               BIGINT      NOT NULL,
    refund_id                BIGINT,
    type                     TEXT        NOT NULL
                             CHECK (type IN ('authorize', 'capture', 'void', 'refund', 'chargeback', 'cod_collect')),
    status                   TEXT        NOT NULL CHECK (status IN ('succeeded', 'failed')),
    currency                 TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    amount                   BIGINT      NOT NULL CHECK (amount > 0),
    provider                 TEXT        NOT NULL CHECK (provider IN ('paymob', 'fawry', 'cod', 'manual')),
    provider_transaction_id  TEXT,
    idempotency_key          TEXT        NOT NULL UNIQUE CHECK (length(idempotency_key) BETWEEN 8 AND 200),
    failure_code             TEXT,
    failure_message          TEXT,
    raw_response             JSONB       NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(raw_response) = 'object'),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Payment and (optional) refund must belong to the same order
    FOREIGN KEY (order_id, payment_id) REFERENCES payments (order_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (order_id, refund_id)  REFERENCES refunds  (order_id, id) ON DELETE RESTRICT,
    UNIQUE (provider, provider_transaction_id),
    CONSTRAINT ck_payment_tx_refund_link CHECK ((type = 'refund') = (refund_id IS NOT NULL))
);
CREATE INDEX ix_payment_tx_payment ON payment_transactions (payment_id, created_at);
CREATE INDEX ix_payment_tx_refund  ON payment_transactions (order_id, refund_id) WHERE refund_id IS NOT NULL;

CREATE TRIGGER trg_payment_transactions_append_only
    BEFORE UPDATE OR DELETE ON payment_transactions
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();

-- -----------------------------------------------------------------------------
-- Idempotent webhook ingestion (INSERT ... ON CONFLICT (provider, event_id) DO NOTHING)
CREATE TABLE payment_webhook_events (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    provider       TEXT        NOT NULL CHECK (provider IN ('paymob', 'fawry')),
    event_id       TEXT        NOT NULL,
    event_type     TEXT        NOT NULL,
    payload        JSONB       NOT NULL,
    status         TEXT        NOT NULL DEFAULT 'received'
                   CHECK (status IN ('received', 'processed', 'ignored', 'failed')),
    processed_at   TIMESTAMPTZ,
    error_message  TEXT,
    received_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (provider, event_id)
);
CREATE INDEX ix_webhook_events_pending ON payment_webhook_events (received_at)
    WHERE status IN ('received', 'failed');

-- -----------------------------------------------------------------------------
-- API-level idempotency store (checkout, refunds)
CREATE TABLE idempotency_keys (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    scope          TEXT        NOT NULL,
    key            TEXT        NOT NULL CHECK (length(key) BETWEEN 8 AND 200),
    user_id        BIGINT      REFERENCES users(id) ON DELETE CASCADE,
    request_hash   TEXT        NOT NULL,
    status         TEXT        NOT NULL DEFAULT 'in_progress'
                   CHECK (status IN ('in_progress', 'completed', 'failed')),
    response_code  INT,
    response_body  JSONB,
    locked_until   TIMESTAMPTZ NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (scope, key)
);
CREATE INDEX ix_idempotency_keys_user    ON idempotency_keys (user_id) WHERE user_id IS NOT NULL;
CREATE INDEX ix_idempotency_keys_expires ON idempotency_keys (expires_at);
CREATE TRIGGER trg_idempotency_keys_updated_at BEFORE UPDATE ON idempotency_keys
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- Transactional outbox for reliable async publishing (email/SMS, courier, search index)
CREATE TABLE outbox_events (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id       UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    aggregate_type  TEXT        NOT NULL,
    aggregate_id    BIGINT      NOT NULL,
    event_type      TEXT        NOT NULL,
    payload         JSONB       NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    attempts        INT         NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    last_error      TEXT
);
-- Worker polling: SELECT ... WHERE published_at IS NULL ORDER BY id FOR UPDATE SKIP LOCKED
CREATE INDEX ix_outbox_unpublished ON outbox_events (id) WHERE published_at IS NULL;
