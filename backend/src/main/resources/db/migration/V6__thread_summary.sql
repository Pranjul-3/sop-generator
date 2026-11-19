-- AI summary of a long comment thread. `summary_comment_count` = how many comments the summary
-- covers; a new comment makes it outdated, and the next request summarises again.
ALTER TABLE sop_thread ADD COLUMN summary TEXT;
ALTER TABLE sop_thread ADD COLUMN summary_comment_count INTEGER NOT NULL DEFAULT 0;
