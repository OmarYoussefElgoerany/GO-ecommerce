-- =============================================================================
-- V4: Tax rates (time-versioned, non-overlapping) and promotions
--
-- Prices are VAT-inclusive (Egyptian consumer law). VAT is *extracted*:
--     tax = round(gross * rate / (1 + rate))
-- Rates are never edited in place: close the current window (valid_to) and
-- insert a new row. Orders snapshot the rate, so history is unaffected.
-- =============================================================================

CREATE TABLE tax_rates (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tax_category_id  BIGINT        NOT NULL REFERENCES tax_categories(id) ON DELETE RESTRICT,
    country_code     TEXT          NOT NULL DEFAULT 'EG' CHECK (country_code ~ '^[A-Z]{2}$'),
    name             TEXT          NOT NULL,
    rate             NUMERIC(7,6)  NOT NULL CHECK (rate >= 0 AND rate < 1),
    valid_from       TIMESTAMPTZ   NOT NULL,
    valid_to         TIMESTAMPTZ   CHECK (valid_to IS NULL OR valid_to > valid_from),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- No two active rates for the same category/country at the same instant
    CONSTRAINT ex_tax_rates_no_overlap EXCLUDE USING gist (
        tax_category_id WITH =,
        country_code    WITH =,
        tstzrange(valid_from, valid_to, '[)') WITH &&
    )
);
CREATE INDEX ix_tax_rates_category ON tax_rates (tax_category_id, country_code, valid_from DESC);

-- Egyptian VAT: 14% standard since 2017-07-01 (Law 67/2016); 0% for exempt goods.
INSERT INTO tax_rates (tax_category_id, country_code, name, rate, valid_from)
SELECT id, 'EG', 'Egypt VAT 14%', 0.140000, TIMESTAMPTZ '2017-07-01 00:00:00+02'
  FROM tax_categories WHERE code = 'standard';
INSERT INTO tax_rates (tax_category_id, country_code, name, rate, valid_from)
SELECT id, 'EG', 'VAT exempt', 0.000000, TIMESTAMPTZ '2017-07-01 00:00:00+02'
  FROM tax_categories WHERE code = 'exempt';

-- -----------------------------------------------------------------------------
-- value semantics by type:
--   percentage    -> basis points (1000 = 10.00%)
--   fixed_amount  -> piasters
--   free_shipping -> 0
CREATE TABLE promotions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code                 CITEXT      NOT NULL UNIQUE CHECK (code ~ '^[A-Za-z0-9_-]{3,40}$'),
    description          TEXT,
    type                 TEXT        NOT NULL CHECK (type IN ('percentage', 'fixed_amount', 'free_shipping')),
    value                BIGINT      NOT NULL CHECK (value >= 0),
    min_subtotal_amount  BIGINT      NOT NULL DEFAULT 0 CHECK (min_subtotal_amount >= 0),
    starts_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at              TIMESTAMPTZ CHECK (ends_at IS NULL OR ends_at > starts_at),
    usage_limit          INT         CHECK (usage_limit IS NULL OR usage_limit > 0),
    per_user_limit       INT         NOT NULL DEFAULT 1 CHECK (per_user_limit > 0),
    times_used           INT         NOT NULL DEFAULT 0 CHECK (times_used >= 0),
    is_active            BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (usage_limit IS NULL OR times_used <= usage_limit),
    CHECK (type <> 'percentage'    OR value BETWEEN 1 AND 10000),
    CHECK (type <> 'free_shipping' OR value = 0)
);
CREATE INDEX ix_promotions_active_window ON promotions (starts_at, ends_at) WHERE is_active;
CREATE TRIGGER trg_promotions_updated_at BEFORE UPDATE ON promotions
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
-- promotion_redemptions is created in V7 (depends on orders).
