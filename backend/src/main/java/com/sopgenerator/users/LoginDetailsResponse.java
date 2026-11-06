package com.sopgenerator.users;

/**
 * Sign-in details an admin can share with a user.
 *
 * @param username          the name to sign in with (the email)
 * @param temporaryPassword the current temporary password, or null when it is not available
 * @param passwordSet       true when the user has already chosen their own password
 */
public record LoginDetailsResponse(String username, String temporaryPassword, boolean passwordSet) {}
