package com.sopgenerator.library;

import jakarta.validation.constraints.NotNull;

/** Body of PATCH /api/v1/sops/{id}/visibility. */
public record VisibilityRequest(@NotNull Visibility visibility) {}
