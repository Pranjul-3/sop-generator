-- After a rejection the owner can submit again only once the SOP was actually changed.
ALTER TABLE saved_sop ADD COLUMN changed_since_review BOOLEAN NOT NULL DEFAULT FALSE;
