-- Milestone 2: Availability Calendar Blocks, Level 2 Physical Safety Inspections, Saved Favorites

CREATE TABLE property_availability_blocks (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(200),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_block_dates CHECK (end_date > start_date)
);

CREATE TABLE property_inspections (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    inspection_level VARCHAR(30) NOT NULL, -- LEVEL1_DIGITAL or LEVEL2_PHYSICAL
    inspector_id UUID NOT NULL REFERENCES users(id),
    inspected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    checklist_json TEXT NOT NULL,
    evidence_document_ids_json TEXT NOT NULL DEFAULT '[]',
    outcome VARCHAR(20) NOT NULL, -- PASSED, FAILED, CONDITIONAL
    limitations TEXT,
    reinspection_due_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE saved_properties (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, property_id)
);

CREATE INDEX idx_avail_blocks_property ON property_availability_blocks(property_id, start_date, end_date);
CREATE INDEX idx_inspections_property ON property_inspections(property_id, inspected_at DESC);
