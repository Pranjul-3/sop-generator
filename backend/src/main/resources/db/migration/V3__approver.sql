-- The single approver: name and designation are printed on approved SOPs.
-- The unique index on a constant allows at most one row, even with concurrent requests.
CREATE TABLE approver (
    user_id     VARCHAR(64)  PRIMARY KEY,
    email       VARCHAR(320) NOT NULL,
    full_name   VARCHAR(201) NOT NULL,
    designation VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE UNIQUE INDEX approver_single ON approver ((true));
