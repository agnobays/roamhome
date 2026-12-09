-- Milestone 1: Contact OTP, Private Evidence Vault, KYC & Landlord Authority Verification, Staff TOTP MFA

CREATE TABLE contact_verifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    channel VARCHAR(20) NOT NULL, -- EMAIL or MOBILE
    destination VARCHAR(255) NOT NULL,
    otp_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE evidence_documents (
    id UUID PRIMARY KEY,
    owner_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category VARCHAR(40) NOT NULL, -- IDENTITY_KYC, LANDLORD_AUTHORITY, ADDITIONAL_INFO, PROPERTY_L1, PROPERTY_L2
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_key VARCHAR(300) NOT NULL UNIQUE,
    sha256_checksum VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE landlord_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    entity_type VARCHAR(30) NOT NULL DEFAULT 'INDIVIDUAL', -- INDIVIDUAL, COMPANY, PROPERTY_MANAGER
    legal_entity_name VARCHAR(200),
    registration_number VARCHAR(100),
    authority_status VARCHAR(32) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, PENDING, VERIFIED, REJECTED
    payout_account_status VARCHAR(32) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, PENDING_PSP, VERIFIED
    payout_provider_ref VARCHAR(120),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE verification_cases (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    case_type VARCHAR(40) NOT NULL, -- TENANT_IDENTITY, LANDLORD_IDENTITY, LANDLORD_AUTHORITY, ADDITIONAL_INFO_REVIEW
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, MORE_INFO_REQUESTED, APPROVED, REJECTED
    document_type VARCHAR(60), -- SA_SMART_ID, SA_ID_BOOK, PASSPORT, TITLE_DEED, MANAGEMENT_MANDATE, OWNER_CONFIRMATION
    provider_name VARCHAR(60),
    provider_reference VARCHAR(120),
    liveness_status VARCHAR(32), -- NOT_REQUIRED, PASSED, MANUAL_REVIEW
    evidence_document_ids_json TEXT NOT NULL DEFAULT '[]',
    submission_note TEXT,
    reviewer_id UUID REFERENCES users(id),
    reviewer_note TEXT,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_mfa_secrets (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    base32_secret VARCHAR(128) NOT NULL,
    confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    confirmed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_verification_cases_status ON verification_cases(status, created_at ASC);
CREATE INDEX idx_verification_cases_user ON verification_cases(user_id, created_at DESC);
CREATE INDEX idx_evidence_owner ON evidence_documents(owner_user_id, created_at DESC);
