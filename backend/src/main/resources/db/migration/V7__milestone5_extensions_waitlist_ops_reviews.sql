-- Milestone 5: Stay Extensions, Priority Waitlist, Condition Reports, Maintenance, Two-Way Reviews, Trust Passport Challenges

CREATE TABLE booking_extensions (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    requested_new_checkout DATE NOT NULL,
    extra_days INT NOT NULL CHECK (extra_days >= 1),
    added_accommodation_cents BIGINT NOT NULL,
    added_platform_fee_cents BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, DECLINED
    landlord_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at TIMESTAMPTZ
);

CREATE TABLE waitlist_entries (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    desired_check_in DATE NOT NULL,
    desired_duration_days INT NOT NULL CHECK (desired_duration_days >= 14),
    occupancy INT NOT NULL DEFAULT 1,
    contact_preference VARCHAR(30) NOT NULL DEFAULT 'EMAIL',
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, NOTIFIED, LEFT
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE condition_reports (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    property_id UUID NOT NULL REFERENCES properties(id),
    report_type VARCHAR(20) NOT NULL, -- CHECK_IN or CHECK_OUT
    rooms_json TEXT NOT NULL,
    damage_allegations_json TEXT NOT NULL DEFAULT '[]',
    confirmed_findings_json TEXT NOT NULL DEFAULT '[]',
    tenant_acknowledged_at TIMESTAMPTZ,
    landlord_acknowledged_at TIMESTAMPTZ,
    disagreement_note TEXT,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE maintenance_requests (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id),
    booking_id UUID REFERENCES bookings(id),
    requester_id UUID NOT NULL REFERENCES users(id),
    category VARCHAR(60) NOT NULL,
    urgency VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    description TEXT NOT NULL,
    preferred_access_times VARCHAR(200),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN', -- OPEN, APPROVED, IN_PROGRESS, RESOLVED, REOPENED, REJECTED
    contractor_name VARCHAR(150),
    estimated_cost_cents BIGINT,
    final_cost_cents BIGINT,
    resolution_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE reviews (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    property_id UUID NOT NULL REFERENCES properties(id),
    reviewer_id UUID NOT NULL REFERENCES users(id),
    reviewee_id UUID NOT NULL REFERENCES users(id),
    review_direction VARCHAR(30) NOT NULL, -- TENANT_TO_PROPERTY or LANDLORD_TO_TENANT
    overall_rating INT NOT NULL CHECK (overall_rating BETWEEN 1 AND 5),
    ratings_breakdown_json TEXT NOT NULL DEFAULT '{}',
    comment TEXT NOT NULL,
    public_response TEXT,
    moderation_status VARCHAR(24) NOT NULL DEFAULT 'PUBLISHED', -- PUBLISHED, FLAGGED, HIDDEN
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (booking_id, review_direction)
);

CREATE TABLE trust_passport_corrections (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    field_reference VARCHAR(120) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN', -- OPEN, UNDER_REVIEW, RESOLVED
    resolution_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
