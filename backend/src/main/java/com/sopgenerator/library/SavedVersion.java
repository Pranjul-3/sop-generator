package com.sopgenerator.library;

import java.time.Instant;

/** Result of a save: the new version to send with the next save. */
public record SavedVersion(long version, Instant updatedAt) {}
