package com.sopgenerator.library;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of the saved SOP list.
 *
 * @param mine the current user owns it (only owners may edit or delete)
 * @param task the task description, cut to {@link #TASK_PREVIEW_LENGTH} characters (shown on hover)
 */
public record SavedSopSummary(
        UUID id, String sopNumber, String sopName, String clientName, String task, String ownerEmail,
        Visibility visibility, boolean mine, Instant createdAt, Instant updatedAt) {

    public static final int TASK_PREVIEW_LENGTH = 300;

    /** The task, shortened for the list. */
    public static String preview(String task) {
        String text = task == null ? "" : task.strip();
        return text.length() <= TASK_PREVIEW_LENGTH ? text : text.substring(0, TASK_PREVIEW_LENGTH).strip() + "…";
    }
}
