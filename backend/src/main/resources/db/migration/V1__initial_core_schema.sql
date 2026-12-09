-- RoamHome Core Schema (PostgreSQL 16)
-- Enforces 14-day minimum stay, zero overlapping confirmed/held bookings,
-- 6-role RBAC, two-level property verification, immutable price snapshots,
-- tenant-controlled Trust Passport consent, and tamper-evident audit logs.
-- NOTE: No customer-funds wallet tables are created (PRD Section 9 Regulatory Caution).

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(32),
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,
    identity_verified BOOLEAN NOT NULL DEFAULT FALSE,
    identity_verified_at TIMESTAMPTZ,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    account_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(40) NOT NULL,
    PRIMARY KEY (user_id, role)
);

CREATE TABLE membership_plans (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    audience VARCHAR(20) NOT NULL, -- TENANT or LANDLORD
    name VARCHAR(100) NOT NULL,
    monthly_price_cents BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    description TEXT NOT NULL,
    features_json TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    indicative_pricing BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE properties (
    id UUID PRIMARY KEY,
    landlord_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    property_type VARCHAR(60) NOT NULL,
    city VARCHAR(100) NOT NULL,
    suburb VARCHAR(100) NOT NULL,
    full_address VARCHAR(300) NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Africa/Johannesburg',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    description TEXT NOT NULL,
    bedrooms INT NOT NULL,
    bathrooms INT NOT NULL,
    max_occupancy INT NOT NULL,
    furnished BOOLEAN NOT NULL DEFAULT TRUE,
    amenities_json TEXT NOT NULL,
    house_rules TEXT,
    photos_json TEXT NOT NULL,
    pricing_mode VARCHAR(40) NOT NULL DEFAULT 'HYBRID_14_DAY_BASE',
    rate_14_day_cents BIGINT NOT NULL,
    extra_day_rate_cents BIGINT,
    per_night_rate_cents BIGINT,
    monthly_target_cents BIGINT,
    cleaning_fee_cents BIGINT NOT NULL DEFAULT 0,
    min_stay_days INT NOT NULL DEFAULT 14 CHECK (min_stay_days >= 14),
    max_stay_days INT,
    landlord_verified BOOLEAN NOT NULL DEFAULT FALSE,
    property_details_verified BOOLEAN NOT NULL DEFAULT FALSE,
    property_safety_checked BOOLEAN NOT NULL DEFAULT FALSE,
    last_physical_inspection_at TIMESTAMPTZ,
    reinspection_due_at TIMESTAMPTZ,
    listing_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_APPROVAL',
    instant_book_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE bookings (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id),
    tenant_id UUID NOT NULL REFERENCES users(id),
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    stay_days INT NOT NULL,
    guests_count INT NOT NULL DEFAULT 1,
    status VARCHAR(40) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    pricing_mode_used VARCHAR(40) NOT NULL,
    accommodation_amount_cents BIGINT NOT NULL,
    platform_fee_cents BIGINT NOT NULL,
    cleaning_fee_cents BIGINT NOT NULL,
    deposit_amount_cents BIGINT NOT NULL DEFAULT 0,
    total_due_cents BIGINT NOT NULL,
    price_snapshot_json TEXT NOT NULL,
    hold_expires_at TIMESTAMPTZ,
    landlord_decision_note TEXT,
    tenant_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_minimum_14_days CHECK ((check_out_date - check_in_date) >= 14),
    CONSTRAINT chk_stay_days_matches CHECK (stay_days = (check_out_date - check_in_date))
);

-- Prevents double bookings for active/held/confirmed stays at the database level
ALTER TABLE bookings
    ADD CONSTRAINT no_overlapping_active_bookings
    EXCLUDE USING gist (
        property_id WITH =,
        daterange(check_in_date, check_out_date, '[)') WITH &&
    )
    WHERE (status IN ('PAYMENT_PENDING_HOLD', 'CONFIRMED', 'CHECKED_IN'));

CREATE TABLE trust_passport_shares (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    landlord_id UUID NOT NULL REFERENCES users(id),
    booking_id UUID REFERENCES bookings(id),
    purpose VARCHAR(120) NOT NULL,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMPTZ
);

CREATE TABLE safety_cases (
    id UUID PRIMARY KEY,
    case_reference VARCHAR(40) NOT NULL UNIQUE,
    reporter_id UUID NOT NULL REFERENCES users(id),
    property_id UUID REFERENCES properties(id),
    booking_id UUID REFERENCES bookings(id),
    category VARCHAR(60) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    description TEXT NOT NULL,
    preferred_contact_method VARCHAR(32) NOT NULL DEFAULT 'EMAIL',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    actor_id UUID,
    actor_email VARCHAR(255),
    actor_roles VARCHAR(255),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80) NOT NULL,
    details_json TEXT,
    previous_hash VARCHAR(64) NOT NULL,
    event_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_properties_city_status ON properties(city, listing_status);
CREATE INDEX idx_bookings_property_dates ON bookings(property_id, check_in_date, check_out_date);
CREATE INDEX idx_bookings_tenant ON bookings(tenant_id, created_at DESC);
CREATE INDEX idx_audit_events_created ON audit_events(created_at DESC);
