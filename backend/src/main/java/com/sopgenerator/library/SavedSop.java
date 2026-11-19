package com.sopgenerator.library;

import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A saved SOP with everything the review page needs. */
public record SavedSop(
        UUID id,
        long version,
        String task,
        SopDocument document,
        List<LearnSearchHit> sources,
        List<String> warnings,
        String ownerEmail,
        Visibility visibility,
        /** The current user owns it: may edit, delete and change visibility. Others may only view. */
        boolean mine,
        Instant createdAt,
        Instant updatedAt) {}
