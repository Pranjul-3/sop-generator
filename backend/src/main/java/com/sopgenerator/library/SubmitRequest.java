package com.sopgenerator.library;

import jakarta.validation.constraints.Min;

/** Submit for approval. `version` must be the version the user last saw. */
public record SubmitRequest(@Min(0) long version) {}
