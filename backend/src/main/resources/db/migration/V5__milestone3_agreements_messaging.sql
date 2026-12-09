-- Milestone 3: Versioned Digital Booking Agreements & Booking-Scoped Messaging

CREATE TABLE booking_agreements (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    agreement_type VARCHAR(30) NOT NULL DEFAULT 'INITIAL', -- INITIAL or EXTENSION_ADDENDUM
    version_number INT NOT NULL DEFAULT 1,
    terms_body TEXT NOT NULL,
    tenant_accepted_at TIMESTAMPTZ,
    landlord_accepted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE booking_messages (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    property_id UUID NOT NULL REFERENCES properties(id),
    sender_id UUID NOT NULL REFERENCES users(id),
    sender_name VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_agreements_booking ON booking_agreements(booking_id, version_number DESC);
CREATE INDEX idx_messages_booking ON booking_messages(booking_id, created_at ASC);
