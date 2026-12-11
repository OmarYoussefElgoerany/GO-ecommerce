-- =============================================================================
-- 01_seed.sql — Sample users, Egyptian addresses, catalog (10+ variants),
--               stock levels (incl. 1-unit SKU for concurrency test), promo, carts.
-- Pure SQL (no psql meta-commands): runs in pgAdmin Query Tool or psql.
-- =============================================================================

BEGIN;

-- 1. Users (2 active, 1 suspended for login/active-user enforcement tests)
INSERT INTO users (email, phone, password_hash, first_name, last_name, status, email_verified_at, phone_verified_at)
VALUES
    ('nadia.hassan@example.eg',   '+201012345678', '$2a$12$demoHashNadia00000000000000000000000000000000000000', 'Nadia',     'Hassan',   'active',    now(), now()),
    ('omar.tarek@example.eg',     '+201198765432', '$2a$12$demoHashOmar000000000000000000000000000000000000000', 'Omar',      'Tarek',    'active',    now(), now()),
    ('suspended.user@example.eg', '+201255500099', '$2a$12$demoHashSusp000000000000000000000000000000000000000', 'Suspended', 'Account',  'suspended', now(), NULL);

INSERT INTO user_addresses (user_id, label, recipient_name, phone, governorate_code, city, district, street, building, floor, apartment, landmark, postal_code, is_default)
VALUES
    ((SELECT id FROM users WHERE email = 'nadia.hassan@example.eg'),
     'Home', 'Nadia Hassan', '+201012345678', 'cairo', 'Nasr City', '8th District',
     'Abbas El Akkad St', '14', '3', '302', 'Near Wonder Mall', '11765', TRUE),
    ((SELECT id FROM users WHERE email = 'omar.tarek@example.eg'),
     'Home', 'Omar Tarek', '+201198765432', 'alexandria', 'Smouha', 'Fawzy Moaz',
     'Fawzy Moaz St', '28', '5', '12', 'Beside Green Plaza', '21648', TRUE);

-- 2. Categories
INSERT INTO categories (slug, name, name_ar, position) VALUES
    ('apparel',     'Apparel',     'ملابس',     1),
    ('accessories', 'Accessories', 'إكسسوارات', 2);

INSERT INTO categories (parent_id, slug, name, name_ar, position) VALUES
    ((SELECT id FROM categories WHERE slug = 'apparel'),     'tshirts', 'T-Shirts', 'تيشيرتات', 1),
    ((SELECT id FROM categories WHERE slug = 'apparel'),     'hoodies', 'Hoodies',  'هوديز',    2),
    ((SELECT id FROM categories WHERE slug = 'accessories'), 'mugs',    'Mugs',     'أكواب',    1);

-- 3. Attribute dictionary
INSERT INTO attributes (code, name, name_ar, position) VALUES
    ('color', 'Color', 'اللون',  1),
    ('size',  'Size',  'المقاس', 2);

INSERT INTO attribute_values (attribute_id, code, label, label_ar, position) VALUES
    ((SELECT id FROM attributes WHERE code = 'color'), 'black', 'Black', 'أسود',  1),
    ((SELECT id FROM attributes WHERE code = 'color'), 'white', 'White', 'أبيض',  2),
    ((SELECT id FROM attributes WHERE code = 'color'), 'navy',  'Navy',  'كحلي',  3),
    ((SELECT id FROM attributes WHERE code = 'size'),  's',     'S',     'S',     1),
    ((SELECT id FROM attributes WHERE code = 'size'),  'm',     'M',     'M',     2),
    ((SELECT id FROM attributes WHERE code = 'size'),  'l',     'L',     'L',     3);

-- 4. Products (3 products, VAT-inclusive EGP piasters)
INSERT INTO products (slug, title, title_ar, description, tax_category_id, status, specs, published_at)
VALUES
    ('egyptian-cotton-tshirt',
     'Egyptian Cotton T-Shirt',
     'تيشيرت قطن مصري',
     'Combed 100% Giza cotton crew-neck t-shirt.',
     (SELECT id FROM tax_categories WHERE code = 'standard'),
     'active',
     '{"fabric": "100% Giza Cotton", "gsm": 220, "fit": "Regular", "care": "Machine wash 30C"}'::jsonb,
     now()),
    ('heavyweight-zip-hoodie',
     'Heavyweight Zip Hoodie',
     'هودي بسوستة ثقيل',
     'Brushed fleece zip hoodie for Cairo winter evenings.',
     (SELECT id FROM tax_categories WHERE code = 'standard'),
     'active',
     '{"fabric": "80% Cotton / 20% Polyester", "gsm": 380, "fit": "Relaxed"}'::jsonb,
     now()),
    ('ceramic-logo-mug',
     'Ceramic Logo Mug',
     'مج سيراميك بالشعار',
     '350ml matte stoneware mug.',
     (SELECT id FROM tax_categories WHERE code = 'standard'),
     'active',
     '{"capacity_ml": 350, "dishwasher_safe": true}'::jsonb,
     now());

INSERT INTO product_categories (product_id, category_id) VALUES
    ((SELECT id FROM products WHERE slug = 'egyptian-cotton-tshirt'), (SELECT id FROM categories WHERE slug = 'tshirts')),
    ((SELECT id FROM products WHERE slug = 'heavyweight-zip-hoodie'), (SELECT id FROM categories WHERE slug = 'hoodies')),
    ((SELECT id FROM products WHERE slug = 'ceramic-logo-mug'),       (SELECT id FROM categories WHERE slug = 'mugs'));

-- Variant axes per product
INSERT INTO product_attributes (product_id, attribute_id, position) VALUES
    ((SELECT id FROM products WHERE slug = 'egyptian-cotton-tshirt'), (SELECT id FROM attributes WHERE code = 'color'), 1),
    ((SELECT id FROM products WHERE slug = 'egyptian-cotton-tshirt'), (SELECT id FROM attributes WHERE code = 'size'),  2),
    ((SELECT id FROM products WHERE slug = 'heavyweight-zip-hoodie'), (SELECT id FROM attributes WHERE code = 'color'), 1),
    ((SELECT id FROM products WHERE slug = 'heavyweight-zip-hoodie'), (SELECT id FROM attributes WHERE code = 'size'),  2),
    ((SELECT id FROM products WHERE slug = 'ceramic-logo-mug'),       (SELECT id FROM attributes WHERE code = 'color'), 1);

-- 5. Variants (17 SKUs total) & attribute assignments
DO $$
DECLARE
    v_tshirt_id BIGINT := (SELECT id FROM products WHERE slug = 'egyptian-cotton-tshirt');
    v_hoodie_id BIGINT := (SELECT id FROM products WHERE slug = 'heavyweight-zip-hoodie');
    v_mug_id    BIGINT := (SELECT id FROM products WHERE slug = 'ceramic-logo-mug');
    v_attr_col  BIGINT := (SELECT id FROM attributes WHERE code = 'color');
    v_attr_sz   BIGINT := (SELECT id FROM attributes WHERE code = 'size');
    v_var_id    BIGINT;
    v_sku       TEXT;
    v_stock     INT;
    c           RECORD;
    s           RECORD;
BEGIN
    -- T-shirt: 3 colors x 3 sizes = 9 variants @ 450.00 EGP (45000 pt)
    FOR c IN SELECT id, code, label FROM attribute_values WHERE attribute_id = v_attr_col ORDER BY position LOOP
        FOR s IN SELECT id, code, label FROM attribute_values WHERE attribute_id = v_attr_sz ORDER BY position LOOP
            v_sku := 'TSH-' || CASE c.code
                                   WHEN 'black' THEN 'BLK'
                                   WHEN 'white' THEN 'WHT'
                                   WHEN 'navy'  THEN 'NVY'
                               END || '-' || upper(s.code);
            IF v_sku = 'TSH-NVY-L' THEN
                v_stock := 1;   -- deliberately 1 unit for the parallel race test
            ELSIF v_sku = 'TSH-BLK-M' THEN
                v_stock := 25;
            ELSE
                v_stock := 20;
            END IF;

            INSERT INTO product_variants (product_id, sku, title, price_amount, compare_at_amount, weight_grams)
            VALUES (v_tshirt_id, v_sku, c.label || ' / ' || s.label, 45000, 55000, 220)
            RETURNING id INTO v_var_id;

            INSERT INTO variant_attribute_values (variant_id, product_id, attribute_id, attribute_value_id)
            VALUES
                (v_var_id, v_tshirt_id, v_attr_col, c.id),
                (v_var_id, v_tshirt_id, v_attr_sz,  s.id);

            INSERT INTO inventory_levels (variant_id, on_hand) VALUES (v_var_id, v_stock);
            INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, note)
            VALUES (v_var_id, v_stock, 'initial_stock', 'Initial seed');
        END LOOP;
    END LOOP;

    -- Hoodie: 2 colors (black, navy) x 3 sizes = 6 variants @ 1,140.00 EGP (114000 pt)
    FOR c IN SELECT id, code, label FROM attribute_values WHERE attribute_id = v_attr_col AND code IN ('black', 'navy') ORDER BY position LOOP
        FOR s IN SELECT id, code, label FROM attribute_values WHERE attribute_id = v_attr_sz ORDER BY position LOOP
            v_sku := 'HDY-' || CASE WHEN c.code = 'navy' THEN 'NVY' ELSE 'BLK' END || '-' || upper(s.code);
            INSERT INTO product_variants (product_id, sku, title, price_amount, weight_grams)
            VALUES (v_hoodie_id, v_sku, c.label || ' / ' || s.label, 114000, 650)
            RETURNING id INTO v_var_id;

            INSERT INTO variant_attribute_values (variant_id, product_id, attribute_id, attribute_value_id)
            VALUES
                (v_var_id, v_hoodie_id, v_attr_col, c.id),
                (v_var_id, v_hoodie_id, v_attr_sz,  s.id);

            INSERT INTO inventory_levels (variant_id, on_hand) VALUES (v_var_id, 15);
            INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, note)
            VALUES (v_var_id, 15, 'initial_stock', 'Initial seed');
        END LOOP;
    END LOOP;

    -- Mug: 2 colors (black, white), 1 axis @ 199.00 EGP (19900 pt)
    FOR c IN SELECT id, code, label FROM attribute_values WHERE attribute_id = v_attr_col AND code IN ('black', 'white') ORDER BY position LOOP
        v_sku := 'MUG-' || CASE WHEN c.code = 'white' THEN 'WHT' ELSE 'BLK' END;
        INSERT INTO product_variants (product_id, sku, title, price_amount, weight_grams)
        VALUES (v_mug_id, v_sku, c.label, 19900, 350)
        RETURNING id INTO v_var_id;

        INSERT INTO variant_attribute_values (variant_id, product_id, attribute_id, attribute_value_id)
        VALUES (v_var_id, v_mug_id, v_attr_col, c.id);

        INSERT INTO inventory_levels (variant_id, on_hand) VALUES (v_var_id, 40);
        INSERT INTO inventory_movements (variant_id, delta_on_hand, reason, note)
        VALUES (v_var_id, 40, 'initial_stock', 'Initial seed');
    END LOOP;
END $$;

INSERT INTO product_media (product_id, url, alt_text, position) VALUES
    ((SELECT id FROM products WHERE slug = 'egyptian-cotton-tshirt'), 'https://cdn.go-ecommerce.eg/products/tshirt-main.webp', 'Egyptian Cotton T-Shirt', 1),
    ((SELECT id FROM products WHERE slug = 'heavyweight-zip-hoodie'), 'https://cdn.go-ecommerce.eg/products/hoodie-main.webp', 'Heavyweight Zip Hoodie',  1),
    ((SELECT id FROM products WHERE slug = 'ceramic-logo-mug'),       'https://cdn.go-ecommerce.eg/products/mug-main.webp',    'Ceramic Logo Mug',        1);

-- 6. Promotion
INSERT INTO promotions (code, description, type, value, min_subtotal_amount, usage_limit, per_user_limit)
VALUES ('WELCOME10', '10% off orders over 500 EGP', 'percentage', 1000, 50000, 1000, 1);

-- 7. Carts
-- Nadia's active cart (checked out in 02_checkout_concurrency_test.sql)
INSERT INTO carts (user_id) VALUES ((SELECT id FROM users WHERE email = 'nadia.hassan@example.eg'));
INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES
    ((SELECT c.id FROM carts c JOIN users u ON u.id = c.user_id WHERE u.email = 'nadia.hassan@example.eg' AND c.status = 'active'),
     (SELECT id FROM product_variants WHERE sku = 'TSH-BLK-M'), 2),
    ((SELECT c.id FROM carts c JOIN users u ON u.id = c.user_id WHERE u.email = 'nadia.hassan@example.eg' AND c.status = 'active'),
     (SELECT id FROM product_variants WHERE sku = 'HDY-BLK-L'), 1);

-- Omar's active cart (merged with guest cart in 04_cart_merge_and_lifecycle_test.sql)
INSERT INTO carts (user_id) VALUES ((SELECT id FROM users WHERE email = 'omar.tarek@example.eg'));
INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES
    ((SELECT c.id FROM carts c JOIN users u ON u.id = c.user_id WHERE u.email = 'omar.tarek@example.eg' AND c.status = 'active'),
     (SELECT id FROM product_variants WHERE sku = 'TSH-BLK-M'), 1),
    ((SELECT c.id FROM carts c JOIN users u ON u.id = c.user_id WHERE u.email = 'omar.tarek@example.eg' AND c.status = 'active'),
     (SELECT id FROM product_variants WHERE sku = 'MUG-BLK'), 1);

-- Guest cart (browsing before login; cannot checkout directly)
INSERT INTO carts (guest_token, expires_at)
VALUES ('11111111-1111-7111-8111-111111111111'::uuid, now() + INTERVAL '7 days');
INSERT INTO cart_items (cart_id, variant_id, quantity) VALUES
    ((SELECT id FROM carts WHERE guest_token = '11111111-1111-7111-8111-111111111111'::uuid),
     (SELECT id FROM product_variants WHERE sku = 'TSH-BLK-M'), 1),
    ((SELECT id FROM carts WHERE guest_token = '11111111-1111-7111-8111-111111111111'::uuid),
     (SELECT id FROM product_variants WHERE sku = 'MUG-WHT'), 2);

COMMIT;
