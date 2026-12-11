-- =============================================================================
-- 02_checkout_concurrency_test.sql
--   1. Full checkout transaction (FOR UPDATE inventory locking, VAT extraction,
--      promo discount, payment authorize/capture, outbox event)
--   2. Cash on Delivery (COD) checkout (confirmed while payment_status = unpaid)
--   3. Assertions & negative tests: idempotency, CHECK backstop, eg_mobile,
--      login-required checkout (NULL user, guest cart, suspended user).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Online card checkout for Nadia (Paymob + WELCOME10)
-- -----------------------------------------------------------------------------
BEGIN;

SET LOCAL app.actor = 'user:nadia.hassan@example.eg';
SET LOCAL app.status_reason = 'checkout_completed';

DO $$
DECLARE
    v_user          users%ROWTYPE;
    v_cart_id       BIGINT;
    v_promo_id      BIGINT;
    v_order_id      BIGINT;
    v_payment_id    BIGINT;
    v_tsh_id        BIGINT := (SELECT id FROM product_variants WHERE sku = 'TSH-BLK-M');
    v_hdy_id        BIGINT := (SELECT id FROM product_variants WHERE sku = 'HDY-BLK-L');
    v_tsh_price     BIGINT;
    v_hdy_price     BIGINT;
    v_tsh_disc      BIGINT;
    v_hdy_disc      BIGINT;
    v_tsh_line      BIGINT;
    v_hdy_line      BIGINT;
    v_tsh_vat       BIGINT;
    v_hdy_vat       BIGINT;
    v_subtotal      BIGINT;
    v_discount      BIGINT;
    v_shipping      BIGINT := 5000;  -- 50.00 EGP Cairo delivery
    v_grand_total   BIGINT;
    v_tax_total     BIGINT;
    v_vat_rate      NUMERIC(7,6);
    v_item          RECORD;
    v_avail         INT;
BEGIN
    SELECT * INTO v_user FROM users WHERE email = 'nadia.hassan@example.eg';
    SELECT id INTO v_cart_id FROM carts WHERE user_id = v_user.id AND status = 'active' FOR UPDATE;
    ASSERT v_cart_id IS NOT NULL, 'Nadia active cart must exist';

    -- Deterministic lock order (ORDER BY variant_id) prevents deadlocks
    FOR v_item IN
        SELECT ci.variant_id, ci.quantity, il.available
          FROM cart_items ci
          JOIN inventory_levels il ON il.variant_id = ci.variant_id
         WHERE ci.cart_id = v_cart_id
         ORDER BY ci.variant_id
         FOR UPDATE OF il
    LOOP
        IF v_item.available < v_item.quantity THEN
            RAISE EXCEPTION 'Insufficient stock for variant % (available=%, requested=%)',
                            v_item.variant_id, v_item.available, v_item.quantity;
        END IF;
    END LOOP;

    SELECT id INTO v_promo_id FROM promotions WHERE code = 'WELCOME10' FOR UPDATE;
    SELECT rate INTO v_vat_rate FROM tax_rates tr
      JOIN tax_categories tc ON tc.id = tr.tax_category_id
     WHERE tc.code = 'standard' AND tr.country_code = 'EG'
       AND tr.valid_from <= now() AND (tr.valid_to IS NULL OR tr.valid_to > now());

    SELECT price_amount INTO v_tsh_price FROM product_variants WHERE id = v_tsh_id;
    SELECT price_amount INTO v_hdy_price FROM product_variants WHERE id = v_hdy_id;

    -- 2 x 45000 = 90000 (10% disc = 9000 -> line 81000); 1 x 114000 = 114000 (10% disc = 11400 -> line 102600)
    v_tsh_disc  := (v_tsh_price * 2) * 1000 / 10000;
    v_hdy_disc  := v_hdy_price * 1000 / 10000;
    v_tsh_line  := (v_tsh_price * 2) - v_tsh_disc;
    v_hdy_line  := v_hdy_price - v_hdy_disc;
    v_tsh_vat   := round(v_tsh_line * v_vat_rate / (1 + v_vat_rate))::bigint;
    v_hdy_vat   := round(v_hdy_line * v_vat_rate / (1 + v_vat_rate))::bigint;
    v_subtotal  := (v_tsh_price * 2) + v_hdy_price;
    v_discount  := v_tsh_disc + v_hdy_disc;
    v_tax_total := v_tsh_vat + v_hdy_vat;
    v_grand_total := v_subtotal - v_discount + v_shipping;

    INSERT INTO orders (
        user_id, cart_id, status, payment_status, payment_method_summary,
        subtotal, discount_total, shipping_total, tax_total, grand_total,
        customer_email, customer_phone, shipping_address, checkout_idempotency_key
    ) VALUES (
        v_user.id, v_cart_id, 'pending_payment', 'unpaid', 'card',
        v_subtotal, v_discount, v_shipping, v_tax_total, v_grand_total,
        v_user.email, v_user.phone,
        '{"recipient_name":"Nadia Hassan","phone":"+201012345678","governorate_code":"cairo","city":"Nasr City","district":"8th District","street":"Abbas El Akkad St","building":"14","floor":"3","apartment":"302"}'::jsonb,
        'chk-nadia-order-0001'
    ) RETURNING id INTO v_order_id;

    INSERT INTO order_items (
        order_id, variant_id, sku, product_title, variant_title, attributes_snapshot,
        image_url, unit_list_price, unit_price, quantity, discount_total,
        tax_category_code, tax_rate, tax_amount, line_total
    ) VALUES
        (v_order_id, v_tsh_id, 'TSH-BLK-M', 'Egyptian Cotton T-Shirt', 'Black / M',
         '{"color":"Black","size":"M"}'::jsonb,
         'https://cdn.go-ecommerce.eg/products/tshirt-main.webp',
         55000, v_tsh_price, 2, v_tsh_disc, 'standard', v_vat_rate, v_tsh_vat, v_tsh_line),
        (v_order_id, v_hdy_id, 'HDY-BLK-L', 'Heavyweight Zip Hoodie', 'Black / L',
         '{"color":"Black","size":"L"}'::jsonb,
         'https://cdn.go-ecommerce.eg/products/hoodie-main.webp',
         v_hdy_price, v_hdy_price, 1, v_hdy_disc, 'standard', v_vat_rate, v_hdy_vat, v_hdy_line);

    INSERT INTO order_discounts (order_id, promotion_id, code, description, amount)
    VALUES (v_order_id, v_promo_id, 'WELCOME10', '10% off orders over 500 EGP', v_discount);

    INSERT INTO promotion_redemptions (promotion_id, order_id, user_id)
    VALUES (v_promo_id, v_order_id, v_user.id);
    UPDATE promotions SET times_used = times_used + 1 WHERE id = v_promo_id;

    -- Deduct inventory & write ledger (ordered by variant_id)
    FOR v_item IN
        SELECT variant_id, quantity FROM cart_items WHERE cart_id = v_cart_id ORDER BY variant_id
    LOOP
        UPDATE inventory_levels SET on_hand = on_hand - v_item.quantity WHERE variant_id = v_item.variant_id;
        INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, reference_type, reference_id)
        VALUES (v_item.variant_id, -v_item.quantity, 'sale', 'order', v_order_id);
    END LOOP;

    -- Payment: Paymob card authorize -> capture
    INSERT INTO payments (
        order_id, method, provider, provider_payment_id, status,
        amount_requested, amount_authorized, amount_captured, idempotency_key
    ) VALUES (
        v_order_id, 'card', 'paymob', 'pm_order_90001', 'captured',
        v_grand_total, v_grand_total, v_grand_total, 'pay-nadia-0001'
    ) RETURNING id INTO v_payment_id;

    INSERT INTO payment_transactions (
        order_id, payment_id, type, status, amount, provider, provider_transaction_id, idempotency_key, raw_response
    ) VALUES
        (v_order_id, v_payment_id, 'authorize', 'succeeded', v_grand_total, 'paymob', 'pm_tx_auth_90001',
         'tx-auth-nadia-0001', '{"acq":"CIB","card_last4":"4242"}'::jsonb),
        (v_order_id, v_payment_id, 'capture', 'succeeded', v_grand_total, 'paymob', 'pm_tx_cap_90001',
         'tx-cap-nadia-0001',  '{"acq":"CIB","settled":true}'::jsonb);

    UPDATE orders SET status = 'confirmed', payment_status = 'paid' WHERE id = v_order_id;
    UPDATE carts  SET status = 'converted' WHERE id = v_cart_id;

    INSERT INTO outbox_events (aggregate_type, aggregate_id, event_type, payload)
    VALUES ('order', v_order_id, 'OrderPlaced', jsonb_build_object('order_id', v_order_id, 'grand_total', v_grand_total));
END $$;

COMMIT;

-- -----------------------------------------------------------------------------
-- 2. Cash on Delivery (COD) checkout for Omar (confirmed, payment_status = unpaid)
-- -----------------------------------------------------------------------------
BEGIN;

DO $$
DECLARE
    v_user        users%ROWTYPE;
    v_var_id      BIGINT := (SELECT id FROM product_variants WHERE sku = 'TSH-WHT-M');
    v_price       BIGINT;
    v_vat_rate    NUMERIC(7,6);
    v_vat_amt     BIGINT;
    v_order_id    BIGINT;
    v_avail       INT;
BEGIN
    SELECT * INTO v_user FROM users WHERE email = 'omar.tarek@example.eg';
    SELECT price_amount INTO v_price FROM product_variants WHERE id = v_var_id;
    SELECT rate INTO v_vat_rate FROM tax_rates tr
      JOIN tax_categories tc ON tc.id = tr.tax_category_id
     WHERE tc.code = 'standard' AND tr.country_code = 'EG' AND tr.valid_to IS NULL;
    v_vat_amt := round(v_price * v_vat_rate / (1 + v_vat_rate))::bigint;

    SELECT available INTO v_avail FROM inventory_levels WHERE variant_id = v_var_id FOR UPDATE;
    ASSERT v_avail >= 1, 'TSH-WHT-M must have stock';

    INSERT INTO orders (
        user_id, status, payment_status, payment_method_summary,
        subtotal, discount_total, shipping_total, tax_total, grand_total,
        customer_email, customer_phone, shipping_address, checkout_idempotency_key
    ) VALUES (
        v_user.id, 'pending_payment', 'unpaid', 'cod',
        v_price, 0, 6000, v_vat_amt, v_price + 6000,
        v_user.email, v_user.phone,
        '{"recipient_name":"Omar Tarek","phone":"+201198765432","governorate_code":"alexandria","city":"Smouha","street":"Fawzy Moaz St","building":"28"}'::jsonb,
        'chk-omar-cod-0001'
    ) RETURNING id INTO v_order_id;

    INSERT INTO order_items (
        order_id, variant_id, sku, product_title, variant_title, attributes_snapshot,
        unit_list_price, unit_price, quantity, discount_total,
        tax_category_code, tax_rate, tax_amount, line_total
    ) VALUES (
        v_order_id, v_var_id, 'TSH-WHT-M', 'Egyptian Cotton T-Shirt', 'White / M',
        '{"color":"White","size":"M"}'::jsonb,
        55000, v_price, 1, 0, 'standard', v_vat_rate, v_vat_amt, v_price
    );

    UPDATE inventory_levels SET on_hand = on_hand - 1 WHERE variant_id = v_var_id;
    INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, reference_type, reference_id)
    VALUES (v_var_id, -1, 'sale', 'order', v_order_id);

    INSERT INTO payments (order_id, method, provider, status, amount_requested, idempotency_key)
    VALUES (v_order_id, 'cod', 'cod', 'pending', v_price + 6000, 'pay-omar-cod-0001');

    -- COD is confirmed without capturing money yet
    UPDATE orders SET status = 'confirmed' WHERE id = v_order_id;
END $$;

COMMIT;

-- -----------------------------------------------------------------------------
-- 3. Post-checkout assertions & negative constraint tests
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    v_on_hand     INT;
    v_order       orders%ROWTYPE;
    v_captured    BIGINT;
    v_guest_cart  BIGINT := (SELECT id FROM carts WHERE guest_token = '11111111-1111-7111-8111-111111111111'::uuid);
    v_susp_user   BIGINT := (SELECT id FROM users WHERE email = 'suspended.user@example.eg');
BEGIN
    SELECT on_hand INTO v_on_hand FROM inventory_levels il
      JOIN product_variants pv ON pv.id = il.variant_id WHERE pv.sku = 'TSH-BLK-M';
    ASSERT v_on_hand = 23, format('Expected TSH-BLK-M on_hand=23, got %s', v_on_hand);

    SELECT on_hand INTO v_on_hand FROM inventory_levels il
      JOIN product_variants pv ON pv.id = il.variant_id WHERE pv.sku = 'HDY-BLK-L';
    ASSERT v_on_hand = 14, format('Expected HDY-BLK-L on_hand=14, got %s', v_on_hand);

    SELECT * INTO v_order FROM orders WHERE checkout_idempotency_key = 'chk-nadia-order-0001';
    ASSERT v_order.grand_total = 188600, format('Expected grand_total=188600, got %s', v_order.grand_total);
    ASSERT v_order.status = 'confirmed' AND v_order.payment_status = 'paid';

    SELECT amount_captured INTO v_captured FROM payments WHERE order_id = v_order.id;
    ASSERT v_captured = v_order.grand_total;

    SELECT * INTO v_order FROM orders WHERE checkout_idempotency_key = 'chk-omar-cod-0001';
    ASSERT v_order.status = 'confirmed' AND v_order.payment_status = 'unpaid', 'COD order must be confirmed & unpaid';

    -- 3a. Payment idempotency key must reject duplicate capture
    BEGIN
        INSERT INTO payment_transactions (order_id, payment_id, type, status, amount, provider, idempotency_key)
        VALUES (
            (SELECT id FROM orders WHERE checkout_idempotency_key = 'chk-nadia-order-0001'),
            (SELECT id FROM payments WHERE idempotency_key = 'pay-nadia-0001'),
            'capture', 'succeeded', 188600, 'paymob', 'tx-cap-nadia-0001'
        );
        RAISE EXCEPTION 'FAIL: duplicate idempotency_key was accepted';
    EXCEPTION WHEN unique_violation THEN
        NULL; -- expected
    END;

    -- 3b. CHECK backstop prevents overselling even without app check
    BEGIN
        UPDATE inventory_levels SET on_hand = on_hand - 999
         WHERE variant_id = (SELECT id FROM product_variants WHERE sku = 'TSH-NVY-L');
        RAISE EXCEPTION 'FAIL: negative on_hand was allowed';
    EXCEPTION WHEN check_violation THEN
        NULL; -- expected
    END;

    -- 3c. eg_mobile domain rejects non-Egyptian phone
    BEGIN
        INSERT INTO users (email, phone, password_hash, first_name, last_name)
        VALUES ('us.user@example.com', '+14155550100', 'hash', 'US', 'User');
        RAISE EXCEPTION 'FAIL: non-Egyptian mobile was accepted';
    EXCEPTION WHEN check_violation THEN
        NULL; -- expected
    END;

    -- 3d. Login-required checkout: NULL user_id rejected
    BEGIN
        INSERT INTO orders (user_id, subtotal, grand_total, customer_email, customer_phone, shipping_address, checkout_idempotency_key)
        VALUES (NULL, 1000, 1000, 'anon@example.eg', '+201012345678',
                '{"governorate_code":"cairo","street":"Tahrir","phone":"+201012345678"}'::jsonb, 'anon-key-001');
        RAISE EXCEPTION 'FAIL: NULL user_id order was allowed';
    EXCEPTION WHEN not_null_violation THEN
        NULL; -- expected
    END;

    -- 3e. Login-required checkout: guest cart cannot be converted directly
    BEGIN
        UPDATE carts SET status = 'converted' WHERE id = v_guest_cart;
        RAISE EXCEPTION 'FAIL: guest cart conversion was allowed';
    EXCEPTION WHEN check_violation THEN
        NULL; -- expected
    END;

    -- 3f. Login-required checkout: suspended user cannot place an order
    BEGIN
        INSERT INTO orders (user_id, subtotal, grand_total, customer_email, customer_phone, shipping_address, checkout_idempotency_key)
        VALUES (v_susp_user, 1000, 1000, 'suspended.user@example.eg', '+201255500099',
                '{"governorate_code":"cairo","street":"Tahrir","phone":"+201255500099"}'::jsonb, 'susp-key-001');
        RAISE EXCEPTION 'FAIL: suspended user order was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL; -- expected
    END;

    RAISE NOTICE '02_checkout_concurrency_test: ALL ASSERTIONS PASSED';
END $$;
