package com.sopgenerator.users;

import java.time.Instant;

/** A user as shown on the Users page. `designation` is set for the approver only. */
public record ManagedUser(
        String id,
        String email,
        String firstName,
        String lastName,
        UserRole role,
        String designation,
        boolean external,
        boolean mustChangePassword,
        Instant createdAt) {}
