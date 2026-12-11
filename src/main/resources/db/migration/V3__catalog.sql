-- =============================================================================
-- V3: Catalog — categories, products, attribute dictionary, variants (SKUs), media
--
-- Variant model (hybrid, no sparse columns):
--   attributes (color, size, material)  ->  attribute_values (red, m, cotton)
--   product_attributes  : which axes a product varies on
--   variant_attribute_values : exactly one value per axis per variant, and the
--                              value must belong to that axis and the axis must
--                              be declared on the variant's product (composite FKs)
--   product_variants.option_signature : canonical 'color=red;size=m', unique per product
--   products.specs JSONB : descriptive, non-filterable long-tail data
-- =============================================================================

CREATE TABLE categories (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_id    BIGINT      REFERENCES categories(id) ON DELETE RESTRICT,
    slug         TEXT        NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name         TEXT        NOT NULL,
    name_ar      TEXT,
    description  TEXT,
    position     INT         NOT NULL DEFAULT 0,
    is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (parent_id IS NULL OR parent_id <> id)
);
CREATE INDEX ix_categories_parent ON categories (parent_id);
CREATE TRIGGER trg_categories_updated_at BEFORE UPDATE ON categories
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
CREATE TABLE tax_categories (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code   TEXT NOT NULL UNIQUE CHECK (code ~ '^[a-z_]+$'),
    name   TEXT NOT NULL
);
INSERT INTO tax_categories (code, name) VALUES
    ('standard', 'Standard VAT'),
    ('exempt',   'VAT exempt');

-- -----------------------------------------------------------------------------
CREATE TABLE products (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug             TEXT        NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    title            TEXT        NOT NULL CHECK (length(title) BETWEEN 1 AND 250),
    title_ar         TEXT,
    description      TEXT,
    tax_category_id  BIGINT      NOT NULL REFERENCES tax_categories(id) ON DELETE RESTRICT,
    status           TEXT        NOT NULL DEFAULT 'draft'
                     CHECK (status IN ('draft', 'active', 'archived')),
    specs            JSONB       NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(specs) = 'object'),
    search_vector    TSVECTOR    GENERATED ALWAYS AS (
                         setweight(to_tsvector('simple'::regconfig, coalesce(title, '')),       'A') ||
                         setweight(to_tsvector('simple'::regconfig, coalesce(title_ar, '')),    'A') ||
                         setweight(to_tsvector('simple'::regconfig, coalesce(description, '')), 'B')
                     ) STORED,
    published_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'active' OR published_at IS NOT NULL)
);
CREATE INDEX ix_products_tax_category ON products (tax_category_id);
CREATE INDEX ix_products_active_published ON products (published_at DESC) WHERE status = 'active';
CREATE INDEX ix_products_search ON products USING gin (search_vector);
CREATE INDEX ix_products_title_trgm ON products USING gin (title gin_trgm_ops);
CREATE INDEX ix_products_specs ON products USING gin (specs jsonb_path_ops);
CREATE TRIGGER trg_products_updated_at BEFORE UPDATE ON products
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
CREATE TABLE product_categories (
    product_id   BIGINT NOT NULL REFERENCES products(id)   ON DELETE CASCADE,
    category_id  BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    position     INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (product_id, category_id)
);
-- Category listing pages: category -> products
CREATE INDEX ix_product_categories_category ON product_categories (category_id, product_id);

-- -----------------------------------------------------------------------------
CREATE TABLE attributes (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code      TEXT NOT NULL UNIQUE CHECK (code ~ '^[a-z][a-z0-9_]*$'),
    name      TEXT NOT NULL,
    name_ar   TEXT,
    position  INT  NOT NULL DEFAULT 0
);

CREATE TABLE attribute_values (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attribute_id  BIGINT NOT NULL REFERENCES attributes(id) ON DELETE RESTRICT,
    code          TEXT   NOT NULL CHECK (code ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    label         TEXT   NOT NULL,
    label_ar      TEXT,
    position      INT    NOT NULL DEFAULT 0,
    UNIQUE (attribute_id, code),
    UNIQUE (attribute_id, id)   -- target of composite FK from variant_attribute_values
);

-- Which axes a product varies on (T-shirt: color x size; mug: color)
CREATE TABLE product_attributes (
    product_id    BIGINT NOT NULL REFERENCES products(id)   ON DELETE CASCADE,
    attribute_id  BIGINT NOT NULL REFERENCES attributes(id) ON DELETE RESTRICT,
    position      INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (product_id, attribute_id)
);
CREATE INDEX ix_product_attributes_attribute ON product_attributes (attribute_id);

-- -----------------------------------------------------------------------------
CREATE TABLE product_variants (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id         BIGINT      NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    sku                TEXT        NOT NULL UNIQUE CHECK (sku ~ '^[A-Z0-9]+(-[A-Z0-9]+)*$'),
    barcode            TEXT        UNIQUE,
    title              TEXT        NOT NULL,          -- 'Red / M'
    option_signature   TEXT,                          -- trigger-maintained, NULL = no axes yet
    price_amount       BIGINT      NOT NULL CHECK (price_amount >= 0),          -- piasters, VAT-inclusive
    compare_at_amount  BIGINT      CHECK (compare_at_amount IS NULL OR compare_at_amount > price_amount),
    currency           TEXT        NOT NULL DEFAULT 'EGP' CHECK (currency ~ '^[A-Z]{3}$'),
    weight_grams       INT         CHECK (weight_grams >= 0),
    is_active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (product_id, id),   -- target of composite FK from variant_attribute_values
    -- No two variants of a product may share the same option combination.
    -- Deferred so multi-row inserts can pass through intermediate signatures.
    CONSTRAINT uq_variant_option_signature UNIQUE (product_id, option_signature)
        DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX ix_product_variants_product ON product_variants (product_id);
CREATE INDEX ix_product_variants_price_active ON product_variants (price_amount) WHERE is_active;
CREATE TRIGGER trg_product_variants_updated_at BEFORE UPDATE ON product_variants
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
CREATE TABLE variant_attribute_values (
    variant_id          BIGINT NOT NULL,
    product_id          BIGINT NOT NULL,
    attribute_id        BIGINT NOT NULL,
    attribute_value_id  BIGINT NOT NULL,
    PRIMARY KEY (variant_id, attribute_id),                         -- one value per axis
    FOREIGN KEY (product_id, variant_id)
        REFERENCES product_variants (product_id, id) ON DELETE CASCADE,
    FOREIGN KEY (product_id, attribute_id)                          -- axis declared on product
        REFERENCES product_attributes (product_id, attribute_id) ON DELETE RESTRICT,
    FOREIGN KEY (attribute_id, attribute_value_id)                  -- value belongs to axis
        REFERENCES attribute_values (attribute_id, id) ON DELETE RESTRICT
);
-- Facet filtering: "all variants that are red" / "size M"
CREATE INDEX ix_vav_value_variant ON variant_attribute_values (attribute_value_id, variant_id);
CREATE INDEX ix_vav_product_attribute ON variant_attribute_values (product_id, attribute_id);

-- Keep product_variants.option_signature in sync (canonical, sorted by attribute code)
CREATE FUNCTION refresh_variant_option_signature() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_variant_id BIGINT;
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_variant_id := OLD.variant_id;
    ELSE
        v_variant_id := NEW.variant_id;
    END IF;

    UPDATE product_variants v
       SET option_signature = (
               SELECT string_agg(a.code || '=' || av.code, ';' ORDER BY a.code)
                 FROM variant_attribute_values x
                 JOIN attributes       a  ON a.id  = x.attribute_id
                 JOIN attribute_values av ON av.id = x.attribute_value_id
                WHERE x.variant_id = v.id)
     WHERE v.id = v_variant_id;

    IF TG_OP = 'UPDATE' AND OLD.variant_id <> NEW.variant_id THEN
        UPDATE product_variants v
           SET option_signature = (
                   SELECT string_agg(a.code || '=' || av.code, ';' ORDER BY a.code)
                     FROM variant_attribute_values x
                     JOIN attributes       a  ON a.id  = x.attribute_id
                     JOIN attribute_values av ON av.id = x.attribute_value_id
                    WHERE x.variant_id = v.id)
         WHERE v.id = OLD.variant_id;
    END IF;
    RETURN NULL;
END $$;

CREATE TRIGGER trg_vav_option_signature
    AFTER INSERT OR UPDATE OR DELETE ON variant_attribute_values
    FOR EACH ROW EXECUTE FUNCTION refresh_variant_option_signature();

-- -----------------------------------------------------------------------------
CREATE TABLE product_media (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id  BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id  BIGINT      REFERENCES product_variants(id) ON DELETE SET NULL,
    url         TEXT        NOT NULL,
    alt_text    TEXT,
    position    INT         NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_product_media_product ON product_media (product_id, position);
CREATE INDEX ix_product_media_variant ON product_media (variant_id);
