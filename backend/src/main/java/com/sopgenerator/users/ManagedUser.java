package com.sopgenerator.users;

import java.time.Instant;

/** A user as shown on the Users page. */
public record ManagedUser(
        String id,
        String email,
        String firstName,
        String lastName,
        boolean admin,
        boolean external,
        boolean mustChangePassword,
        Instant createdAt) {}
