-- Public / private SOPs.
--   visibility      PUBLIC or PRIVATE (new SOPs are PRIVATE)
--   owner_is_admin  whether the owner was an admin when the SOP was created; admin-owned public
--                   SOPs are shared with admins only, author-owned public SOPs with everyone.
ALTER TABLE saved_sop ADD COLUMN visibility VARCHAR(10) NOT NULL DEFAULT 'PRIVATE';
ALTER TABLE saved_sop ADD COLUMN owner_is_admin BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE saved_sop ADD CONSTRAINT saved_sop_visibility_check CHECK (visibility IN ('PUBLIC', 'PRIVATE'));
CREATE INDEX saved_sop_shared ON saved_sop (visibility, owner_is_admin, updated_at DESC);
