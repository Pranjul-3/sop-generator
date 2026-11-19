package com.sopgenerator.api.dto;

import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import java.util.List;
import java.util.UUID;
import com.sopgenerator.library.Visibility;

/**
 * The generated SOP (already saved as a draft), the sources it was based on, and warnings
 * (for example, possibly sensitive data) that the user should review before exporting.
 *
 * @param id      ID of the saved SOP; open it with GET /api/v1/sops/{id}
 * @param version current version; send it back when saving edits
 */
public record GenerateSopResponse(
        UUID id, long version, SopDocument document, List<LearnSearchHit> sources, List<String> warnings,
        Visibility visibility) {}
