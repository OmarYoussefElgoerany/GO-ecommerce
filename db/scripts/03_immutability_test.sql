-- =============================================================================
-- 03_immutability_test.sql
--   1. Edit catalog title, raise variant price (450 -> 520 EGP), and close the
--      14% VAT rate in favour of a 15% VAT rate starting now().
--   2. Query past orders joined to live catalog to prove snapshots are untouched.
--   3. Assert DB triggers reject direct mutation of order snapshots, order
--      lines, and append-only ledgers, and btree_gist rejects overlapping tax rates.
-- =============================================================================

BEGIN;

-- Raise T-shirt price and rename product
UPDATE products
   SET title = 'Egyptian Cotton T-Shirt (2027 Edition)'
 WHERE slug = 'egyptian-cotton-tshirt';

UPDATE product_variants
   SET price_amount = 52000
 WHERE sku = 'TSH-BLK-M';

-- Version the tax rate (close current window, insert new 15% rate)
UPDATE tax_rates
   SET valid_to = now()
 WHERE tax_category_id = (SELECT id FROM tax_categories WHERE code = 'standard')
   AND country_code = 'EG'
   AND valid_to IS NULL;

INSERT INTO tax_rates (tax_category_id, country_code, name, rate, valid_from)
SELECT id, 'EG', 'Hypothetical VAT 15%', 0.150000, now()
  FROM tax_categories WHERE code = 'standard';

COMMIT;

-- Side-by-side comparison: historical order snapshot vs live catalog
SELECT o.order_number,
       oi.sku,
       oi.product_title       AS snapshot_title,
       p.title                AS live_title,
       oi.unit_price          AS snapshot_price_pt,
       pv.price_amount        AS live_price_pt,
       oi.tax_rate            AS snapshot_tax_rate
  FROM order_items oi
  JOIN orders           o  ON o.id  = oi.order_id
  JOIN product_variants pv ON pv.id = oi.variant_id
  JOIN products         p  ON p.id  = pv.product_id
 WHERE o.checkout_idempotency_key = 'chk-nadia-order-0001'
   AND oi.sku = 'TSH-BLK-M';

-- Assertions & immutability guard tests
DO $$
DECLARE
    v_oi   order_items%ROWTYPE;
    v_live BIGINT;
BEGIN
    SELECT oi.* INTO v_oi
      FROM order_items oi
      JOIN orders o ON o.id = oi.order_id
     WHERE o.checkout_idempotency_key = 'chk-nadia-order-0001'
       AND oi.sku = 'TSH-BLK-M';

    SELECT price_amount INTO v_live FROM product_variants WHERE sku = 'TSH-BLK-M';

    ASSERT v_oi.unit_price    = 45000, format('Expected snapshot price 45000, got %s', v_oi.unit_price);
    ASSERT v_live             = 52000, format('Expected live price 52000, got %s', v_live);
    ASSERT v_oi.product_title = 'Egyptian Cotton T-Shirt', 'Order snapshot title changed!';
    ASSERT v_oi.tax_rate      = 0.140000, 'Order snapshot tax rate changed!';

    -- Trigger must block editing order_items snapshot columns
    BEGIN
        UPDATE order_items SET unit_price = 52000 WHERE id = v_oi.id;
        RAISE EXCEPTION 'FAIL: order_items snapshot update was allowed';
    EXCEPTION WHEN integrity_constraint_violation THEN
        NULL; -- expected
    END;

    -- Trigger must block editing orders cached totals / customer snapshot
    BEGIN
        UPDATE orders SET grand_total = 100 WHERE checkout_idempotency_key = 'chk-nadia-order-0001';
        RAISE EXCEPTION 'FAIL: orders snapshot update was allowed';
    EXCEPTION WHEN integrity_constraint_violation THEN
        NULL; -- expected
    END;

    -- Trigger must block deleting order_status_history
    BEGIN
        DELETE FROM order_status_history WHERE order_id = v_oi.order_id;
        RAISE EXCEPTION 'FAIL: order_status_history delete was allowed';
    EXCEPTION WHEN integrity_constraint_violation THEN
        NULL; -- expected
    END;

    -- EXCLUDE USING gist must block overlapping tax rate window
    BEGIN
        INSERT INTO tax_rates (tax_category_id, country_code, name, rate, valid_from)
        SELECT id, 'EG', 'Overlapping VAT', 0.160000, now()
          FROM tax_categories WHERE code = 'standard';
        RAISE EXCEPTION 'FAIL: overlapping tax_rates window was allowed';
    EXCEPTION WHEN exclusion_violation THEN
        NULL; -- expected
    END;

    RAISE NOTICE '03_immutability_test: ALL ASSERTIONS PASSED';
END $$;
