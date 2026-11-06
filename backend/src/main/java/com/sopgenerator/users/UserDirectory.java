package com.sopgenerator.users;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Account storage in the login server (Keycloak now; could be another directory later). */
public interface UserDirectory {

    /**
     * Users whose name, email or username contains `search` (all users when blank),
     * ordered by the directory, skipping `first` and returning at most `max`.
     */
    DirectoryPage searchUsers(String search, int first, int max);

    /** IDs of users that have the given role. */
    Set<String> userIdsWithRole(String role);

    /** Creates an enabled user whose password must be changed at first sign-in. Returns the new ID. */
    String createUser(String email, String firstName, String lastName, String temporaryPassword);

    void assignRoles(String userId, List<String> roles);

    void deleteUser(String userId);

    /** One user, or USER_NOT_FOUND. */
    DirectoryUser getUser(String userId);

    /** Replaces the password with a temporary one that must be changed at the next sign-in. */
    void setTemporaryPassword(String userId, String temporaryPassword);

    /**
     * Stores a short note on the user's current password. The note is removed automatically
     * when the password is replaced (e.g. when the user chooses their own).
     */
    void setPasswordNote(String userId, String note);

    /** The note on the user's current password, if any. */
    Optional<String> passwordNote(String userId);
}
