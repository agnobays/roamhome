-- Spec v1.0 Completion: Configurable Platform Settings, Registration Terms, Alternative Date Proposals, Safety Evidence

CREATE TABLE platform_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    updated_by UUID REFERENCES users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE users
    ADD COLUMN terms_accepted_at TIMESTAMPTZ;

ALTER TABLE bookings
    ADD COLUMN proposed_check_in_date DATE,
    ADD COLUMN proposed_check_out_date DATE;

ALTER TABLE safety_cases
    ADD COLUMN evidence_document_ids_json TEXT NOT NULL DEFAULT '[]';
