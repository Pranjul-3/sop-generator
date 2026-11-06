-- Saved SOPs: one row per generated SOP. The document, sources and warnings are stored as JSON
-- text so the SOP structure can change without a migration for every field.
CREATE TABLE saved_sop (
    id            UUID         PRIMARY KEY,
    owner_id      VARCHAR(64)  NOT NULL,
    owner_email   VARCHAR(320) NOT NULL,
    sop_number    VARCHAR(20)  NOT NULL,
    sop_name      VARCHAR(200) NOT NULL,
    client_name   VARCHAR(200) NOT NULL,
    task          TEXT         NOT NULL,
    document_json TEXT         NOT NULL,
    sources_json  TEXT         NOT NULL,
    warnings_json TEXT         NOT NULL,
    version       BIGINT       NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX saved_sop_owner_updated ON saved_sop (owner_id, updated_at DESC);
CREATE INDEX saved_sop_updated ON saved_sop (updated_at DESC);
