package com.sopgenerator.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UserAdminServiceTest {

    /** In-memory directory. */
    static class FakeDirectory implements UserDirectory {
        final List<DirectoryUser> users = new ArrayList<>();
        final Map<String, Set<String>> roles = new HashMap<>();
        final List<String> deleted = new ArrayList<>();

        @Override
        public DirectoryPage searchUsers(String search, int first, int max) {
            List<DirectoryUser> matches = users.stream()
                    .filter(u -> search.isBlank() || (u.email() + " " + u.firstName() + " " + u.lastName()).toLowerCase().contains(search.toLowerCase()))
                    .toList();
            return new DirectoryPage(matches.stream().skip(first).limit(max).toList(), matches.size());
        }

        @Override
        public Set<String> userIdsWithRole(String role) {
            return roles.getOrDefault(role, Set.of());
        }

        @Override
        public String createUser(String email, String firstName, String lastName, String temporaryPassword) {
            String id = "id-" + (users.size() + 1);
            users.add(new DirectoryUser(id, email, firstName, lastName, true, Instant.now()));
            return id;
        }

        @Override
        public void assignRoles(String userId, List<String> roleNames) {
            roleNames.forEach(role -> roles.computeIfAbsent(role, r -> new HashSet<>()).add(userId));
        }

        @Override
        public void deleteUser(String userId) {
            deleted.add(userId);
        }

        final Map<String, String> notes = new HashMap<>();
        final Map<String, String> passwords = new HashMap<>();

        @Override
        public DirectoryUser getUser(String userId) {
            return users.stream().filter(u -> u.id().equals(userId)).findFirst()
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, userId));
        }

        @Override
        public void setTemporaryPassword(String userId, String temporaryPassword) {
            passwords.put(userId, temporaryPassword);
            notes.remove(userId);
        }

        @Override
        public void setPasswordNote(String userId, String note) {
            notes.put(userId, note);
        }

        @Override
        public java.util.Optional<String> passwordNote(String userId) {
            return java.util.Optional.ofNullable(notes.get(userId));
        }
    }

    /** In-memory approver store; refuses a second approver like the database index. */
    static class FakeApprovers implements ApproverRegistry {
        Approver approver;

        @Override
        public java.util.Optional<Approver> current() {
            return java.util.Optional.ofNullable(approver);
        }

        @Override
        public void register(Approver candidate) {
            if (approver != null) {
                throw new AppException(ErrorCode.APPROVER_EXISTS, candidate.email());
            }
            approver = candidate;
        }

        @Override
        public void remove(String userId) {
            if (approver != null && approver.userId().equals(userId)) {
                approver = null;
            }
        }
    }

    private final FakeDirectory directory = new FakeDirectory();
    private final FakeApprovers approvers = new FakeApprovers();
    private final UsersProperties properties = new UsersProperties("http://kc", "realm", "client", "secret",
            "malomatia.com", "sop-author", "sop-admin", "sop-approver", Duration.ofSeconds(1));
    private final UserAdminService service = new UserAdminService(directory, properties,
            new TemporaryPasswordGenerator(), new TemporaryPasswordVault(properties), approvers);

    @Test
    void showsTemporaryPasswordAgainUntilUserSetsOwn() {
        CreatedUserResponse created = service.addUser(new NewUserRequest("a@malomatia.com", "A", "B", UserRole.AUTHOR, null), "me");
        String id = created.user().id();

        LoginDetailsResponse details = service.loginDetails(id);
        assertThat(details.username()).isEqualTo("a@malomatia.com");
        assertThat(details.temporaryPassword()).isEqualTo(created.temporaryPassword());
        assertThat(directory.notes.get(id)).doesNotContain(created.temporaryPassword());

        directory.users.replaceAll(u -> u.id().equals(id)
                ? new DirectoryUser(id, u.email(), u.firstName(), u.lastName(), false, u.createdAt()) : u);
        LoginDetailsResponse afterChange = service.loginDetails(id);
        assertThat(afterChange.passwordSet()).isTrue();
        assertThat(afterChange.temporaryPassword()).isNull();
    }

    @Test
    void resetGivesNewTemporaryPasswordButNotForSelf() {
        String id = service.addUser(new NewUserRequest("a@malomatia.com", "A", "B", UserRole.AUTHOR, null), "me").user().id();
        LoginDetailsResponse reset = service.resetPassword(id, "admin-id", "admin@x.com");
        assertThat(directory.passwords.get(id)).isEqualTo(reset.temporaryPassword());
        assertThat(service.loginDetails(id).temporaryPassword()).isEqualTo(reset.temporaryPassword());

        assertThatThrownBy(() -> service.resetPassword(id, id, "a@malomatia.com"))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.CANNOT_RESET_SELF));
    }

    @Test
    void vaultRejectsForeignValues() {
        TemporaryPasswordVault vault = new TemporaryPasswordVault(properties);
        assertThat(vault.open(vault.seal("Kp7m-x2Qa-9vRt"))).contains("Kp7m-x2Qa-9vRt");
        assertThat(vault.open("test-label")).isEmpty();
        assertThat(vault.open("tmp1:not-base64!")).isEmpty();
    }

    @Test
    void addsAuthorAndMarksExternalDomain() {
        CreatedUserResponse created = service.addUser(new NewUserRequest(" Guest@Gmail.com ", "Ann", "Lee", UserRole.AUTHOR, null), "me");

        assertThat(created.user().email()).isEqualTo("guest@gmail.com");
        assertThat(created.user().external()).isTrue();
        assertThat(created.user().role()).isEqualTo(UserRole.AUTHOR);
        assertThat(created.temporaryPassword()).matches("[A-Za-z2-9]{4}-[A-Za-z2-9]{4}-[A-Za-z2-9]{4}");
        assertThat(directory.userIdsWithRole("sop-author")).contains(created.user().id());
        assertThat(directory.userIdsWithRole("sop-admin")).doesNotContain(created.user().id());
    }

    @Test
    void addsInternalAdmin() {
        CreatedUserResponse created = service.addUser(new NewUserRequest("boss@malomatia.com", "B", "C", UserRole.ADMIN, null), "me");
        assertThat(created.user().external()).isFalse();
        assertThat(directory.userIdsWithRole("sop-admin")).contains(created.user().id());
    }

    @Test
    void pagesAndSearchesUsers() {
        for (int i = 1; i <= 7; i++) {
            service.addUser(new NewUserRequest("user" + i + "@malomatia.com", "User", "N" + i, i == 1 ? UserRole.ADMIN : UserRole.AUTHOR, null), "me");
        }
        UserPage second = service.findUsers("", 1, 3);
        assertThat(second.total()).isEqualTo(7);
        assertThat(second.items()).hasSize(3).extracting(ManagedUser::email)
                .containsExactly("user4@malomatia.com", "user5@malomatia.com", "user6@malomatia.com");

        UserPage search = service.findUsers("user1@", 0, 25);
        assertThat(search.total()).isEqualTo(1);
        assertThat(search.items().get(0).role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void refusesToDeleteSelf() {
        assertThatThrownBy(() -> service.deleteUser("me-id", "me-id", "me@x.com"))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.CANNOT_DELETE_SELF));
        assertThat(directory.deleted).isEmpty();
    }

    @Test
    void deletesOtherUser() {
        service.deleteUser("other", "me-id", "me@x.com");
        assertThat(directory.deleted).containsExactly("other");
    }

    @Test
    void addsOneApproverWithDesignationAndRefusesASecond() {
        CreatedUserResponse created = service.addUser(
                new NewUserRequest("qa@malomatia.com", "Sara", "Khan", UserRole.APPROVER, " Quality Manager "), "me");

        assertThat(created.user().role()).isEqualTo(UserRole.APPROVER);
        assertThat(created.user().designation()).isEqualTo("Quality Manager");
        assertThat(approvers.approver.fullName()).isEqualTo("Sara Khan");
        assertThat(directory.userIdsWithRole("sop-approver")).containsExactly(created.user().id());
        assertThat(directory.userIdsWithRole("sop-author")).doesNotContain(created.user().id());
        assertThat(service.findUsers("", 0, 25).approverExists()).isTrue();

        assertThatThrownBy(() -> service.addUser(
                new NewUserRequest("qa2@malomatia.com", "Ali", "Noor", UserRole.APPROVER, "Lead"), "me"))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.APPROVER_EXISTS));
        assertThat(directory.users).hasSize(1);
    }

    @Test
    void deletingTheApproverFreesTheSlot() {
        String id = service.addUser(
                new NewUserRequest("qa@malomatia.com", "Sara", "Khan", UserRole.APPROVER, "QA"), "me").user().id();
        service.deleteUser(id, "me-id", "me@x.com");
        assertThat(service.findUsers("", 0, 25).approverExists()).isFalse();
    }

    @Test
    void designationOnlyForTheApprover() {
        assertThat(new NewUserRequest("a@x.com", "A", "B", UserRole.APPROVER, " ").isDesignationValid()).isFalse();
        assertThat(new NewUserRequest("a@x.com", "A", "B", UserRole.AUTHOR, "QA").isDesignationValid()).isFalse();
        assertThat(new NewUserRequest("a@x.com", "A", "B", UserRole.AUTHOR, null).isDesignationValid()).isTrue();
    }
}
