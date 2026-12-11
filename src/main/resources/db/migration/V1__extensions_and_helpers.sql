-- =============================================================================
-- V1: Extensions, shared domains, helper functions, sequences
-- Target: PostgreSQL 19 (uses native uuidv7()).
-- Conventions:
--   * Internal PKs : BIGINT GENERATED ALWAYS AS IDENTITY
--   * External IDs : public_id UUID DEFAULT uuidv7()  (time-ordered, non-enumerable)
--   * Money        : BIGINT minor units (piasters, 1 EGP = 100 pt), VAT-inclusive
--   * Statuses     : TEXT + CHECK (easier to evolve than ENUM)
--   * Timestamps   : TIMESTAMPTZ
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS citext;      -- case-insensitive email / promo codes
CREATE EXTENSION IF NOT EXISTS pg_trgm;     -- typo-tolerant product title search
CREATE EXTENSION IF NOT EXISTS btree_gist;  -- EXCLUDE constraints mixing = and && (tax rate windows)

-- Egyptian mobile number in canonical E.164 form.
-- Prefixes: 010 Vodafone, 011 e& (Etisalat), 012 Orange, 015 WE.
-- The application normalises user input (01012345678 / 00201012345678) to +201012345678.
CREATE DOMAIN eg_mobile AS TEXT
    CONSTRAINT eg_mobile_format CHECK (VALUE ~ '^\+201[0125][0-9]{8}$');

-- -----------------------------------------------------------------------------
-- Generic trigger: maintain updated_at
-- -----------------------------------------------------------------------------
CREATE FUNCTION set_updated_at() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END $$;

-- -----------------------------------------------------------------------------
-- Generic trigger: append-only ledgers (history, movements, transactions)
-- -----------------------------------------------------------------------------
CREATE FUNCTION forbid_mutation() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% is append-only: % is not allowed', TG_TABLE_NAME, TG_OP
        USING ERRCODE = 'integrity_constraint_violation';
END $$;

-- -----------------------------------------------------------------------------
-- Partition maintenance: create monthly RANGE partitions for a parent table.
-- Idempotent; intended to be called by a scheduled job (or pg_partman later).
-- Returns the number of partitions created.
-- -----------------------------------------------------------------------------
CREATE FUNCTION ensure_monthly_partitions(
    p_parent        regclass,
    p_months_back   INT DEFAULT 1,
    p_months_ahead  INT DEFAULT 6
) RETURNS INT
LANGUAGE plpgsql AS $$
DECLARE
    v_start   DATE := (date_trunc('month', now()) - make_interval(months => p_months_back))::date;
    v_from    DATE;
    v_to      DATE;
    v_name    TEXT;
    v_created INT := 0;
BEGIN
    FOR i IN 0 .. (p_months_back + p_months_ahead) LOOP
        v_from := (v_start + make_interval(months => i))::date;
        v_to   := (v_from + INTERVAL '1 month')::date;
        v_name := format('%s_%s', p_parent::text, to_char(v_from, 'YYYYMM'));
        IF to_regclass(v_name) IS NULL THEN
            EXECUTE format('CREATE TABLE %I PARTITION OF %s FOR VALUES FROM (%L) TO (%L)',
                           v_name, p_parent, v_from, v_to);
            v_created := v_created + 1;
        END IF;
    END LOOP;
    RETURN v_created;
END $$;

-- Human-readable order numbers: GO-2026-000123
CREATE SEQUENCE order_number_seq AS BIGINT START WITH 1 INCREMENT BY 1;
