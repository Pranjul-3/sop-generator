-- The AI summary covers the whole review discussion of an SOP (all threads), not one thread.
-- `comments_summary_count` = how many comments it covers; new comments make it outdated.
ALTER TABLE sop_thread DROP COLUMN summary;
ALTER TABLE sop_thread DROP COLUMN summary_comment_count;
ALTER TABLE saved_sop ADD COLUMN comments_summary TEXT;
ALTER TABLE saved_sop ADD COLUMN comments_summary_count INTEGER NOT NULL DEFAULT 0;
