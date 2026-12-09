-- Milestone 4: SA Payment Service Provider Integration, Subscriptions, Signed Webhooks & Double-Entry Ledger
-- Regulatory Caution (PRD Section 9): No customer-funds wallet tables exist; all payments use hosted PSP checkout.

CREATE TABLE subscriptions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    plan_code VARCHAR(64) NOT NULL,
    audience VARCHAR(20) NOT NULL,
    monthly_price_cents BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, PAST_DUE, CANCELLED
    provider_subscription_ref VARCHAR(120),
    current_period_start TIMESTAMPTZ NOT NULL,
    current_period_end TIMESTAMPTZ NOT NULL,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    provider_name VARCHAR(60) NOT NULL,
    provider_reference VARCHAR(120) UNIQUE,
    payer_user_id UUID NOT NULL REFERENCES users(id),
    booking_id UUID REFERENCES bookings(id),
    subscription_id UUID REFERENCES subscriptions(id),
    payment_type VARCHAR(30) NOT NULL, -- ACCOMMODATION, MEMBERSHIP, REFUND
    amount_cents BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    status VARCHAR(30) NOT NULL, -- INTENT, AUTHORIZED, CAPTURED, FAILED, REFUNDED
    checkout_url VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE psp_webhook_events (
    id UUID PRIMARY KEY,
    provider_event_id VARCHAR(160) NOT NULL UNIQUE,
    event_type VARCHAR(80) NOT NULL,
    signature_verified BOOLEAN NOT NULL,
    payload_json TEXT NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    transaction_id UUID NOT NULL REFERENCES payment_transactions(id),
    account_code VARCHAR(60) NOT NULL, -- PSP_CLEARING, LANDLORD_PAYABLE, PLATFORM_FEE_REVENUE, CLEANING_PAYABLE, SUBSCRIPTION_REVENUE
    entry_type VARCHAR(10) NOT NULL,   -- DEBIT or CREDIT
    amount_cents BIGINT NOT NULL CHECK (amount_cents >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    reference_id VARCHAR(120),
    memo VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_subscriptions_user ON subscriptions(user_id, status);
CREATE INDEX idx_payments_payer ON payment_transactions(payer_user_id, created_at DESC);
CREATE INDEX idx_ledger_tx ON ledger_entries(transaction_id);
