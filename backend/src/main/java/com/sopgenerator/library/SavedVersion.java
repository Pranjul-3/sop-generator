package com.sopgenerator.library;

import java.time.Instant;

/**
 * Result of a save: the new version to send with the next save, and whether the SOP may be
 * submitted now (a rejected SOP only once it was changed).
 */
public record SavedVersion(long version, Instant updatedAt, boolean canSubmit) {}
