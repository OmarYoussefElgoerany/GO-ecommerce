-- =============================================================================
-- V5: Carts
--
-- Guests may browse and fill a cart (guest_token), but CHECKOUT REQUIRES LOGIN:
--   * a cart can only become 'converted' when it is owned by a user
--   * at login, merge_guest_cart() folds the guest cart into the user's cart
-- Adding to cart never touches stock; reservations happen at checkout (V6).
-- =============================================================================

CREATE TABLE carts (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    user_id              BIGINT      REFERENCES users(id) ON DELETE CASCADE,
    guest_token          UUID        UNIQUE,
    status               TEXT        NOT NULL DEFAULT 'active'
                         CHECK (status IN ('active', 'merged', 'converted', 'abandoned')),
    merged_into_cart_id  BIGINT      REFERENCES carts(id) ON DELETE SET NULL,
    currency             TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    expires_at           TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_carts_owner          CHECK (user_id IS NOT NULL OR guest_token IS NOT NULL),
    CONSTRAINT ck_carts_login_required CHECK (status <> 'converted' OR user_id IS NOT NULL),
    CONSTRAINT ck_carts_merge_target   CHECK ((status = 'merged') = (merged_into_cart_id IS NOT NULL)),
    CONSTRAINT ck_carts_not_self       CHECK (merged_into_cart_id IS NULL OR merged_into_cart_id <> id)
) WITH (fillfactor = 85);

-- At most one active cart per logged-in user
CREATE UNIQUE INDEX ux_carts_active_user ON carts (user_id) WHERE status = 'active' AND user_id IS NOT NULL;
CREATE INDEX ix_carts_user ON carts (user_id);
CREATE INDEX ix_carts_merged_into ON carts (merged_into_cart_id);
-- Abandoned-cart purge / reminder jobs
CREATE INDEX ix_carts_active_updated ON carts (updated_at) WHERE status = 'active';
CREATE TRIGGER trg_carts_updated_at BEFORE UPDATE ON carts
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
CREATE TABLE cart_items (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cart_id     BIGINT      NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    variant_id  BIGINT      NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    quantity    INT         NOT NULL CHECK (quantity BETWEEN 1 AND 99),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (cart_id, variant_id)
);
CREATE INDEX ix_cart_items_variant ON cart_items (variant_id);
CREATE TRIGGER trg_cart_items_updated_at BEFORE UPDATE ON cart_items
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- merge_guest_cart: called right after login, before checkout.
--   * user has no active cart  -> the guest cart is re-owned by the user
--   * user has an active cart  -> items are merged (quantities summed, capped at 99)
--                                 and the guest cart is marked 'merged'
-- Returns the id of the user's active cart.
-- -----------------------------------------------------------------------------
CREATE FUNCTION merge_guest_cart(p_guest_cart_id BIGINT, p_user_id BIGINT)
RETURNS BIGINT
LANGUAGE plpgsql AS $$
DECLARE
    v_guest         carts%ROWTYPE;
    v_user_status   TEXT;
    v_user_cart_id  BIGINT;
BEGIN
    -- Serialise concurrent logins of the same user
    SELECT status INTO v_user_status FROM users WHERE id = p_user_id FOR NO KEY UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'user % not found', p_user_id USING ERRCODE = 'foreign_key_violation';
    END IF;

    SELECT * INTO v_guest FROM carts WHERE id = p_guest_cart_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'cart % not found', p_guest_cart_id USING ERRCODE = 'no_data_found';
    END IF;
    IF v_guest.status <> 'active' THEN
        RAISE EXCEPTION 'cart % is not active (status=%)', p_guest_cart_id, v_guest.status
            USING ERRCODE = 'check_violation';
    END IF;
    IF v_guest.user_id IS NOT NULL THEN
        IF v_guest.user_id = p_user_id THEN
            RETURN v_guest.id;                       -- already the user's cart
        END IF;
        RAISE EXCEPTION 'cart % belongs to another user', p_guest_cart_id
            USING ERRCODE = 'insufficient_privilege';
    END IF;

    SELECT id INTO v_user_cart_id
      FROM carts WHERE user_id = p_user_id AND status = 'active'
       FOR UPDATE;

    IF v_user_cart_id IS NULL THEN
        UPDATE carts SET user_id = p_user_id WHERE id = p_guest_cart_id;
        RETURN p_guest_cart_id;
    END IF;

    INSERT INTO cart_items (cart_id, variant_id, quantity)
    SELECT v_user_cart_id, gi.variant_id, gi.quantity
      FROM cart_items gi
     WHERE gi.cart_id = p_guest_cart_id
    ON CONFLICT (cart_id, variant_id)
    DO UPDATE SET quantity = LEAST(cart_items.quantity + EXCLUDED.quantity, 99);

    UPDATE carts
       SET status = 'merged', merged_into_cart_id = v_user_cart_id
     WHERE id = p_guest_cart_id;

    UPDATE carts SET updated_at = now() WHERE id = v_user_cart_id;
    RETURN v_user_cart_id;
END $$;
