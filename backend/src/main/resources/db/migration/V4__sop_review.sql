-- Approval workflow and unique SOP names per owner. Existing SOPs are removed (agreed: they predate
-- the workflow and would otherwise appear approved or downloadable).
DELETE FROM saved_sop;

-- DRAFT -> SUBMITTED -> APPROVED, or SUBMITTED -> REJECTED -> (edited) -> SUBMITTED.
ALTER TABLE saved_sop ADD COLUMN status VARCHAR(10) NOT NULL DEFAULT 'DRAFT';
ALTER TABLE saved_sop ADD CONSTRAINT saved_sop_status_check
    CHECK (status IN ('DRAFT', 'SUBMITTED', 'REJECTED', 'APPROVED'));

-- The SOP name as compared for uniqueness: trimmed, single spaces, lower case (see SopNames).
ALTER TABLE saved_sop ADD COLUMN name_key VARCHAR(200) NOT NULL;
CREATE UNIQUE INDEX saved_sop_owner_name ON saved_sop (owner_id, name_key);

-- The approver's latest decision: approval note (optional) or rejection reason (required).
ALTER TABLE saved_sop ADD COLUMN review_note TEXT;
ALTER TABLE saved_sop ADD COLUMN reviewed_by VARCHAR(201);
ALTER TABLE saved_sop ADD COLUMN reviewed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE saved_sop ADD COLUMN submitted_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX saved_sop_status_updated ON saved_sop (status, updated_at DESC);
