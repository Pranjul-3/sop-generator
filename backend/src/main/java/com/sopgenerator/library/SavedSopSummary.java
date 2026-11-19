package com.sopgenerator.library;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of the saved SOP list.
 *
 * @param mine        the current user owns it (only owners may edit or delete)
 * @param task        the task description, cut to {@link #TASK_PREVIEW_LENGTH} characters
 * @param review      the approver's latest decision (reason or note, who, when), or null
 * @param comments    review comment counts, or null when the user does not see comments
 * @param permissions what the current user may do (the list shows actions from this)
 */
public record SavedSopSummary(
        UUID id, String sopNumber, String sopName, String clientName, String task, String ownerEmail,
        Visibility visibility, SopStatus status, boolean mine, SavedSop.Review review, Instant submittedAt,
        CommentCounts comments, SopAccess.Permissions permissions, Instant createdAt, Instant updatedAt) {

    /** Threads on the SOP: all, still open, and open ones waiting for the owner's reply. */
    public record CommentCounts(long total, long open, long awaitingOwner) {
        public static final CommentCounts NONE = new CommentCounts(0, 0, 0);
    }

    public static final int TASK_PREVIEW_LENGTH = 300;

    /** The task, shortened for the list. */
    public static String preview(String task) {
        String text = task == null ? "" : task.strip();
        return text.length() <= TASK_PREVIEW_LENGTH ? text : text.substring(0, TASK_PREVIEW_LENGTH).strip() + "…";
    }
}
