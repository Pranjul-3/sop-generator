-- Review comments: the approver starts a thread on one line (anchor) of a submitted SOP; the owner
-- and the approver reply. `quote` keeps the line's text as it was, in case the line moves later.
-- `awaiting_owner` is true while the newest comment is the approver's: the owner must reply before
-- submitting again (unless the approver resolved the thread).
CREATE TABLE sop_thread (
    id             UUID         PRIMARY KEY,
    sop_id         UUID         NOT NULL REFERENCES saved_sop (id) ON DELETE CASCADE,
    anchor         VARCHAR(100) NOT NULL,
    quote          VARCHAR(500) NOT NULL,
    resolved       BOOLEAN      NOT NULL DEFAULT FALSE,
    awaiting_owner BOOLEAN      NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX sop_thread_sop ON sop_thread (sop_id, created_at);

CREATE TABLE sop_comment (
    id          UUID         PRIMARY KEY,
    thread_id   UUID         NOT NULL REFERENCES sop_thread (id) ON DELETE CASCADE,
    author_id   VARCHAR(64)  NOT NULL,
    author_name VARCHAR(201) NOT NULL,
    from_owner  BOOLEAN      NOT NULL,
    body        TEXT         NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX sop_comment_thread ON sop_comment (thread_id, created_at);
