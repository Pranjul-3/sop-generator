package com.sopgenerator.library;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A review comment thread, oldest comment first.
 *
 * @param anchor        the line it is about: a section key, optionally with item indexes (e.g. "procedure:0:2")
 * @param quote         that line's text when the thread was started
 * @param awaitingOwner the owner has not replied to the newest comment yet
 */
public record CommentThread(
        UUID id, String anchor, String quote, boolean resolved, boolean awaitingOwner, Instant createdAt,
        List<Comment> comments) {

    public record Comment(UUID id, String authorName, boolean fromOwner, String body, Instant createdAt) {}
}
