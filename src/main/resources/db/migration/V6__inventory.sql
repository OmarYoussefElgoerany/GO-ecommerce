-- =============================================================================
-- V6: Inventory (single stock location)
--
--   inventory_levels        : one row per variant, CHECK makes overselling impossible
--   inventory_reservations  : checkout holds with expiry (two-phase reservation)
--   inventory_movements     : append-only ledger, monthly RANGE partitions
--
-- Concurrency contract (see docs/database/DESIGN.md):
--   reserve : UPDATE ... SET reserved = reserved + q WHERE variant_id = v AND available >= q
--   commit  : SELECT ... FOR UPDATE ORDER BY variant_id; on_hand -= q, reserved -= q
--   sweep   : ... WHERE status='active' AND expires_at < now() FOR UPDATE SKIP LOCKED
-- =============================================================================

CREATE TABLE inventory_levels (
    variant_id  BIGINT      PRIMARY KEY REFERENCES product_variants(id) ON DELETE RESTRICT,
    on_hand     INT         NOT NULL DEFAULT 0,
    reserved    INT         NOT NULL DEFAULT 0,
    available   INT         GENERATED ALWAYS AS (on_hand - reserved) STORED,
    version     BIGINT      NOT NULL DEFAULT 0,      -- optimistic locking for admin edits
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_inventory_non_negative CHECK (on_hand >= 0 AND reserved >= 0),
    CONSTRAINT ck_inventory_no_oversell  CHECK (reserved <= on_hand)
) WITH (fillfactor = 85);  -- headroom for HOT updates on hot rows
CREATE INDEX ix_inventory_levels_low_stock ON inventory_levels (available) WHERE available <= 5;
CREATE TRIGGER trg_inventory_levels_updated_at BEFORE UPDATE ON inventory_levels
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
CREATE TABLE inventory_reservations (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    variant_id  BIGINT      NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    cart_id     BIGINT      NOT NULL REFERENCES carts(id) ON DELETE RESTRICT,
    order_id    BIGINT,     -- FK added in V7 (orders created later)
    quantity    INT         NOT NULL CHECK (quantity > 0),
    status      TEXT        NOT NULL DEFAULT 'active'
                CHECK (status IN ('active', 'committed', 'released', 'expired')),
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'committed' OR order_id IS NOT NULL)
);
-- One live hold per cart line
CREATE UNIQUE INDEX ux_reservations_active_cart_variant
    ON inventory_reservations (cart_id, variant_id) WHERE status = 'active';
-- Expiry sweeper
CREATE INDEX ix_reservations_active_expiry ON inventory_reservations (expires_at) WHERE status = 'active';
CREATE INDEX ix_reservations_variant ON inventory_reservations (variant_id);
CREATE INDEX ix_reservations_order ON inventory_reservations (order_id);
CREATE TRIGGER trg_inventory_reservations_updated_at BEFORE UPDATE ON inventory_reservations
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- Append-only stock ledger. Partitioned monthly by created_at.
CREATE TABLE inventory_movements (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    variant_id      BIGINT      NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    delta_on_hand   INT         NOT NULL DEFAULT 0,
    delta_reserved  INT         NOT NULL DEFAULT 0,
    reason          TEXT        NOT NULL CHECK (reason IN (
                        'initial_stock', 'restock', 'adjustment', 'damage',
                        'reservation', 'reservation_release', 'reservation_expired',
                        'sale', 'cancellation', 'return_restock', 'cod_refused')),
    reference_type  TEXT        CHECK (reference_type IN ('order', 'cart', 'reservation', 'return', 'shipment', 'manual')),
    reference_id    BIGINT,
    note            TEXT,
    created_by      TEXT        NOT NULL DEFAULT current_user,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (id, created_at),
    CHECK (delta_on_hand <> 0 OR delta_reserved <> 0),
    CHECK ((reference_type IS NULL) = (reference_id IS NULL))
) PARTITION BY RANGE (created_at);

CREATE TABLE inventory_movements_default PARTITION OF inventory_movements DEFAULT;
SELECT ensure_monthly_partitions('inventory_movements'::regclass, 1, 6);

CREATE INDEX ix_inventory_movements_variant ON inventory_movements (variant_id, created_at DESC);
CREATE INDEX ix_inventory_movements_reference ON inventory_movements (reference_type, reference_id);

CREATE TRIGGER trg_inventory_movements_append_only
    BEFORE UPDATE OR DELETE ON inventory_movements
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();
