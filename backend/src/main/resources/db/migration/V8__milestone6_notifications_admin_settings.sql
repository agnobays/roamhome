-- Milestone 6: Multi-Channel Notification Outbox, Preferences, Safety Case Triage & Admin Platform Settings

CREATE TABLE app_notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    event_type VARCHAR(60) NOT NULL,
    channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP', -- IN_APP, EMAIL, SMS, WHATSAPP, PUSH
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    delivery_status VARCHAR(24) NOT NULL DEFAULT 'SENT', -- PENDING, SENT, DISPATCHED, READ, FAILED
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE notification_preferences (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sms_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    whatsapp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Safety Centre Case Management triage & resolution fields
ALTER TABLE safety_cases
    ADD COLUMN assigned_to_user_id UUID REFERENCES users(id),
    ADD COLUMN resolution_notes TEXT,
    ADD COLUMN resolved_at TIMESTAMPTZ;

CREATE INDEX idx_notifications_user ON app_notifications(user_id, created_at DESC);
CREATE INDEX idx_safety_cases_status_severity ON safety_cases(status, severity, created_at DESC);
