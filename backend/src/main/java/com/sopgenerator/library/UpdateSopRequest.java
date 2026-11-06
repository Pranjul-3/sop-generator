package com.sopgenerator.library;

import com.sopgenerator.domain.SopDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Saves edits. `version` must be the version the edits were based on. */
public record UpdateSopRequest(@NotNull @Valid SopDocument document, @Min(0) long version) {}
