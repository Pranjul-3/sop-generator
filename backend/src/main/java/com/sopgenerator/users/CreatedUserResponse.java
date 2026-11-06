package com.sopgenerator.users;

/** Returned once when a user is created. The temporary password is never stored or shown again. */
public record CreatedUserResponse(ManagedUser user, String temporaryPassword) {}
