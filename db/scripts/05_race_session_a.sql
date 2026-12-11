-- =============================================================================
-- 05_race_session_a.sql — Session A: locks the last unit of TSH-NVY-L, holds
--                         the row lock for 4 seconds, then buys it & commits.
-- Run together with 05_race_session_b.sql in two sessions (or pgAdmin tabs).
-- =============================================================================

BEGIN;

DO $$
DECLARE
    v_variant_id BIGINT;
    v_available  INT;
    v_user_id    BIGINT;
    v_order_id   BIGINT;
    v_vat        BIGINT := round(45000 * 0.14 / 1.14)::bigint;
BEGIN
    SELECT id INTO v_variant_id FROM product_variants WHERE sku = 'TSH-NVY-L';

    SELECT available INTO v_available
      FROM inventory_levels
     WHERE variant_id = v_variant_id
       FOR UPDATE;

    -- Hold the row lock while Session B attempts to buy the same last unit
    PERFORM pg_sleep(4);

    IF v_available < 1 THEN
        RAISE EXCEPTION 'Session A: OUT_OF_STOCK for TSH-NVY-L (available=%)', v_available;
    END IF;

    SELECT id INTO v_user_id FROM users WHERE email = 'nadia.hassan@example.eg';

    INSERT INTO orders (
        user_id, status, payment_status, payment_method_summary,
        subtotal, discount_total, shipping_total, tax_total, grand_total,
        customer_email, customer_phone, shipping_address, checkout_idempotency_key
    ) VALUES (
        v_user_id, 'confirmed', 'paid', 'card',
        45000, 0, 0, v_vat, 45000,
        'nadia.hassan@example.eg', '+201012345678',
        '{"governorate_code":"cairo","street":"Abbas El Akkad St","phone":"+201012345678"}'::jsonb,
        'race-checkout-session-a'
    ) RETURNING id INTO v_order_id;

    INSERT INTO order_items (
        order_id, variant_id, sku, product_title, variant_title,
        unit_list_price, unit_price, quantity, discount_total,
        tax_category_code, tax_rate, tax_amount, line_total
    ) VALUES (
        v_order_id, v_variant_id, 'TSH-NVY-L', 'Egyptian Cotton T-Shirt', 'Navy / L',
        55000, 45000, 1, 0, 'standard', 0.140000, v_vat, 45000
    );

    UPDATE inventory_levels SET on_hand = on_hand - 1 WHERE variant_id = v_variant_id;
    INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, reference_type, reference_id)
    VALUES (v_variant_id, -1, 'sale', 'order', v_order_id);

    RAISE NOTICE 'Session A: SUCCEEDED (order_id=%)', v_order_id;
END $$;

COMMIT;
