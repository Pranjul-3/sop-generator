package com.sopgenerator.library;

import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A saved SOP with everything the review page needs.
 *
 * @param review      the approver's latest decision, or null before the first review
 * @param permissions what the current user may do (the web app shows buttons from this)
 * @param unansweredComments open threads still waiting for the owner's reply
 */
public record SavedSop(
        UUID id,
        long version,
        String task,
        SopDocument document,
        List<LearnSearchHit> sources,
        List<String> warnings,
        String ownerEmail,
        Visibility visibility,
        /** The current user owns it. */
        boolean mine,
        SopStatus status,
        Review review,
        Instant submittedAt,
        SopAccess.Permissions permissions,
        /** Open comment threads the owner has not replied to; the owner can submit again only at 0. */
        long unansweredComments,
        Instant createdAt,
        Instant updatedAt) {

    /** Approval note (may be empty) or rejection reason, who decided and when. */
    public record Review(String note, String reviewedBy, Instant reviewedAt) {}
}
