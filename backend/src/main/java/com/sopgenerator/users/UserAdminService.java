package com.sopgenerator.users;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Lists, adds and removes the people who may use the app. */
@Service
public class UserAdminService {

    private static final Logger log = LoggerFactory.getLogger(UserAdminService.class);

    private final UserDirectory directory;
    private final UsersProperties properties;
    private final TemporaryPasswordGenerator passwordGenerator;
    private final TemporaryPasswordVault vault;

    public UserAdminService(UserDirectory directory, UsersProperties properties,
                            TemporaryPasswordGenerator passwordGenerator, TemporaryPasswordVault vault) {
        this.directory = directory;
        this.properties = properties;
        this.passwordGenerator = passwordGenerator;
        this.vault = vault;
    }

    /**
     * One page of users matching `search` (name or email). The frontend loads up to its
     * client-mode limit in one call and searches locally; above that it calls this per page.
     */
    public UserPage findUsers(String search, int page, int size) {
        DirectoryPage result = directory.searchUsers(search, page * size, size);
        Set<String> admins = directory.userIdsWithRole(properties.adminRole());
        List<ManagedUser> items = result.users().stream()
                .map(user -> toManaged(user, admins.contains(user.id())))
                .toList();
        return new UserPage(items, result.total(), page, size);
    }

    public CreatedUserResponse addUser(NewUserRequest request, String requestedBy) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String password = passwordGenerator.generate();
        String id = directory.createUser(email, request.firstName().strip(), request.lastName().strip(), password);
        List<String> roles = request.admin()
                ? List.of(properties.authorRole(), properties.adminRole())
                : List.of(properties.authorRole());
        directory.assignRoles(id, roles);
        rememberTemporaryPassword(id, password);
        log.info("User {} added by {} (admin={})", email, requestedBy, request.admin());
        DirectoryUser created = new DirectoryUser(id, email, request.firstName().strip(), request.lastName().strip(),
                true, java.time.Instant.now());
        return new CreatedUserResponse(toManaged(created, request.admin()), password);
    }

    public void deleteUser(String userId, String requestedById, String requestedBy) {
        if (userId.equals(requestedById)) {
            throw new AppException(ErrorCode.CANNOT_DELETE_SELF, "Self-delete attempt by " + requestedBy);
        }
        directory.deleteUser(userId);
        log.info("User {} deleted by {}", userId, requestedBy);
    }

    /**
     * Sign-in details for a user. The temporary password is shown only until the user chooses
     * their own; after that only the username is returned.
     */
    public LoginDetailsResponse loginDetails(String userId) {
        DirectoryUser user = directory.getUser(userId);
        if (!user.mustChangePassword()) {
            return new LoginDetailsResponse(user.email(), null, true);
        }
        String password = directory.passwordNote(userId).flatMap(vault::open).orElse(null);
        return new LoginDetailsResponse(user.email(), password, false);
    }

    /** Replaces the user's password with a new temporary one and returns the new details. */
    public LoginDetailsResponse resetPassword(String userId, String requestedById, String requestedBy) {
        if (userId.equals(requestedById)) {
            throw new AppException(ErrorCode.CANNOT_RESET_SELF, "Self-reset attempt by " + requestedBy);
        }
        DirectoryUser user = directory.getUser(userId);
        String password = passwordGenerator.generate();
        directory.setTemporaryPassword(userId, password);
        rememberTemporaryPassword(userId, password);
        log.info("Temporary password reset for {} by {}", user.email(), requestedBy);
        return new LoginDetailsResponse(user.email(), password, false);
    }

    /** Best effort: the user can still sign in if the note cannot be saved; it just cannot be shown again. */
    private void rememberTemporaryPassword(String userId, String password) {
        try {
            directory.setPasswordNote(userId, vault.seal(password));
        } catch (RuntimeException ex) {
            log.warn("Could not store the temporary password note for {}: {}", userId, ex.getMessage());
        }
    }

    private ManagedUser toManaged(DirectoryUser user, boolean admin) {
        return new ManagedUser(user.id(), user.email(), user.firstName(), user.lastName(), admin,
                isExternal(user.email()), user.mustChangePassword(), user.createdAt());
    }

    private boolean isExternal(String email) {
        String domain = properties.internalDomain();
        if (domain == null || domain.isBlank()) {
            return false;
        }
        return !email.toLowerCase(Locale.ROOT).endsWith("@" + domain.toLowerCase(Locale.ROOT));
    }
}
