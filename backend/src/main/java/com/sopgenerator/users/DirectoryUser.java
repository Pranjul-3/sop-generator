package com.sopgenerator.users;

import java.time.Instant;

/** A user as stored in the login server, before app-specific flags are added. */
public record DirectoryUser(
        String id, String email, String firstName, String lastName, boolean mustChangePassword, Instant createdAt) {}
