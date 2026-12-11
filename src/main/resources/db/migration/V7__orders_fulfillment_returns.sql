-- =============================================================================
-- V7: Orders, order items (immutable snapshots), discounts, status machine,
--     shipments (partial), returns (RMA), promotion redemptions
--
-- Guarantees enforced by the database:
--   * login-required checkout     : orders.user_id NOT NULL + active-user trigger
--   * historical immutability     : snapshot columns frozen by triggers
--   * arithmetic integrity        : row CHECKs + deferred cross-row totals check
--   * legal lifecycle transitions : order_status_transitions + trigger
--   * no over-ship / over-return  : counters + CHECKs, maintained by triggers
-- =============================================================================

CREATE TABLE orders (
    id                        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id                 UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    order_number              TEXT        NOT NULL UNIQUE DEFAULT (
                                  'GO-' || to_char(now() AT TIME ZONE 'Africa/Cairo', 'YYYY') || '-' ||
                                  lpad(nextval('order_number_seq')::text, 6, '0')),
    user_id                   BIGINT      NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    cart_id                   BIGINT      REFERENCES carts(id) ON DELETE SET NULL,
    status                    TEXT        NOT NULL DEFAULT 'pending_payment'
                              CHECK (status IN ('pending_payment', 'confirmed', 'partially_shipped', 'shipped',
                                                'delivered', 'returned_to_sender', 'cancelled', 'closed')),
    payment_status            TEXT        NOT NULL DEFAULT 'unpaid'
                              CHECK (payment_status IN ('unpaid', 'authorized', 'paid',
                                                        'partially_refunded', 'refunded', 'voided')),
    payment_method_summary    TEXT        CHECK (payment_method_summary IN
                                                 ('card', 'wallet', 'fawry', 'cod', 'store_credit', 'split')),
    currency                  TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    -- Cached totals (piasters, VAT-inclusive). grand_total = subtotal - discount_total + shipping_total
    subtotal                  BIGINT      NOT NULL CHECK (subtotal >= 0),
    discount_total            BIGINT      NOT NULL DEFAULT 0 CHECK (discount_total >= 0),
    shipping_total            BIGINT      NOT NULL DEFAULT 0 CHECK (shipping_total >= 0),
    tax_total                 BIGINT      NOT NULL DEFAULT 0 CHECK (tax_total >= 0),   -- VAT contained in grand_total
    grand_total               BIGINT      NOT NULL CHECK (grand_total >= 0),
    -- Customer & address snapshots (immutable after placement)
    customer_email            CITEXT      NOT NULL,
    customer_phone            eg_mobile   NOT NULL,
    shipping_address          JSONB       NOT NULL,
    billing_address           JSONB,
    notes                     TEXT,
    checkout_idempotency_key  TEXT        NOT NULL UNIQUE CHECK (length(checkout_idempotency_key) BETWEEN 8 AND 200),
    placed_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmed_at              TIMESTAMPTZ,
    cancelled_at              TIMESTAMPTZ,
    cancel_reason             TEXT,
    closed_at                 TIMESTAMPTZ,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_orders_grand_total CHECK (grand_total = subtotal - discount_total + shipping_total),
    CONSTRAINT ck_orders_discount    CHECK (discount_total <= subtotal),
    CONSTRAINT ck_orders_tax         CHECK (tax_total <= grand_total),
    CONSTRAINT ck_orders_shipping_address CHECK (
        jsonb_typeof(shipping_address) = 'object'
        AND shipping_address ? 'governorate_code'
        AND shipping_address ? 'street'
        AND (shipping_address ->> 'phone') ~ '^\+201[0125][0-9]{8}$'),
    CONSTRAINT ck_orders_billing_address CHECK (
        billing_address IS NULL OR jsonb_typeof(billing_address) = 'object'),
    CONSTRAINT ck_orders_cancelled CHECK ((status = 'cancelled') = (cancelled_at IS NOT NULL))
);
-- User order history: index-only scan for the list page
CREATE INDEX ix_orders_user_history ON orders (user_id, placed_at DESC)
    INCLUDE (public_id, order_number, status, payment_status, grand_total);
-- Fulfilment work queue
CREATE INDEX ix_orders_fulfilment_queue ON orders (placed_at)
    WHERE status IN ('confirmed', 'partially_shipped');
-- Unpaid online orders to expire
CREATE INDEX ix_orders_pending_payment ON orders (placed_at) WHERE status = 'pending_payment';
CREATE INDEX ix_orders_cart ON orders (cart_id);
CREATE TRIGGER trg_orders_updated_at BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Reservations can now reference orders
ALTER TABLE inventory_reservations
    ADD CONSTRAINT fk_reservations_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE RESTRICT;

-- -----------------------------------------------------------------------------
-- Login-required checkout: only ACTIVE users may place orders
CREATE FUNCTION ensure_order_user_active() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_status TEXT;
BEGIN
    IF NEW.user_id IS NULL THEN
        RETURN NEW;                     -- let the NOT NULL constraint report it
    END IF;
    SELECT status INTO v_status FROM users WHERE id = NEW.user_id FOR KEY SHARE;
    IF v_status IS DISTINCT FROM 'active' THEN
        RAISE EXCEPTION 'checkout requires an active, logged-in user (user_id=%, status=%)',
                        NEW.user_id, coalesce(v_status, 'missing')
            USING ERRCODE = 'insufficient_privilege';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_orders_user_active BEFORE INSERT ON orders
    FOR EACH ROW EXECUTE FUNCTION ensure_order_user_active();

-- -----------------------------------------------------------------------------
-- Freeze monetary totals and customer snapshots once placed
CREATE FUNCTION forbid_order_snapshot_update() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.public_id, NEW.order_number, NEW.user_id, NEW.currency, NEW.subtotal, NEW.discount_total,
        NEW.shipping_total, NEW.tax_total, NEW.grand_total, NEW.customer_email, NEW.customer_phone,
        NEW.shipping_address, NEW.billing_address, NEW.checkout_idempotency_key, NEW.placed_at)
       IS DISTINCT FROM
       (OLD.public_id, OLD.order_number, OLD.user_id, OLD.currency, OLD.subtotal, OLD.discount_total,
        OLD.shipping_total, OLD.tax_total, OLD.grand_total, OLD.customer_email, OLD.customer_phone,
        OLD.shipping_address, OLD.billing_address, OLD.checkout_idempotency_key, OLD.placed_at)
    THEN
        RAISE EXCEPTION 'order % snapshot (totals, customer, addresses) is immutable', OLD.order_number
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_orders_immutable BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION forbid_order_snapshot_update();

-- -----------------------------------------------------------------------------
-- Order lifecycle state machine
CREATE TABLE order_status_transitions (
    from_status  TEXT NOT NULL,
    to_status    TEXT NOT NULL,
    PRIMARY KEY (from_status, to_status),
    CHECK (from_status <> to_status)
);
INSERT INTO order_status_transitions (from_status, to_status) VALUES
    ('pending_payment',   'confirmed'),
    ('pending_payment',   'cancelled'),
    ('confirmed',         'partially_shipped'),
    ('confirmed',         'shipped'),
    ('confirmed',         'cancelled'),
    ('partially_shipped', 'shipped'),
    ('shipped',           'delivered'),
    ('shipped',           'returned_to_sender'),   -- COD refused / undeliverable
    ('delivered',         'closed'),
    ('returned_to_sender','closed');

CREATE FUNCTION enforce_order_status_transition() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status IS DISTINCT FROM OLD.status THEN
        IF NOT EXISTS (SELECT 1 FROM order_status_transitions
                        WHERE from_status = OLD.status AND to_status = NEW.status) THEN
            RAISE EXCEPTION 'illegal order status transition % -> % (order %)',
                            OLD.status, NEW.status, OLD.order_number
                USING ERRCODE = 'check_violation';
        END IF;
        CASE NEW.status
            WHEN 'confirmed' THEN NEW.confirmed_at := coalesce(NEW.confirmed_at, now());
            WHEN 'cancelled' THEN NEW.cancelled_at := coalesce(NEW.cancelled_at, now());
            WHEN 'closed'    THEN NEW.closed_at    := coalesce(NEW.closed_at,    now());
            ELSE NULL;
        END CASE;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_orders_status_transition BEFORE UPDATE OF status ON orders
    FOR EACH ROW EXECUTE FUNCTION enforce_order_status_transition();

-- Append-only audit trail. Actor/reason come from transaction-local settings:
--   SET LOCAL app.actor = 'user:42';  SET LOCAL app.status_reason = 'customer request';
CREATE TABLE order_status_history (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id     BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    from_status  TEXT,
    to_status    TEXT        NOT NULL,
    actor        TEXT        NOT NULL,
    reason       TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_order_status_history_order ON order_status_history (order_id, created_at);
CREATE TRIGGER trg_order_status_history_append_only BEFORE UPDATE OR DELETE ON order_status_history
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();

CREATE FUNCTION log_order_status_change() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_actor  TEXT := coalesce(nullif(current_setting('app.actor', true), ''), current_user);
    v_reason TEXT := nullif(current_setting('app.status_reason', true), '');
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO order_status_history (order_id, from_status, to_status, actor, reason)
        VALUES (NEW.id, NULL, NEW.status, v_actor, v_reason);
    ELSIF NEW.status IS DISTINCT FROM OLD.status THEN
        INSERT INTO order_status_history (order_id, from_status, to_status, actor, reason)
        VALUES (NEW.id, OLD.status, NEW.status, v_actor, v_reason);
    END IF;
    RETURN NULL;
END $$;

CREATE TRIGGER trg_orders_status_history AFTER INSERT OR UPDATE OF status ON orders
    FOR EACH ROW EXECUTE FUNCTION log_order_status_change();

-- -----------------------------------------------------------------------------
-- Order lines: full snapshot of what the customer bought, at what price and tax.
-- variant_id is kept for analytics/restocking only — never join to it for display.
CREATE TABLE order_items (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id             BIGINT        NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    variant_id           BIGINT        NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    -- snapshot
    sku                  TEXT          NOT NULL,
    product_title        TEXT          NOT NULL,
    variant_title        TEXT          NOT NULL,
    attributes_snapshot  JSONB         NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(attributes_snapshot) = 'object'),
    image_url            TEXT,
    unit_list_price      BIGINT        NOT NULL CHECK (unit_list_price >= 0),   -- compare-at / original price
    unit_price           BIGINT        NOT NULL CHECK (unit_price >= 0),        -- actual selling price (VAT-incl.)
    quantity             INT           NOT NULL CHECK (quantity > 0),
    discount_total       BIGINT        NOT NULL DEFAULT 0 CHECK (discount_total >= 0),  -- allocated order discounts
    tax_category_code    TEXT          NOT NULL,
    tax_rate             NUMERIC(7,6)  NOT NULL CHECK (tax_rate >= 0 AND tax_rate < 1),
    tax_amount           BIGINT        NOT NULL CHECK (tax_amount >= 0),        -- VAT contained in line_total
    line_total           BIGINT        NOT NULL CHECK (line_total >= 0),
    -- mutable fulfilment counters
    quantity_shipped     INT           NOT NULL DEFAULT 0 CHECK (quantity_shipped   >= 0),
    quantity_cancelled   INT           NOT NULL DEFAULT 0 CHECK (quantity_cancelled >= 0),
    quantity_returned    INT           NOT NULL DEFAULT 0 CHECK (quantity_returned  >= 0),
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (order_id, variant_id),
    UNIQUE (order_id, id),          -- target of composite FKs (shipment/return lines)
    CONSTRAINT ck_order_items_price      CHECK (unit_price <= unit_list_price),
    CONSTRAINT ck_order_items_discount   CHECK (discount_total <= unit_price * quantity),
    CONSTRAINT ck_order_items_line_total CHECK (line_total = unit_price * quantity - discount_total),
    CONSTRAINT ck_order_items_vat        CHECK (tax_amount = round(line_total * tax_rate / (1 + tax_rate))),
    CONSTRAINT ck_order_items_fulfilment CHECK (quantity_shipped + quantity_cancelled <= quantity),
    CONSTRAINT ck_order_items_returns    CHECK (quantity_returned <= quantity_shipped)
);
CREATE INDEX ix_order_items_variant ON order_items (variant_id);

CREATE FUNCTION forbid_order_item_snapshot_update() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.order_id, NEW.variant_id, NEW.sku, NEW.product_title, NEW.variant_title,
        NEW.attributes_snapshot, NEW.image_url, NEW.unit_list_price, NEW.unit_price, NEW.quantity,
        NEW.discount_total, NEW.tax_category_code, NEW.tax_rate, NEW.tax_amount, NEW.line_total)
       IS DISTINCT FROM
       (OLD.order_id, OLD.variant_id, OLD.sku, OLD.product_title, OLD.variant_title,
        OLD.attributes_snapshot, OLD.image_url, OLD.unit_list_price, OLD.unit_price, OLD.quantity,
        OLD.discount_total, OLD.tax_category_code, OLD.tax_rate, OLD.tax_amount, OLD.line_total)
    THEN
        RAISE EXCEPTION 'order_items snapshot is immutable (order_item_id=%)', OLD.id
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_order_items_immutable BEFORE UPDATE ON order_items
    FOR EACH ROW EXECUTE FUNCTION forbid_order_item_snapshot_update();
CREATE TRIGGER trg_order_items_no_delete BEFORE DELETE ON order_items
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();

-- -----------------------------------------------------------------------------
-- Deferred cross-row check (runs at COMMIT): cached order totals == sum of lines
CREATE FUNCTION verify_order_totals() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_order_id   BIGINT;
    v_order      orders%ROWTYPE;
    v_lines      INT;
    v_subtotal   BIGINT;
    v_discount   BIGINT;
    v_line_tax   BIGINT;
BEGIN
    IF TG_TABLE_NAME = 'orders' THEN
        v_order_id := NEW.id;
    ELSE
        v_order_id := NEW.order_id;
    END IF;

    SELECT * INTO v_order FROM orders WHERE id = v_order_id;
    SELECT count(*), coalesce(sum(unit_price * quantity), 0),
           coalesce(sum(discount_total), 0), coalesce(sum(tax_amount), 0)
      INTO v_lines, v_subtotal, v_discount, v_line_tax
      FROM order_items WHERE order_id = v_order_id;

    IF v_lines = 0 THEN
        RAISE EXCEPTION 'order % has no items', v_order.order_number USING ERRCODE = 'check_violation';
    END IF;
    IF v_order.subtotal <> v_subtotal OR v_order.discount_total <> v_discount
       OR v_order.tax_total < v_line_tax THEN
        RAISE EXCEPTION 'order % totals mismatch: subtotal % vs lines %, discount % vs lines %, tax % < lines %',
                        v_order.order_number, v_order.subtotal, v_subtotal,
                        v_order.discount_total, v_discount, v_order.tax_total, v_line_tax
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END $$;

CREATE CONSTRAINT TRIGGER trg_orders_verify_totals
    AFTER INSERT ON orders DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION verify_order_totals();
CREATE CONSTRAINT TRIGGER trg_order_items_verify_totals
    AFTER INSERT ON order_items DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION verify_order_totals();

-- -----------------------------------------------------------------------------
CREATE TABLE order_discounts (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id      BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    promotion_id  BIGINT      REFERENCES promotions(id) ON DELETE SET NULL,
    code          CITEXT,                       -- snapshot
    description   TEXT        NOT NULL,         -- snapshot
    amount        BIGINT      NOT NULL CHECK (amount > 0),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_order_discounts_order ON order_discounts (order_id);
CREATE INDEX ix_order_discounts_promotion ON order_discounts (promotion_id);

CREATE TABLE promotion_redemptions (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    promotion_id  BIGINT      NOT NULL REFERENCES promotions(id) ON DELETE RESTRICT,
    order_id      BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    user_id       BIGINT      NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    redeemed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (promotion_id, order_id)
);
CREATE INDEX ix_promotion_redemptions_promo_user ON promotion_redemptions (promotion_id, user_id);
CREATE INDEX ix_promotion_redemptions_order ON promotion_redemptions (order_id);
CREATE INDEX ix_promotion_redemptions_user ON promotion_redemptions (user_id);

-- -----------------------------------------------------------------------------
-- Shipments (1..N per order) — supports partial shipments
CREATE TABLE shipments (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id        UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    order_id         BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    status           TEXT        NOT NULL DEFAULT 'pending'
                     CHECK (status IN ('pending', 'packed', 'shipped', 'in_transit',
                                       'delivered', 'returned_to_sender', 'cancelled')),
    carrier          TEXT        CHECK (carrier IN ('bosta', 'aramex', 'mylerz', 'r2s', 'egypt_post', 'in_house')),
    tracking_number  TEXT,
    cod_amount       BIGINT      NOT NULL DEFAULT 0 CHECK (cod_amount >= 0),   -- cash to collect at door
    shipped_at       TIMESTAMPTZ,
    delivered_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, id),
    UNIQUE (carrier, tracking_number)
);
CREATE TRIGGER trg_shipments_updated_at BEFORE UPDATE ON shipments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE shipment_items (
    shipment_id    BIGINT NOT NULL,
    order_id       BIGINT NOT NULL,
    order_item_id  BIGINT NOT NULL,
    quantity       INT    NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (shipment_id, order_item_id),
    -- both the shipment and the line must belong to the same order
    FOREIGN KEY (order_id, shipment_id)   REFERENCES shipments (order_id, id)   ON DELETE CASCADE,
    FOREIGN KEY (order_id, order_item_id) REFERENCES order_items (order_id, id) ON DELETE RESTRICT
);
CREATE INDEX ix_shipment_items_order_item ON shipment_items (order_id, order_item_id);

-- -----------------------------------------------------------------------------
-- Returns (RMA)
CREATE TABLE returns (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id     UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    order_id      BIGINT      NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    status        TEXT        NOT NULL DEFAULT 'requested'
                  CHECK (status IN ('requested', 'approved', 'received', 'refunded', 'rejected')),
    reason        TEXT,
    requested_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    received_at   TIMESTAMPTZ,
    resolved_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, id)
);
CREATE TRIGGER trg_returns_updated_at BEFORE UPDATE ON returns
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE return_items (
    return_id      BIGINT  NOT NULL,
    order_id       BIGINT  NOT NULL,
    order_item_id  BIGINT  NOT NULL,
    quantity       INT     NOT NULL CHECK (quantity > 0),
    reason         TEXT    CHECK (reason IN ('wrong_size', 'defective', 'not_as_described', 'changed_mind', 'other')),
    restock        BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (return_id, order_item_id),
    FOREIGN KEY (order_id, return_id)     REFERENCES returns (order_id, id)     ON DELETE CASCADE,
    FOREIGN KEY (order_id, order_item_id) REFERENCES order_items (order_id, id) ON DELETE RESTRICT
);
CREATE INDEX ix_return_items_order_item ON return_items (order_id, order_item_id);

-- Keep order_items fulfilment counters in sync (CHECKs reject over-ship / over-return)
CREATE FUNCTION bump_order_item_counters() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_TABLE_NAME = 'shipment_items' THEN
        UPDATE order_items SET quantity_shipped = quantity_shipped + NEW.quantity
         WHERE id = NEW.order_item_id;
    ELSE
        UPDATE order_items SET quantity_returned = quantity_returned + NEW.quantity
         WHERE id = NEW.order_item_id;
    END IF;
    RETURN NULL;
END $$;

CREATE TRIGGER trg_shipment_items_counters AFTER INSERT ON shipment_items
    FOR EACH ROW EXECUTE FUNCTION bump_order_item_counters();
CREATE TRIGGER trg_return_items_counters AFTER INSERT ON return_items
    FOR EACH ROW EXECUTE FUNCTION bump_order_item_counters();
