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
        Instant createdAt,
        Instant updatedAt) {}
