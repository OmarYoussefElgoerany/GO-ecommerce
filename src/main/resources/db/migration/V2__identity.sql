-- =============================================================================
-- V2: Identity — users, addresses, Egyptian governorates (reference data)
-- =============================================================================

CREATE TABLE governorates (
    code     TEXT PRIMARY KEY CHECK (code ~ '^[a-z_]+$'),
    name_en  TEXT NOT NULL UNIQUE,
    name_ar  TEXT NOT NULL UNIQUE
);

INSERT INTO governorates (code, name_en, name_ar) VALUES
    ('alexandria',     'Alexandria',     'الإسكندرية'),
    ('aswan',          'Aswan',          'أسوان'),
    ('asyut',          'Asyut',          'أسيوط'),
    ('beheira',        'Beheira',        'البحيرة'),
    ('beni_suef',      'Beni Suef',      'بني سويف'),
    ('cairo',          'Cairo',          'القاهرة'),
    ('dakahlia',       'Dakahlia',       'الدقهلية'),
    ('damietta',       'Damietta',       'دمياط'),
    ('faiyum',         'Faiyum',         'الفيوم'),
    ('gharbia',        'Gharbia',        'الغربية'),
    ('giza',           'Giza',           'الجيزة'),
    ('ismailia',       'Ismailia',       'الإسماعيلية'),
    ('kafr_el_sheikh', 'Kafr El Sheikh', 'كفر الشيخ'),
    ('luxor',          'Luxor',          'الأقصر'),
    ('matrouh',        'Matrouh',        'مطروح'),
    ('minya',          'Minya',          'المنيا'),
    ('monufia',        'Monufia',        'المنوفية'),
    ('new_valley',     'New Valley',     'الوادي الجديد'),
    ('north_sinai',    'North Sinai',    'شمال سيناء'),
    ('port_said',      'Port Said',      'بورسعيد'),
    ('qalyubia',       'Qalyubia',       'القليوبية'),
    ('qena',           'Qena',           'قنا'),
    ('red_sea',        'Red Sea',        'البحر الأحمر'),
    ('sharqia',        'Sharqia',        'الشرقية'),
    ('sohag',          'Sohag',          'سوهاج'),
    ('south_sinai',    'South Sinai',    'جنوب سيناء'),
    ('suez',           'Suez',           'السويس');

-- -----------------------------------------------------------------------------
CREATE TABLE users (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id          UUID        NOT NULL DEFAULT uuidv7() UNIQUE,
    email              CITEXT      NOT NULL UNIQUE
                       CHECK (length(email) <= 254 AND email ~ '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    phone              eg_mobile   UNIQUE,
    password_hash      TEXT        NOT NULL,
    first_name         TEXT        NOT NULL CHECK (length(first_name) BETWEEN 1 AND 100),
    last_name          TEXT        NOT NULL CHECK (length(last_name)  BETWEEN 1 AND 100),
    status             TEXT        NOT NULL DEFAULT 'pending_verification'
                       CHECK (status IN ('pending_verification', 'active', 'suspended', 'deleted')),
    email_verified_at  TIMESTAMPTZ,
    phone_verified_at  TIMESTAMPTZ,
    last_login_at      TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- -----------------------------------------------------------------------------
-- Address book (mutable). Orders snapshot the address as JSONB at checkout.
CREATE TABLE user_addresses (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id           BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label             TEXT        CHECK (length(label) <= 50),           -- 'Home', 'Work'
    recipient_name    TEXT        NOT NULL CHECK (length(recipient_name) BETWEEN 1 AND 200),
    phone             eg_mobile   NOT NULL,
    governorate_code  TEXT        NOT NULL REFERENCES governorates(code),
    city              TEXT        NOT NULL,                               -- e.g. Nasr City
    district          TEXT,                                               -- e.g. 8th District
    street            TEXT        NOT NULL,
    building          TEXT        NOT NULL,
    floor             TEXT,
    apartment         TEXT,
    landmark          TEXT,
    postal_code       TEXT        CHECK (postal_code ~ '^[0-9]{5}$'),
    is_default        BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_user_addresses_user ON user_addresses (user_id);
CREATE INDEX ix_user_addresses_governorate ON user_addresses (governorate_code);
-- At most one default address per user
CREATE UNIQUE INDEX ux_user_addresses_default ON user_addresses (user_id) WHERE is_default;
CREATE TRIGGER trg_user_addresses_updated_at BEFORE UPDATE ON user_addresses
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
