-- =============================================================================
-- 04_cart_merge_and_lifecycle_test.sql
--   1. Guest cart merge at login (overlapping SKUs summed)
--   2. Partial shipments (confirmed -> partially_shipped -> shipped -> delivered)
--   3. Return (RMA) + restock + partial refund
--   4. Split payment (store_credit + card) & split refund allocation
--   5. COD refused at door (shipped -> returned_to_sender -> restock -> closed)
--   6. Illegal status transition rejected
-- =============================================================================

-- 1. Guest cart merge when Omar logs in
DO $$
DECLARE
    v_omar_id     BIGINT := (SELECT id FROM users WHERE email = 'omar.tarek@example.eg');
    v_guest_cart  BIGINT := (SELECT id FROM carts WHERE guest_token = '11111111-1111-7111-8111-111111111111'::uuid);
    v_merged_id   BIGINT;
    v_qty_tsh     INT;
    v_qty_mug_w   INT;
    v_guest_stat  TEXT;
BEGIN
    v_merged_id := merge_guest_cart(v_guest_cart, v_omar_id);

    SELECT status INTO v_guest_stat FROM carts WHERE id = v_guest_cart;
    ASSERT v_guest_stat = 'merged', format('Expected guest cart merged, got %s', v_guest_stat);

    SELECT quantity INTO v_qty_tsh
      FROM cart_items ci JOIN product_variants pv ON pv.id = ci.variant_id
     WHERE ci.cart_id = v_merged_id AND pv.sku = 'TSH-BLK-M';
    ASSERT v_qty_tsh = 2, format('Expected merged TSH-BLK-M qty=2 (1+1), got %s', v_qty_tsh);

    SELECT quantity INTO v_qty_mug_w
      FROM cart_items ci JOIN product_variants pv ON pv.id = ci.variant_id
     WHERE ci.cart_id = v_merged_id AND pv.sku = 'MUG-WHT';
    ASSERT v_qty_mug_w = 2, format('Expected MUG-WHT qty=2, got %s', v_qty_mug_w);
END $$;

-- 2. Partial shipments -> delivered, then Return (RMA) + partial refund on Nadia's order
BEGIN;
DO $$
DECLARE
    v_order_id   BIGINT := (SELECT id FROM orders WHERE checkout_idempotency_key = 'chk-nadia-order-0001');
    v_payment_id BIGINT := (SELECT id FROM payments WHERE idempotency_key = 'pay-nadia-0001');
    v_oi_tsh     BIGINT := (SELECT id FROM order_items WHERE order_id = v_order_id AND sku = 'TSH-BLK-M');
    v_oi_hdy     BIGINT := (SELECT id FROM order_items WHERE order_id = v_order_id AND sku = 'HDY-BLK-L');
    v_var_tsh    BIGINT := (SELECT variant_id FROM order_items WHERE id = v_oi_tsh);
    v_ship1_id   BIGINT;
    v_ship2_id   BIGINT;
    v_return_id  BIGINT;
    v_refund_id  BIGINT;
    v_shipped    INT;
    v_returned   INT;
BEGIN
    -- Shipment 1: 2 x T-shirt via Bosta
    INSERT INTO shipments (order_id, status, carrier, tracking_number, shipped_at)
    VALUES (v_order_id, 'shipped', 'bosta', 'BST-EG-10001', now())
    RETURNING id INTO v_ship1_id;
    INSERT INTO shipment_items (shipment_id, order_id, order_item_id, quantity)
    VALUES (v_ship1_id, v_order_id, v_oi_tsh, 2);

    UPDATE orders SET status = 'partially_shipped' WHERE id = v_order_id;
    SELECT quantity_shipped INTO v_shipped FROM order_items WHERE id = v_oi_tsh;
    ASSERT v_shipped = 2;
    SELECT quantity_shipped INTO v_shipped FROM order_items WHERE id = v_oi_hdy;
    ASSERT v_shipped = 0;

    -- Shipment 2: 1 x Hoodie via Bosta -> shipped -> delivered
    INSERT INTO shipments (order_id, status, carrier, tracking_number, shipped_at, delivered_at)
    VALUES (v_order_id, 'delivered', 'bosta', 'BST-EG-10002', now(), now())
    RETURNING id INTO v_ship2_id;
    INSERT INTO shipment_items (shipment_id, order_id, order_item_id, quantity)
    VALUES (v_ship2_id, v_order_id, v_oi_hdy, 1);

    UPDATE shipments SET status = 'delivered', delivered_at = now() WHERE id = v_ship1_id;
    UPDATE orders SET status = 'shipped'   WHERE id = v_order_id;
    UPDATE orders SET status = 'delivered' WHERE id = v_order_id;

    -- Return 1 x T-shirt (net price after 10% discount = 40500 pt)
    INSERT INTO returns (order_id, status, reason, received_at, resolved_at)
    VALUES (v_order_id, 'received', 'Customer requested smaller size', now(), now())
    RETURNING id INTO v_return_id;

    INSERT INTO return_items (return_id, order_id, order_item_id, quantity, reason, restock)
    VALUES (v_return_id, v_order_id, v_oi_tsh, 1, 'wrong_size', TRUE);

    SELECT quantity_returned INTO v_returned FROM order_items WHERE id = v_oi_tsh;
    ASSERT v_returned = 1;

    UPDATE inventory_levels SET on_hand = on_hand + 1 WHERE variant_id = v_var_tsh;
    INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, reference_type, reference_id)
    VALUES (v_var_tsh, 1, 'return_restock', 'return', v_return_id);

    INSERT INTO refunds (order_id, return_id, status, amount, reason, idempotency_key)
    VALUES (v_order_id, v_return_id, 'succeeded', 40500, 'Return of 1x TSH-BLK-M', 'ref-nadia-0001')
    RETURNING id INTO v_refund_id;

    INSERT INTO payment_transactions (
        order_id, payment_id, refund_id, type, status, amount, provider, provider_transaction_id, idempotency_key
    ) VALUES (
        v_order_id, v_payment_id, v_refund_id, 'refund', 'succeeded', 40500, 'paymob', 'pm_tx_ref_90001', 'tx-ref-nadia-0001'
    );

    UPDATE payments
       SET amount_refunded = amount_refunded + 40500,
           status = 'partially_refunded'
     WHERE id = v_payment_id;
    UPDATE orders  SET payment_status = 'partially_refunded' WHERE id = v_order_id;
    UPDATE returns SET status = 'refunded' WHERE id = v_return_id;
END $$;
COMMIT;

-- 3. Split tender payment (store_credit + Paymob card) + split refund allocation
BEGIN;
DO $$
DECLARE
    v_user       users%ROWTYPE;
    v_var_id     BIGINT := (SELECT id FROM product_variants WHERE sku = 'MUG-BLK');
    v_price      BIGINT := (SELECT price_amount FROM product_variants WHERE id = v_var_id); -- 19900
    v_vat_amt    BIGINT := round(v_price * 0.14 / 1.14)::bigint;
    v_order_id   BIGINT;
    v_pay_sc     BIGINT;
    v_pay_card   BIGINT;
    v_refund_id  BIGINT;
BEGIN
    SELECT * INTO v_user FROM users WHERE email = 'omar.tarek@example.eg';

    INSERT INTO orders (
        user_id, status, payment_status, payment_method_summary,
        subtotal, discount_total, shipping_total, tax_total, grand_total,
        customer_email, customer_phone, shipping_address, checkout_idempotency_key
    ) VALUES (
        v_user.id, 'confirmed', 'paid', 'split',
        v_price, 0, 0, v_vat_amt, v_price,
        v_user.email, v_user.phone,
        '{"governorate_code":"alexandria","street":"Fawzy Moaz St","phone":"+201198765432"}'::jsonb,
        'chk-omar-split-0002'
    ) RETURNING id INTO v_order_id;

    INSERT INTO order_items (
        order_id, variant_id, sku, product_title, variant_title,
        unit_list_price, unit_price, quantity, discount_total,
        tax_category_code, tax_rate, tax_amount, line_total
    ) VALUES (
        v_order_id, v_var_id, 'MUG-BLK', 'Ceramic Logo Mug', 'Black',
        v_price, v_price, 1, 0, 'standard', 0.140000, v_vat_amt, v_price
    );

    INSERT INTO payments (order_id, method, provider, status, amount_requested, amount_authorized, amount_captured, idempotency_key)
    VALUES (v_order_id, 'store_credit', 'manual', 'captured', 5000, 5000, 5000, 'pay-omar-sc-0002')
    RETURNING id INTO v_pay_sc;

    INSERT INTO payments (order_id, method, provider, provider_payment_id, status, amount_requested, amount_authorized, amount_captured, idempotency_key)
    VALUES (v_order_id, 'card', 'paymob', 'pm_order_90002', 'captured', 14900, 14900, 14900, 'pay-omar-card-0002')
    RETURNING id INTO v_pay_card;

    -- Allocate a 100.00 EGP (10000 pt) refund across card (8000) + store credit (2000)
    INSERT INTO refunds (order_id, status, amount, reason, idempotency_key)
    VALUES (v_order_id, 'succeeded', 10000, 'Partial goodwill refund', 'ref-omar-split-0002')
    RETURNING id INTO v_refund_id;

    INSERT INTO payment_transactions (order_id, payment_id, refund_id, type, status, amount, provider, idempotency_key)
    VALUES
        (v_order_id, v_pay_card, v_refund_id, 'refund', 'succeeded', 8000, 'paymob', 'tx-ref-omar-card-0002'),
        (v_order_id, v_pay_sc,   v_refund_id, 'refund', 'succeeded', 2000, 'manual', 'tx-ref-omar-sc-0002');

    UPDATE payments SET amount_refunded = 8000, status = 'partially_refunded' WHERE id = v_pay_card;
    UPDATE payments SET amount_refunded = 2000, status = 'partially_refunded' WHERE id = v_pay_sc;
    UPDATE orders   SET payment_status = 'partially_refunded' WHERE id = v_order_id;
END $$;
COMMIT;

-- 4. COD refused at door -> returned_to_sender -> restock -> closed, plus illegal transition check
DO $$
DECLARE
    v_cod_order BIGINT := (SELECT id FROM orders WHERE checkout_idempotency_key = 'chk-omar-cod-0001');
    v_var_id    BIGINT := (SELECT id FROM product_variants WHERE sku = 'TSH-WHT-M');
    v_nadia_ord BIGINT := (SELECT id FROM orders WHERE checkout_idempotency_key = 'chk-nadia-order-0001');
BEGIN
    UPDATE orders SET status = 'shipped'            WHERE id = v_cod_order;
    UPDATE orders SET status = 'returned_to_sender' WHERE id = v_cod_order;
    UPDATE inventory_levels SET on_hand = on_hand + 1 WHERE variant_id = v_var_id;
    INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, reference_type, reference_id)
    VALUES (v_var_id, 1, 'cod_refused', 'order', v_cod_order);
    UPDATE orders SET status = 'closed'             WHERE id = v_cod_order;

    -- Illegal state transition must fail (delivered -> pending_payment)
    BEGIN
        UPDATE orders SET status = 'pending_payment' WHERE id = v_nadia_ord;
        RAISE EXCEPTION 'FAIL: illegal order transition delivered -> pending_payment succeeded';
    EXCEPTION WHEN check_violation THEN
        NULL; -- expected
    END;

    RAISE NOTICE '04_cart_merge_and_lifecycle_test: ALL ASSERTIONS PASSED';
END $$;
